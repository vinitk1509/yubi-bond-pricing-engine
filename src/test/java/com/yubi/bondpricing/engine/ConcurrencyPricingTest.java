package com.yubi.bondpricing.engine;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.BusinessDayConvention;
import com.yubi.bondpricing.domain.CouponFrequency;
import com.yubi.bondpricing.domain.DayCountConvention;
import com.yubi.bondpricing.domain.DiscountCurve;
import com.yubi.bondpricing.domain.DiscountCurveNode;
import com.yubi.bondpricing.domain.HolidayCalendar;
import com.yubi.bondpricing.domain.MarketDataSnapshot;
import com.yubi.bondpricing.domain.PricingResult;
import com.yubi.bondpricing.domain.StubType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Invariant 10: Verifies zero cross-request state contamination under concurrent load.
 */
class ConcurrencyPricingTest {

    @Test
    void concurrentPricingAcrossMultipleBondsAndCurvesProducesExactDeterministicResults() throws Exception {
        BondPricingEngine sharedEngine = BondPricingEngine.createDefault();
        LocalDate asOf = LocalDate.of(2025, 6, 1);
        LocalDate settlement = LocalDate.of(2025, 6, 15);

        List<Bond> bonds = List.of(
                createBond("CONC-1", "0.060", CouponFrequency.ANNUAL, DayCountConvention.ACT_365F),
                createBond("CONC-2", "0.075", CouponFrequency.SEMI_ANNUAL, DayCountConvention.ACT_ACT_ISDA),
                createBond("CONC-3", "0.090", CouponFrequency.QUARTERLY, DayCountConvention.ACT_360),
                createBond("CONC-4", "0.055", CouponFrequency.SEMI_ANNUAL, DayCountConvention.THIRTY_360_US)
        );

        MarketDataSnapshot snapshot = new MarketDataSnapshot(
                "CONC-SNAP",
                Currency.getInstance("INR"),
                asOf,
                "[SYNTHETIC] Concurrency Curve",
                1,
                true,
                new DiscountCurve(
                        Currency.getInstance("INR"),
                        asOf,
                        List.of(
                                new DiscountCurveNode(asOf, BigDecimal.ONE),
                                new DiscountCurveNode(asOf.plusYears(1), new BigDecimal("0.935")),
                                new DiscountCurveNode(asOf.plusYears(3), new BigDecimal("0.815")),
                                new DiscountCurveNode(asOf.plusYears(5), new BigDecimal("0.710"))
                        )
                )
        );

        List<PricingResult> baselines = bonds.stream()
                .map(b -> sharedEngine.price(b, settlement, snapshot, "BASE-" + b.bondId()))
                .toList();

        int threads = 16;
        int iterationsPerThread = 200;
        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                final int threadIdx = t;
                tasks.add(() -> {
                    for (int i = 0; i < iterationsPerThread; i++) {
                        int idx = (threadIdx + i) % bonds.size();
                        PricingResult actual = sharedEngine.price(bonds.get(idx), settlement, snapshot);
                        PricingResult expected = baselines.get(idx);
                        assertThat(actual.dirtyMonetaryValue())
                                .isEqualByComparingTo(expected.dirtyMonetaryValue());
                        assertThat(actual.cleanPricePer100())
                                .isEqualByComparingTo(expected.cleanPricePer100());
                        assertThat(actual.valuedCashFlows())
                                .hasSameSizeAs(expected.valuedCashFlows());
                    }
                    return null;
                });
            }
            List<Future<Void>> futures = pool.invokeAll(tasks);
            for (Future<Void> f : futures) {
                f.get();
            }
        }
    }

    private static Bond createBond(String id, String coupon, CouponFrequency freq, DayCountConvention dcc) {
        return new Bond(
                id,
                "Yubi Concurrency",
                Currency.getInstance("INR"),
                new BigDecimal("1000.00"),
                new BigDecimal(coupon),
                LocalDate.of(2025, 1, 15),
                LocalDate.of(2029, 1, 15),
                freq,
                new BigDecimal("1000.00"),
                dcc,
                BusinessDayConvention.MODIFIED_FOLLOWING,
                HolidayCalendar.WEEKEND_ONLY,
                false,
                StubType.NONE
        );
    }
}
