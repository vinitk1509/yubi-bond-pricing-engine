package com.yubi.bondpricing.api.dto;

import com.yubi.bondpricing.elasticity.ElasticityObservation;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ElasticityRequest(
        @NotNull @DecimalMin(value = "0.000001", message = "initialPrice must be > 0") BigDecimal initialPrice,
        @NotNull @DecimalMin(value = "0.000001", message = "finalPrice must be > 0") BigDecimal finalPrice,
        @NotNull @DecimalMin("0.0") BigDecimal initialQuantity,
        @NotNull @DecimalMin("0.0") BigDecimal finalQuantity,
        boolean simulated
) {
    public ElasticityObservation toDomain() {
        return new ElasticityObservation(initialPrice, finalPrice, initialQuantity, finalQuantity, simulated);
    }
}
