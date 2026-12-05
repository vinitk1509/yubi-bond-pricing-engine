package com.yubi.bondpricing.engine;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Centralized precision and rounding policy for all financial calculations.
 * Uses IEEE 754R DECIMAL128 (34 digits, HALF_EVEN) for intermediate math
 * and HALF_EVEN rounding at output presentation boundaries.
 */
public final class FinancialMath {

    public static final MathContext CALC_CONTEXT = MathContext.DECIMAL128;
    public static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_EVEN;
    public static final int MONETARY_SCALE = 4;
    public static final int PRICE_PER_100_SCALE = 6;
    public static final int RATE_AND_DF_SCALE = 10;
    public static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private FinancialMath() {
    }

    public static BigDecimal roundMonetary(BigDecimal value) {
        return value.setScale(MONETARY_SCALE, ROUNDING_MODE);
    }

    public static BigDecimal roundPricePer100(BigDecimal value) {
        return value.setScale(PRICE_PER_100_SCALE, ROUNDING_MODE);
    }
}
