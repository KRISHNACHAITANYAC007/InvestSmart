package com.example.investsmart.trading;

import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ReviewedEquitySessionFilesTests {
    static final String CSV="date,state,open_utc,close_utc\n2026-11-29,CLOSED,,\n2026-11-30,OPEN,2026-11-30T03:45:00Z,2026-11-30T10:00:00Z\n";
    static final String SOURCE="https://example.invalid/synthetic-sessions.csv";
    static final Clock CLOCK=Clock.fixed(Instant.parse("2026-11-29T05:00:00Z"),ZoneOffset.UTC);
    @TempDir Path directory;
    Path file(String name,String text)throws Exception{return Files.writeString(directory.resolve(name),text);}
    ReviewedEquitySessionFiles.ReviewedFile descriptor(Path path,String exchange){
        var validated=ReviewedEquitySessionFiles.validateFile(path,exchange,SOURCE,CLOCK);
        return new ReviewedEquitySessionFiles.ReviewedFile(exchange,path,SOURCE,validated.version(),true);
    }
    @Test void emptyConfigurationDoesNotInventSessions(){
        var files=ReviewedEquitySessionFiles.load(List.of(),CLOCK);assertTrue(files.next("NSE").isEmpty());assertTrue(files.next("BSE").isEmpty());assertTrue(files.next(null).isEmpty());
    }
    @Test void pinnedFilesLoadBothExchangesAndSnapshotDoesNotHotReload()throws Exception{
        var nse=file("nse.csv",CSV);var bse=file("bse.csv",CSV);var descriptors=new ArrayList<>(List.of(descriptor(nse,"NSE"),descriptor(bse,"BSE")));
        var loaded=ReviewedEquitySessionFiles.load(descriptors,CLOCK);var original=loaded.next("NSE").orElseThrow();
        assertEquals("BSE",loaded.next("BSE").orElseThrow().exchange());assertNotEquals(original.version(),loaded.next("BSE").orElseThrow().version());
        descriptors.clear();Files.writeString(nse,"invalid");Files.delete(bse);
        assertEquals(original,loaded.next("NSE").orElseThrow());assertTrue(loaded.next("BSE").isPresent());assertTrue(loaded.next("NFO").isEmpty());
    }
    @Test void changedFileOrSourceCannotReuseReviewPin()throws Exception{
        var path=file("reviewed.csv",CSV);var original=descriptor(path,"NSE");
        var changedSource=new ReviewedEquitySessionFiles.ReviewedFile("NSE",path,SOURCE+".v2",original.expectedVersion(),true);
        assertThrows(IllegalArgumentException.class,()->ReviewedEquitySessionFiles.load(List.of(changedSource),CLOCK));
        Files.writeString(path,CSV.replace("T03:45:00Z","T03:46:00Z"));
        assertThrows(IllegalArgumentException.class,()->ReviewedEquitySessionFiles.load(List.of(original),CLOCK));
    }
    @Test void missingReviewDuplicateExchangeAndMalformedPinFailBeforeFileLoad()throws Exception{
        var path=file("reviewed.csv",CSV);var valid=descriptor(path,"NSE");Files.delete(path);
        var unreviewed=new ReviewedEquitySessionFiles.ReviewedFile("NSE",path,SOURCE,valid.expectedVersion(),false);
        var badPin=new ReviewedEquitySessionFiles.ReviewedFile("NSE",path,SOURCE,"bad",true);
        assertThrows(IllegalArgumentException.class,()->ReviewedEquitySessionFiles.load(List.of(unreviewed),CLOCK));
        assertThrows(IllegalArgumentException.class,()->ReviewedEquitySessionFiles.load(List.of(badPin),CLOCK));
        assertThrows(IllegalArgumentException.class,()->ReviewedEquitySessionFiles.load(List.of(valid,valid),CLOCK));
        assertThrows(IllegalArgumentException.class,()->ReviewedEquitySessionFiles.load(List.of(valid,valid,valid),CLOCK));
    }
    @Test void invalidSecondFileNeverPublishesPartialReplacement()throws Exception{
        var nse=file("nse.csv",CSV);var bse=file("bse.csv",CSV);var first=descriptor(nse,"NSE");var second=descriptor(bse,"BSE");
        var original=ReviewedEquitySessionFiles.load(List.of(first,second),CLOCK);var before=original.next("NSE");
        Files.writeString(bse,"bad");assertThrows(IllegalArgumentException.class,()->ReviewedEquitySessionFiles.load(List.of(first,second),CLOCK));
        assertEquals(before,original.next("NSE"));assertTrue(original.next("BSE").isPresent());
    }
    @Test void missingDirectoryOrOversizedFileIsUnavailableWithoutPathDisclosure()throws Exception{
        for(Path path:List.of(directory,directory.resolve("private-missing.csv"),Files.write(directory.resolve("private-large.csv"),new byte[256*1024+1]))){
            var failure=assertThrows(IllegalArgumentException.class,()->ReviewedEquitySessionFiles.validateFile(path,"NSE",SOURCE,CLOCK));
            assertFalse(failure.getMessage().contains(directory.toString()));assertFalse(failure.getMessage().contains(path.getFileName().toString()));
        }
    }
    @Test void expiredCoverageStaysUnavailableAfterValidPinnedLoad()throws Exception{
        var path=file("reviewed.csv",CSV);var loaded=ReviewedEquitySessionFiles.load(List.of(descriptor(path,"NSE")),Clock.fixed(Instant.parse("2026-12-01T05:00:00Z"),ZoneOffset.UTC));
        assertTrue(loaded.next("NSE").isEmpty());
    }
}
