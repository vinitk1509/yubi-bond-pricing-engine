package com.yubi.bondpricing.elasticity;

import com.yubi.bondpricing.domain.ValidationUtils;
import com.yubi.bondpricing.engine.FinancialMath;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Stateless analyzer for midpoint arc price elasticity of demand.
 * Strictly separate from bond duration, DV01, or other fixed-income risk sensitivities.
 */
public class DemandElasticityAnalyzer {

    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final int OUTPUT_SCALE = 6;

    public ElasticityResult analyze(ElasticityObservation observation) {
        ValidationUtils.requireNonNull(observation, "observation");

        BigDecimal p1 = observation.initialPrice();
        BigDecimal p2 = observation.finalPrice();
        BigDecimal q1 = observation.initialQuantity();
        BigDecimal q2 = observation.finalQuantity();

        BigDecimal avgPrice = p1.add(p2, FinancialMath.CALC_CONTEXT)
                .divide(TWO, FinancialMath.CALC_CONTEXT);
        BigDecimal pctChangePriceRaw = p2.subtract(p1, FinancialMath.CALC_CONTEXT)
                .divide(avgPrice, FinancialMath.CALC_CONTEXT);

        BigDecimal avgQuantity = q1.add(q2, FinancialMath.CALC_CONTEXT)
                .divide(TWO, FinancialMath.CALC_CONTEXT);

        if (avgQuantity.compareTo(BigDecimal.ZERO) == 0) {
            return new ElasticityResult(
                    observation,
                    scale(pctChangePriceRaw),
                    null,
                    null,
                    ElasticityClassification.UNDEFINED,
                    "Undefined: zero average quantity denominator (Q1 = Q2 = 0).",
                    "Zero quantity-change denominator: initial and final quantities are both zero."
            );
        }

        BigDecimal pctChangeQtyRaw = q2.subtract(q1, FinancialMath.CALC_CONTEXT)
                .divide(avgQuantity, FinancialMath.CALC_CONTEXT);

        if (pctChangePriceRaw.compareTo(BigDecimal.ZERO) == 0) {
            return new ElasticityResult(
                    observation,
                    BigDecimal.ZERO.setScale(OUTPUT_SCALE, RoundingMode.HALF_EVEN),
                    scale(pctChangeQtyRaw),
                    null,
                    ElasticityClassification.UNDEFINED,
                    "Undefined: price did not change (P1 = P2), yielding zero price-change denominator.",
                    "Zero price-change denominator: initialPrice equals finalPrice."
            );
        }

        BigDecimal elasticityRaw = pctChangeQtyRaw.divide(pctChangePriceRaw, FinancialMath.CALC_CONTEXT);
        BigDecimal absElasticity = elasticityRaw.abs();

        ElasticityClassification classification;
        if (absElasticity.compareTo(BigDecimal.ZERO) == 0) {
            classification = ElasticityClassification.PERFECTLY_INELASTIC;
        } else if (absElasticity.compareTo(BigDecimal.ONE) > 0) {
            classification = ElasticityClassification.ELASTIC;
        } else if (absElasticity.compareTo(BigDecimal.ONE) < 0) {
            classification = ElasticityClassification.INELASTIC;
        } else {
            classification = ElasticityClassification.UNIT_ELASTIC;
        }

        String direction = buildDirectionSummary(p1, p2, q1, q2, elasticityRaw, classification);
        return new ElasticityResult(
                observation,
                scale(pctChangePriceRaw),
                scale(pctChangeQtyRaw),
                scale(elasticityRaw),
                classification,
                direction,
                "VALID"
        );
    }

    private static BigDecimal scale(BigDecimal value) {
        return value.setScale(OUTPUT_SCALE, FinancialMath.ROUNDING_MODE);
    }

    private static String buildDirectionSummary(
            BigDecimal p1,
            BigDecimal p2,
            BigDecimal q1,
            BigDecimal q2,
            BigDecimal elasticity,
            ElasticityClassification classification
    ) {
        String response;
        if (q2.compareTo(q1) == 0) {
            response = "Quantity demanded unchanged despite price change";
        } else if (p2.compareTo(p1) < 0 && q2.compareTo(q1) > 0) {
            response = "Standard inverse demand: price decreased, quantity demanded increased";
        } else if (p2.compareTo(p1) > 0 && q2.compareTo(q1) < 0) {
            response = "Standard inverse demand: price increased, quantity demanded decreased";
        } else {
            response = "Positive price-quantity co-movement (Ed > 0)";
        }
        return response + "; classification=" + classification + " (Ed=" + scale(elasticity) + ")";
    }
}
