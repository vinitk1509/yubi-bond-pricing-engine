package com.yubi.bondpricing.domain;

import java.time.LocalDate;
import java.util.Currency;
import java.util.List;

/**
 * Immutable discount curve with strictly ascending node maturities and positive discount factors.
 */
public record DiscountCurve(
        Currency currency,
        LocalDate asOfDate,
        List<DiscountCurveNode> nodes
) {
    public DiscountCurve {
        ValidationUtils.requireNonNull(currency, "currency");
        ValidationUtils.requireNonNull(asOfDate, "asOfDate");
        ValidationUtils.requireNonEmpty(nodes, "nodes");
        nodes = List.copyOf(nodes);

        if (nodes.getFirst().maturityDate().isBefore(asOfDate)) {
            throw new DomainValidationException(
                    "First discount curve node (" + nodes.getFirst().maturityDate()
                            + ") must not be before asOfDate (" + asOfDate + ")");
        }

        for (int i = 1; i < nodes.size(); i++) {
            LocalDate prev = nodes.get(i - 1).maturityDate();
            LocalDate curr = nodes.get(i).maturityDate();
            if (!curr.isAfter(prev)) {
                throw new DomainValidationException(
                        "Discount curve node maturities must be strictly increasing, found "
                                + curr + " after " + prev);
            }
        }
    }

    public LocalDate minDate() {
        return nodes.getFirst().maturityDate();
    }

    public LocalDate maxDate() {
        return nodes.getLast().maturityDate();
    }
}
