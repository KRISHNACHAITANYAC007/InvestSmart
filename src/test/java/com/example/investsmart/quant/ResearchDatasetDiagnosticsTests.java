package com.example.investsmart.quant;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import static com.example.investsmart.quant.ResearchDatasetDiagnostics.*;
import static org.junit.jupiter.api.Assertions.*;

class ResearchDatasetDiagnosticsTests {
    private final Instant start=Instant.parse("2026-11-25T03:45:00Z");
    private final Instant fetched=start.plusSeconds(3600);
    private UpstoxResearchCandleImporter.Snapshot snapshot(long... offsets) {
        var bars=java.util.Arrays.stream(offsets).mapToObj(offset->new QuantCandleSeries.Bar(start.plusSeconds(offset),
                start.plusSeconds(offset+60),BigDecimal.TEN,BigDecimal.TEN,BigDecimal.TEN,BigDecimal.TEN,BigDecimal.ZERO)).toList();
        return new UpstoxResearchCandleImporter.Snapshot(new QuantCandleSeries("SYNTHETIC",Duration.ofMinutes(1),fetched,bars),
                fetched,UpstoxResearchCandleImporter.Origin.SYNTHETIC_FIXTURE,"b".repeat(64));
    }
    private ResearchSessionCoverage.Schedule schedule(long seconds) {
        return new ResearchSessionCoverage.Schedule("SYNTHETIC","fixture-v1",Duration.ofMinutes(1),
                List.of(new ResearchSessionCoverage.Session(start,start.plusSeconds(seconds))));
    }

    @Test void completeSuppliedGridStillPreservesEveryUnverifiedResearchDependency() {
        var data=snapshot(0,60);var report=assess(data,schedule(120),fetched);
        assertEquals(2,report.suppliedBarCount());assertEquals(2,report.visibleBarCount());assertEquals(2,report.expectedBarCount());
        assertEquals(ResearchSessionCoverage.Status.MATCHES_SUPPLIED_SCHEDULE,report.sessionStatus());
        assertEquals(List.of(Reason.DATA_RIGHTS_UNVERIFIED,Reason.SOURCE_AUTHENTICITY_UNVERIFIED,
                Reason.SESSION_AUTHORITY_UNVERIFIED,Reason.ADJUSTMENTS_UNKNOWN,Reason.ORIGINAL_PUBLICATION_TIMES_UNKNOWN,
                Reason.REVISION_HISTORY_UNKNOWN,Reason.HISTORICAL_COVERAGE_UNCERTIFIED),report.reasons());
        assertFalse(report.researchReady());assertEquals(data.snapshotSha256(),report.snapshotSha256());
    }

    @Test void missingCalendarIsUnknownExpectedCountNotVerifiedZeroOrNoGaps() {
        var report=assess(snapshot(0),null,fetched);
        assertNull(report.expectedBarCount());assertNull(report.scheduleSha256());
        assertEquals(ResearchSessionCoverage.Status.CALENDAR_UNAVAILABLE,report.sessionStatus());
        assertTrue(report.reasons().contains(Reason.SESSION_SCHEDULE_MISSING));assertFalse(report.researchReady());
    }

    @Test void reportsAllDefectsWithoutReplacingPricesOrHidingBehindOneFailure() {
        var report=assess(snapshot(-60,60,180),schedule(180),fetched.minusNanos(1));
        assertEquals(0,report.visibleBarCount());assertEquals(3,report.suppliedBarCount());
        assertEquals(List.of(start,start.plusSeconds(120)),report.missingStarts());
        assertEquals(List.of(start.minusSeconds(60),start.plusSeconds(180)),report.unexpectedStarts());
        assertTrue(report.reasons().containsAll(List.of(Reason.NOT_OBSERVED_AT_CUTOFF,Reason.MISSING_EXPECTED_BARS,Reason.UNEXPECTED_BARS)));
        assertFalse(report.researchReady());
    }

    @Test void deterministicImmutableReportsBindTheActualSnapshotAndSchedule() {
        var data=snapshot(0);var schedule=schedule(120);var report=assess(data,schedule,fetched);
        assertEquals(report,assess(data,schedule,fetched));assertEquals(schedule.contentSha256(),report.scheduleSha256());
        assertNotEquals(report.scheduleSha256(),assess(data,schedule(180),fetched).scheduleSha256());
        assertThrows(UnsupportedOperationException.class,()->report.reasons().clear());
        assertThrows(UnsupportedOperationException.class,()->report.missingStarts().clear());
        assertThrows(IllegalArgumentException.class,()->assess(null,null,fetched));
        assertThrows(IllegalArgumentException.class,()->assess(data,null,null));
    }
}
