package com.example.investsmart.trading;

import java.net.URI;
import java.nio.*;
import java.nio.charset.*;
import java.security.*;
import java.time.*;
import java.util.*;

/** Offline reviewed-data adapter, deliberately unregistered. CSV validation does not authenticate
 * its source or certify regular-session semantics. A trusted operator must review the whole file
 * before supplying it; neither HTTP users nor AI may install a schedule through this class. */
public final class ReviewedEquitySessionSchedule implements AfterMarketOrders.SessionWindows,AfterMarketExecution.Sessions {
    public record Day(LocalDate date,AfterMarketDispatchPolicy.Window window) {}
    private static final ZoneId INDIA=ZoneId.of("Asia/Kolkata");
    private final String exchange,source,version;
    private final List<Day> days;
    private final Clock clock;
    private ReviewedEquitySessionSchedule(String exchange,String source,String version,List<Day> days,Clock clock){
        this.exchange=exchange;this.source=source;this.version=version;this.days=List.copyOf(days);this.clock=Objects.requireNonNull(clock);
    }
    public String source(){return source;}
    public String version(){return version;}
    public List<Day> days(){return days;}
    public static ReviewedEquitySessionSchedule fromReviewedCsv(byte[] input,String exchange,String source,Clock clock){
        if(input==null||input.length==0||input.length>256*1024||!("NSE".equals(exchange)||"BSE".equals(exchange)))throw invalid();
        if(source==null||source.length()>500||source.chars().anyMatch(Character::isISOControl))throw invalid();
        try{var uri=URI.create(source);if(!"https".equals(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null||uri.getQuery()!=null||uri.getFragment()!=null)throw invalid();}
        catch(IllegalArgumentException malformed){throw invalid();}
        byte[] bytes=input.clone();String text;
        try{text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();}
        catch(CharacterCodingException malformed){throw invalid();}
        if(text.startsWith("\ufeff"))text=text.substring(1);
        String[] lines=text.split("\\R",-1);
        if(!lines[0].equals("date,state,open_utc,close_utc"))throw invalid();
        var days=new ArrayList<Day>();
        for(int i=1;i<lines.length;i++){
            if(i==lines.length-1&&lines[i].isEmpty())continue;
            try{
                var fields=lines[i].split(",",-1);if(fields.length!=4||!fields[0].matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")||days.size()>=366)throw invalid();
                var date=LocalDate.parse(fields[0]);AfterMarketDispatchPolicy.Window window;
                if(fields[1].equals("CLOSED")&&fields[2].isEmpty()&&fields[3].isEmpty())window=null;
                else if(fields[1].equals("OPEN")&&fields[2].endsWith("Z")&&fields[3].endsWith("Z")){
                    window=new AfterMarketDispatchPolicy.Window(Instant.parse(fields[2]),Instant.parse(fields[3]));
                    if(window.open().getNano()!=0||window.close().getNano()!=0||!date.equals(window.open().atZone(INDIA).toLocalDate())||!date.equals(window.close().atZone(INDIA).toLocalDate()))throw invalid();
                }else throw invalid();
                if(!days.isEmpty()&&!date.equals(days.getLast().date().plusDays(1)))throw invalid();
                days.add(new Day(date,window));
            }catch(RuntimeException malformed){throw invalid();}
        }
        if(days.isEmpty())throw invalid();
        try{
            var hash=MessageDigest.getInstance("SHA-256");hash.update((exchange+"\n"+source+"\n").getBytes(StandardCharsets.UTF_8));
            return new ReviewedEquitySessionSchedule(exchange,source,"amo-session-v1:"+HexFormat.of().formatHex(hash.digest(bytes)),days,clock);
        }catch(NoSuchAlgorithmException impossible){throw new IllegalStateException("SHA-256 unavailable.");}
    }
    @Override public Optional<AfterMarketOrders.Session> next(String requestedExchange){
        if(!exchange.equals(requestedExchange))return Optional.empty();
        var now=clock.instant();var today=now.atZone(INDIA).toLocalDate();
        if(today.isBefore(days.getFirst().date())||today.isAfter(days.getLast().date()))return Optional.empty();
        for(var day:days){
            if(day.date().isBefore(today)||day.window()==null)continue;
            var window=day.window();
            // During the covered regular session, use ordinary paper trading, not a next-day AMO.
            if(!now.isBefore(window.open())&&now.isBefore(window.close()))return Optional.empty();
            if(now.isBefore(window.open()))return Optional.of(new AfterMarketOrders.Session(exchange,version,window));
        }
        return Optional.empty();
    }
    @Override public Optional<AfterMarketOrders.Session> current(String requestedExchange,Instant now){
        if(!exchange.equals(requestedExchange)||now==null)return Optional.empty();
        var date=now.atZone(INDIA).toLocalDate();
        return days.stream().filter(day->day.date().equals(date)&&day.window()!=null&&!now.isBefore(day.window().open())&&now.isBefore(day.window().close()))
                .findFirst().map(day->new AfterMarketOrders.Session(exchange,version,day.window()));
    }
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("Invalid reviewed equity session schedule; values are not echoed.");}
}
