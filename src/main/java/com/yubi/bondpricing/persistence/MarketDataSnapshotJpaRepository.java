package com.yubi.bondpricing.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MarketDataSnapshotJpaRepository extends JpaRepository<MarketDataSnapshotEntity, String> {

    @EntityGraph(attributePaths = "nodes")
    Optional<MarketDataSnapshotEntity> findWithNodesBySnapshotId(String snapshotId);

    @EntityGraph(attributePaths = "nodes")
    Optional<MarketDataSnapshotEntity> findTopByCurrencyOrderByAsOfDateDescVersionDesc(String currency);
}
