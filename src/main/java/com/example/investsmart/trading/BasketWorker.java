package com.example.investsmart.trading;

import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Internal bounded recovery using durable leg outcomes; never fetches provider evidence under a money lock. */
public final class BasketWorker {
    public record Cursor(Instant close,String id){
        public Cursor{if(close==null||close.getNano()!=0||id==null||!id.matches("[0-9a-fA-F-]{36}"))throw new IllegalArgumentException("Invalid internal basket cursor.");}
    }
    /** Counts selected leg outcomes; a basket expiry may also close other due legs in the same transaction. */
    public record Batch(int selected,int filled,int expired,int waiting,int terminal,int failed,Cursor next){}
    private record Candidate(long user,String basket,String id,long stock,String key,Instant close){}
    private final JdbcTemplate db;private final BasketExecution execution;private final AfterMarketWorker.Sources sources;private final Clock clock;
    private final AtomicBoolean running=new AtomicBoolean();
    public BasketWorker(JdbcTemplate db,BasketExecution execution,AfterMarketWorker.Sources sources,Clock clock){
        this.db=Objects.requireNonNull(db);this.execution=Objects.requireNonNull(execution);this.sources=Objects.requireNonNull(sources);this.clock=Objects.requireNonNull(clock);
    }
    public Batch run(int limit,Cursor after){
        if(limit<1||limit>100)throw new IllegalArgumentException("Choose basket batch size 1-100.");
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("Basket source worker must run outside a transaction.");
        if(!running.compareAndSet(false,true))throw new IllegalStateException("Basket batch already running.");
        try{
            var args=new ArrayList<Object>();args.add(Timestamp.from(clock.instant()));String seek="";
            if(after!=null){seek=" AND (session_close>? OR (session_close=? AND id>?))";args.add(Timestamp.from(after.close()));args.add(Timestamp.from(after.close()));args.add(after.id());}
            args.add(limit+1);
            var rows=db.query("SELECT user_id,basket_id,id,stock_id,instrument_key,session_close FROM paper_basket_legs WHERE status='RESERVED' AND session_open<=?"+seek+" ORDER BY session_close,id LIMIT ?",
                    (rs,n)->new Candidate(rs.getLong("user_id"),rs.getString("basket_id"),rs.getString("id"),rs.getLong("stock_id"),rs.getString("instrument_key"),rs.getTimestamp("session_close").toInstant()),args.toArray());
            int selected=Math.min(limit,rows.size()),filled=0,expired=0,waiting=0,terminal=0,failed=0;
            var batchSources=new AfterMarketWorker.BatchSources(sources);
            for(var row:rows.subList(0,selected)){
                try{
                    var evidence=clock.instant().isBefore(row.close())?batchSources.prepare(row.stock(),row.key()):null;
                    var result=execution.execute(row.user(),row.basket(),row.id(),evidence);
                    if("TERMINAL".equals(result.reason()))terminal++;
                    else switch(result.status()){case "FILLED"->filled++;case "EXPIRED"->expired++;case "RESERVED"->waiting++;default->terminal++;}
                }catch(RuntimeException unavailable){
                    // If time passed while obtaining evidence, return expired cash without needing a provider.
                    try{
                        var result=execution.execute(row.user(),row.basket(),row.id(),null);
                        if("TERMINAL".equals(result.reason()))terminal++;
                        else if("EXPIRED".equals(result.status()))expired++;
                        else failed++;
                    }catch(RuntimeException accountingFailure){failed++;}
                }
            }
            var last=selected==0?null:rows.get(selected-1);
            return new Batch(selected,filled,expired,waiting,terminal,failed,rows.size()>limit?new Cursor(last.close(),last.id()):null);
        }finally{running.set(false);}
    }
}
