package com.yubi.bondpricing.domain;

/**
 * Supported fixed-rate coupon payment frequencies.
 */
public enum CouponFrequency {
    ANNUAL(1, 12),
    SEMI_ANNUAL(2, 6),
    QUARTERLY(4, 3);

    private final int periodsPerYear;
    private final int monthsPerPeriod;

    CouponFrequency(int periodsPerYear, int monthsPerPeriod) {
        this.periodsPerYear = periodsPerYear;
        this.monthsPerPeriod = monthsPerPeriod;
    }

    public int periodsPerYear() {
        return periodsPerYear;
    }

    public int monthsPerPeriod() {
        return monthsPerPeriod;
    }
}
