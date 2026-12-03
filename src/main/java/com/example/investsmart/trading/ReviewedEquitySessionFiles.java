package com.example.investsmart.trading;

import java.io.IOException;
import java.nio.file.*;
import java.time.Clock;
import java.util.*;

/** Trusted server configuration boundary only; no bean, remote fetch, watcher or public upload API.
 * Pinning detects changes since operator review. It does not authenticate a market-data source.
 * A complete immutable snapshot is published only after every configured file has passed. */
public final class ReviewedEquitySessionFiles implements AfterMarketOrders.SessionWindows,AfterMarketExecution.Sessions {
    public record ReviewedFile(String exchange,Path path,String source,String expectedVersion,boolean reviewed) {}
    private final Map<String,ReviewedEquitySessionSchedule> schedules;
    private ReviewedEquitySessionFiles(Map<String,ReviewedEquitySessionSchedule> schedules){this.schedules=Map.copyOf(schedules);}
    public static ReviewedEquitySessionFiles load(List<ReviewedFile> files,Clock clock){
        Objects.requireNonNull(clock);
        if(files==null||files.size()>2)throw invalid();
        var descriptors=new ArrayList<>(files);var exchanges=new HashSet<String>();
        for(var file:descriptors){
            if(file==null||!("NSE".equals(file.exchange())||"BSE".equals(file.exchange()))||!exchanges.add(file.exchange())
                ||file.path()==null||!file.reviewed()||file.expectedVersion()==null||!file.expectedVersion().matches("amo-session-v1:[0-9a-f]{64}"))throw invalid();
        }
        var loaded=new HashMap<String,ReviewedEquitySessionSchedule>();
        for(var file:descriptors){
            var schedule=validateFile(file.path(),file.exchange(),file.source(),clock);
            if(!schedule.version().equals(file.expectedVersion()))throw invalid();
            loaded.put(file.exchange(),schedule);
        }
        return new ReviewedEquitySessionFiles(loaded);
    }
    /** Offline shape/hash validation only; deliberately does not claim review or installation. */
    public static ReviewedEquitySessionSchedule validateFile(Path path,String exchange,String source,Clock clock){
        if(path==null)throw invalid();
        try{
            if(!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS))throw invalid();
            byte[] bytes;
            try(var input=Files.newInputStream(path,StandardOpenOption.READ,LinkOption.NOFOLLOW_LINKS)){bytes=input.readNBytes(256*1024+1);}
            return ReviewedEquitySessionSchedule.fromReviewedCsv(bytes,exchange,source,clock);
        }catch(IOException|SecurityException|UnsupportedOperationException failure){throw invalid();}
    }
    @Override public Optional<AfterMarketOrders.Session> next(String exchange){
        if(exchange==null)return Optional.empty();
        var schedule=schedules.get(exchange);return schedule==null?Optional.empty():schedule.next(exchange);
    }
    @Override public Optional<AfterMarketOrders.Session> current(String exchange,java.time.Instant now){
        if(exchange==null)return Optional.empty();var schedule=schedules.get(exchange);return schedule==null?Optional.empty():schedule.current(exchange,now);
    }
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("Reviewed session files unavailable or changed; inspect trusted configuration privately.");}
}
