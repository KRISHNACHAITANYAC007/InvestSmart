package com.example.investsmart.deployment;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CapacityContinuityTests {
    @Test void standbyAndClockReversalInvalidateTheBenchmark(){
        var gap=assertThrows(CapacityContinuity.InterruptedBenchmark.class,()->CapacityContinuity.check(1000,24_000,0));
        assertEquals(CapacityContinuity.Reason.WALL_GAP_EXCEEDED,gap.reason);
        assertEquals(23_000,gap.wallGapMillis);
        var reverse=assertThrows(CapacityContinuity.InterruptedBenchmark.class,()->CapacityContinuity.check(1000,999,0));
        assertEquals(CapacityContinuity.Reason.CLOCK_REVERSED,reverse.reason);
        assertEquals(-1,reverse.wallGapMillis);
    }
    @Test void schedulerCannotReplayAnInterruptedBacklog(){
        var lag=assertThrows(CapacityContinuity.InterruptedBenchmark.class,()->CapacityContinuity.check(1000,1001,2_000_000_001L));
        assertEquals(CapacityContinuity.Reason.SCHEDULER_LAG_EXCEEDED,lag.reason);
        assertEquals(1,lag.wallGapMillis);
        assertEquals(2_000_000_001L,lag.scheduleLagNanos);
        assertDoesNotThrow(()->CapacityContinuity.check(1000,1010,100_000_000L));
    }
    @Test void exactExistingBoundariesAndReasonPriorityRemainUnchanged(){
        assertDoesNotThrow(()->CapacityContinuity.check(1000,21_000,2_000_000_000L));
        var gap=assertThrows(CapacityContinuity.InterruptedBenchmark.class,()->CapacityContinuity.check(1000,21_001,2_000_000_001L));
        assertEquals(CapacityContinuity.Reason.WALL_GAP_EXCEEDED,gap.reason);
        var reverse=assertThrows(CapacityContinuity.InterruptedBenchmark.class,()->CapacityContinuity.check(1000,999,2_000_000_001L));
        assertEquals(CapacityContinuity.Reason.CLOCK_REVERSED,reverse.reason);
    }
}
