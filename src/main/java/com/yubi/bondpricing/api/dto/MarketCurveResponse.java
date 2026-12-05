package com.yubi.bondpricing.api.dto;

import com.yubi.bondpricing.domain.MarketDataSnapshot;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record MarketCurveResponse(
        String snapshotId,
        String currency,
        LocalDate asOfDate,
        String dataSource,
        int version,
        boolean synthetic,
        List<CurveNodeItem> nodes
) {
    public record CurveNodeItem(LocalDate maturityDate, BigDecimal discountFactor) {
    }

    public static MarketCurveResponse fromDomain(MarketDataSnapshot snapshot) {
        return new MarketCurveResponse(
                snapshot.snapshotId(),
                snapshot.currency().getCurrencyCode(),
                snapshot.asOfDate(),
                snapshot.dataSource(),
                snapshot.version(),
                snapshot.synthetic(),
                snapshot.discountCurve().nodes().stream()
                        .map(n -> new CurveNodeItem(n.maturityDate(), n.discountFactor()))
                        .toList()
        );
    }
}
