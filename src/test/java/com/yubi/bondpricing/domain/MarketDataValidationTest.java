package com.yubi.bondpricing.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MarketDataValidationTest {

    @Test
    void createsValidSnapshotAndCurve() {
        LocalDate asOf = LocalDate.of(2025, 6, 1);
        DiscountCurve curve = new DiscountCurve(
                Currency.getInstance("INR"),
                asOf,
                List.of(
                        new DiscountCurveNode(LocalDate.of(2025, 6, 1), BigDecimal.ONE),
                        new DiscountCurveNode(LocalDate.of(2026, 6, 1), new BigDecimal("0.935000"))
                )
        );
        MarketDataSnapshot snapshot = new MarketDataSnapshot(
                "SNAP-2025-06-01",
                Currency.getInstance("INR"),
                asOf,
                "[SYNTHETIC] Demo INR Curve",
                1,
                true,
                curve
        );
        assertThat(snapshot.synthetic()).isTrue();
        assertThat(snapshot.discountCurve().minDate()).isEqualTo(asOf);
        assertThat(snapshot.discountCurve().maxDate()).isEqualTo(LocalDate.of(2026, 6, 1));
    }

    @Test
    void rejectsNonPositiveDiscountFactorsAndNonIncreasingDates() {
        LocalDate asOf = LocalDate.of(2025, 6, 1);
        assertThatThrownBy(() -> new DiscountCurveNode(asOf, BigDecimal.ZERO))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("discountFactor");

        assertThatThrownBy(() -> new DiscountCurve(
                Currency.getInstance("INR"),
                asOf,
                List.of(
                        new DiscountCurveNode(LocalDate.of(2025, 6, 1), BigDecimal.ONE),
                        new DiscountCurveNode(LocalDate.of(2025, 6, 1), new BigDecimal("0.99"))
                )
        )).isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("strictly increasing");

        assertThatThrownBy(() -> new DiscountCurve(
                Currency.getInstance("INR"),
                asOf,
                List.of(new DiscountCurveNode(LocalDate.of(2025, 5, 31), BigDecimal.ONE))
        )).isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("before asOfDate");
    }

    @Test
    void rejectsSnapshotCurrencyOrAsOfMismatch() {
        LocalDate asOf = LocalDate.of(2025, 6, 1);
        DiscountCurve inrCurve = new DiscountCurve(
                Currency.getInstance("INR"),
                asOf,
                List.of(new DiscountCurveNode(asOf, BigDecimal.ONE))
        );

        assertThatThrownBy(() -> new MarketDataSnapshot(
                "SNAP-1", Currency.getInstance("USD"), asOf, "SYNTHETIC", 1, true, inrCurve
        )).isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("currency");

        assertThatThrownBy(() -> new MarketDataSnapshot(
                "SNAP-1", Currency.getInstance("INR"), asOf.plusDays(1), "SYNTHETIC", 1, true, inrCurve
        )).isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("asOfDate");
    }
}
