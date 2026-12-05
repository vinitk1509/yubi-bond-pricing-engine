package com.yubi.bondpricing.persistence;

import com.yubi.bondpricing.domain.DiscountCurve;
import com.yubi.bondpricing.domain.DiscountCurveNode;
import com.yubi.bondpricing.domain.MarketDataSnapshot;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;

@Entity
@Table(name = "market_data_snapshots")
public class MarketDataSnapshotEntity {

    @Id
    @Column(name = "snapshot_id", length = 64, nullable = false)
    private String snapshotId;

    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Column(name = "as_of_date", nullable = false)
    private LocalDate asOfDate;

    @Column(name = "data_source", length = 128, nullable = false)
    private String dataSource;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "synthetic", nullable = false)
    private boolean synthetic;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "snapshot", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("maturityDate ASC")
    private List<DiscountCurveNodeEntity> nodes = new ArrayList<>();

    protected MarketDataSnapshotEntity() {
    }

    public MarketDataSnapshot toDomain() {
        Currency curr = Currency.getInstance(currency);
        List<DiscountCurveNode> domainNodes = nodes.stream()
                .map(n -> new DiscountCurveNode(n.getMaturityDate(), n.getDiscountFactor()))
                .toList();
        DiscountCurve curve = new DiscountCurve(curr, asOfDate, domainNodes);
        return new MarketDataSnapshot(snapshotId, curr, asOfDate, dataSource, version, synthetic, curve);
    }
}
