package com.example.investsmart.market;

import java.io.*;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.Flow;

/** Completes only after a bounded body, with a deadline covering headers and body consumption. */
final class BoundedMarketResponse {
    static HttpResponse.BodyHandler<byte[]> bytes(int limit,Duration timeout){
        if(limit<1||limit>8*1024*1024||timeout==null||timeout.isNegative()||timeout.isZero()||timeout.compareTo(Duration.ofSeconds(30))>0)
            throw new IllegalArgumentException("Invalid market-response limits.");
        long deadline=System.nanoTime()+timeout.toNanos();
        return info->new Body(limit,deadline);
    }
    private static final class Body implements HttpResponse.BodySubscriber<byte[]> {
        final CompletableFuture<byte[]> result=new CompletableFuture<>();
        final ByteArrayOutputStream output;final int limit;
        volatile Flow.Subscription subscription;
        Body(int limit,long deadline){
            this.limit=limit;output=new ByteArrayOutputStream(Math.min(limit,8192));
            result.whenComplete((value,error)->{var active=subscription;if(error!=null&&active!=null)active.cancel();});
            result.orTimeout(Math.max(1,deadline-System.nanoTime()),TimeUnit.NANOSECONDS);
        }
        public CompletionStage<byte[]> getBody(){return result;}
        public void onSubscribe(Flow.Subscription next){
            if(subscription!=null||result.isDone()){next.cancel();return;}subscription=next;
            if(result.isDone())next.cancel();else next.request(1);
        }
        public void onNext(List<ByteBuffer> items){
            if(result.isDone())return;
            long remaining=limit-output.size();for(var item:items){remaining-=item.remaining();if(remaining<0){result.completeExceptionally(new IOException("Market response exceeds byte limit."));return;}}
            var scratch=new byte[8192];
            for(var item:items)while(item.hasRemaining()){int length=Math.min(scratch.length,item.remaining());item.get(scratch,0,length);output.write(scratch,0,length);}
            if(!result.isDone())subscription.request(1);
        }
        public void onError(Throwable failure){result.completeExceptionally(failure);}
        public void onComplete(){result.complete(output.toByteArray());}
    }
}
