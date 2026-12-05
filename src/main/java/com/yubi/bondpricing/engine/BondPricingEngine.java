package com.yubi.bondpricing.engine;

import com.yubi.bondpricing.domain.Bond;
import com.yubi.bondpricing.domain.CashFlow;
import com.yubi.bondpricing.domain.CouponSchedule;
import com.yubi.bondpricing.domain.DomainValidationException;
import com.yubi.bondpricing.domain.MarketDataSnapshot;
import com.yubi.bondpricing.domain.PricingRequest;
import com.yubi.bondpricing.domain.PricingResult;
import com.yubi.bondpricing.domain.ValidationUtils;
import com.yubi.bondpricing.domain.ValuedCashFlow;
import com.yubi.bondpricing.marketdata.DiscountCurveInterpolator;
import com.yubi.bondpricing.marketdata.MarketDataException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Stateless, deterministic, thread-safe fixed-rate bullet bond pricing engine.
 * Uses pure BigDecimal arithmetic throughout the valuation path.
 */
public class BondPricingEngine {

    private final CashFlowScheduleGenerator scheduleGenerator;
    private final CouponCalculator couponCalculator;
    private final AccruedInterestCalculator accruedInterestCalculator;
    private final DiscountCurveInterpolator curveInterpolator;
    private final Integer maxSnapshotAgeDays;

    public BondPricingEngine(
            CashFlowScheduleGenerator scheduleGenerator,
            CouponCalculator couponCalculator,
            AccruedInterestCalculator accruedInterestCalculator,
            DiscountCurveInterpolator curveInterpolator
    ) {
        this(scheduleGenerator, couponCalculator, accruedInterestCalculator, curveInterpolator, null);
    }

    public BondPricingEngine(
            CashFlowScheduleGenerator scheduleGenerator,
            CouponCalculator couponCalculator,
            AccruedInterestCalculator accruedInterestCalculator,
            DiscountCurveInterpolator curveInterpolator,
            Integer maxSnapshotAgeDays
    ) {
        this.scheduleGenerator = ValidationUtils.requireNonNull(scheduleGenerator, "scheduleGenerator");
        this.couponCalculator = ValidationUtils.requireNonNull(couponCalculator, "couponCalculator");
        this.accruedInterestCalculator = ValidationUtils.requireNonNull(
                accruedInterestCalculator, "accruedInterestCalculator");
        this.curveInterpolator = ValidationUtils.requireNonNull(curveInterpolator, "curveInterpolator");
        this.maxSnapshotAgeDays = maxSnapshotAgeDays;
    }

    public static BondPricingEngine createDefault() {
        DayCountCalculator dayCount = new DayCountCalculator();
        BusinessDayAdjuster adjuster = new BusinessDayAdjuster();
        return new BondPricingEngine(
                new CashFlowScheduleGenerator(adjuster),
                new CouponCalculator(dayCount),
                new AccruedInterestCalculator(dayCount),
                new DiscountCurveInterpolator()
        );
    }

    public PricingResult price(PricingRequest request, MarketDataSnapshot snapshot) {
        ValidationUtils.requireNonNull(request, "request");
        return price(request.bond(), request.settlementDate(), snapshot, UUID.randomUUID().toString());
    }

    public PricingResult price(Bond bond, LocalDate settlementDate, MarketDataSnapshot snapshot) {
        return price(bond, settlementDate, snapshot, UUID.randomUUID().toString());
    }

    public PricingResult price(Bond bond, LocalDate settlementDate, MarketDataSnapshot snapshot, String pricingId) {
        ValidationUtils.requireNonNull(bond, "bond");
        ValidationUtils.requireNonNull(settlementDate, "settlementDate");
        ValidationUtils.requireNonNull(snapshot, "snapshot");
        ValidationUtils.requireNonBlank(pricingId, "pricingId");

        validateDatesAndMarketData(bond, settlementDate, snapshot);

        CouponSchedule schedule = scheduleGenerator.generateSchedule(bond);
        List<CashFlow> futureCashFlows = couponCalculator.generateFutureCashFlows(bond, schedule, settlementDate);
        if (futureCashFlows.isEmpty()) {
            throw new DomainValidationException(
                    "No future cash flows remain after settlementDate " + settlementDate + " for bond " + bond.bondId());
        }

        BigDecimal dfSettlement = curveInterpolator.discountFactor(snapshot.discountCurve(), settlementDate);

        List<ValuedCashFlow> valuedFlows = new ArrayList<>(futureCashFlows.size());
        BigDecimal dirtyMonetaryRaw = BigDecimal.ZERO;

        for (CashFlow cf : futureCashFlows) {
            BigDecimal dfPayment = curveInterpolator.discountFactor(snapshot.discountCurve(), cf.paymentDate());
            BigDecimal relativeDf = dfPayment.divide(dfSettlement, FinancialMath.CALC_CONTEXT);
            BigDecimal pvRaw = cf.amount().multiply(relativeDf, FinancialMath.CALC_CONTEXT);
            dirtyMonetaryRaw = dirtyMonetaryRaw.add(pvRaw, FinancialMath.CALC_CONTEXT);

            valuedFlows.add(new ValuedCashFlow(
                    cf,
                    relativeDf,
                    FinancialMath.roundMonetary(pvRaw)
            ));
        }

        BigDecimal accruedMonetaryRaw = accruedInterestCalculator.calculateAccruedInterest(
                bond, schedule, settlementDate);

        BigDecimal dirtyPer100Raw = dirtyMonetaryRaw
                .divide(bond.faceValue(), FinancialMath.CALC_CONTEXT)
                .multiply(FinancialMath.ONE_HUNDRED, FinancialMath.CALC_CONTEXT);
        BigDecimal accruedPer100Raw = accruedMonetaryRaw
                .divide(bond.faceValue(), FinancialMath.CALC_CONTEXT)
                .multiply(FinancialMath.ONE_HUNDRED, FinancialMath.CALC_CONTEXT);
        BigDecimal cleanPer100Raw = dirtyPer100Raw.subtract(accruedPer100Raw, FinancialMath.CALC_CONTEXT);

        return new PricingResult(
                pricingId,
                bond.bondId(),
                snapshot.snapshotId(),
                snapshot.asOfDate(),
                settlementDate,
                bond.currency(),
                valuedFlows,
                FinancialMath.roundMonetary(dirtyMonetaryRaw),
                FinancialMath.roundMonetary(accruedMonetaryRaw),
                FinancialMath.roundPricePer100(dirtyPer100Raw),
                FinancialMath.roundPricePer100(accruedPer100Raw),
                FinancialMath.roundPricePer100(cleanPer100Raw)
        );
    }

    private void validateDatesAndMarketData(Bond bond, LocalDate settlementDate, MarketDataSnapshot snapshot) {
        if (settlementDate.isBefore(bond.issueDate()) || !settlementDate.isBefore(bond.maturityDate())) {
            throw new DomainValidationException(
                    "settlementDate (" + settlementDate + ") must be in [issueDate, maturityDate)");
        }
        if (!bond.currency().equals(snapshot.currency())) {
            throw new MarketDataException(
                    "Currency mismatch: bond is " + bond.currency() + " but snapshot is " + snapshot.currency());
        }
        if (snapshot.asOfDate().isAfter(settlementDate)) {
            throw new MarketDataException(
                    "MarketDataSnapshot asOfDate (" + snapshot.asOfDate()
                            + ") cannot be after settlementDate (" + settlementDate + ")");
        }
        if (maxSnapshotAgeDays != null) {
            long ageDays = ChronoUnit.DAYS.between(snapshot.asOfDate(), settlementDate);
            if (ageDays > maxSnapshotAgeDays) {
                throw new MarketDataException(
                        "Stale MarketDataSnapshot: age " + ageDays + " days exceeds limit of " + maxSnapshotAgeDays);
            }
        }
    }
}
