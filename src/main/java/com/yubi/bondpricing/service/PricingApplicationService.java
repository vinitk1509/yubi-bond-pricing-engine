package com.yubi.bondpricing.service;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.DomainValidationException;
import com.yubi.bondpricing.domain.MarketDataSnapshot;
import com.yubi.bondpricing.domain.PricingResult;
import com.yubi.bondpricing.engine.BondPricingEngine;
import com.yubi.bondpricing.marketdata.MarketDataException;
import com.yubi.bondpricing.marketdata.MarketDataProvider;
import com.yubi.bondpricing.persistence.BondEntity;
import com.yubi.bondpricing.persistence.BondJpaRepository;
import com.yubi.bondpricing.persistence.PricingResultEntity;
import com.yubi.bondpricing.persistence.PricingResultJpaRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;

@Service
public class PricingApplicationService {

    public record PricingCommand(String bondId, Bond inlineBond, LocalDate settlementDate, String snapshotId) {
    }

    private final BondPricingEngine pricingEngine;
    private final MarketDataProvider marketDataProvider;
    private final BondJpaRepository bondRepository;
    private final PricingResultJpaRepository pricingResultRepository;
    private final ExecutorService batchExecutor;
    private final int maxBatchSize;

    public PricingApplicationService(
            BondPricingEngine pricingEngine,
            MarketDataProvider marketDataProvider,
            BondJpaRepository bondRepository,
            PricingResultJpaRepository pricingResultRepository,
            @Qualifier("batchPricingExecutor") ExecutorService batchExecutor,
            @Value("${yubi.pricing.batch.max-size:500}") int maxBatchSize
    ) {
        this.pricingEngine = pricingEngine;
        this.marketDataProvider = marketDataProvider;
        this.bondRepository = bondRepository;
        this.pricingResultRepository = pricingResultRepository;
        this.batchExecutor = batchExecutor;
        this.maxBatchSize = maxBatchSize;
    }

    @Transactional
    public PricingResult priceSingle(PricingCommand command) {
        Bond bond = resolveAndPersistBondIfNeeded(command);
        MarketDataSnapshot snapshot = resolveSnapshot(command.snapshotId(), bond);
        PricingResult result = pricingEngine.price(bond, command.settlementDate(), snapshot);
        pricingResultRepository.save(PricingResultEntity.fromDomain(result));
        return result;
    }

    @Transactional
    public List<PricingResult> priceBatch(List<PricingCommand> commands) {
        if (commands == null || commands.isEmpty()) {
            throw new DomainValidationException("Batch pricing requests must not be empty");
        }
        if (commands.size() > maxBatchSize) {
            throw new DomainValidationException(
                    "Batch size " + commands.size() + " exceeds maximum allowed " + maxBatchSize);
        }

        // Resolve bonds & snapshots upfront in transaction, then compute in bounded parallel pool
        record PreparedItem(Bond bond, LocalDate settlementDate, MarketDataSnapshot snapshot) {
        }

        List<PreparedItem> prepared = commands.stream()
                .map(cmd -> {
                    Bond bond = resolveAndPersistBondIfNeeded(cmd);
                    MarketDataSnapshot snapshot = resolveSnapshot(cmd.snapshotId(), bond);
                    return new PreparedItem(bond, cmd.settlementDate(), snapshot);
                })
                .toList();

        List<CompletableFuture<PricingResult>> futures = prepared.stream()
                .map(item -> CompletableFuture.supplyAsync(
                        () -> pricingEngine.price(item.bond(), item.settlementDate(), item.snapshot()),
                        batchExecutor))
                .toList();

        List<PricingResult> results;
        try {
            results = futures.stream()
                    .map(CompletableFuture::join)
                    .toList();
        } catch (CompletionException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof RuntimeException runtimeEx) {
                throw runtimeEx;
            }
            throw new IllegalStateException("Batch pricing failed", cause);
        }

        List<PricingResultEntity> entities = results.stream()
                .map(PricingResultEntity::fromDomain)
                .toList();
        pricingResultRepository.saveAll(entities);
        return results;
    }

    @Transactional(readOnly = true)
    public PricingResult getPricingResult(String pricingId) {
        return pricingResultRepository.findWithCashFlowsByPricingId(pricingId)
                .map(PricingResultEntity::toDomain)
                .orElseThrow(() -> new ResourceNotFoundException("PricingResult not found: " + pricingId));
    }

    @Transactional(readOnly = true)
    public MarketDataSnapshot getMarketCurve(String curveId) {
        return marketDataProvider.findSnapshot(curveId)
                .orElseThrow(() -> new ResourceNotFoundException("MarketDataSnapshot not found: " + curveId));
    }

    private Bond resolveAndPersistBondIfNeeded(PricingCommand command) {
        if (command.inlineBond() != null) {
            Bond inline = command.inlineBond();
            String holidayDates = inline.holidayCalendar().holidays().stream()
                    .sorted()
                    .map(LocalDate::toString)
                    .collect(java.util.stream.Collectors.joining(","));
            int inserted = bondRepository.insertIfAbsent(
                    inline.bondId(),
                    inline.issuer(),
                    inline.currency().getCurrencyCode(),
                    inline.faceValue(),
                    inline.couponRate(),
                    inline.issueDate(),
                    inline.maturityDate(),
                    inline.couponFrequency().name(),
                    inline.redemptionValue(),
                    inline.dayCountConvention().name(),
                    inline.businessDayConvention().name(),
                    inline.holidayCalendar().name(),
                    holidayDates,
                    inline.endOfMonth(),
                    inline.stubType().name()
            );
            if (inserted == 0) {
                Bond existing = bondRepository.findById(inline.bondId())
                        .map(BondEntity::toDomain)
                        .orElseThrow(() -> new DataIntegrityViolationException(
                                "Bond conflict for bondId: " + inline.bondId()));
                if (!termsMatch(existing, inline)) {
                    throw new DataIntegrityViolationException(
                            "Conflicting bond terms for existing bondId: " + inline.bondId());
                }
            }
            return inline;
        }
        if (command.bondId() == null || command.bondId().isBlank()) {
            throw new DomainValidationException("Either bondId or inline bond must be provided");
        }
        return bondRepository.findById(command.bondId())
                .map(BondEntity::toDomain)
                .orElseThrow(() -> new ResourceNotFoundException("Bond not found: " + command.bondId()));
    }

    private static boolean termsMatch(Bond a, Bond b) {
        return a.bondId().equals(b.bondId())
                && a.issuer().equals(b.issuer())
                && a.currency().equals(b.currency())
                && a.faceValue().compareTo(b.faceValue()) == 0
                && a.couponRate().compareTo(b.couponRate()) == 0
                && a.issueDate().equals(b.issueDate())
                && a.maturityDate().equals(b.maturityDate())
                && a.couponFrequency() == b.couponFrequency()
                && a.redemptionValue().compareTo(b.redemptionValue()) == 0
                && a.dayCountConvention() == b.dayCountConvention()
                && a.businessDayConvention() == b.businessDayConvention()
                && a.holidayCalendar().equals(b.holidayCalendar())
                && a.endOfMonth() == b.endOfMonth()
                && a.stubType() == b.stubType();
    }

    private MarketDataSnapshot resolveSnapshot(String snapshotId, Bond bond) {
        if (snapshotId != null && !snapshotId.isBlank()) {
            return marketDataProvider.getSnapshot(snapshotId);
        }
        return marketDataProvider.findLatestSnapshot(bond.currency())
                .orElseThrow(() -> new MarketDataException(
                        "No market-data snapshot available for currency: " + bond.currency()));
    }
}
