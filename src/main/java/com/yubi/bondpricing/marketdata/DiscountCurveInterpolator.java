package com.yubi.bondpricing.marketdata;

import com.yubi.bondpricing.domain.DiscountCurve;
import com.yubi.bondpricing.domain.DiscountCurveNode;
import com.yubi.bondpricing.domain.ValidationUtils;
import com.yubi.bondpricing.engine.FinancialMath;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Deterministic BigDecimal linear interpolator on discount factors.
 * Strictly rejects extrapolation outside [curve.minDate(), curve.maxDate()].
 */
public class DiscountCurveInterpolator {

    public BigDecimal discountFactor(DiscountCurve curve, LocalDate targetDate) {
        ValidationUtils.requireNonNull(curve, "curve");
        ValidationUtils.requireNonNull(targetDate, "targetDate");

        LocalDate minDate = curve.minDate();
        LocalDate maxDate = curve.maxDate();
        if (targetDate.isBefore(minDate) || targetDate.isAfter(maxDate)) {
            throw new MarketDataException(
                    "Extrapolation rejected: targetDate " + targetDate
                            + " is outside discount curve range [" + minDate + ", " + maxDate + "]");
        }

        List<DiscountCurveNode> nodes = curve.nodes();
        for (int i = 0; i < nodes.size(); i++) {
            DiscountCurveNode current = nodes.get(i);
            if (current.maturityDate().equals(targetDate)) {
                return current.discountFactor();
            }
            if (current.maturityDate().isAfter(targetDate)) {
                DiscountCurveNode left = nodes.get(i - 1);
                return interpolateLinear(left, current, targetDate);
            }
        }

        throw new IllegalStateException("Unreachable curve interpolation state for date: " + targetDate);
    }

    private BigDecimal interpolateLinear(DiscountCurveNode left, DiscountCurveNode right, LocalDate targetDate) {
        long totalDays = ChronoUnit.DAYS.between(left.maturityDate(), right.maturityDate());
        long offsetDays = ChronoUnit.DAYS.between(left.maturityDate(), targetDate);

        BigDecimal weight = BigDecimal.valueOf(offsetDays)
                .divide(BigDecimal.valueOf(totalDays), FinancialMath.CALC_CONTEXT);
        BigDecimal deltaDf = right.discountFactor()
                .subtract(left.discountFactor(), FinancialMath.CALC_CONTEXT);
        BigDecimal df = left.discountFactor()
                .add(deltaDf.multiply(weight, FinancialMath.CALC_CONTEXT), FinancialMath.CALC_CONTEXT);

        if (df.compareTo(BigDecimal.ZERO) <= 0) {
            throw new MarketDataException("Interpolated discount factor must be positive, got: " + df);
        }
        return df;
    }
}
