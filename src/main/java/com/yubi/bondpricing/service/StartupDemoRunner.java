package com.yubi.bondpricing.service;

import com.yubi.bondpricing.domain.PricingResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@ConditionalOnProperty(name = "yubi.pricing.startup-demo.enabled", havingValue = "true")
public class StartupDemoRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupDemoRunner.class);

    private final PricingApplicationService pricingService;

    public StartupDemoRunner(PricingApplicationService pricingService) {
        this.pricingService = pricingService;
    }

    @Override
    public void run(String... args) {
        PricingResult result = pricingService.priceSingle(new PricingApplicationService.PricingCommand(
                "YUBI-DEMO-INR-2028",
                null,
                LocalDate.of(2025, 6, 15),
                "SYNTH-INR-2025-06-01"
        ));
        log.info("=== STARTUP SAMPLE PRICING RESULT ===");
        log.info("pricingId={} bondId={} snapshotId={} settlementDate={} dirtyMonetary={} accruedMonetary={} dirtyPer100={} cleanPer100={} cashFlows={}",
                result.pricingId(),
                result.bondId(),
                result.snapshotId(),
                result.settlementDate(),
                result.dirtyMonetaryValue(),
                result.accruedInterestMonetary(),
                result.dirtyPricePer100(),
                result.cleanPricePer100(),
                result.valuedCashFlows().size());
    }
}
