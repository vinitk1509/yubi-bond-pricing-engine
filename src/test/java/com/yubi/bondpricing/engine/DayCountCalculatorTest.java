package com.yubi.bondpricing.engine;

import com.yubi.bondpricing.domain.DayCountConvention;
import com.yubi.bondpricing.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DayCountCalculatorTest {

    private final DayCountCalculator calculator = new DayCountCalculator();

    @Test
    void actActIsdaHandlesLeapYearNonLeapYearAndCrossYearBoundaries() {
        // Full leap year 2024
        BigDecimal leapFull = calculator.yearFraction(
                DayCountConvention.ACT_ACT_ISDA,
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2025, 1, 1)
        );
        assertThat(leapFull).isEqualByComparingTo("1");

        // Half of leap year 2024: 183 days / 366 = 0.5
        BigDecimal leapHalf = calculator.yearFraction(
                DayCountConvention.ACT_ACT_ISDA,
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2024, 7, 2)
        );
        assertThat(leapHalf).isEqualByComparingTo("0.5");

        // Cross-year: 2023-10-01 to 2024-04-01 = 92/365 + 91/366
        BigDecimal crossYear = calculator.yearFraction(
                DayCountConvention.ACT_ACT_ISDA,
                LocalDate.of(2023, 10, 1),
                LocalDate.of(2024, 4, 1)
        );
        BigDecimal expected = BigDecimal.valueOf(92).divide(BigDecimal.valueOf(365), MathContext.DECIMAL128)
                .add(BigDecimal.valueOf(91).divide(BigDecimal.valueOf(366), MathContext.DECIMAL128), MathContext.DECIMAL128);
        assertThat(crossYear).isEqualByComparingTo(expected);
    }

    @Test
    void act360AndAct365FMatchReferenceValues() {
        LocalDate start = LocalDate.of(2025, 1, 1);
        LocalDate end90 = start.plusDays(90);
        assertThat(calculator.yearFraction(DayCountConvention.ACT_360, start, end90))
                .isEqualByComparingTo("0.25");

        LocalDate end365 = start.plusDays(365);
        assertThat(calculator.yearFraction(DayCountConvention.ACT_365F, start, end365))
                .isEqualByComparingTo("1");

        // ACT/365F uses fixed 365 even in leap year 2024 (366 days)
        BigDecimal leap365f = calculator.yearFraction(
                DayCountConvention.ACT_365F,
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2025, 1, 1)
        );
        assertThat(leap365f).isEqualByComparingTo(
                BigDecimal.valueOf(366).divide(BigDecimal.valueOf(365), MathContext.DECIMAL128));
    }

    @Test
    void thirty360UsHandles31stAndFebruaryEomRules() {
        // 2025-01-31 to 2025-07-31 -> 180/360 = 0.5
        assertThat(calculator.yearFraction(
                DayCountConvention.THIRTY_360_US,
                LocalDate.of(2025, 1, 31),
                LocalDate.of(2025, 7, 31),
                true
        )).isEqualByComparingTo("0.5");

        // 2025-02-28 to 2025-08-31 with EOM rule -> d1 becomes 30, d2 becomes 30 -> 0.5
        assertThat(calculator.yearFraction(
                DayCountConvention.THIRTY_360_US,
                LocalDate.of(2025, 2, 28),
                LocalDate.of(2025, 8, 31),
                true
        )).isEqualByComparingTo("0.5");

        // Without EOM rule: 2025-02-28 to 2025-08-31 -> (180 + (31 - 28)) / 360 = 183 / 360
        BigDecimal withoutEom = calculator.yearFraction(
                DayCountConvention.THIRTY_360_US,
                LocalDate.of(2025, 2, 28),
                LocalDate.of(2025, 8, 31),
                false
        );
        assertThat(withoutEom).isEqualByComparingTo(
                BigDecimal.valueOf(183).divide(BigDecimal.valueOf(360), MathContext.DECIMAL128));
    }

    @Test
    void handlesZeroIntervalAndRejectsReversedDates() {
        LocalDate d = LocalDate.of(2025, 5, 1);
        assertThat(calculator.yearFraction(DayCountConvention.ACT_365F, d, d))
                .isEqualByComparingTo(BigDecimal.ZERO);

        assertThatThrownBy(() -> calculator.yearFraction(DayCountConvention.ACT_365F, d, d.minusDays(1)))
                .isInstanceOf(DomainValidationException.class);
    }
}
