package com.yubi.bondpricing.elasticity;

import java.math.BigDecimal;

/**
 * Output of midpoint arc price elasticity of demand analysis.
 */
public record ElasticityResult(
        ElasticityObservation observation,
        BigDecimal percentageChangeInPrice,
        BigDecimal percentageChangeInQuantity,
        BigDecimal elasticity,
        ElasticityClassification classification,
        String interpretation,
        String validationMessage
) {
}
