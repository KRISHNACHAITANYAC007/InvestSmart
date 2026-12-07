package com.example.investsmart.market;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UpstoxEquityLastTradeParserTests {
    static final String KEY="NSE_EQ|INE000000001";
    String body(String token,String price,String time){
        return "{\"status\":\"success\",\"data\":{\"NSE_EQ:SYNTHETIC\":{\"instrument_token\":"+token+",\"last_price\":"+price+",\"last_trade_time\":"+time+"}}}";
    }
    java.util.Optional<EquityLastTrade> parse(String json){return UpstoxEquityLastTradeParser.parse(json.getBytes(StandardCharsets.UTF_8),"NSE",KEY);}
    @Test void exactProviderIdentityPriceAndTimestampNotReceiptTime(){
        var result=parse(body("\""+KEY+"\"","100.050","\"1796619600123\"")).orElseThrow();
        assertEquals(KEY,result.instrumentKey());assertEquals(new BigDecimal("100.05"),result.price());assertEquals(Instant.ofEpochMilli(1796619600123L),result.observedAt());
    }
    @Test void rejectsWrongOrMissingIdentityImprecisePricesAndUntrustedTimestamps(){
        String key="\""+KEY+"\"",time="\"1796619600123\"";
        for(String json:new String[]{body("\"NSE_EQ|OTHER\"","100",time),body("null","100",time),body(key,"100.001",time),body(key,"0",time),body(key,"1e999999",time),body(key,"100","null"),body(key,"100","1796619600123"),body(key,"100","\"1796619600\""),body(key,"100",time)+" {}",body(key,"100",time).replace("\"last_price\":100","\"last_price\":100,\"last_price\":200"),body(key,"100",time).replace("\"success\"","\"error\"")})
            assertTrue(parse(json).isEmpty());
        assertTrue(UpstoxEquityLastTradeParser.parse(new byte[65537],"NSE",KEY).isEmpty());
        assertTrue(UpstoxEquityLastTradeParser.parse(body(key,"100",time).getBytes(StandardCharsets.UTF_8),"BSE",KEY).isEmpty());
    }
}
