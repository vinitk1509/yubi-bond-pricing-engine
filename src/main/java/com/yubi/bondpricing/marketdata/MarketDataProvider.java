package com.yubi.bondpricing.marketdata;

import com.yubi.bondpricing.domain.MarketDataSnapshot;

import java.util.Currency;
import java.util.Optional;

/**
 * Port for retrieving immutable, versioned market-data snapshots.
 */
public interface MarketDataProvider {

    Optional<MarketDataSnapshot> findSnapshot(String snapshotId);

    default MarketDataSnapshot getSnapshot(String snapshotId) {
        return findSnapshot(snapshotId)
                .orElseThrow(() -> new MarketDataException("MarketDataSnapshot not found: " + snapshotId));
    }

    Optional<MarketDataSnapshot> findLatestSnapshot(Currency currency);
}
