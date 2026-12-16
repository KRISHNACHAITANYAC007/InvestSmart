package com.example.investsmart.market;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import tools.jackson.core.*;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** Provider display evidence only. Never used as an execution or margin authority. */
final class PrivateFuturesDisplay {
    static final int MAX_BYTES=256*1024;
    static final ZoneId INDIA=ZoneId.of("Asia/Kolkata");
    private static final JsonMapper JSON=JsonMapper.builder(JsonFactory.builder()
        .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(16).maxStringLength(2048).maxNumberLength(64).build())
        .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
        .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS,DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();
    record Quote(String instrumentKey,BigDecimal lastPrice,Instant lastTradeAt,Instant receivedAt,
                 BigDecimal openInterest,BigDecimal volume,BigDecimal netChange) {}
    record Candle(String timestamp,BigDecimal open,BigDecimal high,BigDecimal low,BigDecimal price,BigDecimal volume) {}
    static boolean validKey(String key){return key!=null&&key.matches("NSE_FO\\|[0-9]{1,15}");}
    static boolean validPeriod(String period){return "1D".equals(period)||"1M".equals(period);}
    private static JsonNode data(byte[] bytes){
        if(bytes==null||bytes.length==0||bytes.length>MAX_BYTES)throw invalid();
        var root=JSON.readTree(bytes);
        if(!"success".equals(root.path("status").asText()))throw invalid();
        return root.path("data");
    }
    static Quote quote(byte[] bytes,String key,Instant now){
        if(!validKey(key)||now==null)throw invalid();
        try{
            var data=data(bytes);if(!data.isObject()||data.size()!=1)throw invalid();
            var row=data.iterator().next();
            if(!key.equals(row.path("instrument_token").asText()))throw invalid();
            var time=row.path("last_trade_time");
            if(!time.isString()||!time.asText().matches("[1-9][0-9]{12}"))throw invalid();
            var traded=Instant.ofEpochMilli(Long.parseLong(time.asText()));
            if(traded.isAfter(now))throw invalid();
            return new Quote(key,number(row.path("last_price"),true),traded,now,
                optional(row.path("oi"),false),optional(row.path("volume"),false),optional(row.path("net_change"),true));
        }catch(Exception failure){throw invalid();}
    }
    static List<Candle> candles(byte[] bytes,String period,Instant now){
        if(!validPeriod(period)||now==null)throw invalid();
        try{
            var rows=data(bytes).path("candles");
            if(!rows.isArray()||rows.size()>400)throw invalid();
            var today=now.atZone(INDIA).toLocalDate();
            var earliest="1D".equals(period)?today:today.minusDays(30);
            var result=new TreeMap<Instant,Candle>();
            for(var row:rows){
                if(!row.isArray()||row.size()<6||row.size()>7||!row.path(0).isString())throw invalid();
                var timestamp=OffsetDateTime.parse(row.path(0).asText()).toInstant();
                var local=timestamp.atZone(INDIA).toLocalDateTime();
                if(timestamp.isAfter(now)||local.toLocalDate().isBefore(earliest)||local.toLocalDate().isAfter(today))throw invalid();
                // Completed daily candles only; current day's 5-minute candles are provider snapshots.
                if("1M".equals(period)&&local.toLocalDate().equals(today))continue;
                var open=number(row.path(1),true);var high=number(row.path(2),true);
                var low=number(row.path(3),true);var close=number(row.path(4),true);
                var volume=number(row.path(5),false);
                if(high.compareTo(open.max(close))<0||low.compareTo(open.min(close))>0||high.compareTo(low)<0)throw invalid();
                if(result.putIfAbsent(timestamp,new Candle(local.toString(),open,high,low,close,volume))!=null)throw invalid();
            }
            return List.copyOf(result.values());
        }catch(Exception failure){throw invalid();}
    }
    private static BigDecimal number(JsonNode node,boolean positive){
        if(!node.isNumber())throw invalid();var v=node.decimalValue();
        if(v.precision()>18||v.scale()>8||v.scale() < -8||(positive?v.signum()<=0:v.signum()<0))throw invalid();
        return v;
    }
    private static BigDecimal optional(JsonNode node,boolean signed){
        if(node.isMissingNode()||node.isNull())return null;
        if(!signed)return number(node,false);
        if(!node.isNumber())throw invalid();var v=node.decimalValue();
        if(v.precision()>18||v.scale()>8||v.scale() < -8)throw invalid();return v;
    }
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("Futures display data unavailable or inconsistent.");}
}
