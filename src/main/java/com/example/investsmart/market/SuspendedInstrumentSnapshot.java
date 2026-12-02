package com.example.investsmart.market;

import java.util.Set;

/** Complete provider-file observation. Observation time/freshness must be attached by the caller;
 * absence here is not independently proof that an instrument is eligible for an order. */
public record SuspendedInstrumentSnapshot(Set<String> instrumentKeys,String sourceSha256) {
    public SuspendedInstrumentSnapshot {instrumentKeys=Set.copyOf(instrumentKeys);}
}
