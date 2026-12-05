package com.yubi.bondpricing.engine;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.CashFlow;
import com.yubi.bondpricing.domain.CashFlowType;
import com.yubi.bondpricing.domain.CouponPeriod;
import com.yubi.bondpricing.domain.CouponSchedule;
import com.yubi.bondpricing.domain.ValidationUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Computes coupon and principal redemption cash flows from a bond and its coupon schedule.
 */
public class CouponCalculator {

    private final DayCountCalculator dayCountCalculator;

    public CouponCalculator(DayCountCalculator dayCountCalculator) {
        this.dayCountCalculator = ValidationUtils.requireNonNull(dayCountCalculator, "dayCountCalculator");
    }

    /**
     * Generates all future cash flows strictly after settlementDate (paymentDate > settlementDate).
     * Cash flows with paymentDate <= settlementDate are already paid and excluded.
     */
    public List<CashFlow> generateFutureCashFlows(Bond bond, CouponSchedule schedule, LocalDate settlementDate) {
        ValidationUtils.requireNonNull(bond, "bond");
        ValidationUtils.requireNonNull(schedule, "schedule");
        ValidationUtils.requireNonNull(settlementDate, "settlementDate");

        List<CashFlow> futureCashFlows = new ArrayList<>();
        int seq = 1;

        for (CouponPeriod period : schedule.periods()) {
            if (!period.paymentDate().isAfter(settlementDate)) {
                continue;
            }
            BigDecimal dcf = dayCountCalculator.yearFraction(
                    bond.dayCountConvention(),
                    period.accrualStartDate(),
                    period.accrualEndDate(),
                    bond.endOfMonth()
            );
            BigDecimal couponAmount = bond.faceValue()
                    .multiply(bond.couponRate(), FinancialMath.CALC_CONTEXT)
                    .multiply(dcf, FinancialMath.CALC_CONTEXT);

            futureCashFlows.add(new CashFlow(
                    seq++,
                    CashFlowType.COUPON,
                    period.accrualStartDate(),
                    period.accrualEndDate(),
                    period.paymentDate(),
                    dcf,
                    couponAmount
            ));
        }

        CouponPeriod finalPeriod = schedule.periods().getLast();
        if (finalPeriod.paymentDate().isAfter(settlementDate)) {
            futureCashFlows.add(new CashFlow(
                    seq,
                    CashFlowType.PRINCIPAL_REDEMPTION,
                    null,
                    null,
                    finalPeriod.paymentDate(),
                    null,
                    bond.redemptionValue()
            ));
        }

        return List.copyOf(futureCashFlows);
    }
}
