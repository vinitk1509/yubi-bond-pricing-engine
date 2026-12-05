package com.yubi.bondpricing.domain;

import java.time.LocalDate;
import java.util.Currency;

/**
 * Immutable, versioned market-data snapshot carrying a discount curve.
 */
public record MarketDataSnapshot(
        String snapshotId,
        Currency currency,
        LocalDate asOfDate,
        String dataSource,
        int version,
        boolean synthetic,
        DiscountCurve discountCurve
) {
    public MarketDataSnapshot {
        ValidationUtils.requireNonBlank(snapshotId, "snapshotId");
        ValidationUtils.requireNonNull(currency, "currency");
        ValidationUtils.requireNonNull(asOfDate, "asOfDate");
        ValidationUtils.requireNonBlank(dataSource, "dataSource");
        if (version < 1) {
            throw new DomainValidationException("version must be >= 1, got: " + version);
        }
        ValidationUtils.requireNonNull(discountCurve, "discountCurve");
        if (!currency.equals(discountCurve.currency())) {
            throw new DomainValidationException(
                    "Snapshot currency (" + currency + ") does not match curve currency ("
                            + discountCurve.currency() + ")");
        }
        if (!asOfDate.equals(discountCurve.asOfDate())) {
            throw new DomainValidationException(
                    "Snapshot asOfDate (" + asOfDate + ") does not match curve asOfDate ("
                            + discountCurve.asOfDate() + ")");
        }
    }
}
