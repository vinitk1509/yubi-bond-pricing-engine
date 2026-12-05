package com.yubi.bondpricing.api;

import com.yubi.bondpricing.api.dto.BondResponse;
import com.yubi.bondpricing.api.dto.CreateBondRequest;
import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.service.BondService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bonds")
@Tag(name = "Bonds", description = "Bond term-sheet registration and lookup")
public class BondController {

    private final BondService bondService;

    public BondController(BondService bondService) {
        this.bondService = bondService;
    }

    @PostMapping
    @Operation(summary = "Register a validated fixed-rate bullet bond")
    public ResponseEntity<BondResponse> createBond(@Valid @RequestBody CreateBondRequest request) {
        Bond created = bondService.createBond(request.toDomain());
        return ResponseEntity.status(HttpStatus.CREATED).body(BondResponse.fromDomain(created));
    }

    @GetMapping("/{bondId}")
    @Operation(summary = "Retrieve a registered bond by ID")
    public ResponseEntity<BondResponse> getBond(@PathVariable String bondId) {
        return ResponseEntity.ok(BondResponse.fromDomain(bondService.getBond(bondId)));
    }
}
