package com.yubi.bondpricing.persistence;

import com.yubi.bondpricing.domain.MarketDataSnapshot;
import com.yubi.bondpricing.marketdata.MarketDataProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Currency;
import java.util.Optional;

@Component
public class PostgresMarketDataProvider implements MarketDataProvider {

    private final MarketDataSnapshotJpaRepository snapshotRepository;

    public PostgresMarketDataProvider(MarketDataSnapshotJpaRepository snapshotRepository) {
        this.snapshotRepository = snapshotRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MarketDataSnapshot> findSnapshot(String snapshotId) {
        return snapshotRepository.findWithNodesBySnapshotId(snapshotId)
                .map(MarketDataSnapshotEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MarketDataSnapshot> findLatestSnapshot(Currency currency) {
        return snapshotRepository.findTopByCurrencyOrderByAsOfDateDescVersionDesc(currency.getCurrencyCode())
                .map(MarketDataSnapshotEntity::toDomain);
    }
}
