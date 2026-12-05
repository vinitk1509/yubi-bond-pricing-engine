package com.yubi.bondpricing.api.dto;

import java.util.List;

public record BatchPricingResponse(
        int count,
        List<PricingResponse> results
) {
}
