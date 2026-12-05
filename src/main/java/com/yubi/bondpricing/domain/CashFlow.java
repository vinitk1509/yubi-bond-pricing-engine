package com.yubi.bondpricing.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Individual scheduled bond cash flow (coupon or principal redemption).
 */
public record CashFlow(
        int sequenceNumber,
        CashFlowType type,
        LocalDate accrualStartDate,
        LocalDate accrualEndDate,
        LocalDate paymentDate,
        BigDecimal dayCountFraction,
        BigDecimal amount
) {
    public CashFlow {
        if (sequenceNumber < 1) {
            throw new DomainValidationException("sequenceNumber must be >= 1, got: " + sequenceNumber);
        }
        ValidationUtils.requireNonNull(type, "type");
        ValidationUtils.requireNonNull(paymentDate, "paymentDate");
        if (type == CashFlowType.COUPON) {
            ValidationUtils.requireNonNull(accrualStartDate, "accrualStartDate");
            ValidationUtils.requireNonNull(accrualEndDate, "accrualEndDate");
            if (!accrualEndDate.isAfter(accrualStartDate)) {
                throw new DomainValidationException("accrualEndDate must be after accrualStartDate");
            }
            ValidationUtils.requireNonNegative(dayCountFraction, "dayCountFraction");
            ValidationUtils.requireNonNegative(amount, "amount");
        } else {
            ValidationUtils.requirePositive(amount, "principal redemption amount");
        }
    }
}
