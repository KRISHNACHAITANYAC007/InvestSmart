package com.example.investsmart.market;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/** Offline display-only validation for a bounded regular-session equity book. No provider or execution path. */
public final class EquityDepthPolicy {
    public enum Status { AVAILABLE, UNAVAILABLE }
    public record Level(BigDecimal price,long quantity) {}
    /** The server adapter, not the browser, must verify permission, source and normal-session evidence. */
    public record Observation(String instrumentKey,Instant observedAt,List<Level> bids,List<Level> asks) {}
    public record Result(Status status,Instant observedAt,List<Level> bids,List<Level> asks) {
        public Result {bids=List.copyOf(bids);asks=List.copyOf(asks);}
    }
    private EquityDepthPolicy(){}
    public static Result validate(String expectedKey,boolean authorizedSource,boolean normalSession,Observation observation,Instant now){
        if(!authorizedSource||!normalSession||expectedKey==null||!expectedKey.matches("(NSE|BSE)_EQ\\|[A-Z0-9]{1,100}")||observation==null||!expectedKey.equals(observation.instrumentKey())||now==null||observation.observedAt()==null||observation.observedAt().isAfter(now)||!observation.observedAt().isAfter(now.minusSeconds(60)))return unavailable();
        // Conservative initial scope: both sides present, at most 20 distinct ordered levels per side.
        var bids=levels(observation.bids(),true);var asks=levels(observation.asks(),false);
        if(bids.isEmpty()||asks.isEmpty()||bids.getFirst().price().compareTo(asks.getFirst().price())>=0)return unavailable();
        return new Result(Status.AVAILABLE,observation.observedAt(),bids,asks);
    }
    private static List<Level> levels(List<Level> input,boolean descending){
        if(input==null||input.isEmpty()||input.size()>20)return List.of();
        var out=new ArrayList<Level>();BigDecimal previous=null;
        for(var level:input){
            if(level==null||level.price()==null||level.price().signum()<=0||level.price().scale()<0||level.price().scale()>2||level.price().compareTo(new BigDecimal("10000000"))>0||level.quantity()<=0)return List.of();
            var price=level.price().setScale(2);
            if(previous!=null&&(descending?previous.compareTo(price)<=0:previous.compareTo(price)>=0))return List.of();
            out.add(new Level(price,level.quantity()));previous=price;
        }
        return List.copyOf(out);
    }
    private static Result unavailable(){return new Result(Status.UNAVAILABLE,null,List.of(),List.of());}
}
