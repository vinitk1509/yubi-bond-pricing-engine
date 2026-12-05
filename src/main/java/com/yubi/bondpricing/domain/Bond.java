package com.yubi.bondpricing.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;

/**
 * Immutable fixed-rate bullet bond term sheet.
 * Coupon rate is expressed as a decimal fraction (e.g., 0.075 for 7.50% annual coupon).
 */
public record Bond(
        String bondId,
        String issuer,
        Currency currency,
        BigDecimal faceValue,
        BigDecimal couponRate,
        LocalDate issueDate,
        LocalDate maturityDate,
        CouponFrequency couponFrequency,
        BigDecimal redemptionValue,
        DayCountConvention dayCountConvention,
        BusinessDayConvention businessDayConvention,
        HolidayCalendar holidayCalendar,
        boolean endOfMonth,
        StubType stubType
) {
    private static final BigDecimal MAX_COUPON_RATE = BigDecimal.ONE;

    public Bond {
        ValidationUtils.requireNonBlank(bondId, "bondId");
        ValidationUtils.requireNonBlank(issuer, "issuer");
        ValidationUtils.requireNonNull(currency, "currency");
        ValidationUtils.requirePositive(faceValue, "faceValue");
        ValidationUtils.requireNonNegative(couponRate, "couponRate");
        if (couponRate.compareTo(MAX_COUPON_RATE) > 0) {
            throw new DomainValidationException(
                    "couponRate must be expressed as a decimal <= 1.0 (e.g., 0.075 for 7.5%), got: " + couponRate);
        }
        ValidationUtils.requireNonNull(issueDate, "issueDate");
        ValidationUtils.requireNonNull(maturityDate, "maturityDate");
        if (!maturityDate.isAfter(issueDate)) {
            throw new DomainValidationException(
                    "maturityDate (" + maturityDate + ") must be strictly after issueDate (" + issueDate + ")");
        }
        ValidationUtils.requireNonNull(couponFrequency, "couponFrequency");
        ValidationUtils.requirePositive(redemptionValue, "redemptionValue");
        ValidationUtils.requireNonNull(dayCountConvention, "dayCountConvention");
        ValidationUtils.requireNonNull(businessDayConvention, "businessDayConvention");
        ValidationUtils.requireNonNull(holidayCalendar, "holidayCalendar");
        ValidationUtils.requireNonNull(stubType, "stubType");
    }
}
