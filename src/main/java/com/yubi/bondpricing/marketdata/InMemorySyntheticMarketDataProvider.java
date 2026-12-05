package com.yubi.bondpricing.marketdata;

import com.yubi.bondpricing.domain.MarketDataSnapshot;

import java.util.Comparator;
import java.util.Currency;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory provider for synthetic demonstration and test market-data snapshots.
 */
public class InMemorySyntheticMarketDataProvider implements MarketDataProvider {

    private final Map<String, MarketDataSnapshot> snapshots = new ConcurrentHashMap<>();

    public void register(MarketDataSnapshot snapshot) {
        snapshots.put(snapshot.snapshotId(), snapshot);
    }

    @Override
    public Optional<MarketDataSnapshot> findSnapshot(String snapshotId) {
        return Optional.ofNullable(snapshots.get(snapshotId));
    }

    @Override
    public Optional<MarketDataSnapshot> findLatestSnapshot(Currency currency) {
        return snapshots.values().stream()
                .filter(s -> s.currency().equals(currency))
                .max(Comparator.comparing(MarketDataSnapshot::asOfDate)
                        .thenComparingInt(MarketDataSnapshot::version));
    }
}
