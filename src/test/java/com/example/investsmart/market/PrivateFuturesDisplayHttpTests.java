package com.example.investsmart.market;

import com.example.investsmart.exception.MarketStatusUnavailableException;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class PrivateFuturesDisplayHttpTests {
    HttpServer server;
    UpstoxMarketDataProvider provider;
    AtomicInteger calls=new AtomicInteger(),status=new AtomicInteger(200);
    AtomicReference<String> uri=new AtomicReference<>(),body=new AtomicReference<>();
    @BeforeEach void setup()throws Exception{
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/",exchange->{
            calls.incrementAndGet();uri.set(exchange.getRequestMethod()+" "+exchange.getRequestURI());
            byte[] bytes=body.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Retry-After","75");exchange.sendResponseHeaders(status.get(),bytes.length);
            try(var out=exchange.getResponseBody()){out.write(bytes);}
        });server.start();
        provider=new UpstoxMarketDataProvider("synthetic","http://127.0.0.1:"+server.getAddress().getPort(),null);
    }
    @AfterEach void stop(){if(server!=null)server.stop(0);}
    @Test void exactQuoteGetAndCooldown(){
        body.set("{\"status\":\"success\",\"data\":{\"a\":{\"instrument_token\":\"NSE_FO|123\",\"last_price\":25000.25,\"last_trade_time\":\""+Instant.now().minusSeconds(20).toEpochMilli()+"\"}}}");
        assertEquals("25000.25",provider.privateFuturesQuote("NSE_FO|123").lastPrice().toPlainString());
        assertEquals("GET /v3/market-quote/quotes?instrument_key=NSE_FO%7C123",uri.get());
        assertThrows(MarketStatusUnavailableException.class,()->provider.privateFuturesQuote("NSE_FO|123"));
        assertEquals(1,calls.get());
    }
    @Test void exactChartGetAndNoInvalidPath(){
        body.set("{\"status\":\"success\",\"data\":{\"candles\":[]}}");
        assertThrows(IllegalArgumentException.class,()->provider.privateFuturesCandles("NSE_FO|123","bad"));
        assertEquals(0,calls.get());
        assertTrue(provider.privateFuturesCandles("NSE_FO|123","1D").isEmpty());
        assertEquals("GET /v3/historical-candle/intraday/NSE_FO%7C123/minutes/5",uri.get());
    }
    @Test void rateLimitDoesNotRetryOrExposePayload(){
        body.set("private provider detail");status.set(429);
        var first=assertThrows(MarketStatusUnavailableException.class,()->provider.privateFuturesQuote("NSE_FO|123"));
        assertEquals(75,first.getRetryAfterSeconds());assertFalse(first.getMessage().contains("private provider detail"));
        assertThrows(MarketStatusUnavailableException.class,()->provider.privateFuturesCandles("NSE_FO|123","1M"));
        assertEquals(1,calls.get());
    }
}
