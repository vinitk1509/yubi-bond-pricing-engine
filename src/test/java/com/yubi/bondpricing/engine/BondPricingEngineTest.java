package com.yubi.bondpricing.engine;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.BusinessDayConvention;
import com.yubi.bondpricing.domain.CashFlowType;
import com.yubi.bondpricing.domain.CouponFrequency;
import com.yubi.bondpricing.domain.DayCountConvention;
import com.yubi.bondpricing.domain.DiscountCurve;
import com.yubi.bondpricing.domain.DiscountCurveNode;
import com.yubi.bondpricing.domain.HolidayCalendar;
import com.yubi.bondpricing.domain.MarketDataSnapshot;
import com.yubi.bondpricing.domain.PricingResult;
import com.yubi.bondpricing.domain.StubType;
import com.yubi.bondpricing.marketdata.DiscountCurveInterpolator;
import com.yubi.bondpricing.marketdata.MarketDataException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BondPricingEngineTest {

    private final BondPricingEngine engine = BondPricingEngine.createDefault();

    @Test
    void manuallyTraceableCase1_annualParBondAtIssueDate() {
        Bond bond = new Bond(
                "PAR-8PCT-2Y",
                "Yubi Sovereign Demo",
                Currency.getInstance("INR"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.08"),
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2027, 1, 1),
                CouponFrequency.ANNUAL,
                new BigDecimal("1000.00"),
                DayCountConvention.THIRTY_360_US,
                BusinessDayConvention.UNADJUSTED,
                HolidayCalendar.WEEKEND_ONLY,
                false,
                StubType.NONE
        );

        LocalDate asOf = LocalDate.of(2025, 1, 1);
        MarketDataSnapshot snapshot = new MarketDataSnapshot(
                "SYNTH-PAR-8PCT",
                Currency.getInstance("INR"),
                asOf,
                "[SYNTHETIC] Flat 8% Effective Curve",
                1,
                true,
                new DiscountCurve(
                        Currency.getInstance("INR"),
                        asOf,
                        List.of(
                                new DiscountCurveNode(LocalDate.of(2025, 1, 1), new BigDecimal("1.0000000000")),
                                new DiscountCurveNode(LocalDate.of(2026, 1, 1), new BigDecimal("0.9259259259")),
                                new DiscountCurveNode(LocalDate.of(2027, 1, 1), new BigDecimal("0.8573388203"))
                        )
                )
        );

        PricingResult result = engine.price(bond, asOf, snapshot, "PRICE-CASE-1");

        assertThat(result.valuedCashFlows()).hasSize(3);
        assertThat(result.dirtyMonetaryValue()).isEqualByComparingTo("1000.0000");
        assertThat(result.accruedInterestMonetary()).isEqualByComparingTo("0.0000");
        assertThat(result.dirtyPricePer100()).isEqualByComparingTo("100.000000");
        assertThat(result.accruedInterestPer100()).isEqualByComparingTo("0.000000");
        assertThat(result.cleanPricePer100()).isEqualByComparingTo("100.000000");
    }

    @Test
    void manuallyTraceableCase2_midPeriodSemiAnnualWithAccruedInterest() {
        Bond bond = new Bond(
                "SEMI-10PCT-1Y",
                "Yubi Corporate Demo",
                Currency.getInstance("INR"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.10"),
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2026, 1, 1),
                CouponFrequency.SEMI_ANNUAL,
                new BigDecimal("1000.00"),
                DayCountConvention.ACT_365F,
                BusinessDayConvention.UNADJUSTED,
                HolidayCalendar.WEEKEND_ONLY,
                false,
                StubType.NONE
        );

        LocalDate settlement = LocalDate.of(2025, 4, 1);
        MarketDataSnapshot snapshot = new MarketDataSnapshot(
                "SYNTH-SEMI-10PCT",
                Currency.getInstance("INR"),
                settlement,
                "[SYNTHETIC] Demo INR Curve",
                1,
                true,
                new DiscountCurve(
                        Currency.getInstance("INR"),
                        settlement,
                        List.of(
                                new DiscountCurveNode(LocalDate.of(2025, 4, 1), new BigDecimal("1.000000")),
                                new DiscountCurveNode(LocalDate.of(2025, 7, 1), new BigDecimal("0.980000")),
                                new DiscountCurveNode(LocalDate.of(2026, 1, 1), new BigDecimal("0.940000"))
                        )
                )
        );

        PricingResult result = engine.price(bond, settlement, snapshot, "PRICE-CASE-2");

        // Coupon 1: 1000 * 0.10 * 181/365 * 0.98 = 48.597260...
        // Coupon 2: 1000 * 0.10 * 184/365 * 0.94 = 47.386301...
        // Principal: 1000 * 0.94 = 940.0000
        // Sum = 1035.983561... -> 1035.9836
        // Accrued (90 days): 1000 * 0.10 * 90/365 = 24.657534... -> 24.6575
        assertThat(result.valuedCashFlows()).hasSize(3);
        assertThat(result.valuedCashFlows().stream()
                .filter(v -> v.cashFlow().type() == CashFlowType.PRINCIPAL_REDEMPTION)
                .count()).isEqualTo(1);
        assertThat(result.dirtyMonetaryValue()).isEqualByComparingTo("1035.9836");
        assertThat(result.accruedInterestMonetary()).isEqualByComparingTo("24.6575");
        assertThat(result.dirtyPricePer100()).isEqualByComparingTo("103.598356");
        assertThat(result.accruedInterestPer100()).isEqualByComparingTo("2.465753");
        assertThat(result.cleanPricePer100()).isEqualByComparingTo("101.132603");
    }

    @Test
    void interpolatesLinearlyAndRejectsCurveExtrapolation() {
        DiscountCurveInterpolator interpolator = new DiscountCurveInterpolator();
        LocalDate asOf = LocalDate.of(2025, 1, 1);
        DiscountCurve curve = new DiscountCurve(
                Currency.getInstance("INR"),
                asOf,
                List.of(
                        new DiscountCurveNode(LocalDate.of(2025, 1, 1), new BigDecimal("1.00")),
                        new DiscountCurveNode(LocalDate.of(2025, 1, 11), new BigDecimal("0.98"))
                )
        );

        // Midpoint (5 days out of 10): 0.99
        assertThat(interpolator.discountFactor(curve, LocalDate.of(2025, 1, 6)))
                .isEqualByComparingTo("0.99");

        // Extrapolation rejected
        assertThatThrownBy(() -> interpolator.discountFactor(curve, LocalDate.of(2025, 1, 12)))
                .isInstanceOf(MarketDataException.class)
                .hasMessageContaining("Extrapolation rejected");
    }

    @Test
    void rejectsStaleOrMismatchedSnapshotAndRespectsRateMonotonicity() {
        Bond bond = new Bond(
                "MONO-BOND",
                "Yubi",
                Currency.getInstance("INR"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.07"),
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2026, 1, 1),
                CouponFrequency.ANNUAL,
                new BigDecimal("1000.00"),
                DayCountConvention.ACT_365F,
                BusinessDayConvention.UNADJUSTED,
                HolidayCalendar.WEEKEND_ONLY,
                false,
                StubType.NONE
        );

        LocalDate settlement = LocalDate.of(2025, 1, 10);
        DiscountCurve baseCurve = new DiscountCurve(
                Currency.getInstance("INR"),
                LocalDate.of(2025, 1, 1),
                List.of(
                        new DiscountCurveNode(LocalDate.of(2025, 1, 1), BigDecimal.ONE),
                        new DiscountCurveNode(LocalDate.of(2026, 1, 1), new BigDecimal("0.94"))
                )
        );
        DiscountCurve stressedCurve = new DiscountCurve(
                Currency.getInstance("INR"),
                LocalDate.of(2025, 1, 1),
                List.of(
                        new DiscountCurveNode(LocalDate.of(2025, 1, 1), BigDecimal.ONE),
                        new DiscountCurveNode(LocalDate.of(2026, 1, 1), new BigDecimal("0.90"))
                )
        );

        PricingResult baseResult = engine.price(bond, settlement,
                new MarketDataSnapshot("S1", Currency.getInstance("INR"), LocalDate.of(2025, 1, 1), "SYNTH", 1, true, baseCurve));
        PricingResult stressedResult = engine.price(bond, settlement,
                new MarketDataSnapshot("S2", Currency.getInstance("INR"), LocalDate.of(2025, 1, 1), "SYNTH", 1, true, stressedCurve));

        assertThat(stressedResult.dirtyMonetaryValue()).isLessThan(baseResult.dirtyMonetaryValue());

        // Stale snapshot policy check
        DayCountCalculator dc = new DayCountCalculator();
        BondPricingEngine strictEngine = new BondPricingEngine(
                new CashFlowScheduleGenerator(new BusinessDayAdjuster()),
                new CouponCalculator(dc),
                new AccruedInterestCalculator(dc),
                new DiscountCurveInterpolator(),
                5
        );
        assertThatThrownBy(() -> strictEngine.price(bond, settlement,
                new MarketDataSnapshot("S1", Currency.getInstance("INR"), LocalDate.of(2025, 1, 1), "SYNTH", 1, true, baseCurve)))
                .isInstanceOf(MarketDataException.class)
                .hasMessageContaining("Stale MarketDataSnapshot");
    }
}
