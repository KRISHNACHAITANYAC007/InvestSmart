package com.example.investsmart.trading;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;
/** Bounded restartable queue scan; terminal rows are the durable checkpoint, not in-memory cursors. */
public final class AfterMarketWorker {
    @FunctionalInterface public interface Sources { AfterMarketExecution.Evidence prepare(long stockId,String instrumentKey); }
    public record Cursor(Instant open,String id){public Cursor{if(open==null||open.getNano()!=0||id==null||!id.matches("[0-9a-fA-F-]{36}"))throw new IllegalArgumentException("Invalid internal AMO cursor.");}}
    public record Batch(int selected,int filled,int expired,int waiting,int terminal,int failed,Cursor next) {}
    private record Candidate(long user,String id,long stock,String key,Instant open,Instant close) {}
    private final JdbcTemplate db;private final AfterMarketExecution execution;private final Sources sources;private final Clock clock;
    private final AtomicBoolean running=new AtomicBoolean();
    public AfterMarketWorker(JdbcTemplate db,AfterMarketExecution execution,Sources sources,Clock clock){this.db=db;this.execution=execution;this.sources=sources;this.clock=clock;}
    public Batch run(int limit,Cursor after){
        if(limit<1||limit>100)throw new IllegalArgumentException("Choose an AMO batch size from1to100.");
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("AMO source worker must run outside a transaction.");
        if(!running.compareAndSet(false,true))throw new IllegalStateException("AMO batch already running.");
        try{
            var args=new ArrayList<Object>();args.add(Timestamp.from(clock.instant()));String seek="";
            if(after!=null){seek=" AND (session_open>? OR (session_open=? AND id>?))";args.add(Timestamp.from(after.open()));args.add(Timestamp.from(after.open()));args.add(after.id());}args.add(limit+1);
            var rows=db.query("SELECT user_id,id,stock_id,instrument_key,session_open,session_close FROM paper_amo_queue WHERE status='QUEUED' AND session_open<=?"+seek+" ORDER BY session_open,id LIMIT ?",
                    (r,n)->new Candidate(r.getLong("user_id"),r.getString("id"),r.getLong("stock_id"),r.getString("instrument_key"),r.getTimestamp("session_open").toInstant(),r.getTimestamp("session_close").toInstant()),args.toArray());
            int selected=Math.min(limit,rows.size()),filled=0,expired=0,waiting=0,terminal=0,failed=0;
            for(var row:rows.subList(0,selected)){
                try{
                    var evidence=clock.instant().isBefore(row.close())?sources.prepare(row.stock(),row.key()):null;
                    var result=execution.execute(row.user(),row.id(),evidence);
                    switch(result.status()){case "FILLED"->filled++;case "EXPIRED"->expired++;case "QUEUED"->waiting++;default->terminal++;}
                }catch(RuntimeException unavailable){
                    // Cancellation/expiry can commit while provider data is unavailable. Never hold cash past close merely because fetching failed.
                    try{var result=execution.execute(row.user(),row.id(),null);if("EXPIRED".equals(result.status()))expired++;else if(!"QUEUED".equals(result.status()))terminal++;else failed++;}
                    catch(RuntimeException accountingFailure){failed++;}
                }
            }
            var last=selected==0?null:rows.get(selected-1);return new Batch(selected,filled,expired,waiting,terminal,failed,rows.size()>limit?new Cursor(last.open(),last.id()):null);
        }finally{running.set(false);}
    }
}
