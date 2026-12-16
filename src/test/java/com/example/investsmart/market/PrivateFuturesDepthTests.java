package com.example.investsmart.market;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PrivateFuturesDepthTests {
    private static final Instant NOW=Instant.parse("2026-12-16T05:00:00Z");
    private static final String BODY="""
        {"status":"success","data":{"a":{"instrument_token":"NSE_FO|123","timestamp":"2026-12-16T10:29:59+05:30","depth":{
        "buy":[{"price":100,"quantity":5,"orders":2},{"price":99,"quantity":3,"orders":1}],
        "sell":[{"price":101,"quantity":4,"orders":1},{"price":102,"quantity":2}]}}}}
        """;
    private byte[] bytes(String s){return s.getBytes(StandardCharsets.UTF_8);}
    @Test void onlySnapshotNeverExecutable(){
        var v=PrivateFuturesDepth.parse(bytes(BODY),"NSE_FO|123",NOW);
        assertEquals("BOOK_FRESHNESS_UNVERIFIED",v.status());assertFalse(v.executable());assertNull(v.exchangeBookAt());
        assertEquals(2,v.bids().size());assertEquals(2,v.asks().size());assertNull(v.asks().getLast().orders());
        assertEquals(NOW.minusSeconds(1),v.responseGeneratedAt());
    }
    @Test void invalidOrderingIdentityAndCrossedBookRejected(){
        for(String body:new String[]{BODY.replace("NSE_FO|123","NSE_FO|124"),BODY.replace("\"price\":99","\"price\":100"),BODY.replace("\"price\":101","\"price\":99"),BODY.replace("\"quantity\":5","\"quantity\":-1")})
            assertThrows(IllegalArgumentException.class,()->PrivateFuturesDepth.parse(bytes(body),"NSE_FO|123",NOW));
    }
    @Test void staleResponseReturnsNoLevels(){
        var v=PrivateFuturesDepth.parse(bytes(BODY),"NSE_FO|123",NOW.plusSeconds(61));
        assertEquals("STALE_PROVIDER_RESPONSE",v.status());assertTrue(v.bids().isEmpty());assertTrue(v.asks().isEmpty());
        assertThrows(IllegalArgumentException.class,()->PrivateFuturesDepth.parse(bytes(BODY),"NSE_FO|123",NOW.minusSeconds(2)));
    }
}
