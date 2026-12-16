package com.example.investsmart.market;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PrivateFuturesDisplayTests {
    private static final Instant NOW=Instant.parse("2026-12-16T10:00:00Z");
    private byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
    @Test void exactQuoteAndLastTradeTime(){
        String s="{\"status\":\"success\",\"data\":{\"NSE_FO:NIFTY\":{\"instrument_token\":\"NSE_FO|123\",\"last_price\":25000.25,\"last_trade_time\":\""+NOW.minusSeconds(15).toEpochMilli()+"\",\"oi\":100,\"volume\":200,\"net_change\":-10}}}";
        var quote=PrivateFuturesDisplay.quote(bytes(s),"NSE_FO|123",NOW);
        assertEquals(NOW.minusSeconds(15),quote.lastTradeAt());
        assertEquals("25000.25",quote.lastPrice().toPlainString());
        assertThrows(IllegalArgumentException.class,()->PrivateFuturesDisplay.quote(bytes(s),"NSE_FO|124",NOW));
        assertThrows(IllegalArgumentException.class,()->PrivateFuturesDisplay.quote(bytes(s),"NSE_FO|123",NOW.minusSeconds(16)));
    }
    @Test void missingTradeTimeAndDuplicateIdentityRejected(){
        assertThrows(IllegalArgumentException.class,()->PrivateFuturesDisplay.quote(bytes("{\"status\":\"success\",\"data\":{\"a\":{\"instrument_token\":\"NSE_FO|123\",\"last_price\":1}}}"),"NSE_FO|123",NOW));
        assertFalse(PrivateFuturesDisplay.validKey("NSE_EQ|123"));
    }
    @Test void chartSortsAndUsesIndianLocalTime(){
        String s="{\"status\":\"success\",\"data\":{\"candles\":[[\"2026-12-16T09:20:00+05:30\",101,103,99,102,12,8],[\"2026-12-16T09:15:00+05:30\",100,102,98,101,10,8]]}}";
        var candles=PrivateFuturesDisplay.candles(bytes(s),"1D",NOW);
        assertEquals(2,candles.size());assertEquals("2026-12-16T09:15",candles.getFirst().timestamp());
        assertThrows(IllegalArgumentException.class,()->PrivateFuturesDisplay.candles(bytes(s.replace("101,103,99,102","101,100,99,102")),"1D",NOW));
        assertThrows(IllegalArgumentException.class,()->PrivateFuturesDisplay.candles(bytes(s.replace("09:20","09:15")),"1D",NOW));
    }
    @Test void dailyHistoryExcludesIncompleteToday(){
        String s="{\"status\":\"success\",\"data\":{\"candles\":[[\"2026-12-16T00:00:00+05:30\",100,102,98,101,10,8],[\"2026-12-15T00:00:00+05:30\",100,102,98,101,10,8]]}}";
        assertEquals(1,PrivateFuturesDisplay.candles(bytes(s),"1M",NOW).size());
        assertThrows(IllegalArgumentException.class,()->PrivateFuturesDisplay.candles(bytes(s),"1D",NOW));
    }
}
