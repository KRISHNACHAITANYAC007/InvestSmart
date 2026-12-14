package com.example.investsmart.settlement;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Exact aggregate invariants; timestamp ties do not establish event order. */
final class SettlementFundingInvariant {
    private SettlementFundingInvariant() {}

    static void allocation(boolean opening, BigDecimal amount, BigDecimal remaining, String status,
                           BigDecimal reserved, BigDecimal spent, BigDecimal released) {
        if (!exact(amount) || amount.signum() == 0 || !exact(remaining) || !exact(reserved)
                || !exact(spent) || !exact(released) || remaining.compareTo(amount) > 0
                || !(remaining.signum() == 0 ? "CLOSED" : "RESERVED").equals(status)
                || (opening ? reserved.signum() != 0 : reserved.compareTo(amount) != 0)
                || amount.subtract(spent).subtract(released).compareTo(remaining) != 0) throw invalid();
    }

    static void pending(BigDecimal original, BigDecimal remaining, BigDecimal reserved, BigDecimal released) {
        if (!exact(original) || !exact(remaining) || !nonnegative(reserved) || !nonnegative(released)
                || remaining.compareTo(original) > 0 || released.compareTo(reserved) > 0
                || original.subtract(reserved).add(released).compareTo(remaining) != 0) throw invalid();
    }

    static void terminal(BigDecimal original, BigDecimal posted, BigDecimal reserved,
                         BigDecimal before, BigDecimal tied, BigDecimal after, BigDecimal spent,
                         BigDecimal active) {
        if (!exact(original) || !exact(posted) || !nonnegative(reserved) || !nonnegative(before)
                || !nonnegative(tied) || !nonnegative(after) || !nonnegative(spent) || !nonnegative(active)
                || before.add(tied).add(after).add(spent).add(active).compareTo(reserved) != 0) throw invalid();
        BigDecimal minimum = original.subtract(reserved).add(before).max(BigDecimal.ZERO);
        BigDecimal maximum = original.subtract(reserved).add(before).add(tied).min(original);
        // A tied release may have occurred on either side of settlement; do not guess its ordering.
        BigDecimal postRefund = original.subtract(posted).subtract(spent).subtract(active);
        if (posted.compareTo(minimum) < 0 || posted.compareTo(maximum) > 0
                || postRefund.compareTo(after) < 0 || postRefund.compareTo(after.add(tied)) > 0) throw invalid();
    }

    /** A timestamp group is atomic evidence, not proof of ordering within that group. */
    static BigDecimal prefix(BigDecimal current, BigDecimal capacity, BigDecimal added, BigDecimal removed) {
        if (!nonnegative(current) || !nonnegative(capacity) || !nonnegative(added) || !nonnegative(removed)
                || current.compareTo(capacity)>0) throw invalid();
        BigDecimal next=current.add(added).subtract(removed);
        if(next.signum()<0||next.compareTo(capacity)>0)throw invalid();
        return next;
    }

    private static boolean nonnegative(BigDecimal amount) { return amount != null && amount.signum() >= 0; }
    private static boolean exact(BigDecimal amount) {
        if (!nonnegative(amount)) return false;
        try { return amount.setScale(2, RoundingMode.UNNECESSARY).precision() <= 19; }
        catch (ArithmeticException invalid) { return false; }
    }
    static IllegalStateException invalid() { return new IllegalStateException("Saved funding history does not reconcile."); }
}
