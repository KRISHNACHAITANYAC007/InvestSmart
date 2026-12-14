package com.example.investsmart.settlement;

/** Arithmetic only: callers provide owned, same-lock reservation totals. */
public final class ReservedUnitCapacity {
    private ReservedUnitCapacity() {}
    public static boolean fits(long held, Long first, Long second, long protectedUnits, long requested) {
        if (held < 0 || first == null || first < 0 || second == null || second < 0
                || protectedUnits < 0 || requested <= 0) return false;
        long available = held;
        if (first > available) return false;
        available -= first;
        if (second > available) return false;
        available -= second;
        if (protectedUnits > available) return false;
        return available - protectedUnits >= requested;
    }
}
