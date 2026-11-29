package com.example.investsmart.quant;

import com.example.investsmart.trading.PaperPolicy;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Explicit research assumptions, not statutory/broker charges or a paper-account writer. */
public record ResearchExecutionSettings(BigDecimal initialCapital, int maxPositionBps,
        int slippageBps, int feeBps, BigDecimal feeCap) {
    public static final String POLICY = "research-whole-unit-adverse-slip8-money2-v1";
    private static final BigDecimal BPS = new BigDecimal("10000");
    public enum Side { BUY, SELL }
    public record Quote(Side side, int units, BigDecimal executionPrice, BigDecimal notional,
                        BigDecimal fee, BigDecimal cashAmount) {}

    public ResearchExecutionSettings {
        if (!money(initialCapital) || initialCapital.signum() <= 0
                || initialCapital.compareTo(new BigDecimal("1000000000000")) > 0
                || maxPositionBps < 1 || maxPositionBps > 10000 || slippageBps < 0 || slippageBps > 1000
                || feeBps < 0 || feeBps > 1000 || !money(feeCap) || feeCap.signum() < 0
                || feeCap.compareTo(new BigDecimal("1000000")) > 0) throw invalid();
        initialCapital = initialCapital.setScale(2);
        feeCap = feeCap.setScale(2);
    }

    /** Fixed initial-capital allocation; dynamic equity/exposure/daily-loss rules are not implied. */
    public BigDecimal allocationLimit() {
        return initialCapital.multiply(BigDecimal.valueOf(maxPositionBps)).divide(BPS,2,RoundingMode.DOWN);
    }

    public Quote quote(Side side, BigDecimal referencePrice, int units) {
        if (side == null || referencePrice == null || referencePrice.signum() <= 0
                || referencePrice.precision() > 24 || referencePrice.scale() < -8 || referencePrice.scale() > 8
                || units < 1 || units > 1_000_000) throw invalid();
        var factor = BPS.add(BigDecimal.valueOf(side == Side.BUY ? slippageBps : -slippageBps));
        var price = referencePrice.multiply(factor).divide(BPS,8,side == Side.BUY ? RoundingMode.CEILING : RoundingMode.FLOOR);
        var notional = PaperPolicy.money(price.multiply(BigDecimal.valueOf(units)));
        if (price.signum() <= 0 || notional.signum() <= 0) throw invalid();
        // Same disclosed money rounding as PaperPolicy; explicit research rate/cap are independent.
        var fee = PaperPolicy.money(notional.multiply(BigDecimal.valueOf(feeBps)).divide(BPS).min(feeCap));
        return new Quote(side,units,price,notional,fee,side == Side.BUY ? notional.add(fee) : notional.subtract(fee));
    }

    /** Check total entry debit including fees; no reservation, fill or wallet update is performed. */
    public boolean permitsEntry(BigDecimal referencePrice, int units, BigDecimal availableResearchCash) {
        if (!money(availableResearchCash) || availableResearchCash.signum() < 0
                || availableResearchCash.compareTo(new BigDecimal("1000000000000")) > 0) throw invalid();
        var debit = quote(Side.BUY,referencePrice,units).cashAmount();
        return debit.compareTo(availableResearchCash) <= 0 && debit.compareTo(allocationLimit()) <= 0;
    }

    private static boolean money(BigDecimal value) {
        return value != null && value.precision() <= 24 && value.scale() >= 0 && value.scale() <= 2;
    }
    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Invalid or unsupported bounded research execution settings.");
    }
}
