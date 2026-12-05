package com.yubi.bondpricing.benchmark;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.BusinessDayConvention;
import com.yubi.bondpricing.domain.CouponFrequency;
import com.yubi.bondpricing.domain.DayCountConvention;
import com.yubi.bondpricing.domain.DiscountCurve;
import com.yubi.bondpricing.domain.DiscountCurveNode;
import com.yubi.bondpricing.domain.HolidayCalendar;
import com.yubi.bondpricing.domain.MarketDataSnapshot;
import com.yubi.bondpricing.domain.StubType;
import com.yubi.bondpricing.engine.BondPricingEngine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

/**
 * Reproducible micro-benchmark harness for single and bounded-batch bond pricing.
 * Separates JIT warm-up from measured repetitions and prints host environment metadata.
 */
public class PricingBenchmarkRunner {

    public static void main(String[] args) {
        BondPricingEngine engine = BondPricingEngine.createDefault();
        LocalDate asOf = LocalDate.of(2025, 6, 1);
        LocalDate settlement = LocalDate.of(2025, 6, 15);

        Bond tenYearSemiAnnual = new Bond(
                "BENCH-10Y-SEMI",
                "Yubi Benchmark Issuer",
                Currency.getInstance("INR"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.075"),
                LocalDate.of(2025, 1, 15),
                LocalDate.of(2035, 1, 15),
                CouponFrequency.SEMI_ANNUAL,
                new BigDecimal("1000.00"),
                DayCountConvention.ACT_365F,
                BusinessDayConvention.MODIFIED_FOLLOWING,
                HolidayCalendar.WEEKEND_ONLY,
                false,
                StubType.NONE
        );

        MarketDataSnapshot snapshot = new MarketDataSnapshot(
                "BENCH-SNAP",
                Currency.getInstance("INR"),
                asOf,
                "[SYNTHETIC] 10Y Benchmark Curve",
                1,
                true,
                new DiscountCurve(
                        Currency.getInstance("INR"),
                        asOf,
                        List.of(
                                new DiscountCurveNode(asOf, BigDecimal.ONE),
                                new DiscountCurveNode(asOf.plusYears(1), new BigDecimal("0.935")),
                                new DiscountCurveNode(asOf.plusYears(3), new BigDecimal("0.815")),
                                new DiscountCurveNode(asOf.plusYears(5), new BigDecimal("0.710")),
                                new DiscountCurveNode(asOf.plusYears(10), new BigDecimal("0.505"))
                        )
                )
        );

        int warmupRuns = 5_000;
        int measuredSingleRuns = 20_000;

        for (int i = 0; i < warmupRuns; i++) {
            engine.price(tenYearSemiAnnual, settlement, snapshot, "WARM-" + i);
        }

        long[] singleLatenciesNanos = new long[measuredSingleRuns];
        long singleStart = System.nanoTime();
        for (int i = 0; i < measuredSingleRuns; i++) {
            long t0 = System.nanoTime();
            engine.price(tenYearSemiAnnual, settlement, snapshot, "SINGLE-" + i);
            singleLatenciesNanos[i] = System.nanoTime() - t0;
        }
        long singleTotalNanos = System.nanoTime() - singleStart;
        Arrays.sort(singleLatenciesNanos);

        double singleThroughput = measuredSingleRuns / (singleTotalNanos / 1_000_000_000.0);

        int batchCount = 200;
        int batchSize = 100;
        int poolSize = Math.min(4, Runtime.getRuntime().availableProcessors());
        long[] batchLatenciesNanos = new long[batchCount];

        try (ExecutorService pool = Executors.newFixedThreadPool(poolSize)) {
            // Warm-up batch
            for (int w = 0; w < 20; w++) {
                runBatch(pool, engine, tenYearSemiAnnual, settlement, snapshot, batchSize);
            }

            long batchStart = System.nanoTime();
            for (int b = 0; b < batchCount; b++) {
                long t0 = System.nanoTime();
                runBatch(pool, engine, tenYearSemiAnnual, settlement, snapshot, batchSize);
                batchLatenciesNanos[b] = System.nanoTime() - t0;
            }
            long batchTotalNanos = System.nanoTime() - batchStart;
            Arrays.sort(batchLatenciesNanos);
            double batchBondThroughput = (batchCount * (double) batchSize) / (batchTotalNanos / 1_000_000_000.0);

            System.out.println("=== YUBI BOND PRICING ENGINE BENCHMARK ===");
            System.out.printf("OS: %s (%s)%n", System.getProperty("os.name"), System.getProperty("os.arch"));
            System.out.printf("Java: %s (%s)%n", System.getProperty("java.version"), System.getProperty("java.vm.name"));
            System.out.printf("CPUs: %d | Max Heap: %.1f MB%n",
                    Runtime.getRuntime().availableProcessors(),
                    Runtime.getRuntime().maxMemory() / (1024.0 * 1024.0));
            System.out.printf("Workload: 10Y Semi-Annual Bullet Bond (20 coupons + 1 principal = 21 cash flows)%n");
            System.out.printf("Single Pricing (warmup=%d, measured=%d):%n", warmupRuns, measuredSingleRuns);
            System.out.printf("  Throughput: %.1f pricings/sec%n", singleThroughput);
            System.out.printf("  p50: %.2f us | p95: %.2f us | p99: %.2f us%n",
                    percentile(singleLatenciesNanos, 50) / 1_000.0,
                    percentile(singleLatenciesNanos, 95) / 1_000.0,
                    percentile(singleLatenciesNanos, 99) / 1_000.0);
            System.out.printf("Batch Pricing (%d batches x %d bonds = %d pricings, threads=%d):%n",
                    batchCount, batchSize, batchCount * batchSize, poolSize);
            System.out.printf("  Throughput: %.1f pricings/sec%n", batchBondThroughput);
            System.out.printf("  Batch p50: %.2f ms | p95: %.2f ms | p99: %.2f ms%n",
                    percentile(batchLatenciesNanos, 50) / 1_000_000.0,
                    percentile(batchLatenciesNanos, 95) / 1_000_000.0,
                    percentile(batchLatenciesNanos, 99) / 1_000_000.0);
        }
    }

    private static void runBatch(
            ExecutorService pool,
            BondPricingEngine engine,
            Bond bond,
            LocalDate settlement,
            MarketDataSnapshot snapshot,
            int batchSize
    ) {
        List<CompletableFuture<Void>> futures = IntStream.range(0, batchSize)
                .mapToObj(i -> CompletableFuture.runAsync(
                        () -> engine.price(bond, settlement, snapshot, "B-" + i), pool))
                .toList();
        futures.forEach(CompletableFuture::join);
    }

    private static long percentile(long[] sorted, int pct) {
        int idx = Math.min(sorted.length - 1, (int) Math.ceil((pct / 100.0) * sorted.length) - 1);
        return sorted[Math.max(0, idx)];
    }
}
