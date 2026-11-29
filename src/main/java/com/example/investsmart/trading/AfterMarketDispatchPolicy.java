package com.example.investsmart.trading;

import java.time.Duration;
import java.time.Instant;

/** Pure dispatch decisions only; never changes an order, reserves/releases funds or authorizes a fill. */
public final class AfterMarketDispatchPolicy {
    public static final String VERSION = "amo-reviewed-window-fresh60-future5-v1";
    public enum State { QUEUED, CANCELLED, FILLED, REJECTED, EXPIRED }
    public enum LiveSession { UNKNOWN, CLOSED, OPEN }
    public enum Decision {
        TERMINAL_NO_ACTION, WAIT_REVIEWED_WINDOW, WAIT_SCHEDULED_OPEN, WAIT_LIVE_STATUS,
        WAIT_MARKET_OPEN, WAIT_FRESH_QUOTE, REVALIDATE_UNDER_USER_LOCK, EXPIRE_UNDER_USER_LOCK
    }
    /** Window must come from a trusted reviewed adapter at integration time, not user/model arguments. */
    public record Window(Instant open, Instant close) {
        public Window {
            if (open == null || close == null || !open.isBefore(close)
                    || Duration.between(open,close).compareTo(Duration.ofDays(1)) > 0) {
                throw new IllegalArgumentException("Invalid bounded after-market session window.");
            }
        }
    }
    private AfterMarketDispatchPolicy() {}

    public static Decision decide(State state, Instant now, Window window, LiveSession liveSession, Instant quoteAt) {
        if (state == null || now == null || liveSession == null) {
            throw new IllegalArgumentException("State, time and explicit live-session status are required.");
        }
        if (state != State.QUEUED) return Decision.TERMINAL_NO_ACTION;
        if (window == null) return Decision.WAIT_REVIEWED_WINDOW;
        if (now.isBefore(window.open())) return Decision.WAIT_SCHEDULED_OPEN;
        if (!now.isBefore(window.close())) return Decision.EXPIRE_UNDER_USER_LOCK;
        if (liveSession == LiveSession.UNKNOWN) return Decision.WAIT_LIVE_STATUS;
        if (liveSession == LiveSession.CLOSED) return Decision.WAIT_MARKET_OPEN;
        if (quoteAt == null || quoteAt.isBefore(now.minusSeconds(60)) || quoteAt.isAfter(now.plusSeconds(5))) {
            return Decision.WAIT_FRESH_QUOTE;
        }
        return Decision.REVALIDATE_UNDER_USER_LOCK;
    }
}
