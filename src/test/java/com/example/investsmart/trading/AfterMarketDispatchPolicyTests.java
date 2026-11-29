package com.example.investsmart.trading;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import static com.example.investsmart.trading.AfterMarketDispatchPolicy.*;
import static org.junit.jupiter.api.Assertions.*;

class AfterMarketDispatchPolicyTests {
    final Instant open=Instant.parse("2026-11-30T03:45:00Z");
    final Window window=new Window(open,open.plusSeconds(3600));
    @Test void terminalOrdersNeverReenterDispatchEvenWithMissingData() {
        for(var state:State.values())if(state!=State.QUEUED)
            assertEquals(Decision.TERMINAL_NO_ACTION,decide(state,open,null,LiveSession.UNKNOWN,null));
    }
    @Test void missingCalendarDoesNotGuessWeekdaysOrOpeningTimes() {
        assertEquals(Decision.WAIT_REVIEWED_WINDOW,decide(State.QUEUED,open,null,LiveSession.OPEN,open));
        assertEquals(Decision.WAIT_SCHEDULED_OPEN,decide(State.QUEUED,open.minusNanos(1),window,LiveSession.OPEN,open));
    }
    @Test void suppliedWindowIsHalfOpenAndExpiryStillNeedsTransactionRecheck() {
        assertEquals(Decision.REVALIDATE_UNDER_USER_LOCK,decide(State.QUEUED,open,window,LiveSession.OPEN,open));
        assertEquals(Decision.EXPIRE_UNDER_USER_LOCK,decide(State.QUEUED,window.close(),window,LiveSession.OPEN,window.close()));
        assertEquals(Decision.EXPIRE_UNDER_USER_LOCK,decide(State.QUEUED,window.close().plusSeconds(1),window,LiveSession.UNKNOWN,null));
    }
    @Test void liveMarketConfirmationCannotBeReplacedByCalendarAlone() {
        assertEquals(Decision.WAIT_LIVE_STATUS,decide(State.QUEUED,open,window,LiveSession.UNKNOWN,open));
        assertEquals(Decision.WAIT_MARKET_OPEN,decide(State.QUEUED,open,window,LiveSession.CLOSED,open));
    }
    @Test void freshnessBoundariesMatchExistingExecutionConventionAndFailUnavailable() {
        for(Instant quote:new Instant[]{null,open.minusSeconds(60).minusNanos(1),open.plusSeconds(5).plusNanos(1)})
            assertEquals(Decision.WAIT_FRESH_QUOTE,decide(State.QUEUED,open,window,LiveSession.OPEN,quote));
        for(Instant quote:new Instant[]{open.minusSeconds(60),open,open.plusSeconds(5)})
            assertEquals(Decision.REVALIDATE_UNDER_USER_LOCK,decide(State.QUEUED,open,window,LiveSession.OPEN,quote));
    }
    @Test void invalidInputsAndWindowsFailInsteadOfBecomingEligible() {
        assertThrows(IllegalArgumentException.class,()->new Window(open,open));
        assertThrows(IllegalArgumentException.class,()->new Window(open,open.plusSeconds(86401)));
        assertThrows(IllegalArgumentException.class,()->decide(null,open,window,LiveSession.OPEN,open));
        assertThrows(IllegalArgumentException.class,()->decide(State.QUEUED,null,window,LiveSession.OPEN,open));
        assertThrows(IllegalArgumentException.class,()->decide(State.QUEUED,open,window,null,open));
    }
}
