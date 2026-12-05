package com.yubi.bondpricing.domain;

import java.util.List;

/**
 * Ordered immutable coupon schedule for a bond.
 */
public record CouponSchedule(
        String bondId,
        List<CouponPeriod> periods
) {
    public CouponSchedule {
        ValidationUtils.requireNonBlank(bondId, "bondId");
        ValidationUtils.requireNonEmpty(periods, "periods");
        periods = List.copyOf(periods);
        for (int i = 0; i < periods.size(); i++) {
            CouponPeriod current = periods.get(i);
            if (current.periodNumber() != i + 1) {
                throw new DomainValidationException(
                        "Coupon periods must have sequential periodNumber starting at 1, expected "
                                + (i + 1) + " but got " + current.periodNumber());
            }
            if (i > 0) {
                CouponPeriod previous = periods.get(i - 1);
                if (!current.accrualStartDate().equals(previous.accrualEndDate())) {
                    throw new DomainValidationException(
                            "Coupon periods must be contiguous: period " + current.periodNumber()
                                    + " accrualStartDate (" + current.accrualStartDate()
                                    + ") != previous accrualEndDate (" + previous.accrualEndDate() + ")");
                }
            }
        }
    }
}
