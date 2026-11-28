package com.example.investsmart.quant;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** One reproducible offline report; supplied metadata never becomes a permission grant. */
public final class ResearchDatasetDiagnostics {
    public static final String POLICY = "research-dataset-diagnostics-v1";
    public enum Reason {
        NOT_OBSERVED_AT_CUTOFF, SESSION_SCHEDULE_MISSING, MISSING_EXPECTED_BARS, UNEXPECTED_BARS,
        DATA_RIGHTS_UNVERIFIED, SOURCE_AUTHENTICITY_UNVERIFIED, SESSION_AUTHORITY_UNVERIFIED,
        ADJUSTMENTS_UNKNOWN, ORIGINAL_PUBLICATION_TIMES_UNKNOWN, REVISION_HISTORY_UNKNOWN,
        HISTORICAL_COVERAGE_UNCERTIFIED
    }

    public record Report(String policyVersion, String snapshotSha256, String seriesSha256,
                         String scheduleSha256, Instant knowledgeCutoff, Instant firstObservedAt,
                         RetrievalOnlyResearchView.Status observationStatus,
                         ResearchSessionCoverage.Status sessionStatus, int suppliedBarCount,
                         int visibleBarCount, Integer expectedBarCount, List<Instant> missingStarts,
                         List<Instant> unexpectedStarts, List<Reason> reasons) {
        public Report {
            missingStarts = List.copyOf(missingStarts);
            unexpectedStarts = List.copyOf(unexpectedStarts);
            reasons = List.copyOf(reasons);
        }
        public boolean researchReady() { return false; }
    }

    private ResearchDatasetDiagnostics() {}

    public static Report assess(UpstoxResearchCandleImporter.Snapshot snapshot,
                                ResearchSessionCoverage.Schedule schedule, Instant knowledgeCutoff) {
        if (snapshot == null || knowledgeCutoff == null) {
            throw new IllegalArgumentException("A snapshot and knowledge cutoff are required.");
        }
        // Recompute from immutable inputs; never accept a caller's pre-made assessment/approval.
        var observed = RetrievalOnlyResearchView.at(snapshot, knowledgeCutoff);
        var coverage = ResearchSessionCoverage.assess(snapshot.series(), schedule);
        var reasons = new ArrayList<Reason>();
        if (observed.status() == RetrievalOnlyResearchView.Status.NOT_YET_OBSERVED) reasons.add(Reason.NOT_OBSERVED_AT_CUTOFF);
        if (coverage.status() == ResearchSessionCoverage.Status.CALENDAR_UNAVAILABLE) reasons.add(Reason.SESSION_SCHEDULE_MISSING);
        if (!coverage.missingStarts().isEmpty()) reasons.add(Reason.MISSING_EXPECTED_BARS);
        if (!coverage.unexpectedStarts().isEmpty()) reasons.add(Reason.UNEXPECTED_BARS);
        reasons.addAll(List.of(Reason.DATA_RIGHTS_UNVERIFIED, Reason.SOURCE_AUTHENTICITY_UNVERIFIED,
                Reason.SESSION_AUTHORITY_UNVERIFIED, Reason.ADJUSTMENTS_UNKNOWN,
                Reason.ORIGINAL_PUBLICATION_TIMES_UNKNOWN, Reason.REVISION_HISTORY_UNKNOWN,
                Reason.HISTORICAL_COVERAGE_UNCERTIFIED));
        return new Report(POLICY, observed.snapshotSha256(), observed.seriesSha256(), coverage.scheduleSha256(),
                knowledgeCutoff, observed.firstObservedAt(), observed.status(), coverage.status(), snapshot.series().bars().size(),
                observed.bars().size(), schedule == null ? null : coverage.expectedBarCount(),
                coverage.missingStarts(), coverage.unexpectedStarts(), reasons);
    }
}
