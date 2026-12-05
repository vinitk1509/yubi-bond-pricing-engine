package com.yubi.bondpricing.api.dto;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.BusinessDayConvention;
import com.yubi.bondpricing.domain.CouponFrequency;
import com.yubi.bondpricing.domain.DayCountConvention;
import com.yubi.bondpricing.domain.StubType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

public record BondResponse(
        String bondId,
        String issuer,
        String currency,
        BigDecimal faceValue,
        BigDecimal couponRate,
        LocalDate issueDate,
        LocalDate maturityDate,
        CouponFrequency couponFrequency,
        BigDecimal redemptionValue,
        DayCountConvention dayCountConvention,
        BusinessDayConvention businessDayConvention,
        String holidayCalendarName,
        Set<LocalDate> holidayDates,
        boolean endOfMonth,
        StubType stubType
) {
    public static BondResponse fromDomain(Bond bond) {
        return new BondResponse(
                bond.bondId(),
                bond.issuer(),
                bond.currency().getCurrencyCode(),
                bond.faceValue(),
                bond.couponRate(),
                bond.issueDate(),
                bond.maturityDate(),
                bond.couponFrequency(),
                bond.redemptionValue(),
                bond.dayCountConvention(),
                bond.businessDayConvention(),
                bond.holidayCalendar().name(),
                bond.holidayCalendar().holidays(),
                bond.endOfMonth(),
                bond.stubType()
        );
    }
}
