package com.yubi.bondpricing.api;

import com.yubi.bondpricing.api.dto.BatchPriceRequest;
import com.yubi.bondpricing.api.dto.BatchPricingResponse;
import com.yubi.bondpricing.api.dto.PriceBondRequest;
import com.yubi.bondpricing.api.dto.PricingResponse;
import com.yubi.bondpricing.domain.PricingResult;
import com.yubi.bondpricing.service.PricingApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/pricing")
@Tag(name = "Pricing", description = "High-precision bond valuation and audit retrieval")
public class PricingController {

    private final PricingApplicationService pricingService;

    public PricingController(PricingApplicationService pricingService) {
        this.pricingService = pricingService;
    }

    @PostMapping("/price")
    @Operation(summary = "Price a single bond against a market-data snapshot")
    public ResponseEntity<PricingResponse> price(@Valid @RequestBody PriceBondRequest request) {
        PricingResult result = pricingService.priceSingle(request.toCommand());
        return ResponseEntity.ok(PricingResponse.fromDomain(result));
    }

    @PostMapping("/batch")
    @Operation(summary = "Price a bounded batch of bonds concurrently")
    public ResponseEntity<BatchPricingResponse> priceBatch(@Valid @RequestBody BatchPriceRequest request) {
        List<PricingResponse> responses = pricingService.priceBatch(
                        request.requests().stream().map(PriceBondRequest::toCommand).toList())
                .stream()
                .map(PricingResponse::fromDomain)
                .toList();
        return ResponseEntity.ok(new BatchPricingResponse(responses.size(), responses));
    }

    @GetMapping("/{pricingId}")
    @Operation(summary = "Retrieve a persisted pricing result and its cash-flow breakdown")
    public ResponseEntity<PricingResponse> getPricingResult(@PathVariable String pricingId) {
        return ResponseEntity.ok(PricingResponse.fromDomain(pricingService.getPricingResult(pricingId)));
    }
}
