package com.example.investsmart.market;

import java.time.Instant;
import java.util.Optional;
import tools.jackson.core.*;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** V3 full market quote: exact instrument_token, last_price and last_trade_time in epoch milliseconds. */
final class UpstoxEquityLastTradeParser {
    static final int MAX_BYTES=65536;
    private static final JsonMapper JSON=JsonMapper.builder(JsonFactory.builder()
        .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(16).maxStringLength(2048).maxNumberLength(64).build())
        .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
        .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
        .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();
    static Optional<EquityLastTrade> parse(byte[] bytes,String exchange,String key){
        if(bytes==null||bytes.length==0||bytes.length>MAX_BYTES||!EquityLastTrade.validListing(exchange,key))return Optional.empty();
        try{
            var root=JSON.readTree(bytes);
            if(root==null||!root.isObject()||!"success".equals(root.path("status").asText()))return Optional.empty();
            var data=root.path("data");if(!data.isObject()||data.size()!=1)return Optional.empty();
            var row=data.iterator().next();
            if(!row.isObject()||!row.path("instrument_token").isString()||!key.equals(row.path("instrument_token").asText()))return Optional.empty();
            var price=row.path("last_price");var time=row.path("last_trade_time");
            if(!price.isNumber()||!time.isString()||!time.asText().matches("[1-9][0-9]{12}"))return Optional.empty();
            return Optional.of(new EquityLastTrade(exchange,key,price.decimalValue(),Instant.ofEpochMilli(Long.parseLong(time.asText()))));
        }catch(Exception invalid){return Optional.empty();}
    }
}
