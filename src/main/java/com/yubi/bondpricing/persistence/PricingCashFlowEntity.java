package com.yubi.bondpricing.persistence;

import com.yubi.bondpricing.domain.CashFlow;
import com.yubi.bondpricing.domain.CashFlowType;
import com.yubi.bondpricing.domain.ValuedCashFlow;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "pricing_cash_flows")
public class PricingCashFlowEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pricing_id", nullable = false)
    private PricingResultEntity pricingResult;

    @Column(name = "sequence_number", nullable = false)
    private int sequenceNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "cash_flow_type", length = 32, nullable = false)
    private CashFlowType cashFlowType;

    @Column(name = "accrual_start_date")
    private LocalDate accrualStartDate;

    @Column(name = "accrual_end_date")
    private LocalDate accrualEndDate;

    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;

    @Column(name = "day_count_fraction", precision = 20, scale = 10)
    private BigDecimal dayCountFraction;

    @Column(name = "amount", precision = 20, scale = 6, nullable = false)
    private BigDecimal amount;

    @Column(name = "relative_discount_factor", precision = 20, scale = 10, nullable = false)
    private BigDecimal relativeDiscountFactor;

    @Column(name = "present_value", precision = 20, scale = 4, nullable = false)
    private BigDecimal presentValue;

    protected PricingCashFlowEntity() {
    }

    public static PricingCashFlowEntity fromDomain(PricingResultEntity parent, ValuedCashFlow vcf) {
        PricingCashFlowEntity entity = new PricingCashFlowEntity();
        entity.pricingResult = parent;
        entity.sequenceNumber = vcf.cashFlow().sequenceNumber();
        entity.cashFlowType = vcf.cashFlow().type();
        entity.accrualStartDate = vcf.cashFlow().accrualStartDate();
        entity.accrualEndDate = vcf.cashFlow().accrualEndDate();
        entity.paymentDate = vcf.cashFlow().paymentDate();
        entity.dayCountFraction = vcf.cashFlow().dayCountFraction();
        entity.amount = vcf.cashFlow().amount();
        entity.relativeDiscountFactor = vcf.relativeDiscountFactor();
        entity.presentValue = vcf.presentValue();
        return entity;
    }

    public ValuedCashFlow toDomain() {
        CashFlow cf = new CashFlow(
                sequenceNumber,
                cashFlowType,
                accrualStartDate,
                accrualEndDate,
                paymentDate,
                dayCountFraction,
                amount
        );
        return new ValuedCashFlow(cf, relativeDiscountFactor, presentValue);
    }
}
