package com.example.investsmart.settlement;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Saved obligation amounts must be coherent before moving cash. */
final class SettlementCreditEvidence {
    private SettlementCreditEvidence() {}

    static BigDecimal pending(String kind, String policy, BigDecimal amount, BigDecimal remaining) {
        if (!exact(amount) || !exact(remaining) || remaining.compareTo(amount) > 0)
            throw invalid();
        if ("EQUITY_DELIVERY".equals(kind)) {
            if (!"NONE".equals(policy) || amount.signum() != 0) throw invalid();
        } else if ("CASH_CREDIT".equals(kind)) {
            if (amount.signum() <= 0 || !("REUSABLE".equals(policy) || "RESTRICTED".equals(policy))
                    || ("RESTRICTED".equals(policy) && remaining.compareTo(amount) != 0)) throw invalid();
        } else throw invalid();
        return remaining;
    }

    static void requireRefund(String kind, String policy, String status, BigDecimal amount,
                              BigDecimal remaining, BigDecimal refund) {
        if (!"CASH_CREDIT".equals(kind) || !"REUSABLE".equals(policy) || !exact(refund) || refund.signum() <= 0)
            throw invalid();
        if ("PENDING".equals(status)) {
            pending(kind, policy, amount, remaining);
            if (remaining.add(refund).compareTo(amount) > 0) throw invalid();
        } else if ("SETTLED".equals(status)) {
            if (!exact(amount) || amount.signum() <= 0 || !exact(remaining) || remaining.signum() != 0
                    || refund.compareTo(amount) > 0) throw invalid();
        } else throw invalid();
    }

    private static boolean exact(BigDecimal amount) {
        if (amount == null || amount.signum() < 0) return false;
        try { return amount.setScale(2, RoundingMode.UNNECESSARY).precision() <= 19; }
        catch (ArithmeticException invalid) { return false; }
    }

    private static IllegalStateException invalid() {
        return new IllegalStateException("Saved settlement credit evidence unavailable.");
    }
}
