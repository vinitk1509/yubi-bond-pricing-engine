package com.yubi.bondpricing.engine;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.CouponPeriod;
import com.yubi.bondpricing.domain.CouponSchedule;
import com.yubi.bondpricing.domain.DomainValidationException;
import com.yubi.bondpricing.domain.StubType;
import com.yubi.bondpricing.domain.ValidationUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Generates contractual unadjusted accrual periods and business-day-adjusted payment dates.
 */
public class CashFlowScheduleGenerator {

    private final BusinessDayAdjuster businessDayAdjuster;

    public CashFlowScheduleGenerator(BusinessDayAdjuster businessDayAdjuster) {
        this.businessDayAdjuster = ValidationUtils.requireNonNull(businessDayAdjuster, "businessDayAdjuster");
    }

    public CouponSchedule generateSchedule(Bond bond) {
        ValidationUtils.requireNonNull(bond, "bond");

        return switch (bond.stubType()) {
            case NONE, SHORT_FIRST, LONG_FIRST -> generateBackward(bond);
            case SHORT_FINAL, LONG_FINAL -> generateForward(bond);
        };
    }

    private CouponSchedule generateBackward(Bond bond) {
        LocalDate issue = bond.issueDate();
        LocalDate maturity = bond.maturityDate();
        int months = bond.couponFrequency().monthsPerPeriod();
        boolean snapEom = bond.endOfMonth() && isEndOfMonth(maturity);

        List<LocalDate> boundaries = new ArrayList<>();
        boundaries.add(maturity);

        int step = 1;
        boolean exactMatch = false;
        while (true) {
            LocalDate candidate = stepFromAnchor(maturity, -((long) step * months), snapEom);
            if (candidate.equals(issue)) {
                boundaries.add(issue);
                exactMatch = true;
                break;
            }
            if (candidate.isBefore(issue)) {
                break;
            }
            boundaries.add(candidate);
            step++;
        }

        boolean hasStub = !exactMatch;
        if (hasStub) {
            if (bond.stubType() == StubType.NONE) {
                throw new DomainValidationException(
                        "Issue date (" + issue + ") and maturity date (" + maturity
                                + ") do not align with " + bond.couponFrequency()
                                + " schedule when stubType is NONE");
            }
            if (bond.stubType() == StubType.LONG_FIRST && boundaries.size() >= 2) {
                boundaries.removeLast();
            }
            boundaries.add(issue);
        }

        Collections.reverse(boundaries);
        return buildSchedule(bond, boundaries, hasStub, true);
    }

    private CouponSchedule generateForward(Bond bond) {
        LocalDate issue = bond.issueDate();
        LocalDate maturity = bond.maturityDate();
        int months = bond.couponFrequency().monthsPerPeriod();
        boolean snapEom = bond.endOfMonth() && isEndOfMonth(issue);

        List<LocalDate> boundaries = new ArrayList<>();
        boundaries.add(issue);

        int step = 1;
        boolean exactMatch = false;
        while (true) {
            LocalDate candidate = stepFromAnchor(issue, (long) step * months, snapEom);
            if (candidate.equals(maturity)) {
                boundaries.add(maturity);
                exactMatch = true;
                break;
            }
            if (candidate.isAfter(maturity)) {
                break;
            }
            boundaries.add(candidate);
            step++;
        }

        boolean hasStub = !exactMatch;
        if (hasStub) {
            if (bond.stubType() == StubType.LONG_FINAL && boundaries.size() >= 2) {
                boundaries.removeLast();
            }
            boundaries.add(maturity);
        }

        return buildSchedule(bond, boundaries, hasStub, false);
    }

    private CouponSchedule buildSchedule(
            Bond bond,
            List<LocalDate> boundaries,
            boolean hasStub,
            boolean stubAtFirst
    ) {
        int periodCount = boundaries.size() - 1;
        List<CouponPeriod> periods = new ArrayList<>(periodCount);
        for (int i = 0; i < periodCount; i++) {
            LocalDate start = boundaries.get(i);
            LocalDate end = boundaries.get(i + 1);
            LocalDate paymentDate = businessDayAdjuster.adjust(
                    end, bond.businessDayConvention(), bond.holidayCalendar());
            boolean isStub = hasStub && (stubAtFirst ? i == 0 : i == periodCount - 1);
            periods.add(new CouponPeriod(i + 1, start, end, paymentDate, isStub));
        }
        return new CouponSchedule(bond.bondId(), periods);
    }

    private static LocalDate stepFromAnchor(LocalDate anchor, long monthOffset, boolean snapEom) {
        LocalDate target = monthOffset >= 0
                ? anchor.plusMonths(monthOffset)
                : anchor.minusMonths(-monthOffset);
        return snapEom ? target.withDayOfMonth(target.lengthOfMonth()) : target;
    }

    private static boolean isEndOfMonth(LocalDate date) {
        return date.getDayOfMonth() == date.lengthOfMonth();
    }
}
