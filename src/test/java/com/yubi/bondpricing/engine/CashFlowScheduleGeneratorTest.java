package com.yubi.bondpricing.engine;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.BusinessDayConvention;
import com.yubi.bondpricing.domain.CashFlow;
import com.yubi.bondpricing.domain.CashFlowType;
import com.yubi.bondpricing.domain.CouponFrequency;
import com.yubi.bondpricing.domain.CouponSchedule;
import com.yubi.bondpricing.domain.DayCountConvention;
import com.yubi.bondpricing.domain.DomainValidationException;
import com.yubi.bondpricing.domain.HolidayCalendar;
import com.yubi.bondpricing.domain.StubType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CashFlowScheduleGeneratorTest {

    private final BusinessDayAdjuster adjuster = new BusinessDayAdjuster();
    private final CashFlowScheduleGenerator scheduleGenerator = new CashFlowScheduleGenerator(adjuster);
    private final CouponCalculator couponCalculator = new CouponCalculator(new DayCountCalculator());

    private static Bond bond(
            LocalDate issue,
            LocalDate maturity,
            CouponFrequency freq,
            DayCountConvention dcc,
            BusinessDayConvention bdc,
            HolidayCalendar cal,
            boolean eom,
            StubType stub
    ) {
        return new Bond(
                "TEST-BOND",
                "Test Issuer",
                Currency.getInstance("INR"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.08"),
                issue,
                maturity,
                freq,
                new BigDecimal("1000.00"),
                dcc,
                bdc,
                cal,
                eom,
                stub
        );
    }

    @Test
    void generatesRegularSemiAnnualAndQuarterlySchedulesWithEomPreservation() {
        // 2025-02-28 to 2026-08-31 (3 semi-annual periods with EOM snapping)
        Bond eomBond = bond(
                LocalDate.of(2025, 2, 28),
                LocalDate.of(2026, 8, 31),
                CouponFrequency.SEMI_ANNUAL,
                DayCountConvention.THIRTY_360_US,
                BusinessDayConvention.UNADJUSTED,
                HolidayCalendar.WEEKEND_ONLY,
                true,
                StubType.NONE
        );
        CouponSchedule schedule = scheduleGenerator.generateSchedule(eomBond);
        assertThat(schedule.periods()).hasSize(3);
        assertThat(schedule.periods().get(0).accrualEndDate()).isEqualTo(LocalDate.of(2025, 8, 31));
        assertThat(schedule.periods().get(1).accrualEndDate()).isEqualTo(LocalDate.of(2026, 2, 28));
        assertThat(schedule.periods().get(2).accrualEndDate()).isEqualTo(LocalDate.of(2026, 8, 31));
        assertThat(schedule.periods()).allMatch(p -> !p.stub());

        // Quarterly 1-year bond
        Bond qBond = bond(
                LocalDate.of(2025, 1, 15),
                LocalDate.of(2026, 1, 15),
                CouponFrequency.QUARTERLY,
                DayCountConvention.ACT_360,
                BusinessDayConvention.UNADJUSTED,
                HolidayCalendar.WEEKEND_ONLY,
                false,
                StubType.NONE
        );
        assertThat(scheduleGenerator.generateSchedule(qBond).periods()).hasSize(4);
    }

    @Test
    void adjustsPaymentDatesWithoutMutatingAccrualDates() {
        // 2026-02-28 is a Saturday -> MODIFIED_FOLLOWING rolls back to 2026-02-27 (Friday)
        // 2025-08-31 is a Sunday -> MODIFIED_FOLLOWING rolls back to 2025-08-29 (Friday)
        HolidayCalendar inCal = HolidayCalendar.of("IN_HOLIDAYS", Set.of(LocalDate.of(2026, 1, 26)));
        Bond b = bond(
                LocalDate.of(2025, 2, 28),
                LocalDate.of(2026, 2, 28),
                CouponFrequency.SEMI_ANNUAL,
                DayCountConvention.THIRTY_360_US,
                BusinessDayConvention.MODIFIED_FOLLOWING,
                inCal,
                true,
                StubType.NONE
        );
        CouponSchedule schedule = scheduleGenerator.generateSchedule(b);
        assertThat(schedule.periods().get(0).accrualEndDate()).isEqualTo(LocalDate.of(2025, 8, 31));
        assertThat(schedule.periods().get(0).paymentDate()).isEqualTo(LocalDate.of(2025, 8, 29));
        assertThat(schedule.periods().get(1).accrualEndDate()).isEqualTo(LocalDate.of(2026, 2, 28));
        assertThat(schedule.periods().get(1).paymentDate()).isEqualTo(LocalDate.of(2026, 2, 27));

        // Holiday test: 2026-01-26 (Monday holiday) -> FOLLOWING rolls to 2026-01-27
        assertThat(adjuster.adjust(LocalDate.of(2026, 1, 26), BusinessDayConvention.FOLLOWING, inCal))
                .isEqualTo(LocalDate.of(2026, 1, 27));
    }

    @Test
    void handlesShortAndLongStubsAndRejectsMisalignedWhenStubNone() {
        LocalDate issue = LocalDate.of(2025, 3, 1);
        LocalDate maturity = LocalDate.of(2026, 7, 1); // 16 months

        assertThatThrownBy(() -> scheduleGenerator.generateSchedule(bond(
                issue, maturity, CouponFrequency.SEMI_ANNUAL,
                DayCountConvention.ACT_365F, BusinessDayConvention.UNADJUSTED,
                HolidayCalendar.WEEKEND_ONLY, false, StubType.NONE
        ))).isInstanceOf(DomainValidationException.class);

        CouponSchedule shortFirst = scheduleGenerator.generateSchedule(bond(
                issue, maturity, CouponFrequency.SEMI_ANNUAL,
                DayCountConvention.ACT_365F, BusinessDayConvention.UNADJUSTED,
                HolidayCalendar.WEEKEND_ONLY, false, StubType.SHORT_FIRST
        ));
        assertThat(shortFirst.periods()).hasSize(3);
        assertThat(shortFirst.periods().get(0).stub()).isTrue();
        assertThat(shortFirst.periods().get(0).accrualStartDate()).isEqualTo(LocalDate.of(2025, 3, 1));
        assertThat(shortFirst.periods().get(0).accrualEndDate()).isEqualTo(LocalDate.of(2025, 7, 1));

        CouponSchedule longFirst = scheduleGenerator.generateSchedule(bond(
                issue, maturity, CouponFrequency.SEMI_ANNUAL,
                DayCountConvention.ACT_365F, BusinessDayConvention.UNADJUSTED,
                HolidayCalendar.WEEKEND_ONLY, false, StubType.LONG_FIRST
        ));
        assertThat(longFirst.periods()).hasSize(2);
        assertThat(longFirst.periods().get(0).stub()).isTrue();
        assertThat(longFirst.periods().get(0).accrualStartDate()).isEqualTo(LocalDate.of(2025, 3, 1));
        assertThat(longFirst.periods().get(0).accrualEndDate()).isEqualTo(LocalDate.of(2026, 1, 1));

        CouponSchedule shortFinal = scheduleGenerator.generateSchedule(bond(
                issue, maturity, CouponFrequency.SEMI_ANNUAL,
                DayCountConvention.ACT_365F, BusinessDayConvention.UNADJUSTED,
                HolidayCalendar.WEEKEND_ONLY, false, StubType.SHORT_FINAL
        ));
        assertThat(shortFinal.periods()).hasSize(3);
        assertThat(shortFinal.periods().get(2).stub()).isTrue();
        assertThat(shortFinal.periods().get(2).accrualStartDate()).isEqualTo(LocalDate.of(2026, 3, 1));
        assertThat(shortFinal.periods().get(2).accrualEndDate()).isEqualTo(LocalDate.of(2026, 7, 1));
    }

    @Test
    void excludesAlreadyPaidCashFlowsOnOrBeforeSettlementDate() {
        Bond b = bond(
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2027, 1, 1),
                CouponFrequency.ANNUAL,
                DayCountConvention.THIRTY_360_US,
                BusinessDayConvention.UNADJUSTED,
                HolidayCalendar.WEEKEND_ONLY,
                false,
                StubType.NONE
        );
        CouponSchedule schedule = scheduleGenerator.generateSchedule(b);

        // Settling on first coupon date 2026-01-01 excludes the 2026-01-01 coupon
        List<CashFlow> futureFlows = couponCalculator.generateFutureCashFlows(b, schedule, LocalDate.of(2026, 1, 1));
        assertThat(futureFlows).hasSize(2);
        assertThat(futureFlows.get(0).type()).isEqualTo(CashFlowType.COUPON);
        assertThat(futureFlows.get(0).paymentDate()).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(futureFlows.get(0).amount()).isEqualByComparingTo("80.00");
        assertThat(futureFlows.get(1).type()).isEqualTo(CashFlowType.PRINCIPAL_REDEMPTION);
        assertThat(futureFlows.get(1).amount()).isEqualByComparingTo("1000.00");
    }
}
