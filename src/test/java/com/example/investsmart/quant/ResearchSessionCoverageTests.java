package com.example.investsmart.quant;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.example.investsmart.quant.ResearchSessionCoverage.*;
import static org.junit.jupiter.api.Assertions.*;

class ResearchSessionCoverageTests {
    private final Instant open = Instant.parse("2026-11-25T03:45:00Z");
    private final Duration minute = Duration.ofMinutes(1);
    private Session session(long from, long to) { return new Session(open.plusSeconds(from), open.plusSeconds(to)); }
    private Schedule schedule(List<Session> sessions) { return new Schedule("SYNTHETIC", "fixture-v1", minute, sessions); }
    private QuantCandleSeries series(long... starts) {
        var bars = new ArrayList<QuantCandleSeries.Bar>();
        for (long start : starts) bars.add(new QuantCandleSeries.Bar(open.plusSeconds(start),open.plusSeconds(start+60),
                BigDecimal.TEN,BigDecimal.TEN,BigDecimal.TEN,BigDecimal.TEN,BigDecimal.ZERO));
        return new QuantCandleSeries("SYNTHETIC",minute,open.plusSeconds(7*86400),bars);
    }

    @Test void absentCalendarIsUnavailableEvenForContiguousBars() {
        var result=assess(series(0,60),null);
        assertEquals(Status.CALENDAR_UNAVAILABLE,result.status());
        assertNull(result.scheduleSha256());
        assertFalse(result.historicalCoverageCertified());assertFalse(result.researchReady());
    }

    @Test void explicitClosureIsNotInventedMissingDataAndDoesNotCertifyCalendar() {
        var result=assess(series(0,60,86400,86460),schedule(List.of(session(0,120),session(86400,86520))));
        assertEquals(Status.MATCHES_SUPPLIED_SCHEDULE,result.status());
        assertEquals(4,result.expectedBarCount());
        assertEquals(List.of(),result.missingStarts());assertEquals(List.of(),result.unexpectedStarts());
        assertFalse(result.historicalCoverageCertified());assertFalse(result.researchReady());
    }

    @Test void independentlyIdentifiesLeadingInteriorTrailingMissingBarsAndUnexpectedRows() {
        var result=assess(series(-60,60,180,300),schedule(List.of(session(0,300))));
        assertEquals(Status.DISCREPANCIES,result.status());assertEquals(5,result.expectedBarCount());
        assertEquals(List.of(open,open.plusSeconds(120),open.plusSeconds(240)),result.missingStarts());
        assertEquals(List.of(open.minusSeconds(60),open.plusSeconds(300)),result.unexpectedStarts());
    }

    @Test void gridAlignmentIsExplicitAndShiftedBarsCannotMasqueradeAsComplete() {
        var result=assess(series(30,90),schedule(List.of(session(0,120))));
        assertEquals(List.of(open,open.plusSeconds(60)),result.missingStarts());
        assertEquals(List.of(open.plusSeconds(30),open.plusSeconds(90)),result.unexpectedStarts());
        assertEquals(Status.DISCREPANCIES,result.status());
    }

    @Test void rejectsAmbiguousSchedulesWithoutSortingTrimmingOrGuessingPartialBars() {
        for(var sessions:List.of(List.of(session(0,120),session(60,180)),List.of(session(120,180),session(0,60)),
                List.of(session(0,61)),List.of(session(0,60),session(0,60)))) {
            assertThrows(IllegalArgumentException.class,()->schedule(sessions));
        }
        assertThrows(IllegalArgumentException.class,()->new Session(open,open));
        assertThrows(IllegalArgumentException.class,()->new Session(open,open.plusSeconds(86401)));
        assertThrows(IllegalArgumentException.class,()->new Session(open.plusNanos(1),open.plusSeconds(60)));
        assertThrows(IllegalArgumentException.class,()->schedule(List.of()));
    }

    @Test void mismatchedIdentityIntervalAndUnclosedScheduleFail() {
        var data=series(0);
        assertThrows(IllegalArgumentException.class,()->assess(data,new Schedule("OTHER","v1",minute,List.of(session(0,60)))));
        assertThrows(IllegalArgumentException.class,()->assess(data,new Schedule("SYNTHETIC","v1",Duration.ofSeconds(30),List.of(session(0,60)))));
        assertThrows(IllegalArgumentException.class,()->assess(data,schedule(List.of(session(7*86400,7*86400+60)))));
        assertThrows(IllegalArgumentException.class,()->assess(null,null));
    }

    @Test void immutableBoundedInputsAndResultsHaveVersionedFingerprints() {
        var input=new ArrayList<>(List.of(session(0,120)));var schedule=schedule(input);input.clear();
        assertEquals(1,schedule.sessions().size());assertThrows(UnsupportedOperationException.class,()->schedule.sessions().clear());
        var result=assess(series(0),schedule);
        assertThrows(UnsupportedOperationException.class,()->result.missingStarts().clear());
        assertEquals(schedule.contentSha256(),schedule(List.of(session(0,120))).contentSha256());
        assertNotEquals(schedule.contentSha256(),new Schedule("SYNTHETIC","fixture-v2",minute,schedule.sessions()).contentSha256());
        assertNotEquals(schedule.contentSha256(),schedule(List.of(session(0,180))).contentSha256());
        assertThrows(IllegalArgumentException.class,()->schedule(Collections.nCopies(1001,session(0,60))));
        assertThrows(IllegalArgumentException.class,()->new Schedule("SYNTHETIC","v1",Duration.ofSeconds(1),List.of(session(0,10001))));
        assertThrows(IllegalArgumentException.class,()->new Schedule("SYNTHETIC","v1",Duration.ZERO,List.of(session(0,60))));
    }

    @Test void exactTenThousandBarLimitWorksWithoutTreatingUnexpectedRowsAsPricesToFill() {
        var bounded=new Schedule("SYNTHETIC","limit-v1",Duration.ofSeconds(1),List.of(session(0,10000)));
        var data=new QuantCandleSeries("SYNTHETIC",Duration.ofSeconds(1),open.plusSeconds(10000),List.of(
                new QuantCandleSeries.Bar(open,open.plusSeconds(1),BigDecimal.ONE,BigDecimal.ONE,BigDecimal.ONE,BigDecimal.ONE,BigDecimal.ZERO)));
        var result=assess(data,bounded);
        assertEquals(10000,result.expectedBarCount());assertEquals(9999,result.missingStarts().size());
        assertEquals(1,data.bars().size());
    }
}
