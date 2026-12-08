package com.example.investsmart.trading;

import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Bounded durable sweep. Resume by cursor or restart from the beginning; terminal rows are never selected again. */
public final class PriceAlertWorker {
    @FunctionalInterface public interface Sources {PriceAlertPolicy.Observation prepare(long stock,String key);}
    public record Cursor(Instant expires,UUID id){
        public Cursor{if(expires==null||expires.getNano()%1000!=0||id==null)throw new IllegalArgumentException("Invalid alert cursor.");}
    }
    public record Batch(int selected,int triggered,int expired,int waiting,int cancelled,int terminal,int failed,Cursor next){}
    private record Candidate(long owner,UUID id,long stock,String key,Instant expires,boolean activeOwner){}
    private record Listing(long stock,String key){}
    private final JdbcTemplate db;private final PriceAlerts alerts;private final Sources sources;private final Clock clock;
    private final AtomicBoolean running=new AtomicBoolean();
    public PriceAlertWorker(JdbcTemplate db,PriceAlerts alerts,Sources sources,Clock clock){
        this.db=Objects.requireNonNull(db);this.alerts=Objects.requireNonNull(alerts);this.sources=Objects.requireNonNull(sources);this.clock=Objects.requireNonNull(clock);
    }
    public Batch run(int limit,Cursor after){return sweep(limit,after,false);}
    /** Expiry-only maintenance never fetches quotes, even if a clock moves backwards. */
    public Batch runExpired(int limit,Cursor after){return sweep(limit,after,true);}
    private Batch sweep(int limit,Cursor after,boolean expiryOnly){
        if(limit<1||limit>100)throw new IllegalArgumentException("Choose alert batch size 1-100.");
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("Alert worker must run outside a transaction.");
        if(!running.compareAndSet(false,true))throw new IllegalStateException("Alert batch already running.");
        try{
            var args=new ArrayList<Object>();String seek="";
            if(expiryOnly){seek=" AND a.expires_at<=?";args.add(Timestamp.from(clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS)));}
            if(after!=null){seek+=" AND (a.expires_at>? OR (a.expires_at=? AND a.id>?))";args.add(Timestamp.from(after.expires()));args.add(Timestamp.from(after.expires()));args.add(after.id().toString());}
            args.add(limit+1);
            var rows=db.query("SELECT a.user_id,a.id,a.stock_id,a.instrument_key,a.expires_at,u.account_status FROM paper_price_alerts a JOIN users u ON u.id=a.user_id WHERE a.state='ACTIVE'"+seek+" ORDER BY a.expires_at,a.id LIMIT ?",
                (rs,n)->new Candidate(rs.getLong("user_id"),UUID.fromString(rs.getString("id")),rs.getLong("stock_id"),rs.getString("instrument_key"),rs.getTimestamp("expires_at").toInstant(),"ACTIVE".equals(rs.getString("account_status"))),args.toArray());
            int selected=Math.min(limit,rows.size()),triggered=0,expired=0,waiting=0,cancelled=0,terminal=0,failed=0;
            var quotes=new HashMap<Listing,Optional<PriceAlertPolicy.Observation>>();
            var failedListings=new HashSet<Listing>();
            for(var row:rows.subList(0,selected)){
                var listing=new Listing(row.stock(),row.key());PriceAlertPolicy.Observation evidence=null;boolean sourceFailed=false;
                if(!expiryOnly&&row.activeOwner()&&clock.instant().isBefore(row.expires())){
                    if(!quotes.containsKey(listing)&&!failedListings.contains(listing)){
                        try{quotes.put(listing,Optional.ofNullable(sources.prepare(row.stock(),row.key())));}
                        catch(RuntimeException unavailable){failedListings.add(listing);}
                    }
                    sourceFailed=failedListings.contains(listing);evidence=quotes.getOrDefault(listing,Optional.empty()).orElse(null);
                }
                try{
                    var result=alerts.evaluateOutcome(row.owner(),row.id(),evidence);
                    if(result.alreadyTerminal()){terminal++;continue;}
                    switch(result.view().snapshot().state()){
                        case TRIGGERED->triggered++;
                        case EXPIRED->expired++;
                        case CANCELLED->cancelled++;
                        case ACTIVE->{if(sourceFailed)failed++;else waiting++;}
                    }
                }catch(RuntimeException unavailable){failed++;}
            }
            var last=selected==0?null:rows.get(selected-1);
            return new Batch(selected,triggered,expired,waiting,cancelled,terminal,failed,rows.size()>limit?new Cursor(last.expires(),last.id()):null);
        }finally{running.set(false);}
    }
}
