package com.yubi.bondpricing.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;

/**
 * Complete deterministic bond pricing output.
 */
public record PricingResult(
        String pricingId,
        String bondId,
        String snapshotId,
        LocalDate pricingDate,
        LocalDate settlementDate,
        Currency currency,
        List<ValuedCashFlow> valuedCashFlows,
        BigDecimal dirtyMonetaryValue,
        BigDecimal accruedInterestMonetary,
        BigDecimal dirtyPricePer100,
        BigDecimal accruedInterestPer100,
        BigDecimal cleanPricePer100
) {
    public PricingResult {
        ValidationUtils.requireNonBlank(pricingId, "pricingId");
        ValidationUtils.requireNonBlank(bondId, "bondId");
        ValidationUtils.requireNonBlank(snapshotId, "snapshotId");
        ValidationUtils.requireNonNull(pricingDate, "pricingDate");
        ValidationUtils.requireNonNull(settlementDate, "settlementDate");
        ValidationUtils.requireNonNull(currency, "currency");
        ValidationUtils.requireNonNull(valuedCashFlows, "valuedCashFlows");
        valuedCashFlows = List.copyOf(valuedCashFlows);
        ValidationUtils.requireNonNegative(dirtyMonetaryValue, "dirtyMonetaryValue");
        ValidationUtils.requireNonNegative(accruedInterestMonetary, "accruedInterestMonetary");
        ValidationUtils.requireNonNegative(dirtyPricePer100, "dirtyPricePer100");
        ValidationUtils.requireNonNegative(accruedInterestPer100, "accruedInterestPer100");
        ValidationUtils.requireNonNull(cleanPricePer100, "cleanPricePer100");
    }
}
