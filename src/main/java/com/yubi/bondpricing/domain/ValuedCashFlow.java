package com.yubi.bondpricing.domain;

import java.math.BigDecimal;

/**
 * A future cash flow paired with its relative discount factor and discounted present value.
 */
public record ValuedCashFlow(
        CashFlow cashFlow,
        BigDecimal relativeDiscountFactor,
        BigDecimal presentValue
) {
    public ValuedCashFlow {
        ValidationUtils.requireNonNull(cashFlow, "cashFlow");
        ValidationUtils.requirePositive(relativeDiscountFactor, "relativeDiscountFactor");
        ValidationUtils.requireNonNegative(presentValue, "presentValue");
    }
}
