package com.example.investsmart.trading;

import java.util.Objects;
import org.springframework.scheduling.annotation.Scheduled;

/** Optional single-worker maintenance only; deliberately cannot request market quotes. */
public final class PriceAlertExpiryJobs {
    private final PriceAlertWorker worker;
    private PriceAlertWorker.Cursor cursor;
    public PriceAlertExpiryJobs(PriceAlertWorker worker){this.worker=Objects.requireNonNull(worker);}
    @Scheduled(fixedDelay=30000,initialDelay=30000)
    public synchronized void run(){
        try{cursor=worker.runExpired(25,cursor).next();}
        catch(RuntimeException unavailable){
            cursor=null;
            org.slf4j.LoggerFactory.getLogger(PriceAlertExpiryJobs.class).warn("Price alert expiry batch unavailable; durable alerts remain retryable.");
        }
    }
}
