package com.example.investsmart.trading;

import com.example.investsmart.entity.User;
import com.example.investsmart.repository.*;
import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Internal durable one-shot alerts; optional runtime and owned API remain default-off; no external sender. */
@Transactional
public class PriceAlerts {
    public record View(String requestId,long stockId,PriceAlertTransition.Snapshot snapshot){}
    public record History(UUID alertId,long revision,BigDecimal price,Instant observedAt,Instant triggeredAt){}
    public record Notification(UUID alertId,String instrumentKey,PriceAlertPolicy.Condition condition,BigDecimal threshold,BigDecimal price,Instant observedAt,Instant triggeredAt){}
    private final UserRepository users;
    private final StockRepository stocks;
    private final JdbcTemplate db;
    private final Clock clock;
    public PriceAlerts(UserRepository users,StockRepository stocks,JdbcTemplate db,Clock clock){
        this.users=users;this.stocks=stocks;this.db=db;this.clock=clock;
    }
    private static ResponseStatusException fail(HttpStatus status,String text){return new ResponseStatusException(status,text);}
    private static ResponseStatusException missing(){return fail(HttpStatus.NOT_FOUND,"Price alert not found.");}
    private User owner(String email,boolean lock){
        if(email==null||email.isBlank())throw fail(HttpStatus.UNAUTHORIZED,"Authenticated account required.");
        var user=(lock?users.findByEmailForUpdate(email):users.findByEmailIgnoreCase(email)).orElseThrow(()->fail(HttpStatus.UNAUTHORIZED,"Authenticated account required."));
        user.requireActive();return user;
    }
    // MySQL/H2 persist microsecond precision; comparisons and replay use that same canonical precision.
    private static Instant micros(Instant t){return t.truncatedTo(ChronoUnit.MICROS);}
    private Instant now(){return micros(clock.instant());}
    private static View map(ResultSet rs,int index)throws SQLException{
        var id=UUID.fromString(rs.getString("id"));
        var definition=new PriceAlertPolicy.Definition(id,rs.getLong("user_id"),rs.getString("instrument_key"),PriceAlertPolicy.Condition.valueOf(rs.getString("condition_code")),
                rs.getBigDecimal("threshold"),rs.getTimestamp("created_at").toInstant(),rs.getTimestamp("expires_at").toInstant());
        var last=rs.getTimestamp("last_accepted_at");
        return new View(rs.getString("request_id"),rs.getLong("stock_id"),new PriceAlertTransition.Snapshot(definition,rs.getLong("revision"),
                PriceAlertTransition.State.valueOf(rs.getString("state")),last==null?null:last.toInstant()));
    }
    private static View safeMap(ResultSet rs,int index)throws SQLException{
        try{return map(rs,index);}
        catch(IllegalArgumentException|NullPointerException invalid){throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Saved alert evidence unavailable.");}
    }
    private static final String VERIFIED_READ="SELECT a.*,h.alert_id AS receipt_id,h.trigger_revision,h.quote_price,h.observed_at,h.triggered_at FROM paper_price_alerts a LEFT JOIN paper_price_alert_history h ON h.alert_id=a.id AND h.user_id=a.user_id";
    private record Verified(View view,History history){}
    private static Verified verified(ResultSet rs,int index)throws SQLException{
        try{
            var view=map(rs,index);var s=view.snapshot();var d=s.definition();
            var updated=rs.getTimestamp("updated_at").toInstant();
            boolean active=s.state()==PriceAlertTransition.State.ACTIVE;
            boolean expired=s.state()==PriceAlertTransition.State.EXPIRED;
            if(updated.isBefore(d.createdAt())||expired!=!updated.isBefore(d.expiresAt())||
                active&&((s.revision()==0)!=(s.lastAccepted()==null))||
                active&&s.revision()==0&&!updated.equals(d.createdAt())||
                active&&s.lastAccepted()!=null&&updated.isBefore(s.lastAccepted())||
                !active&&s.revision()<1||
                !active&&s.state()!=PriceAlertTransition.State.TRIGGERED&&((s.revision()==1)!=(s.lastAccepted()==null)))
                throw new IllegalArgumentException("Inconsistent alert lifecycle.");
            String receipt=rs.getString("receipt_id");
            if(!view.requestId().matches("[a-z0-9-]{16,80}")||view.stockId()<1||
                (s.state()==PriceAlertTransition.State.TRIGGERED)!=(receipt!=null))
                throw new IllegalArgumentException("Missing or unexpected trigger receipt.");
            if(receipt==null)return new Verified(view,null);
            long revision=rs.getLong("trigger_revision");
            var price=rs.getBigDecimal("quote_price");
            var observed=rs.getTimestamp("observed_at").toInstant();var triggered=rs.getTimestamp("triggered_at").toInstant();
            if(!d.id().toString().equals(receipt)||revision!=s.revision()||revision<1||!observed.equals(s.lastAccepted())||!triggered.equals(updated)||
                PriceAlertPolicy.evaluate(d,true,null,new PriceAlertPolicy.Observation(d.instrumentKey(),price,observed),triggered)!=PriceAlertPolicy.Decision.TRIGGER_CANDIDATE)
                throw new IllegalArgumentException("Inconsistent trigger receipt.");
            return new Verified(view,new History(d.id(),revision,price,observed,triggered));
        }catch(IllegalArgumentException|NullPointerException invalid){throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Saved alert evidence unavailable.");}
    }
    private View row(long uid,UUID id,boolean lock){
        if(id==null)throw missing();
        var rows=db.query("SELECT * FROM paper_price_alerts WHERE user_id=? AND id=?"+(lock?" FOR UPDATE":""),PriceAlerts::safeMap,uid,id.toString());
        if(rows.size()!=1)throw missing();
        // The shared owner lock protects this reconciliation from concurrent lifecycle mutations.
        var reconciled=db.query(VERIFIED_READ+" WHERE a.user_id=? AND a.id=?",PriceAlerts::verified,uid,id.toString());
        if(reconciled.size()!=1||!rows.getFirst().equals(reconciled.getFirst().view()))throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Saved alert evidence unavailable.");
        return reconciled.getFirst().view();
    }
    public View create(String email,String requestId,long stockId,PriceAlertPolicy.Condition condition,BigDecimal threshold,Instant expiry){
        long uid=owner(email,true).getId();
        if(requestId==null||!requestId.matches("[A-Za-z0-9-]{16,80}")||stockId<1||condition==null||threshold==null||threshold.signum()<=0||
                threshold.scale()<0||threshold.scale()>2||threshold.precision()>19||threshold.compareTo(new BigDecimal("10000000"))>0||expiry==null)
            throw fail(HttpStatus.BAD_REQUEST,"Invalid price alert details.");
        String key=requestId.toLowerCase(Locale.ROOT);Instant expires=micros(expiry);
        var prior=db.query("SELECT * FROM paper_price_alerts WHERE user_id=? AND request_id=? FOR UPDATE",PriceAlerts::safeMap,uid,key);
        if(!prior.isEmpty()){
            var saved=row(uid,prior.getFirst().snapshot().definition().id(),true);var d=saved.snapshot().definition();
            if(saved.stockId()!=stockId||d.condition()!=condition||d.threshold().compareTo(threshold)!=0||!d.expiresAt().equals(expires))
                throw fail(HttpStatus.CONFLICT,"Request ID already used for different alert details.");
            return saved;
        }
        Instant created=now();
        if(!expires.isAfter(created)||expires.isAfter(created.plus(Duration.ofDays(30))))throw fail(HttpStatus.BAD_REQUEST,"Choose an expiry within the next 30 days.");
        var stock=stocks.findById(stockId).orElseThrow(()->fail(HttpStatus.BAD_REQUEST,"Listing unavailable."));
        if(stock.getExchange()==null||!Set.of("NSE","BSE").contains(stock.getExchange())||stock.getInstrumentKey()==null||
                !stock.getInstrumentKey().startsWith(stock.getExchange()+"_EQ|"))throw fail(HttpStatus.BAD_REQUEST,"Listing unavailable.");
        PriceAlertPolicy.Definition definition;
        try{definition=new PriceAlertPolicy.Definition(UUID.randomUUID(),uid,stock.getInstrumentKey(),condition,threshold,created,expires);}
        catch(IllegalArgumentException invalid){throw fail(HttpStatus.BAD_REQUEST,"Invalid price alert details.");}
        db.update("INSERT INTO paper_price_alerts(id,user_id,request_id,stock_id,instrument_key,condition_code,threshold,created_at,expires_at,state,revision,updated_at) VALUES(?,?,?,?,?,?,?,?,?,'ACTIVE',0,?)",
                definition.id().toString(),uid,key,stockId,definition.instrumentKey(),condition.name(),definition.threshold(),Timestamp.from(created),Timestamp.from(expires),Timestamp.from(created));
        return row(uid,definition.id(),true);
    }
    @Transactional(readOnly=true)
    public View inspect(String email,UUID id){
        if(id==null)throw missing();
        var rows=db.query(VERIFIED_READ+" WHERE a.user_id=? AND a.id=?",PriceAlerts::verified,owner(email,false).getId(),id.toString());
        if(rows.size()!=1)throw missing();return rows.getFirst().view();
    }
    /** Exact owner-scoped recovery, independent of the current listing or quote source. */
    @Transactional(readOnly=true)
    public View inspectRequest(String email,String requestId){
        long uid=owner(email,false).getId();
        if(requestId==null||!requestId.matches("[A-Za-z0-9-]{16,80}"))
            throw fail(HttpStatus.BAD_REQUEST,"Invalid price alert request ID.");
        var rows=db.query(VERIFIED_READ+" WHERE a.user_id=? AND a.request_id=?",PriceAlerts::verified,uid,requestId.toLowerCase(Locale.ROOT));
        if(rows.size()!=1)throw missing();
        return rows.getFirst().view();
    }
    private static void bounds(int limit,int offset){if(limit<1||limit>100||offset<0||offset>100000)throw fail(HttpStatus.BAD_REQUEST,"Invalid alert page.");}
    @Transactional(readOnly=true)
    public List<View> list(String email,int limit,int offset){
        bounds(limit,offset);
        return db.query(VERIFIED_READ+" WHERE a.user_id=? ORDER BY a.created_at DESC,a.id LIMIT ? OFFSET ?",PriceAlerts::verified,owner(email,false).getId(),limit,offset).stream().map(Verified::view).toList();
    }
    @Transactional(readOnly=true)
    public List<History> history(String email,int limit,int offset){
        bounds(limit,offset);
        return triggerPage(owner(email,false).getId(),limit,offset).stream().map(Verified::history).toList();
    }
    private List<Verified> triggerPage(long uid,int limit,int offset){
        return db.query(VERIFIED_READ+" WHERE a.user_id=? AND (a.state='TRIGGERED' OR h.alert_id IS NOT NULL) ORDER BY h.triggered_at DESC,a.id LIMIT ? OFFSET ?",PriceAlerts::verified,uid,limit,offset);
    }
    /** One reconciled owned notification per triggered alert. */
    @Transactional(readOnly=true)
    public List<Notification> notifications(String email,int limit,int offset){
        bounds(limit,offset);
        return triggerPage(owner(email,false).getId(),limit,offset).stream().map(v->{
            var d=v.view().snapshot().definition();var h=v.history();
            return new Notification(d.id(),d.instrumentKey(),d.condition(),d.threshold(),h.price(),h.observedAt(),h.triggeredAt());
        }).toList();
    }
    public View cancel(String email,UUID id){
        long uid=owner(email,true).getId();var current=row(uid,id,true);var now=now();
        return PriceAlertTransition.cancel(current.snapshot(),uid,now).map(plan->apply(plan,null,now)).orElse(current);
    }
    /** Internal worker entry only: owner/id come from durable work; quote must be server-observed. */
    public View evaluate(long uid,UUID id,PriceAlertPolicy.Observation supplied){
        return evaluateOutcome(uid,id,supplied).view();
    }
    /** Distinguish a newly posted transition from an already-terminal row under the owner lock. */
    public record Evaluation(View view,boolean alreadyTerminal){}
    public Evaluation evaluateOutcome(long uid,UUID id,PriceAlertPolicy.Observation supplied){
        var user=users.findByIdForUpdate(uid).orElseThrow(PriceAlerts::missing);
        var current=row(uid,id,true);var d=current.snapshot().definition();
        Instant raw=clock.instant(),now=micros(raw);
        if(current.snapshot().state()!=PriceAlertTransition.State.ACTIVE)return new Evaluation(current,true);
        PriceAlertPolicy.Observation quote=null;
        if(now.isBefore(d.expiresAt())){
            if(!"ACTIVE".equals(user.getAccountStatus()))return new Evaluation(current,false);
            var identities=db.queryForList("SELECT instrument_key,exchange FROM stocks WHERE id=?",current.stockId());
            if(identities.size()!=1||!d.instrumentKey().equals(identities.getFirst().get("instrument_key")))return new Evaluation(current,false);
            var exchange=identities.getFirst().get("exchange");
            if(!Set.of("NSE","BSE").contains(exchange==null?"":exchange)||!d.instrumentKey().startsWith(exchange+"_EQ|"))return new Evaluation(current,false);
            if(supplied!=null&&supplied.observedAt()!=null&&!supplied.observedAt().isAfter(raw))
                quote=new PriceAlertPolicy.Observation(supplied.instrumentKey(),supplied.price(),micros(supplied.observedAt()));
        }
        var plan=PriceAlertTransition.evaluate(current.snapshot(),uid,quote,now);
        return new Evaluation(plan.isPresent()?apply(plan.get(),quote,now):current,false);
    }
    private View apply(PriceAlertTransition.Plan plan,PriceAlertPolicy.Observation quote,Instant now){
        var next=plan.next();String id=plan.alertId().toString();
        if(db.update("UPDATE paper_price_alerts SET state=?,revision=?,last_accepted_at=?,updated_at=? WHERE user_id=? AND id=? AND revision=? AND state='ACTIVE'",
                next.state().name(),next.revision(),next.lastAccepted()==null?null:Timestamp.from(next.lastAccepted()),Timestamp.from(now),plan.ownerId(),id,plan.expectedRevision())!=1)
            throw new IllegalStateException("Alert transition was not recorded.");
        if(plan.insertTriggerHistory()){
            if(quote==null||next.lastAccepted()==null||!next.lastAccepted().equals(quote.observedAt()))throw new IllegalStateException("Trigger evidence unavailable.");
            db.update("INSERT INTO paper_price_alert_history(alert_id,user_id,trigger_revision,quote_price,observed_at,triggered_at) VALUES(?,?,?,?,?,?)",
                    id,plan.ownerId(),next.revision(),quote.price(),Timestamp.from(quote.observedAt()),Timestamp.from(now));
        }
        return row(plan.ownerId(),plan.alertId(),true);
    }
}
