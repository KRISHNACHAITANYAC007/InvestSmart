package com.example.investsmart.trading;
import org.springframework.scheduling.annotation.Scheduled;
/** Single-worker deployment boundary; money transitions remain durable/idempotent across restarts. */
public final class AfterMarketJobs {
    private final AfterMarketWorker worker;private final boolean enabled;private AfterMarketWorker.Cursor cursor;
    public AfterMarketJobs(AfterMarketWorker worker,boolean enabled){this.worker=worker;this.enabled=enabled;}
    @Scheduled(fixedDelay=30000,initialDelay=30000)
    public synchronized void run(){if(!enabled)return;try{cursor=worker.run(25,cursor).next();}catch(RuntimeException unavailable){cursor=null;org.slf4j.LoggerFactory.getLogger(AfterMarketJobs.class).warn("AMO batch unavailable; queued orders remain retryable.");}}
}
