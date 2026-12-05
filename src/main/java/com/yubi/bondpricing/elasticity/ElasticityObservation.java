package com.yubi.bondpricing.elasticity;

import com.yubi.bondpricing.domain.ValidationUtils;

import java.math.BigDecimal;

/**
 * Validated input observation pair for midpoint arc price elasticity of demand.
 */
public record ElasticityObservation(
        BigDecimal initialPrice,
        BigDecimal finalPrice,
        BigDecimal initialQuantity,
        BigDecimal finalQuantity,
        boolean simulated
) {
    public ElasticityObservation {
        ValidationUtils.requirePositive(initialPrice, "initialPrice");
        ValidationUtils.requirePositive(finalPrice, "finalPrice");
        ValidationUtils.requireNonNegative(initialQuantity, "initialQuantity");
        ValidationUtils.requireNonNegative(finalQuantity, "finalQuantity");
    }
}
