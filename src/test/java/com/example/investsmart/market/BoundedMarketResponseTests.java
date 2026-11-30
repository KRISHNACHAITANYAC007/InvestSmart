package com.example.investsmart.market;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BoundedMarketResponseTests {
    static class Subscription implements Flow.Subscription {
        AtomicBoolean cancelled=new AtomicBoolean();CountDownLatch cancellation=new CountDownLatch(1);public void request(long n){}public void cancel(){cancelled.set(true);cancellation.countDown();}
    }
    @Test void preservesExactBytesAndCompletesOnlyAfterEnd()throws Exception{
        var body=BoundedMarketResponse.bytes(5,Duration.ofSeconds(2)).apply(null);var subscription=new Subscription();body.onSubscribe(subscription);
        body.onNext(List.of(ByteBuffer.wrap(new byte[]{1,2}),ByteBuffer.wrap(new byte[]{3})));assertFalse(body.getBody().toCompletableFuture().isDone());
        body.onNext(List.of(ByteBuffer.wrap(new byte[]{4,5})));body.onComplete();assertArrayEquals(new byte[]{1,2,3,4,5},body.getBody().toCompletableFuture().get(1,TimeUnit.SECONDS));assertFalse(subscription.cancelled.get());
    }
    @Test void oversizedBodyCancelsBeforePublishingPartialBytes(){
        var body=BoundedMarketResponse.bytes(2,Duration.ofSeconds(2)).apply(null);var subscription=new Subscription();body.onSubscribe(subscription);
        body.onNext(List.of(ByteBuffer.wrap(new byte[]{1,2,3})));assertThrows(CompletionException.class,()->body.getBody().toCompletableFuture().join());assertTrue(subscription.cancelled.get());
    }
    @Test void bodyDeadlineCancelsSubscription()throws Exception{
        var body=BoundedMarketResponse.bytes(5,Duration.ofMillis(50)).apply(null);var subscription=new Subscription();body.onSubscribe(subscription);
        var failure=assertThrows(ExecutionException.class,()->body.getBody().toCompletableFuture().get(2,TimeUnit.SECONDS));assertInstanceOf(TimeoutException.class,failure.getCause());
        assertTrue(subscription.cancellation.await(1,TimeUnit.SECONDS));assertTrue(subscription.cancelled.get());
    }
    @Test void responseHeadersDoNotAllowStalledBodyToWaitForRequestTimeout()throws Exception{
        var release=new CountDownLatch(1);var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/stall",exchange->{try{exchange.sendResponseHeaders(200,10);release.await(3,TimeUnit.SECONDS);try(var output=exchange.getResponseBody()){output.write(new byte[10]);}}catch(Exception cancelled){exchange.close();}});server.start();
        try(var client=HttpClient.newHttpClient()){
            var request=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/stall")).timeout(Duration.ofSeconds(5)).build();
            assertThrows(java.io.IOException.class,()->client.send(request,BoundedMarketResponse.bytes(100,Duration.ofMillis(150))));
        }finally{release.countDown();server.stop(0);}
    }
}
