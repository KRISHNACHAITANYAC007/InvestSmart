package com.example.investsmart.quant;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Conservative knowledge-time view of one imported revision. Retrieval is the earliest evidenced
 * observation; a candle's end is not evidence of when its historical/revised value was published.
 * This class neither authenticates the caller's metadata nor authorizes a research run.
 */
public final class RetrievalOnlyResearchView {
    public static final String POLICY = "retrieval-only-availability-v1";
    public enum Status { NOT_YET_OBSERVED, OBSERVED_AT_RETRIEVAL }
    public enum AdjustmentBasis { UNKNOWN }

    public record View(Status status, Instant knowledgeCutoff, Instant firstObservedAt,
                       String snapshotSha256, String seriesSha256,
                       UpstoxResearchCandleImporter.Origin origin, List<QuantCandleSeries.Bar> bars) {
        public View {
            Objects.requireNonNull(status);
            Objects.requireNonNull(knowledgeCutoff);
            Objects.requireNonNull(firstObservedAt);
            Objects.requireNonNull(origin);
            if (snapshotSha256 == null || !snapshotSha256.matches("[a-f0-9]{64}")
                    || seriesSha256 == null || !seriesSha256.matches("[a-f0-9]{64}")
                    || bars == null || bars.size() > 10_000) throw invalid();
            bars = List.copyOf(bars);
            if (status == Status.NOT_YET_OBSERVED
                    ? !knowledgeCutoff.isBefore(firstObservedAt) || !bars.isEmpty()
                    : knowledgeCutoff.isBefore(firstObservedAt) || bars.isEmpty()) throw invalid();
            if (bars.stream().anyMatch(bar -> bar.end().isAfter(firstObservedAt))) throw invalid();
        }

        public String policyVersion() { return POLICY; }
        public AdjustmentBasis adjustmentBasis() { return AdjustmentBasis.UNKNOWN; }
        public boolean originalPublicationTimesVerified() { return false; }
        public boolean researchReady() { return false; }
        public List<String> limitations() {
            return List.of("RETRIEVAL_TIME_ONLY", "HISTORICAL_PUBLICATION_TIMES_UNKNOWN",
                    "REVISIONS_BEFORE_RETRIEVAL_UNKNOWN", "ADJUSTMENTS_UNKNOWN", "DATA_RIGHTS_UNVERIFIED",
                    "SOURCE_AUTHENTICITY_UNVERIFIED", "SESSION_CALENDAR_UNVERIFIED", "COVERAGE_UNCERTIFIED");
        }
    }

    private RetrievalOnlyResearchView() {}

    /** No bar is backdated to its close; even synthetic-origin labels cannot bypass this policy. */
    public static View at(UpstoxResearchCandleImporter.Snapshot snapshot, Instant knowledgeCutoff) {
        if (snapshot == null || knowledgeCutoff == null) throw invalid();
        boolean observed = !knowledgeCutoff.isBefore(snapshot.fetchedAt());
        return new View(observed ? Status.OBSERVED_AT_RETRIEVAL : Status.NOT_YET_OBSERVED,
                knowledgeCutoff, snapshot.fetchedAt(), snapshot.snapshotSha256(), snapshot.series().contentSha256(),
                snapshot.origin(), observed ? snapshot.series().bars() : List.of());
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Invalid or unsupported retrieval-only research view.");
    }
}
