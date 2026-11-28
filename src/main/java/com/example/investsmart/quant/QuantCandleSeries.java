package com.example.investsmart.quant;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;

/** Offline research input only. Shape validation neither grants data rights nor certifies history. */
public record QuantCandleSeries(String instrumentKey,Duration interval,Instant asOf,List<Bar> bars) {
    public record Bar(Instant start,Instant end,BigDecimal open,BigDecimal high,BigDecimal low,BigDecimal close,BigDecimal volume) {
        public Bar {
            if(start==null||end==null||!start.isBefore(end))throw invalid();
            for(var price:new BigDecimal[]{open,high,low,close})if(!number(price)||price.signum()<=0)throw invalid();
            if(!number(volume)||volume.signum()<0||high.compareTo(low)<0||high.compareTo(open)<0||high.compareTo(close)<0||low.compareTo(open)>0||low.compareTo(close)>0)throw invalid();
        }
    }
    public QuantCandleSeries {
        if(instrumentKey==null||!instrumentKey.matches("[A-Za-z0-9_.|:-]{1,120}")||interval==null||interval.isNegative()||interval.isZero()||interval.getNano()!=0||interval.compareTo(Duration.ofDays(1))>0||asOf==null||bars==null||bars.isEmpty()||bars.size()>10000)throw invalid();
        if(bars.stream().anyMatch(Objects::isNull))throw invalid();
        bars=List.copyOf(bars);Bar previous=null;
        for(var bar:bars){
            if(bar==null||!Duration.between(bar.start(),bar.end()).equals(interval)||bar.end().isAfter(asOf)||previous!=null&&bar.start().isBefore(previous.end()))throw invalid();
            previous=bar;
        }
    }
    /** Noncontiguity is descriptive; exchange holidays/coverage cannot be inferred from elapsed time. */
    public int noncontiguousTransitions(){int count=0;for(int i=1;i<bars.size();i++)if(!bars.get(i-1).end().equals(bars.get(i).start()))count++;return count;}
    public boolean historicalCoverageCertified(){return false;}
    public String contentSha256(){
        try{
            var digest=MessageDigest.getInstance("SHA-256");
            add(digest,"quant-candles-v1");add(digest,instrumentKey);add(digest,interval.toString());add(digest,asOf.toString());
            for(var bar:bars){add(digest,bar.start().toString());add(digest,bar.end().toString());for(var value:new BigDecimal[]{bar.open(),bar.high(),bar.low(),bar.close(),bar.volume()})add(digest,value.stripTrailingZeros().toPlainString());}
            return HexFormat.of().formatHex(digest.digest());
        }catch(NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    private static void add(MessageDigest digest,String value){digest.update((value.length()+":"+value).getBytes(StandardCharsets.UTF_8));}
    private static boolean number(BigDecimal value){return value!=null&&value.precision()<=24&&value.scale()>=-12&&value.scale()<=12;}
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("Invalid or unsupported bounded research candle series.");}
}
