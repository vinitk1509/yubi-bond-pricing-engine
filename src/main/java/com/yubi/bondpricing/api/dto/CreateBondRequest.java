package com.yubi.bondpricing.api.dto;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.BusinessDayConvention;
import com.yubi.bondpricing.domain.CouponFrequency;
import com.yubi.bondpricing.domain.DayCountConvention;
import com.yubi.bondpricing.domain.HolidayCalendar;
import com.yubi.bondpricing.domain.StubType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.Set;

public record CreateBondRequest(
        @NotBlank String bondId,
        @NotBlank String issuer,
        @NotBlank @Pattern(regexp = "^[A-Z]{3}$", message = "currency must be a 3-letter ISO code") String currency,
        @NotNull @DecimalMin(value = "0.000001", message = "faceValue must be > 0") BigDecimal faceValue,
        @NotNull @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal couponRate,
        @NotNull LocalDate issueDate,
        @NotNull LocalDate maturityDate,
        @NotNull CouponFrequency couponFrequency,
        BigDecimal redemptionValue,
        @NotNull DayCountConvention dayCountConvention,
        @NotNull BusinessDayConvention businessDayConvention,
        String holidayCalendarName,
        Set<LocalDate> holidayDates,
        boolean endOfMonth,
        @NotNull StubType stubType
) {
    public Bond toDomain() {
        String calName = (holidayCalendarName == null || holidayCalendarName.isBlank())
                ? "WEEKEND_ONLY"
                : holidayCalendarName;
        Set<LocalDate> dates = holidayDates == null ? Set.of() : holidayDates;
        HolidayCalendar calendar = "WEEKEND_ONLY".equals(calName) && dates.isEmpty()
                ? HolidayCalendar.WEEKEND_ONLY
                : HolidayCalendar.of(calName, dates);
        BigDecimal redemption = redemptionValue != null ? redemptionValue : faceValue;
        return new Bond(
                bondId,
                issuer,
                Currency.getInstance(currency),
                faceValue,
                couponRate,
                issueDate,
                maturityDate,
                couponFrequency,
                redemption,
                dayCountConvention,
                businessDayConvention,
                calendar,
                endOfMonth,
                stubType
        );
    }
}
