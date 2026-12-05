package com.yubi.bondpricing.api.dto;

import com.yubi.bondpricing.domain.CashFlowType;
import com.yubi.bondpricing.domain.PricingResult;
import com.yubi.bondpricing.domain.ValuedCashFlow;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PricingResponse(
        String pricingId,
        String bondId,
        String snapshotId,
        LocalDate pricingDate,
        LocalDate settlementDate,
        String currency,
        BigDecimal dirtyMonetaryValue,
        BigDecimal accruedInterestMonetary,
        BigDecimal dirtyPricePer100,
        BigDecimal accruedInterestPer100,
        BigDecimal cleanPricePer100,
        List<CashFlowItem> valuedCashFlows
) {
    public record CashFlowItem(
            int sequenceNumber,
            CashFlowType type,
            LocalDate accrualStartDate,
            LocalDate accrualEndDate,
            LocalDate paymentDate,
            BigDecimal dayCountFraction,
            BigDecimal amount,
            BigDecimal relativeDiscountFactor,
            BigDecimal presentValue
    ) {
        public static CashFlowItem fromDomain(ValuedCashFlow vcf) {
            return new CashFlowItem(
                    vcf.cashFlow().sequenceNumber(),
                    vcf.cashFlow().type(),
                    vcf.cashFlow().accrualStartDate(),
                    vcf.cashFlow().accrualEndDate(),
                    vcf.cashFlow().paymentDate(),
                    vcf.cashFlow().dayCountFraction(),
                    vcf.cashFlow().amount(),
                    vcf.relativeDiscountFactor(),
                    vcf.presentValue()
            );
        }
    }

    public static PricingResponse fromDomain(PricingResult result) {
        return new PricingResponse(
                result.pricingId(),
                result.bondId(),
                result.snapshotId(),
                result.pricingDate(),
                result.settlementDate(),
                result.currency().getCurrencyCode(),
                result.dirtyMonetaryValue(),
                result.accruedInterestMonetary(),
                result.dirtyPricePer100(),
                result.accruedInterestPer100(),
                result.cleanPricePer100(),
                result.valuedCashFlows().stream().map(CashFlowItem::fromDomain).toList()
        );
    }
}
