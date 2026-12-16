package com.example.investsmart.market;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import tools.jackson.core.*;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** Top-five provider response snapshot only. Neither generation nor receipt time is book freshness. */
final class PrivateFuturesDepth {
    private static final JsonMapper JSON=JsonMapper.builder(JsonFactory.builder()
        .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(16).maxStringLength(2048).maxNumberLength(64).build())
        .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
        .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS,DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();
    record Level(BigDecimal price,long quantity,Long orders){}
    record View(String instrumentKey,String status,Instant responseGeneratedAt,Instant receivedAt,
                Instant exchangeBookAt,boolean executable,List<Level> bids,List<Level> asks){}
    static View parse(byte[] bytes,String key,Instant now){
        if(!PrivateFuturesDisplay.validKey(key)||now==null||bytes==null||bytes.length==0||bytes.length>PrivateFuturesDisplay.MAX_BYTES)throw invalid();
        try{
            var root=JSON.readTree(bytes);var data=root.path("data");
            if(!"success".equals(root.path("status").asText())||!data.isObject()||data.size()!=1)throw invalid();
            var row=data.iterator().next();
            if(!key.equals(row.path("instrument_token").asText())||!row.path("timestamp").isString())throw invalid();
            var at=OffsetDateTime.parse(row.path("timestamp").asText()).toInstant();
            if(at.isAfter(now))throw invalid();
            if(at.isBefore(now.minusSeconds(60)))return new View(key,"STALE_PROVIDER_RESPONSE",at,now,null,false,List.of(),List.of());
            var depth=row.path("depth");
            var bids=levels(depth.path("buy"),true);var asks=levels(depth.path("sell"),false);
            if(bids.isEmpty()||asks.isEmpty()||bids.getFirst().price().compareTo(asks.getFirst().price())>=0)throw invalid();
            return new View(key,"BOOK_FRESHNESS_UNVERIFIED",at,now,null,false,bids,asks);
        }catch(Exception rejected){throw invalid();}
    }
    private static List<Level> levels(JsonNode rows,boolean bid){
        if(!rows.isArray()||rows.size()>5)throw invalid();
        var result=new ArrayList<Level>();BigDecimal previous=null;boolean padding=false;
        for(var row:rows){
            if(!row.isObject()||!row.path("price").isNumber()||!row.path("quantity").isNumber())throw invalid();
            var price=row.path("price").decimalValue();long quantity=row.path("quantity").decimalValue().longValueExact();
            var count=row.path("orders");Long orders=count.isMissingNode()||count.isNull()?null:count.isNumber()?count.decimalValue().longValueExact():null;
            if(!count.isMissingNode()&&!count.isNull()&&!count.isNumber())throw invalid();
            if(quantity<0||orders!=null&&orders<0||price.signum()<0||price.precision()>18||price.scale()>8||price.scale() < -8)throw invalid();
            if(price.signum()==0&&quantity==0&&(orders==null||orders==0)){padding=true;continue;}
            if(padding||quantity==0||price.signum()==0||orders!=null&&orders==0||
                previous!=null&&(bid?price.compareTo(previous)>=0:price.compareTo(previous)<=0))throw invalid();
            result.add(new Level(price,quantity,orders));previous=price;
        }
        return List.copyOf(result);
    }
    private static IllegalArgumentException invalid(){return new IllegalArgumentException("Futures depth snapshot unavailable.");}
}
