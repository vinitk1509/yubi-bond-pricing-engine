package com.yubi.bondpricing.engine;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.CouponPeriod;
import com.yubi.bondpricing.domain.CouponSchedule;
import com.yubi.bondpricing.domain.DomainValidationException;
import com.yubi.bondpricing.domain.ValidationUtils;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Computes accrued interest from the current coupon period's unadjusted accrual start date
 * up to the settlement date.
 */
public class AccruedInterestCalculator {

    private final DayCountCalculator dayCountCalculator;

    public AccruedInterestCalculator(DayCountCalculator dayCountCalculator) {
        this.dayCountCalculator = ValidationUtils.requireNonNull(dayCountCalculator, "dayCountCalculator");
    }

    public BigDecimal calculateAccruedInterest(Bond bond, CouponSchedule schedule, LocalDate settlementDate) {
        ValidationUtils.requireNonNull(bond, "bond");
        ValidationUtils.requireNonNull(schedule, "schedule");
        ValidationUtils.requireNonNull(settlementDate, "settlementDate");

        CouponPeriod currentPeriod = schedule.periods().stream()
                .filter(p -> !settlementDate.isBefore(p.accrualStartDate())
                        && settlementDate.isBefore(p.accrualEndDate()))
                .findFirst()
                .orElseThrow(() -> new DomainValidationException(
                        "settlementDate (" + settlementDate + ") does not fall within any coupon period of bond "
                                + bond.bondId()));

        if (settlementDate.equals(currentPeriod.accrualStartDate())) {
            return BigDecimal.ZERO;
        }

        BigDecimal dcf = dayCountCalculator.yearFraction(
                bond.dayCountConvention(),
                currentPeriod.accrualStartDate(),
                settlementDate,
                bond.endOfMonth()
        );

        return bond.faceValue()
                .multiply(bond.couponRate(), FinancialMath.CALC_CONTEXT)
                .multiply(dcf, FinancialMath.CALC_CONTEXT);
    }
}
