package com.example.investsmart.trading;

import com.example.investsmart.settlement.SettlementCalendar;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

/** Internal, unregistered, bounded recovery of explicitly reviewed posted daily marks.
 * The marking source must be local and authoritative for the still-open position; it must
 * withhold a mark if execution/closure evidence is contradictory or unresolved.
 * No automatic liquidation, external I/O, guessed trading dates or runtime scheduling.
 * Start a new sweep from null to revisit waiting rows and advance subsequent marks.
 */
public final class FuturesMarkWorker {
    public record Cursor(String id){
        public Cursor{if(id==null||!id.matches("[0-9a-f-]{36}"))throw new IllegalArgumentException("Invalid futures cursor.");}
    }
    public record Batch(int selected,int marked,int waiting,int failed,Cursor next){}
    private record Candidate(long owner,String id,String exchange,LocalDate last,LocalDate expiry,boolean first){}
    private final JdbcTemplate db;private final FuturesMarking marking;private final Clock clock;
    private final AtomicBoolean running=new AtomicBoolean();
    public FuturesMarkWorker(JdbcTemplate db,FuturesMarking marking,Clock clock){
        this.db=Objects.requireNonNull(db);this.marking=Objects.requireNonNull(marking);this.clock=Objects.requireNonNull(clock);
    }
    public Batch run(int limit,Cursor after){
        if(limit<1||limit>100)throw new IllegalArgumentException("Choose futures batch size 1-100.");
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("Futures recovery must run outside a transaction.");
        if(!running.compareAndSet(false,true))throw new IllegalStateException("Futures batch already running.");
        try{
            String seek=after==null?"":" AND p.id>?";
            var args=new ArrayList<Object>();if(after!=null)args.add(after.id());args.add(limit+1);
            var rows=db.query("""
                SELECT p.user_id,p.id,p.contract_key,p.last_mark_date,p.expiry_date,
                    CASE WHEN EXISTS(SELECT 1 FROM paper_futures_marks m WHERE m.position_id=p.id AND m.user_id=p.user_id) THEN 0 ELSE 1 END AS first_mark
                FROM paper_futures_positions p WHERE p.status IN ('OPEN','MARGIN_DEFICIT')
                    AND NOT EXISTS(SELECT 1 FROM paper_futures_closures c WHERE c.position_id=p.id AND c.user_id=p.user_id)
                """+seek+" ORDER BY p.id LIMIT ?",(rs,n)->new Candidate(rs.getLong("user_id"),rs.getString("id"),
                    rs.getString("contract_key").substring(0,3),rs.getDate("last_mark_date").toLocalDate(),rs.getDate("expiry_date").toLocalDate(),
                    rs.getInt("first_mark")==1),args.toArray());
            int selected=Math.min(limit,rows.size()),marked=0,waiting=0,failed=0;
            LocalDate today=clock.instant().atZone(SettlementCalendar.INDIA).toLocalDate();
            for(var row:rows.subList(0,selected)){
                try{
                    var dates=db.query("""
                        SELECT d.calendar_date FROM settlement_calendar_active a
                        JOIN settlement_calendar_versions v ON v.id=a.version_id
                        JOIN settlement_calendar_days d ON d.version_id=v.id
                        WHERE a.exchange_code=? AND a.segment_code='FNO' AND v.first_date<=? AND d.trading_open=TRUE
                        AND d.calendar_date
                        """+(row.first()?">=":">")+" ? AND d.calendar_date<=? AND d.calendar_date<=? ORDER BY d.calendar_date LIMIT 1",
                        (rs,n)->rs.getDate(1).toLocalDate(),row.exchange(),row.last(),row.last(),row.expiry(),today);
                    if(dates.size()!=1||(row.first()&&!dates.getFirst().equals(row.last()))){waiting++;continue;}
                    // apply rechecks ownership, calendar, terminal state, posted evidence and cash under the shared user lock.
                    marking.apply(row.owner(),row.id(),dates.getFirst());marked++;
                }catch(ResponseStatusException unavailable){
                    if(unavailable.getStatusCode().value()==503||unavailable.getStatusCode().value()==404)waiting++;else failed++;
                }catch(RuntimeException failedTransaction){failed++;}
            }
            return new Batch(selected,marked,waiting,failed,rows.size()>limit?new Cursor(rows.get(selected-1).id()):null);
        }finally{running.set(false);}
    }
}
