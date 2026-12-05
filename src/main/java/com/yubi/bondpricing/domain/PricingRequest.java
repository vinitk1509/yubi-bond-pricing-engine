package com.yubi.bondpricing.domain;

import java.time.LocalDate;

/**
 * Validated pricing request binding a bond, settlement date, and market-data snapshot identifier.
 */
public record PricingRequest(
        Bond bond,
        LocalDate settlementDate,
        String snapshotId
) {
    public PricingRequest {
        ValidationUtils.requireNonNull(bond, "bond");
        ValidationUtils.requireNonNull(settlementDate, "settlementDate");
        ValidationUtils.requireNonBlank(snapshotId, "snapshotId");
        if (settlementDate.isBefore(bond.issueDate())) {
            throw new DomainValidationException(
                    "settlementDate (" + settlementDate + ") must not be before bond issueDate ("
                            + bond.issueDate() + ")");
        }
        if (!settlementDate.isBefore(bond.maturityDate())) {
            throw new DomainValidationException(
                    "settlementDate (" + settlementDate + ") must be strictly before bond maturityDate ("
                            + bond.maturityDate() + ")");
        }
    }
}
