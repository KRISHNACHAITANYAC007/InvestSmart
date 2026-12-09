package com.example.investsmart.deployment;

/** Test-only guard: interrupted benchmarks must not replay a backlog as a burst. */
final class CapacityContinuity {
    private CapacityContinuity() {}
    enum Reason { CLOCK_REVERSED, WALL_GAP_EXCEEDED, SCHEDULER_LAG_EXCEEDED }
    static void check(long previousWallMillis,long wallMillis,long scheduleLagNanos) {
        long wallGapMillis=wallMillis-previousWallMillis;
        if(wallMillis<previousWallMillis)
            throw new InterruptedBenchmark(Reason.CLOCK_REVERSED,wallGapMillis,scheduleLagNanos);
        if(wallGapMillis>20_000)
            throw new InterruptedBenchmark(Reason.WALL_GAP_EXCEEDED,wallGapMillis,scheduleLagNanos);
        if(scheduleLagNanos>2_000_000_000L)
            throw new InterruptedBenchmark(Reason.SCHEDULER_LAG_EXCEEDED,wallGapMillis,scheduleLagNanos);
    }
    static final class InterruptedBenchmark extends IllegalStateException {
        final Reason reason;
        final long wallGapMillis,scheduleLagNanos;
        InterruptedBenchmark(Reason reason,long wallGapMillis,long scheduleLagNanos){
            super("Benchmark interrupted or load generator unable to maintain schedule; no capacity acceptance.");
            this.reason=reason;this.wallGapMillis=wallGapMillis;this.scheduleLagNanos=scheduleLagNanos;
        }
    }
}
