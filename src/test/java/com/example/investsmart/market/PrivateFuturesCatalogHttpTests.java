package com.example.investsmart.market;

import com.example.investsmart.exception.MarketStatusUnavailableException;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class PrivateFuturesCatalogHttpTests {
    HttpServer server;
    UpstoxMarketDataProvider provider;
    AtomicInteger calls=new AtomicInteger(),status=new AtomicInteger(200);
    AtomicReference<String> query=new AtomicReference<>(),auth=new AtomicReference<>(),body=new AtomicReference<>();
    @BeforeEach void setup()throws Exception{
        var expiry=LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(30);
        String formatted=expiry.format(DateTimeFormatter.ofPattern("dd MMM yy",Locale.ENGLISH)).toUpperCase(Locale.ROOT);
        body.set("""
            {"status":"success","data":[{"exchange":"NSE","segment":"NSE_FO",
            "underlying_symbol":"NIFTY","underlying_type":"INDEX","underlying_key":"NSE_INDEX|Nifty 50",
            "instrument_key":"NSE_FO|12345","exchange_token":"12345","instrument_type":"FUT",
            "expiry":"%s","trading_symbol":"NIFTY FUT %s","lot_size":65,"tick_size":5}],
            "meta_data":{"page":{"page_number":1,"total_pages":1,"total_records":1}}}
            """.formatted(expiry,formatted));
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/v2/instruments/search",exchange->{
            calls.incrementAndGet();query.set(exchange.getRequestMethod()+" "+exchange.getRequestURI());
            auth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] payload=body.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Retry-After","75");
            exchange.sendResponseHeaders(status.get(),payload.length);
            try(var out=exchange.getResponseBody()){out.write(payload);}catch(java.io.IOException cancelled){}
        });server.start();
        provider=new UpstoxMarketDataProvider("synthetic",url(),null);
    }
    String url(){return "http://127.0.0.1:"+server.getAddress().getPort();}
    @AfterEach void stop(){if(server!=null)server.stop(0);}
    @Test void oneBoundedGetAndNoImmediateRepeat(){
        assertEquals(1,provider.privateFuturesContracts("NIFTY").size());
        assertEquals("Bearer synthetic",auth.get());
        assertTrue(query.get().startsWith("GET /v2/instruments/search?query=NIFTY"));
        assertTrue(query.get().contains("exchanges=NSE&segments=FO&instrument_types=FUT"));
        assertThrows(MarketStatusUnavailableException.class,()->provider.privateFuturesContracts("NIFTY"));
        assertEquals(1,calls.get());
    }
    @Test void rateLimitIsNotRetriedAndRetainsCooldown(){
        status.set(429);body.set("private-provider-detail");
        var first=assertThrows(MarketStatusUnavailableException.class,()->provider.privateFuturesContracts("NIFTY"));
        assertEquals(75,first.getRetryAfterSeconds());
        assertFalse(first.getMessage().contains("private-provider-detail"));
        assertThrows(MarketStatusUnavailableException.class,()->provider.privateFuturesContracts("RELIANCE"));
        assertEquals(1,calls.get());
    }
    @Test void invalidQueryAndMissingCredentialDoNotCallProvider(){
        assertThrows(IllegalArgumentException.class,()->provider.privateFuturesContracts("NIFTY?invalid"));
        var missing=new UpstoxMarketDataProvider("",url(),null);
        assertThrows(IllegalArgumentException.class,()->missing.privateFuturesContracts("NIFTY"));
        assertEquals(0,calls.get());
    }
    @Test void malformedResponseDoesNotBecomeAContract(){
        body.set("{");
        assertThrows(MarketStatusUnavailableException.class,()->provider.privateFuturesContracts("NIFTY"));
        assertEquals(1,calls.get());
    }
}
