package com.yubi.bondpricing.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Single node on a zero-coupon discount curve.
 */
public record DiscountCurveNode(
        LocalDate maturityDate,
        BigDecimal discountFactor
) {
    public DiscountCurveNode {
        ValidationUtils.requireNonNull(maturityDate, "maturityDate");
        ValidationUtils.requirePositive(discountFactor, "discountFactor");
    }
}
