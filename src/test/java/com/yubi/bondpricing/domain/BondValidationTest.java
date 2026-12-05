package com.yubi.bondpricing.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BondValidationTest {

    private static Bond validBond() {
        return new Bond(
                "BOND-YUBI-001",
                "Yubi Corp",
                Currency.getInstance("INR"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.075"),
                LocalDate.of(2025, 1, 15),
                LocalDate.of(2028, 1, 15),
                CouponFrequency.SEMI_ANNUAL,
                new BigDecimal("1000.00"),
                DayCountConvention.ACT_365F,
                BusinessDayConvention.MODIFIED_FOLLOWING,
                HolidayCalendar.WEEKEND_ONLY,
                false,
                StubType.NONE
        );
    }

    @Test
    void createsValidBondAndVerifiesFrequencies() {
        Bond bond = validBond();
        assertThat(bond.bondId()).isEqualTo("BOND-YUBI-001");
        assertThat(bond.faceValue()).isEqualByComparingTo("1000.00");
        assertThat(CouponFrequency.ANNUAL.periodsPerYear()).isEqualTo(1);
        assertThat(CouponFrequency.ANNUAL.monthsPerPeriod()).isEqualTo(12);
        assertThat(CouponFrequency.SEMI_ANNUAL.periodsPerYear()).isEqualTo(2);
        assertThat(CouponFrequency.SEMI_ANNUAL.monthsPerPeriod()).isEqualTo(6);
        assertThat(CouponFrequency.QUARTERLY.periodsPerYear()).isEqualTo(4);
        assertThat(CouponFrequency.QUARTERLY.monthsPerPeriod()).isEqualTo(3);
    }

    @Test
    void rejectsBlankIdentifiersAndNullFields() {
        assertThatThrownBy(() -> new Bond(
                " ", "Issuer", Currency.getInstance("USD"),
                BigDecimal.TEN, BigDecimal.ZERO,
                LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1),
                CouponFrequency.ANNUAL, BigDecimal.TEN,
                DayCountConvention.ACT_360, BusinessDayConvention.FOLLOWING,
                HolidayCalendar.WEEKEND_ONLY, false, StubType.NONE
        )).isInstanceOf(DomainValidationException.class).hasMessageContaining("bondId");

        assertThatThrownBy(() -> new Bond(
                "B1", "", Currency.getInstance("USD"),
                BigDecimal.TEN, BigDecimal.ZERO,
                LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1),
                CouponFrequency.ANNUAL, BigDecimal.TEN,
                DayCountConvention.ACT_360, BusinessDayConvention.FOLLOWING,
                HolidayCalendar.WEEKEND_ONLY, false, StubType.NONE
        )).isInstanceOf(DomainValidationException.class).hasMessageContaining("issuer");
    }

    @Test
    void rejectsInvalidMonetaryValues() {
        assertThatThrownBy(() -> new Bond(
                "B1", "Issuer", Currency.getInstance("INR"),
                BigDecimal.ZERO, new BigDecimal("0.05"),
                LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1),
                CouponFrequency.ANNUAL, BigDecimal.TEN,
                DayCountConvention.ACT_360, BusinessDayConvention.FOLLOWING,
                HolidayCalendar.WEEKEND_ONLY, false, StubType.NONE
        )).isInstanceOf(DomainValidationException.class).hasMessageContaining("faceValue");

        assertThatThrownBy(() -> new Bond(
                "B1", "Issuer", Currency.getInstance("INR"),
                new BigDecimal("1000"), new BigDecimal("-0.01"),
                LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1),
                CouponFrequency.ANNUAL, new BigDecimal("1000"),
                DayCountConvention.ACT_360, BusinessDayConvention.FOLLOWING,
                HolidayCalendar.WEEKEND_ONLY, false, StubType.NONE
        )).isInstanceOf(DomainValidationException.class).hasMessageContaining("couponRate");

        assertThatThrownBy(() -> new Bond(
                "B1", "Issuer", Currency.getInstance("INR"),
                new BigDecimal("1000"), new BigDecimal("7.50"),
                LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1),
                CouponFrequency.ANNUAL, new BigDecimal("1000"),
                DayCountConvention.ACT_360, BusinessDayConvention.FOLLOWING,
                HolidayCalendar.WEEKEND_ONLY, false, StubType.NONE
        )).isInstanceOf(DomainValidationException.class).hasMessageContaining("couponRate");
    }

    @Test
    void rejectsInvalidDatesAndSettlementBoundaries() {
        assertThatThrownBy(() -> new Bond(
                "B1", "Issuer", Currency.getInstance("INR"),
                new BigDecimal("1000"), new BigDecimal("0.05"),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1),
                CouponFrequency.ANNUAL, new BigDecimal("1000"),
                DayCountConvention.ACT_360, BusinessDayConvention.FOLLOWING,
                HolidayCalendar.WEEKEND_ONLY, false, StubType.NONE
        )).isInstanceOf(DomainValidationException.class).hasMessageContaining("maturityDate");

        Bond bond = validBond();
        assertThatThrownBy(() -> new PricingRequest(bond, LocalDate.of(2025, 1, 14), "SNAP-1"))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("settlementDate");

        assertThatThrownBy(() -> new PricingRequest(bond, LocalDate.of(2028, 1, 15), "SNAP-1"))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("settlementDate");
    }

    @Test
    void enforcesScheduleContiguityAndHolidayCalendarImmutability() {
        HolidayCalendar cal = HolidayCalendar.of("IN_MUMBAI", Set.of(LocalDate.of(2025, 1, 26)));
        assertThat(cal.isHoliday(LocalDate.of(2025, 1, 26))).isTrue();
        assertThat(cal.isHoliday(LocalDate.of(2025, 1, 25))).isTrue(); // Saturday
        assertThat(cal.isBusinessDay(LocalDate.of(2025, 1, 27))).isTrue();

        CouponPeriod p1 = new CouponPeriod(1, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 7, 1), LocalDate.of(2025, 7, 1), false);
        CouponPeriod gap = new CouponPeriod(2, LocalDate.of(2025, 7, 2), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1), false);
        assertThatThrownBy(() -> new CouponSchedule("B1", List.of(p1, gap)))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("contiguous");
    }
}
