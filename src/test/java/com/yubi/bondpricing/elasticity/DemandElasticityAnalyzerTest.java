package com.yubi.bondpricing.elasticity;

import com.yubi.bondpricing.domain.DomainValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DemandElasticityAnalyzerTest {

    private final DemandElasticityAnalyzer analyzer = new DemandElasticityAnalyzer();

    @Test
    void analyzesElasticDemandWhenPriceDecreasesAndDemandIncreases() {
        // [SIMULATED] P1=100 -> P2=90 (%dP = -10/95 = -0.105263), Q1=100 -> Q2=130 (%dQ = 30/115 = +0.260870)
        // Ed = -2.478261 -> ELASTIC
        ElasticityResult result = analyzer.analyze(new ElasticityObservation(
                new BigDecimal("100.00"),
                new BigDecimal("90.00"),
                new BigDecimal("100"),
                new BigDecimal("130"),
                true
        ));

        assertThat(result.classification()).isEqualTo(ElasticityClassification.ELASTIC);
        assertThat(result.elasticity()).isEqualByComparingTo("-2.478261");
        assertThat(result.interpretation()).contains("price decreased, quantity demanded increased");
        assertThat(result.validationMessage()).isEqualTo("VALID");
    }

    @Test
    void analyzesInelasticDemandWhenPriceIncreasesAndDemandDecreases() {
        // [SIMULATED] P1=100 -> P2=120 (%dP = 20/110 = 0.181818), Q1=100 -> Q2=95 (%dQ = -5/97.5 = -0.051282)
        // Ed = -0.282051 -> INELASTIC
        ElasticityResult result = analyzer.analyze(new ElasticityObservation(
                new BigDecimal("100.00"),
                new BigDecimal("120.00"),
                new BigDecimal("100"),
                new BigDecimal("95"),
                true
        ));

        assertThat(result.classification()).isEqualTo(ElasticityClassification.INELASTIC);
        assertThat(result.elasticity()).isEqualByComparingTo("-0.282051");
        assertThat(result.interpretation()).contains("price increased, quantity demanded decreased");
    }

    @Test
    void handlesUnitElasticPerfectlyInelasticAndUndefinedDenominators() {
        // Unit elastic: P: 80 -> 120 (+40/100 = +0.4), Q: 120 -> 80 (-40/100 = -0.4) => Ed = -1.0
        ElasticityResult unit = analyzer.analyze(new ElasticityObservation(
                new BigDecimal("80"), new BigDecimal("120"),
                new BigDecimal("120"), new BigDecimal("80"), true
        ));
        assertThat(unit.classification()).isEqualTo(ElasticityClassification.UNIT_ELASTIC);
        assertThat(unit.elasticity()).isEqualByComparingTo("-1.000000");

        // Zero price-change denominator
        ElasticityResult zeroPriceDelta = analyzer.analyze(new ElasticityObservation(
                new BigDecimal("100"), new BigDecimal("100"),
                new BigDecimal("50"), new BigDecimal("60"), true
        ));
        assertThat(zeroPriceDelta.classification()).isEqualTo(ElasticityClassification.UNDEFINED);
        assertThat(zeroPriceDelta.elasticity()).isNull();
        assertThat(zeroPriceDelta.validationMessage()).contains("Zero price-change denominator");

        // Zero quantity-change denominator
        ElasticityResult zeroQtyAvg = analyzer.analyze(new ElasticityObservation(
                new BigDecimal("100"), new BigDecimal("90"),
                BigDecimal.ZERO, BigDecimal.ZERO, true
        ));
        assertThat(zeroQtyAvg.classification()).isEqualTo(ElasticityClassification.UNDEFINED);
        assertThat(zeroQtyAvg.elasticity()).isNull();
        assertThat(zeroQtyAvg.validationMessage()).contains("Zero quantity-change denominator");
    }

    @Test
    void rejectsNonPositivePricesAndNegativeQuantities() {
        assertThatThrownBy(() -> new ElasticityObservation(
                BigDecimal.ZERO, new BigDecimal("100"), BigDecimal.TEN, BigDecimal.TEN, true
        )).isInstanceOf(DomainValidationException.class);

        assertThatThrownBy(() -> new ElasticityObservation(
                new BigDecimal("100"), new BigDecimal("90"), new BigDecimal("-1"), BigDecimal.TEN, true
        )).isInstanceOf(DomainValidationException.class);
    }
}
