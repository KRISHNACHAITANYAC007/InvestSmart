package com.example.investsmart.market;

import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UpstoxSuspendedInstrumentTests {
    byte[] gzip(String text)throws Exception{var bytes=new ByteArrayOutputStream();try(var gzip=new GZIPOutputStream(bytes)){gzip.write(text.getBytes(StandardCharsets.UTF_8));}return bytes.toByteArray();}
    @Test void completeSnapshotIsImmutableAndHashBindsContent()throws Exception{
        var snapshot=UpstoxSuspendedInstrumentParser.parse(gzip("[{\"instrument_key\":\"NSE_EQ|SYNTHETIC\"},{\"instrument_key\":\"BSE_EQ|123\"}]"));
        assertEquals(Set.of("NSE_EQ|SYNTHETIC","BSE_EQ|123"),snapshot.instrumentKeys());assertThrows(UnsupportedOperationException.class,()->snapshot.instrumentKeys().clear());
        assertTrue(snapshot.sourceSha256().matches("[0-9a-f]{64}"));assertNotEquals(snapshot.sourceSha256(),UpstoxSuspendedInstrumentParser.parse(gzip("[]")).sourceSha256());
    }
    @Test void validEmptyListIsDistinctFromMissingOrMalformedSource()throws Exception{
        assertTrue(UpstoxSuspendedInstrumentParser.parse(gzip("[]")).instrumentKeys().isEmpty());
        for(String text:new String[]{"{}","[{}]","[null]","[{}","[] {}","[{\"instrument_key\":\"NSE_EQ|A\",\"instrument_key\":\"NSE_EQ|B\"}]","[{\"instrument_key\":\"NSE_EQ|A\"},{\"instrument_key\":\"NSE_EQ|A\"}]"}){
            byte[] bytes=gzip(text);assertThrows(IllegalArgumentException.class,()->UpstoxSuspendedInstrumentParser.parse(bytes));
        }
        assertThrows(IllegalArgumentException.class,()->UpstoxSuspendedInstrumentParser.parse(new byte[]{1,2,3}));
    }
    @Test void compressedExpandedAndRowLimitsPreventPartialPublication()throws Exception{
        assertThrows(IllegalArgumentException.class,()->UpstoxSuspendedInstrumentParser.parse(new byte[UpstoxSuspendedInstrumentParser.MAX_COMPRESSED+1]));
        var expanded=gzip(" ".repeat(UpstoxSuspendedInstrumentParser.MAX_EXPANDED+1));assertThrows(IllegalArgumentException.class,()->UpstoxSuspendedInstrumentParser.parse(expanded));
        var rows=new StringBuilder("[");for(int i=0;i<=UpstoxSuspendedInstrumentParser.MAX_ROWS;i++){if(i>0)rows.append(',');rows.append("{\"instrument_key\":\"NSE_EQ|").append(i).append("\"}");}rows.append(']');
        var bytes=gzip(rows.toString());assertThrows(IllegalArgumentException.class,()->UpstoxSuspendedInstrumentParser.parse(bytes));
    }
    @Test void truncatedGzipCannotPublishExclusions()throws Exception{
        byte[] bytes=gzip("[{\"instrument_key\":\"NSE_EQ|SYNTHETIC\"}]");var truncated=Arrays.copyOf(bytes,bytes.length-4);
        assertThrows(IllegalArgumentException.class,()->UpstoxSuspendedInstrumentParser.parse(truncated));
    }
    @Test void publicFileRequestNeverIncludesBrokerCredentialAndErrorsAreSanitized()throws Exception{
        var authorization=new AtomicReference<String>();var content=new AtomicReference<>(gzip("[]"));var status=new java.util.concurrent.atomic.AtomicInteger(200);
        var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/suspended.gz",exchange->{authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));var bytes=content.get();exchange.sendResponseHeaders(status.get(),bytes.length);try(var out=exchange.getResponseBody()){out.write(bytes);}});server.start();
        try(var client=HttpClient.newHttpClient()){
            String url="http://127.0.0.1:"+server.getAddress().getPort();var provider=new UpstoxMarketDataProvider("synthetic",url,client,Duration.ZERO,null,URI.create(url+"/suspended.gz"));
            assertTrue(provider.suspendedInstruments().orElseThrow().instrumentKeys().isEmpty());assertNull(authorization.get());
            status.set(503);content.set("private-source-detail".getBytes(StandardCharsets.UTF_8));
            var failure=assertThrows(com.example.investsmart.exception.MarketStatusUnavailableException.class,provider::suspendedInstruments);assertFalse(failure.getMessage().contains("private"));assertNull(authorization.get());
        }finally{server.stop(0);}
    }
    @Test void demoNeverInventsSuspensionCoverage(){assertTrue(new DemoMarketDataProvider().suspendedInstruments().isEmpty());}
}
