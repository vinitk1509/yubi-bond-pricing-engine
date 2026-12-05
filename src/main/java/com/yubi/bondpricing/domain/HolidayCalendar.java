package com.yubi.bondpricing.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

/**
 * Immutable holiday calendar for business-day determination.
 * WEEKEND_ONLY treats only Saturday and Sunday as non-business days and is not a full market calendar.
 */
public record HolidayCalendar(
        String name,
        Set<LocalDate> holidays
) {
    public static final HolidayCalendar WEEKEND_ONLY = new HolidayCalendar("WEEKEND_ONLY", Set.of());

    public HolidayCalendar {
        ValidationUtils.requireNonBlank(name, "calendarName");
        ValidationUtils.requireNonNull(holidays, "holidays");
        holidays = Set.copyOf(holidays);
    }

    public static HolidayCalendar of(String name, Set<LocalDate> holidays) {
        return new HolidayCalendar(name, holidays);
    }

    public boolean isBusinessDay(LocalDate date) {
        ValidationUtils.requireNonNull(date, "date");
        DayOfWeek day = date.getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
            return false;
        }
        return !holidays.contains(date);
    }

    public boolean isHoliday(LocalDate date) {
        return !isBusinessDay(date);
    }
}
