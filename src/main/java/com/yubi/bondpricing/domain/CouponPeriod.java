package com.yubi.bondpricing.domain;

import java.time.LocalDate;

/**
 * Single coupon accrual period with unadjusted contractual accrual dates and adjusted payment date.
 */
public record CouponPeriod(
        int periodNumber,
        LocalDate accrualStartDate,
        LocalDate accrualEndDate,
        LocalDate paymentDate,
        boolean stub
) {
    public CouponPeriod {
        if (periodNumber < 1) {
            throw new DomainValidationException("periodNumber must be >= 1, got: " + periodNumber);
        }
        ValidationUtils.requireNonNull(accrualStartDate, "accrualStartDate");
        ValidationUtils.requireNonNull(accrualEndDate, "accrualEndDate");
        ValidationUtils.requireNonNull(paymentDate, "paymentDate");
        if (!accrualEndDate.isAfter(accrualStartDate)) {
            throw new DomainValidationException(
                    "accrualEndDate (" + accrualEndDate + ") must be strictly after accrualStartDate ("
                            + accrualStartDate + ")");
        }
    }
}
