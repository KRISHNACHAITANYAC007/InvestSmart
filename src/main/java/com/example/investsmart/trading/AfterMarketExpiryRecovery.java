package com.example.investsmart.trading;

import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;

/** Internal catch-up pass only. No bean, scheduler or endpoint is registered.
 * The unlocked scan is a hint; each financial transition rereads state under the shared user lock.
 * A failed row stays queued. Finish cursor pages, then start another pass from null to retry it. */
public final class AfterMarketExpiryRecovery {
    public record Cursor(Instant close,String id) {
        public Cursor {
            if(close==null||close.getNano()!=0||id==null||id.isBlank()||id.length()>36||id.chars().anyMatch(Character::isISOControl))
                throw new IllegalArgumentException("Invalid internal expiry cursor.");
        }
    }
    public record Batch(int selected,int expired,int terminal,int deferred,int failed,Cursor next) {}
    private record Candidate(long userId,String id,Instant close) {}
    private final JdbcTemplate db;
    private final AfterMarketOrders orders;
    private final Clock clock;
    public AfterMarketExpiryRecovery(JdbcTemplate db,AfterMarketOrders orders,Clock clock){this.db=db;this.orders=orders;this.clock=clock;}
    public Batch run(int limit,Cursor after){
        if(limit<1||limit>100)throw new IllegalArgumentException("Choose an expiry batch size from 1 to 100.");
        if(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("Expiry recovery must run outside a financial transaction.");
        var args=new ArrayList<Object>();args.add(Timestamp.from(clock.instant()));
        String seek="";
        if(after!=null){seek=" AND (session_close>? OR (session_close=? AND id>?))";args.add(Timestamp.from(after.close()));args.add(Timestamp.from(after.close()));args.add(after.id());}
        args.add(limit+1);
        var rows=db.query("SELECT user_id,id,session_close FROM paper_amo_queue WHERE status='QUEUED' AND session_close<=?"+seek+" ORDER BY session_close,id LIMIT ?",
            (r,n)->new Candidate(r.getLong("user_id"),r.getString("id"),r.getTimestamp("session_close").toInstant()),args.toArray());
        int selected=Math.min(limit,rows.size()),expired=0,terminal=0,deferred=0,failed=0;
        for(var row:rows.subList(0,selected)){
            try{
                var outcome=orders.expire(row.userId(),row.id());
                if("EXPIRED".equals(outcome.status()))expired++;
                else if("QUEUED".equals(outcome.status()))deferred++;
                else terminal++;
            }catch(RuntimeException unavailable){failed++;}
        }
        if(failed>0)org.slf4j.LoggerFactory.getLogger(AfterMarketExpiryRecovery.class).warn("After-market expiry batch has retryable failures; review private accounting consistency.");
        var last=selected==0?null:rows.get(selected-1);
        return new Batch(selected,expired,terminal,deferred,failed,rows.size()>limit?new Cursor(last.close(),last.id()):null);
    }
}
