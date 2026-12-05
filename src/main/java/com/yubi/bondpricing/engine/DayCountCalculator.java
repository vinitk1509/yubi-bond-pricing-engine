package com.yubi.bondpricing.engine;

import com.yubi.bondpricing.domain.DayCountConvention;
import com.yubi.bondpricing.domain.DomainValidationException;
import com.yubi.bondpricing.domain.ValidationUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.time.temporal.ChronoUnit;

/**
 * Stateless, deterministic day-count fraction calculator.
 * Supports ACT/ACT ISDA, ACT/360, ACT/365F, and 30/360 US.
 */
public class DayCountCalculator {

    private static final BigDecimal DAYS_360 = BigDecimal.valueOf(360);
    private static final BigDecimal DAYS_365 = BigDecimal.valueOf(365);
    private static final BigDecimal DAYS_366 = BigDecimal.valueOf(366);

    public BigDecimal yearFraction(DayCountConvention convention, LocalDate startDate, LocalDate endDate) {
        return yearFraction(convention, startDate, endDate, false);
    }

    public BigDecimal yearFraction(
            DayCountConvention convention,
            LocalDate startDate,
            LocalDate endDate,
            boolean endOfMonthRule
    ) {
        ValidationUtils.requireNonNull(convention, "convention");
        ValidationUtils.requireNonNull(startDate, "startDate");
        ValidationUtils.requireNonNull(endDate, "endDate");
        if (endDate.isBefore(startDate)) {
            throw new DomainValidationException(
                    "endDate (" + endDate + ") must not be before startDate (" + startDate + ")");
        }
        if (startDate.equals(endDate)) {
            return BigDecimal.ZERO;
        }

        return switch (convention) {
            case ACT_ACT_ISDA -> actActIsda(startDate, endDate);
            case ACT_360 -> BigDecimal.valueOf(ChronoUnit.DAYS.between(startDate, endDate))
                    .divide(DAYS_360, FinancialMath.CALC_CONTEXT);
            case ACT_365F -> BigDecimal.valueOf(ChronoUnit.DAYS.between(startDate, endDate))
                    .divide(DAYS_365, FinancialMath.CALC_CONTEXT);
            case THIRTY_360_US -> thirty360Us(startDate, endDate, endOfMonthRule);
        };
    }

    /**
     * ACT/ACT ISDA: Splits the interval at calendar year boundaries and divides
     * days in each year by 366 (leap year) or 365 (non-leap year).
     */
    private BigDecimal actActIsda(LocalDate start, LocalDate end) {
        int startYear = start.getYear();
        int endYear = end.getYear();

        if (startYear == endYear) {
            BigDecimal days = BigDecimal.valueOf(ChronoUnit.DAYS.between(start, end));
            BigDecimal denom = Year.isLeap(startYear) ? DAYS_366 : DAYS_365;
            return days.divide(denom, FinancialMath.CALC_CONTEXT);
        }

        LocalDate firstYearEnd = LocalDate.of(startYear + 1, 1, 1);
        BigDecimal firstPart = BigDecimal.valueOf(ChronoUnit.DAYS.between(start, firstYearEnd))
                .divide(Year.isLeap(startYear) ? DAYS_366 : DAYS_365, FinancialMath.CALC_CONTEXT);

        BigDecimal fullYears = BigDecimal.valueOf(endYear - startYear - 1);

        LocalDate lastYearStart = LocalDate.of(endYear, 1, 1);
        BigDecimal lastPart = BigDecimal.valueOf(ChronoUnit.DAYS.between(lastYearStart, end))
                .divide(Year.isLeap(endYear) ? DAYS_366 : DAYS_365, FinancialMath.CALC_CONTEXT);

        return firstPart.add(fullYears, FinancialMath.CALC_CONTEXT)
                .add(lastPart, FinancialMath.CALC_CONTEXT);
    }

    /**
     * 30/360 US (NASD):
     * Standard ISDA 30/360 US rules with optional February end-of-month adjustment.
     */
    private BigDecimal thirty360Us(LocalDate start, LocalDate end, boolean endOfMonthRule) {
        int y1 = start.getYear();
        int m1 = start.getMonthValue();
        int d1 = start.getDayOfMonth();

        int y2 = end.getYear();
        int m2 = end.getMonthValue();
        int d2 = end.getDayOfMonth();

        if (endOfMonthRule) {
            boolean startIsLastDayOfFeb = m1 == 2 && d1 == start.lengthOfMonth();
            boolean endIsLastDayOfFeb = m2 == 2 && d2 == end.lengthOfMonth();
            if (startIsLastDayOfFeb && endIsLastDayOfFeb) {
                d2 = 30;
            }
            if (startIsLastDayOfFeb) {
                d1 = 30;
            }
        }

        if (d1 == 31) {
            d1 = 30;
        }
        if (d2 == 31 && d1 >= 30) {
            d2 = 30;
        }

        long numerator = 360L * (y2 - y1) + 30L * (m2 - m1) + (d2 - d1);
        return BigDecimal.valueOf(numerator).divide(DAYS_360, FinancialMath.CALC_CONTEXT);
    }
}
