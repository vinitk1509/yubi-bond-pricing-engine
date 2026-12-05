package com.yubi.bondpricing.engine;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.BusinessDayConvention;
import com.yubi.bondpricing.domain.CashFlowType;
import com.yubi.bondpricing.domain.CouponFrequency;
import com.yubi.bondpricing.domain.DayCountConvention;
import com.yubi.bondpricing.domain.DiscountCurve;
import com.yubi.bondpricing.domain.DiscountCurveNode;
import com.yubi.bondpricing.domain.DomainValidationException;
import com.yubi.bondpricing.domain.HolidayCalendar;
import com.yubi.bondpricing.domain.MarketDataSnapshot;
import com.yubi.bondpricing.domain.PricingResult;
import com.yubi.bondpricing.domain.StubType;
import com.yubi.bondpricing.domain.ValuedCashFlow;
import com.yubi.bondpricing.marketdata.MarketDataException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies the 10 core financial pricing invariants across conventions and adversarial inputs.
 */
class PricingInvariantTest {

    private final BondPricingEngine engine = BondPricingEngine.createDefault();

    private static MarketDataSnapshot sampleSnapshot(LocalDate asOf, double parallelShift) {
        return new MarketDataSnapshot(
                "INV-SNAP",
                Currency.getInstance("INR"),
                asOf,
                "[SYNTHETIC] Invariant Test Curve",
                1,
                true,
                new DiscountCurve(
                        Currency.getInstance("INR"),
                        asOf,
                        List.of(
                                new DiscountCurveNode(asOf, BigDecimal.ONE),
                                new DiscountCurveNode(asOf.plusYears(1), BigDecimal.valueOf(0.94 - parallelShift)),
                                new DiscountCurveNode(asOf.plusYears(3), BigDecimal.valueOf(0.82 - parallelShift)),
                                new DiscountCurveNode(asOf.plusYears(5), BigDecimal.valueOf(0.71 - parallelShift))
                        )
                )
        );
    }

    @Test
    void invariant1_2_3_4_7_9_determinismOrderingPrincipalExclusionParityAndRounding() {
        Bond bond = new Bond(
                "INV-BOND-1",
                "Yubi Invariant Issuer",
                Currency.getInstance("INR"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.0825"),
                LocalDate.of(2025, 1, 15),
                LocalDate.of(2029, 1, 15),
                CouponFrequency.QUARTERLY,
                new BigDecimal("1000.00"),
                DayCountConvention.ACT_ACT_ISDA,
                BusinessDayConvention.MODIFIED_FOLLOWING,
                HolidayCalendar.WEEKEND_ONLY,
                false,
                StubType.NONE
        );
        LocalDate settlement = LocalDate.of(2025, 6, 15);
        MarketDataSnapshot snap = sampleSnapshot(LocalDate.of(2025, 6, 1), 0.0);

        PricingResult r1 = engine.price(bond, settlement, snap, "ID-1");
        PricingResult r2 = engine.price(bond, settlement, snap, "ID-1");

        // Invariant 1: Determinism
        assertThat(r1).isEqualTo(r2);

        // Invariant 2 & 4: Ordering and paid cash flow exclusion
        List<ValuedCashFlow> flows = r1.valuedCashFlows();
        for (int i = 0; i < flows.size(); i++) {
            assertThat(flows.get(i).cashFlow().sequenceNumber()).isEqualTo(i + 1);
            assertThat(flows.get(i).cashFlow().paymentDate()).isAfter(settlement);
        }

        // Invariant 3: Principal redemption included exactly once
        long principalCount = flows.stream()
                .filter(v -> v.cashFlow().type() == CashFlowType.PRINCIPAL_REDEMPTION)
                .count();
        assertThat(principalCount).isEqualTo(1);

        // Invariant 7: Dirty = Clean + Accrued within rounding tolerance
        BigDecimal reconstructedDirty = r1.cleanPricePer100().add(r1.accruedInterestPer100());
        assertThat(r1.dirtyPricePer100().subtract(reconstructedDirty).abs())
                .isLessThanOrEqualTo(new BigDecimal("0.000002"));

        // Invariant 9: Rounding scale policy
        assertThat(r1.dirtyMonetaryValue().scale()).isLessThanOrEqualTo(4);
        assertThat(r1.accruedInterestMonetary().scale()).isLessThanOrEqualTo(4);
        assertThat(r1.dirtyPricePer100().scale()).isLessThanOrEqualTo(6);
        assertThat(r1.cleanPricePer100().scale()).isLessThanOrEqualTo(6);
    }

    @Test
    void invariant5_6_8_rejectsExtrapolationInvalidDfsAndEnforcesRateMonotonicity() {
        Bond bond = new Bond(
                "INV-BOND-2",
                "Yubi",
                Currency.getInstance("INR"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.07"),
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2032, 1, 1), // Beyond 5Y curve maxDate
                CouponFrequency.ANNUAL,
                new BigDecimal("1000.00"),
                DayCountConvention.ACT_365F,
                BusinessDayConvention.UNADJUSTED,
                HolidayCalendar.WEEKEND_ONLY,
                false,
                StubType.NONE
        );
        LocalDate settlement = LocalDate.of(2025, 6, 15);
        MarketDataSnapshot shortCurve = sampleSnapshot(LocalDate.of(2025, 6, 1), 0.0);

        // Invariant 5: Extrapolation rejected
        assertThatThrownBy(() -> engine.price(bond, settlement, shortCurve))
                .isInstanceOf(MarketDataException.class)
                .hasMessageContaining("Extrapolation rejected");

        // Invariant 6: Invalid DF rejected
        assertThatThrownBy(() -> new DiscountCurveNode(LocalDate.of(2026, 1, 1), new BigDecimal("-0.5")))
                .isInstanceOf(DomainValidationException.class);

        // Invariant 8: Lower DFs (higher discount rates) reduce bond value
        Bond shortBond = new Bond(
                "INV-BOND-3",
                "Yubi",
                Currency.getInstance("INR"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.07"),
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2029, 1, 1),
                CouponFrequency.SEMI_ANNUAL,
                new BigDecimal("1000.00"),
                DayCountConvention.ACT_365F,
                BusinessDayConvention.UNADJUSTED,
                HolidayCalendar.WEEKEND_ONLY,
                false,
                StubType.NONE
        );
        PricingResult base = engine.price(shortBond, settlement, sampleSnapshot(LocalDate.of(2025, 6, 1), 0.0));
        PricingResult shifted = engine.price(shortBond, settlement, sampleSnapshot(LocalDate.of(2025, 6, 1), 0.03));
        assertThat(shifted.dirtyMonetaryValue()).isLessThan(base.dirtyMonetaryValue());
    }
}
