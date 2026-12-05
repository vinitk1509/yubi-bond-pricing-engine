package com.yubi.bondpricing.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface BondJpaRepository extends JpaRepository<BondEntity, String> {

    @Modifying
    @Query(value = """
            INSERT INTO bonds (
                bond_id, issuer, currency, face_value, coupon_rate,
                issue_date, maturity_date, coupon_frequency, redemption_value,
                day_count_convention, business_day_convention, holiday_calendar_name,
                holiday_dates, end_of_month, stub_type
            ) VALUES (
                :bondId, :issuer, :currency, :faceValue, :couponRate,
                :issueDate, :maturityDate, :couponFrequency, :redemptionValue,
                :dayCountConvention, :businessDayConvention, :holidayCalendarName,
                :holidayDates, :endOfMonth, :stubType
            )
            ON CONFLICT (bond_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("bondId") String bondId,
            @Param("issuer") String issuer,
            @Param("currency") String currency,
            @Param("faceValue") BigDecimal faceValue,
            @Param("couponRate") BigDecimal couponRate,
            @Param("issueDate") LocalDate issueDate,
            @Param("maturityDate") LocalDate maturityDate,
            @Param("couponFrequency") String couponFrequency,
            @Param("redemptionValue") BigDecimal redemptionValue,
            @Param("dayCountConvention") String dayCountConvention,
            @Param("businessDayConvention") String businessDayConvention,
            @Param("holidayCalendarName") String holidayCalendarName,
            @Param("holidayDates") String holidayDates,
            @Param("endOfMonth") boolean endOfMonth,
            @Param("stubType") String stubType
    );
}
