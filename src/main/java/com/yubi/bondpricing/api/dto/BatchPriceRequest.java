package com.yubi.bondpricing.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BatchPriceRequest(
        @NotEmpty @Size(max = 500) List<@Valid PriceBondRequest> requests
) {
}
