package com.example.investsmart.quant;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/** Offline comparison with a caller-supplied schedule, never a calendar/rights certification. */
public final class ResearchSessionCoverage {
    public static final String POLICY = "explicit-session-whole-bars-v1";
    private static final int MAX_BARS = 10_000;

    public record Session(Instant open, Instant close) {
        public Session {
            if (open == null || close == null || !open.isBefore(close)
                    || open.getNano() != 0 || close.getNano() != 0
                    || Duration.between(open, close).compareTo(Duration.ofDays(1)) > 0) throw invalid();
        }
    }

    /** Version is descriptive only. No calendar URL is fetched and no dates/sessions are inferred. */
    public record Schedule(String instrumentKey, String version, Duration interval, List<Session> sessions) {
        public Schedule {
            if (instrumentKey == null || !instrumentKey.matches("[A-Za-z0-9_.|:-]{1,120}")
                    || version == null || !version.matches("[A-Za-z0-9_.:-]{1,120}")
                    || interval == null || interval.isNegative() || interval.isZero() || interval.getNano() != 0
                    || interval.compareTo(Duration.ofDays(1)) > 0 || sessions == null
                    || sessions.isEmpty() || sessions.size() > 1000 || sessions.stream().anyMatch(Objects::isNull)) throw invalid();
            sessions = List.copyOf(sessions);
            long count = 0;
            Instant previousClose = null;
            for (Session session : sessions) {
                long seconds = Duration.between(session.open(), session.close()).getSeconds();
                // Partial last bars need an explicit future policy; never silently round or trim them.
                if (seconds % interval.getSeconds() != 0
                        || previousClose != null && session.open().isBefore(previousClose)) throw invalid();
                count += seconds / interval.getSeconds();
                if (count > MAX_BARS) throw invalid();
                previousClose = session.close();
            }
        }

        public String contentSha256() {
            StringBuilder canonical = new StringBuilder(POLICY).append('\n').append(instrumentKey)
                    .append('\n').append(version).append('\n').append(interval).append('\n');
            for (Session session : sessions) canonical.append(session.open()).append('/').append(session.close()).append('\n');
            try {
                return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                        .digest(canonical.toString().getBytes(StandardCharsets.UTF_8)));
            } catch (NoSuchAlgorithmException impossible) {
                throw new IllegalStateException(impossible);
            }
        }
    }

    public enum Status { CALENDAR_UNAVAILABLE, MATCHES_SUPPLIED_SCHEDULE, DISCREPANCIES }
    public record Assessment(Status status, int expectedBarCount, List<Instant> missingStarts,
                             List<Instant> unexpectedStarts, String scheduleSha256, String seriesSha256) {
        public Assessment {
            missingStarts = List.copyOf(missingStarts);
            unexpectedStarts = List.copyOf(unexpectedStarts);
        }
        public boolean historicalCoverageCertified() { return false; }
        public boolean researchReady() { return false; }
    }

    private ResearchSessionCoverage() {}

    public static Assessment assess(QuantCandleSeries series, Schedule schedule) {
        if (series == null) throw invalid();
        if (schedule == null) return new Assessment(Status.CALENDAR_UNAVAILABLE, 0, List.of(), List.of(),
                null, series.contentSha256());
        if (!schedule.instrumentKey().equals(series.instrumentKey()) || !schedule.interval().equals(series.interval())
                || schedule.sessions().getLast().close().isAfter(series.asOf())) throw invalid();
        var missing = new ArrayList<Instant>();
        var unexpected = new ArrayList<Instant>();
        int actual = 0, expected = 0;
        // Merge two ordered bounded sequences; preserve actual bars instead of filling missing prices.
        for (Session session : schedule.sessions()) {
            for (Instant start = session.open(); start.isBefore(session.close()); start = start.plus(schedule.interval())) {
                expected++;
                while (actual < series.bars().size() && series.bars().get(actual).start().isBefore(start)) {
                    unexpected.add(series.bars().get(actual++).start());
                }
                if (actual < series.bars().size() && series.bars().get(actual).start().equals(start)) actual++;
                else missing.add(start);
            }
        }
        while (actual < series.bars().size()) unexpected.add(series.bars().get(actual++).start());
        return new Assessment(missing.isEmpty() && unexpected.isEmpty() ? Status.MATCHES_SUPPLIED_SCHEDULE : Status.DISCREPANCIES,
                expected, missing, unexpected, schedule.contentSha256(), series.contentSha256());
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Invalid or unsupported bounded research session schedule.");
    }
}
