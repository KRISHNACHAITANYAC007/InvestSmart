package com.example.investsmart.investment;

import java.time.Instant;

/** Local observation-order guard, not exchange event provenance. */
final class IpoObservationOrder {
    private IpoObservationOrder() {}

    static boolean acceptable(boolean available, boolean stale, Instant incoming, Instant saved, Instant now) {
        return available && !stale && incoming != null && now != null
                && !incoming.isAfter(now) && (saved == null || !incoming.isBefore(saved));
    }
}
