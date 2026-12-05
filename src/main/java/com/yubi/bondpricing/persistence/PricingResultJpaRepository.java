package com.yubi.bondpricing.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PricingResultJpaRepository extends JpaRepository<PricingResultEntity, String> {

    @EntityGraph(attributePaths = "cashFlows")
    Optional<PricingResultEntity> findWithCashFlowsByPricingId(String pricingId);
}
