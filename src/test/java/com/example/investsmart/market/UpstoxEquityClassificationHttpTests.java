package com.example.investsmart.market;

import com.example.investsmart.exception.MarketStatusUnavailableException;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class UpstoxEquityClassificationHttpTests {
    HttpServer server;UpstoxMarketDataProvider provider;AtomicInteger calls=new AtomicInteger(),code=new AtomicInteger(200);
    AtomicReference<String> body=new AtomicReference<>(UpstoxEquityClassificationTests.payload(UpstoxEquityClassificationTests.ROW));
    AtomicReference<String> path=new AtomicReference<>(),authorization=new AtomicReference<>();
    @BeforeEach void start()throws Exception{
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/v2/instruments/search",exchange->{calls.incrementAndGet();path.set(exchange.getRequestURI().toString());authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            var bytes=body.get().getBytes(StandardCharsets.UTF_8);exchange.getResponseHeaders().add("Retry-After","75");exchange.sendResponseHeaders(code.get(),bytes.length);
            try(var output=exchange.getResponseBody()){output.write(bytes);}catch(java.io.IOException cancelled){}
        });server.start();provider=new UpstoxMarketDataProvider("synthetic",url(),null);
    }
    String url(){return "http://127.0.0.1:"+server.getAddress().getPort();}
    @AfterEach void stop(){server.stop(0);}
    @Test void usesOneExactIsinReadAndRetainsClassification(){
        assertEquals("NORMAL",provider.classifyEquity(UpstoxEquityClassificationTests.target()).orElseThrow().securityType());assertEquals(1,calls.get());
        assertEquals("Bearer synthetic",authorization.get());assertTrue(path.get().contains("query=INE009A01021"));assertTrue(path.get().contains("exchanges=NSE&segments=EQ&instrument_types=EQ&page_number=1&records=30"));
    }
    @Test void missingCredentialOrInvalidIdentityDoesNotRequestRemoteData(){
        var missing=new UpstoxMarketDataProvider("",url(),null);assertTrue(missing.classifyEquity(UpstoxEquityClassificationTests.target()).isEmpty());
        assertTrue(provider.classifyEquity(null).isEmpty());assertTrue(provider.classifyEquity(new MarketInstrument("NFO|bad","S","fixture","NFO")).isEmpty());assertEquals(0,calls.get());
    }
    @Test void httpFailuresAreSanitizedAndRetainBoundedCooldown(){
        body.set("private-source-diagnostic");for(int status:new int[]{401,403,429,500}){code.set(status);var failure=assertThrows(MarketStatusUnavailableException.class,()->provider.classifyEquity(UpstoxEquityClassificationTests.target()));assertFalse(failure.getMessage().contains("private"));assertFalse(failure.getMessage().contains("synthetic"));assertEquals(75,failure.getRetryAfterSeconds());}
    }
    @Test void malformedAndOversizedBodiesNeverReturnClassification(){
        for(String payload:new String[]{"{",UpstoxEquityClassificationTests.payload(UpstoxEquityClassificationTests.ROW).replace("NORMAL","X".repeat(128*1024)),"{\"status\":\"error\",\"errors\":[{\"message\":\"private-diagnostic\"}]}"}){
            body.set(payload);var failure=assertThrows(MarketStatusUnavailableException.class,()->provider.classifyEquity(UpstoxEquityClassificationTests.target()));assertFalse(failure.getMessage().contains("private"));
        }
    }
    @Test void absentOrDuplicateMatchCannotAuthorizeAndDefaultProviderHasNoEvidence(){
        body.set(UpstoxEquityClassificationTests.payload(""));assertTrue(provider.classifyEquity(UpstoxEquityClassificationTests.target()).isEmpty());
        body.set(UpstoxEquityClassificationTests.payload(UpstoxEquityClassificationTests.ROW+","+UpstoxEquityClassificationTests.ROW));assertThrows(MarketStatusUnavailableException.class,()->provider.classifyEquity(UpstoxEquityClassificationTests.target()));
        assertTrue(new DemoMarketDataProvider().classifyEquity(UpstoxEquityClassificationTests.target()).isEmpty());
    }
}
