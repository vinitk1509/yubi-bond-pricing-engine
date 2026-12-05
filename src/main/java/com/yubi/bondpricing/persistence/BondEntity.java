package com.yubi.bondpricing.persistence;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.BusinessDayConvention;
import com.yubi.bondpricing.domain.CouponFrequency;
import com.yubi.bondpricing.domain.DayCountConvention;
import com.yubi.bondpricing.domain.HolidayCalendar;
import com.yubi.bondpricing.domain.StubType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Currency;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "bonds")
public class BondEntity {

    @Id
    @Column(name = "bond_id", length = 64, nullable = false)
    private String bondId;

    @Column(name = "issuer", length = 128, nullable = false)
    private String issuer;

    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Column(name = "face_value", precision = 20, scale = 6, nullable = false)
    private BigDecimal faceValue;

    @Column(name = "coupon_rate", precision = 12, scale = 8, nullable = false)
    private BigDecimal couponRate;

    @Column(name = "issue_date", nullable = false)
    private LocalDate issueDate;

    @Column(name = "maturity_date", nullable = false)
    private LocalDate maturityDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "coupon_frequency", length = 24, nullable = false)
    private CouponFrequency couponFrequency;

    @Column(name = "redemption_value", precision = 20, scale = 6, nullable = false)
    private BigDecimal redemptionValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_count_convention", length = 24, nullable = false)
    private DayCountConvention dayCountConvention;

    @Enumerated(EnumType.STRING)
    @Column(name = "business_day_convention", length = 24, nullable = false)
    private BusinessDayConvention businessDayConvention;

    @Column(name = "holiday_calendar_name", length = 64, nullable = false)
    private String holidayCalendarName;

    @Column(name = "holiday_dates", columnDefinition = "TEXT", nullable = false)
    private String holidayDates = "";

    @Column(name = "end_of_month", nullable = false)
    private boolean endOfMonth;

    @Enumerated(EnumType.STRING)
    @Column(name = "stub_type", length = 24, nullable = false)
    private StubType stubType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected BondEntity() {
    }

    public static BondEntity fromDomain(Bond bond) {
        BondEntity entity = new BondEntity();
        entity.bondId = bond.bondId();
        entity.issuer = bond.issuer();
        entity.currency = bond.currency().getCurrencyCode();
        entity.faceValue = bond.faceValue();
        entity.couponRate = bond.couponRate();
        entity.issueDate = bond.issueDate();
        entity.maturityDate = bond.maturityDate();
        entity.couponFrequency = bond.couponFrequency();
        entity.redemptionValue = bond.redemptionValue();
        entity.dayCountConvention = bond.dayCountConvention();
        entity.businessDayConvention = bond.businessDayConvention();
        entity.holidayCalendarName = bond.holidayCalendar().name();
        entity.holidayDates = bond.holidayCalendar().holidays().stream()
                .sorted()
                .map(LocalDate::toString)
                .collect(Collectors.joining(","));
        entity.endOfMonth = bond.endOfMonth();
        entity.stubType = bond.stubType();
        entity.createdAt = Instant.now();
        return entity;
    }

    public Bond toDomain() {
        Set<LocalDate> holidays = (holidayDates == null || holidayDates.isBlank())
                ? Set.of()
                : Arrays.stream(holidayDates.split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .map(LocalDate::parse)
                        .collect(Collectors.toSet());

        HolidayCalendar calendar = "WEEKEND_ONLY".equals(holidayCalendarName) && holidays.isEmpty()
                ? HolidayCalendar.WEEKEND_ONLY
                : HolidayCalendar.of(holidayCalendarName, holidays);

        return new Bond(
                bondId,
                issuer,
                Currency.getInstance(currency),
                faceValue,
                couponRate,
                issueDate,
                maturityDate,
                couponFrequency,
                redemptionValue,
                dayCountConvention,
                businessDayConvention,
                calendar,
                endOfMonth,
                stubType
        );
    }

    public String getBondId() {
        return bondId;
    }
}
