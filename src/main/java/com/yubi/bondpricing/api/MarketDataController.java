package com.yubi.bondpricing.api;

import com.yubi.bondpricing.api.dto.MarketCurveResponse;
import com.yubi.bondpricing.service.PricingApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/market-data/curves")
@Tag(name = "Market Data", description = "Immutable versioned discount curves")
public class MarketDataController {

    private final PricingApplicationService pricingService;

    public MarketDataController(PricingApplicationService pricingService) {
        this.pricingService = pricingService;
    }

    @GetMapping("/{curveId}")
    @Operation(summary = "Retrieve a market-data snapshot and its discount curve nodes")
    public ResponseEntity<MarketCurveResponse> getCurve(@PathVariable String curveId) {
        return ResponseEntity.ok(MarketCurveResponse.fromDomain(pricingService.getMarketCurve(curveId)));
    }
}
