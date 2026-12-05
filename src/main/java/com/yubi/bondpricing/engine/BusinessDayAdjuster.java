package com.yubi.bondpricing.engine;

import com.yubi.bondpricing.domain.BusinessDayConvention;
import com.yubi.bondpricing.domain.HolidayCalendar;
import com.yubi.bondpricing.domain.ValidationUtils;

import java.time.LocalDate;

/**
 * Stateless business-day date adjuster.
 */
public class BusinessDayAdjuster {

    public LocalDate adjust(LocalDate date, BusinessDayConvention convention, HolidayCalendar calendar) {
        ValidationUtils.requireNonNull(date, "date");
        ValidationUtils.requireNonNull(convention, "convention");
        ValidationUtils.requireNonNull(calendar, "calendar");

        return switch (convention) {
            case UNADJUSTED -> date;
            case FOLLOWING -> rollForward(date, calendar);
            case MODIFIED_FOLLOWING -> {
                LocalDate forward = rollForward(date, calendar);
                if (forward.getMonth() != date.getMonth()) {
                    yield rollBackward(date, calendar);
                }
                yield forward;
            }
        };
    }

    private LocalDate rollForward(LocalDate date, HolidayCalendar calendar) {
        LocalDate current = date;
        while (!calendar.isBusinessDay(current)) {
            current = current.plusDays(1);
        }
        return current;
    }

    private LocalDate rollBackward(LocalDate date, HolidayCalendar calendar) {
        LocalDate current = date;
        while (!calendar.isBusinessDay(current)) {
            current = current.minusDays(1);
        }
        return current;
    }
}
