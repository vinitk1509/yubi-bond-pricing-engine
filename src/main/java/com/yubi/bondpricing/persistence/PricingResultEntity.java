package com.yubi.bondpricing.persistence;

import com.yubi.bondpricing.domain.PricingResult;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;

@Entity
@Table(name = "pricing_results")
public class PricingResultEntity {

    @Id
    @Column(name = "pricing_id", length = 64, nullable = false)
    private String pricingId;

    @Column(name = "bond_id", length = 64, nullable = false)
    private String bondId;

    @Column(name = "snapshot_id", length = 64, nullable = false)
    private String snapshotId;

    @Column(name = "pricing_date", nullable = false)
    private LocalDate pricingDate;

    @Column(name = "settlement_date", nullable = false)
    private LocalDate settlementDate;

    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Column(name = "dirty_monetary_value", precision = 20, scale = 4, nullable = false)
    private BigDecimal dirtyMonetaryValue;

    @Column(name = "accrued_interest_monetary", precision = 20, scale = 4, nullable = false)
    private BigDecimal accruedInterestMonetary;

    @Column(name = "dirty_price_per_100", precision = 20, scale = 6, nullable = false)
    private BigDecimal dirtyPricePer100;

    @Column(name = "accrued_interest_per_100", precision = 20, scale = 6, nullable = false)
    private BigDecimal accruedInterestPer100;

    @Column(name = "clean_price_per_100", precision = 20, scale = 6, nullable = false)
    private BigDecimal cleanPricePer100;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "pricingResult", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sequenceNumber ASC")
    private List<PricingCashFlowEntity> cashFlows = new ArrayList<>();

    protected PricingResultEntity() {
    }

    public static PricingResultEntity fromDomain(PricingResult result) {
        PricingResultEntity entity = new PricingResultEntity();
        entity.pricingId = result.pricingId();
        entity.bondId = result.bondId();
        entity.snapshotId = result.snapshotId();
        entity.pricingDate = result.pricingDate();
        entity.settlementDate = result.settlementDate();
        entity.currency = result.currency().getCurrencyCode();
        entity.dirtyMonetaryValue = result.dirtyMonetaryValue();
        entity.accruedInterestMonetary = result.accruedInterestMonetary();
        entity.dirtyPricePer100 = result.dirtyPricePer100();
        entity.accruedInterestPer100 = result.accruedInterestPer100();
        entity.cleanPricePer100 = result.cleanPricePer100();
        entity.createdAt = Instant.now();
        entity.cashFlows = result.valuedCashFlows().stream()
                .map(vcf -> PricingCashFlowEntity.fromDomain(entity, vcf))
                .toList();
        return entity;
    }

    public PricingResult toDomain() {
        return new PricingResult(
                pricingId,
                bondId,
                snapshotId,
                pricingDate,
                settlementDate,
                Currency.getInstance(currency),
                cashFlows.stream().map(PricingCashFlowEntity::toDomain).toList(),
                dirtyMonetaryValue,
                accruedInterestMonetary,
                dirtyPricePer100,
                accruedInterestPer100,
                cleanPricePer100
        );
    }
}
