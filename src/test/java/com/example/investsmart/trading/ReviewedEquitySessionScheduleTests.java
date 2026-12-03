package com.example.investsmart.trading;

import java.nio.charset.StandardCharsets;
import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ReviewedEquitySessionScheduleTests {
    static final String SOURCE="https://example.invalid/synthetic-sessions.csv";
    static final String HEADER="date,state,open_utc,close_utc\n";
    static final String CSV=HEADER+"2026-11-28,CLOSED,,\n2026-11-29,OPEN,2026-11-29T04:00:00Z,2026-11-29T05:00:00Z\n2026-11-30,OPEN,2026-11-30T03:45:00Z,2026-11-30T10:00:00Z\n";
    ReviewedEquitySessionSchedule at(String instant){return parse(CSV,"NSE",SOURCE,instant);}
    ReviewedEquitySessionSchedule parse(String csv,String exchange,String source,String instant){return ReviewedEquitySessionSchedule.fromReviewedCsv(csv.getBytes(StandardCharsets.UTF_8),exchange,source,Clock.fixed(Instant.parse(instant),ZoneOffset.UTC));}
    @Test void explicitClosedDateCanLeadToSyntheticSpecialSundayWindow(){
        var schedule=at("2026-11-28T12:00:00Z");var next=schedule.next("NSE").orElseThrow();
        assertEquals(Instant.parse("2026-11-29T04:00:00Z"),next.window().open());assertEquals(schedule.version(),next.version());
        assertEquals("NSE",next.exchange());assertEquals(SOURCE,schedule.source());assertTrue(schedule.next("BSE").isEmpty());
        assertThrows(UnsupportedOperationException.class,()->schedule.days().clear());
    }
    @Test void regularSessionBoundariesDoNotQueueTomorrowWhileOpen(){
        assertEquals(Instant.parse("2026-11-29T04:00:00Z"),at("2026-11-29T03:59:59Z").next("NSE").orElseThrow().window().open());
        assertTrue(at("2026-11-29T04:00:00Z").next("NSE").isEmpty());assertTrue(at("2026-11-29T04:59:59Z").next("NSE").isEmpty());
        assertEquals(Instant.parse("2026-11-30T03:45:00Z"),at("2026-11-29T05:00:00Z").next("NSE").orElseThrow().window().open());
    }
    @Test void missingCurrentCoverageOrExhaustedFutureNeverGuesses(){
        for(String time:new String[]{"2026-11-27T12:00:00Z","2026-11-30T10:00:00Z","2026-12-01T04:00:00Z"})assertTrue(at(time).next("NSE").isEmpty());
        assertTrue(parse(HEADER+"2026-11-28,CLOSED,,\n","NSE",SOURCE,"2026-11-28T12:00:00Z").next("NSE").isEmpty());
    }
    @Test void gapsDuplicatesReorderingAndAmbiguousClosedRowsAreRejected(){
        for(String csv:new String[]{CSV.replace("2026-11-29,OPEN,2026-11-29T04:00:00Z,2026-11-29T05:00:00Z\n",""),HEADER+"2026-11-28,CLOSED,,\n2026-11-28,CLOSED,,\n",HEADER+"2026-11-29,CLOSED,,\n2026-11-28,CLOSED,,\n",CSV.replace("CLOSED,,","CLOSED,2026-11-28T04:00:00Z,"),HEADER,HEADER+"\n"})
            assertThrows(IllegalArgumentException.class,()->parse(csv,"NSE",SOURCE,"2026-11-28T12:00:00Z"));
    }
    @Test void timestampsMustBeWholeSecondSameIndianDayAndIncreasing(){
        for(String replacement:new String[]{"2026-11-29T04:00:00.001Z","2026-11-28T04:00:00Z","2026-11-29T05:00:00Z","2026-11-29T04:00:00+00:00"})assertThrows(IllegalArgumentException.class,()->parse(CSV.replace("2026-11-29T04:00:00Z",replacement),"NSE",SOURCE,"2026-11-28T12:00:00Z"));
    }
    @Test void invalidMetadataEncodingAndSizeAreRejectedWithoutEchoingValues(){
        for(String source:new String[]{"http://example.invalid/data","https://user:private@example.invalid/data",SOURCE+"?token=private",SOURCE+"#private"}){
            var error=assertThrows(IllegalArgumentException.class,()->parse(CSV,"NSE",source,"2026-11-28T12:00:00Z"));assertFalse(error.getMessage().contains("private"));
        }
        assertThrows(IllegalArgumentException.class,()->ReviewedEquitySessionSchedule.fromReviewedCsv(new byte[]{(byte)0xff},"NSE",SOURCE,Clock.systemUTC()));
        assertThrows(IllegalArgumentException.class,()->ReviewedEquitySessionSchedule.fromReviewedCsv(new byte[256*1024+1],"NSE",SOURCE,Clock.systemUTC()));
        assertThrows(IllegalArgumentException.class,()->parse(CSV,"NFO",SOURCE,"2026-11-28T12:00:00Z"));
    }
    @Test void versionBindsContentExchangeAndPublicSourceButNotClock(){
        var first=at("2026-11-28T12:00:00Z");assertEquals(first.version(),at("2026-11-29T03:00:00Z").version());
        assertNotEquals(first.version(),parse(CSV,"BSE",SOURCE,"2026-11-28T12:00:00Z").version());
        assertNotEquals(first.version(),parse(CSV,"NSE",SOURCE+".v2","2026-11-28T12:00:00Z").version());
        assertNotEquals(first.version(),parse(CSV.replace("T04:00:00Z","T04:01:00Z"),"NSE",SOURCE,"2026-11-28T12:00:00Z").version());
    }
    @Test void boundedCoverageAcceptsWindowsBomAndRejectsExcessiveDates(){
        assertEquals(at("2026-11-28T12:00:00Z").days(),parse("\ufeff"+CSV,"NSE",SOURCE,"2026-11-28T12:00:00Z").days());
        var csv=new StringBuilder(HEADER);var first=LocalDate.of(2024,1,1);
        for(int i=0;i<366;i++)csv.append(first.plusDays(i)).append(",CLOSED,,\n");
        assertEquals(366,parse(csv.toString(),"NSE",SOURCE,"2024-06-01T12:00:00Z").days().size());
        csv.append(first.plusDays(366)).append(",CLOSED,,\n");
        assertThrows(IllegalArgumentException.class,()->parse(csv.toString(),"NSE",SOURCE,"2024-06-01T12:00:00Z"));
    }
    @Test void currentSessionUsesOnlyExplicitCoveredWindow(){
        var schedule=at("2026-11-28T12:00:00Z");
        var open=schedule.days().stream().filter(day->day.window()!=null).findFirst().orElseThrow().window();
        assertTrue(schedule.current("NSE",open.open().minusSeconds(1)).isEmpty());
        assertEquals(schedule.version(),schedule.current("NSE",open.open()).orElseThrow().version());
        assertTrue(schedule.current("NSE",open.close()).isEmpty());assertTrue(schedule.current("BSE",open.open()).isEmpty());
    }
}
