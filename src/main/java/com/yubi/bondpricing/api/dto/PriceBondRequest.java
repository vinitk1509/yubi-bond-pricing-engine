package com.yubi.bondpricing.api.dto;

import com.yubi.bondpricing.service.PricingApplicationService.PricingCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record PriceBondRequest(
        String bondId,
        @Valid CreateBondRequest bond,
        @NotNull LocalDate settlementDate,
        String snapshotId
) {
    public PricingCommand toCommand() {
        return new PricingCommand(
                bondId,
                bond != null ? bond.toDomain() : null,
                settlementDate,
                snapshotId
        );
    }
}
