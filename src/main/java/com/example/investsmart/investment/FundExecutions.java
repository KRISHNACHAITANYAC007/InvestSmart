package com.example.investsmart.investment;

import com.example.investsmart.entity.User;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.*;
import java.sql.Timestamp;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Unregistered paper-only application of independently reviewed, already settled fund executions.
 * No order submission, pending NAV estimates, external I/O or assumed settlement dates.
 * Fractional holdings are derived from immutable owner-scoped execution rows, not equity lots.
 */
@Transactional
public class FundExecutions {
    private final UserRepository users;private final JdbcTemplate db;private final SettlementAccounting accounting;
    private final SettlementStatus settlement;private final Clock clock;private final Source source;
    public FundExecutions(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,Clock clock,Source source){
        this.users=users;this.db=db;this.accounting=accounting;this.settlement=settlement;this.clock=clock;this.source=Objects.requireNonNull(source);
    }
    public record Request(String requestId,String scheme,FundExecutionPolicy.Action action,BigDecimal amount){
        public Request{
            if(requestId==null||!requestId.matches("[A-Za-z0-9-]{16,80}")||!validScheme(scheme)||action==null||
                amount==null||amount.signum()<=0||amount.scale()<0||amount.scale()>(action==FundExecutionPolicy.Action.PURCHASE?2:6)||
                amount.setScale(action==FundExecutionPolicy.Action.PURCHASE?2:6).precision()>19)
                throw new IllegalArgumentException("Invalid paper fund request.");
            requestId=requestId.toLowerCase(Locale.ROOT);
        }
    }
    public record Reviewed(long owner,Request request,String executionId,LocalDate navDate,LocalDate settlementDate,FundExecutionPolicy.Evidence evidence){}
    /** Only a trusted local review store may implement this interface; never echo a caller's request as evidence. */
    @FunctionalInterface public interface Source {Optional<Reviewed> current(long owner,Request request,Instant now);}
    public record Posted(String id,String requestId,String executionId,String scheme,FundExecutionPolicy.Action action,BigDecimal requested,
            BigDecimal units,BigDecimal gross,BigDecimal fees,BigDecimal cash,BigDecimal unusedBudget,LocalDate navDate,LocalDate settlementDate){}
    private record Balance(BigDecimal units,Integer scale,Instant latest){}
    private static boolean validScheme(String s){return s!=null&&s.matches("[a-z0-9_.:-]{1,100}");}
    private static ResponseStatusException fail(HttpStatus status,String message){return new ResponseStatusException(status,message);}
    private static ResponseStatusException unavailable(){return fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed settled fund evidence unavailable or inconsistent.");}
    private User owner(String email,boolean lock){
        if(email==null||email.isBlank())throw fail(HttpStatus.UNAUTHORIZED,"Authenticated account required.");
        var u=(lock?users.findByEmailForUpdate(email):users.findByEmailIgnoreCase(email)).orElseThrow(()->fail(HttpStatus.UNAUTHORIZED,"Authenticated account required."));
        u.requireActive();return u;
    }
    private static Posted map(java.sql.ResultSet r,int n)throws java.sql.SQLException{
        return new Posted(r.getString("id"),r.getString("request_id"),r.getString("execution_id"),r.getString("scheme"),
            FundExecutionPolicy.Action.valueOf(r.getString("action_code")),r.getBigDecimal("requested_amount"),r.getBigDecimal("units"),
            r.getBigDecimal("gross"),r.getBigDecimal("fees"),r.getBigDecimal("cash"),r.getBigDecimal("unused_budget"),
            r.getDate("nav_date").toLocalDate(),r.getDate("settlement_date").toLocalDate());
    }
    private Optional<Posted> replay(long uid,Request r){
        var rows=db.query("SELECT * FROM paper_fund_executions WHERE user_id=? AND request_id=? FOR UPDATE",FundExecutions::map,uid,r.requestId());
        if(rows.isEmpty())return Optional.empty();
        var p=rows.getFirst();
        if(!p.scheme().equals(r.scheme())||p.action()!=r.action()||p.requested().compareTo(r.amount())!=0)
            throw fail(HttpStatus.CONFLICT,"Fund request ID already used for different details.");
        verifyCash(uid,p);
        return Optional.of(p);
    }
    private void verifyCash(long uid,Posted p){
        String ref="FUND:"+p.id();
        if(p.action()==FundExecutionPolicy.Action.PURCHASE){
            journal(uid,"RESERVE:PAYMENT:"+ref,"RESERVE",p.cash(),"PAYMENT",ref,"false");
            journal(uid,"SPEND:PAYMENT:"+ref+":FULL","SPEND",p.cash(),"PAYMENT",ref);
            if(db.queryForObject("SELECT COALESCE(SUM(remaining_amount),0) FROM settlement_allocations WHERE user_id=? AND reference_kind='PAYMENT' AND reference_id=?",BigDecimal.class,uid,ref).signum()!=0)throw unavailable();
        }else journal(uid,"CREDIT:"+ref,"SETTLED_CREDIT",p.cash(),null,null);
    }
    private void journal(long uid,String key,String action,BigDecimal amount,String kind,String ref,String... extra){
        String fingerprint=SettlementFunds.journalFingerprint(action,amount.setScale(2),kind,ref,extra);
        var rows=db.query("SELECT action,amount,reference_kind,reference_id,fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",
            (rs,n)->action.equals(rs.getString(1))&&amount.compareTo(rs.getBigDecimal(2))==0&&Objects.equals(kind,rs.getString(3))&&Objects.equals(ref,rs.getString(4))&&fingerprint.equals(rs.getString(5)),uid,key);
        if(rows.size()!=1||!rows.getFirst())throw unavailable();
    }
    private Balance balance(long uid,String scheme,boolean locked){
        // Bound work to 10,000 posted rows for this owner/scheme. Never silently truncate a holding.
        var rows=db.query("SELECT action_code,units,unit_scale,posted_at FROM paper_fund_executions WHERE user_id=? AND scheme=? ORDER BY posted_at,id LIMIT 10001"+(locked?" FOR UPDATE":""),(r,n)->{
            var time=r.getTimestamp("posted_at").toInstant();
            return new Balance("PURCHASE".equals(r.getString("action_code"))?r.getBigDecimal("units"):r.getBigDecimal("units").negate(),r.getInt("unit_scale"),time);
        },uid,scheme);
        if(rows.size()>10000||(locked&&rows.size()==10000))throw unavailable();
        BigDecimal units=BigDecimal.ZERO;Integer scale=null;Instant latest=null;
        for(var row:rows){
            if(scale!=null&&!scale.equals(row.scale()))throw unavailable();
            scale=row.scale();units=units.add(row.units());latest=row.latest();
        }
        if(units.signum()<0||units.setScale(6).precision()>19)throw unavailable();
        return new Balance(units,scale,latest);
    }
    @Transactional(readOnly=true)
    public BigDecimal holding(String email,String scheme){
        if(!validScheme(scheme))throw fail(HttpStatus.BAD_REQUEST,"Invalid scheme.");
        return balance(owner(email,false).getId(),scheme,false).units().setScale(6);
    }
    @Transactional(readOnly=true)
    public Posted inspect(String email,String id){
        var rows=db.query("SELECT * FROM paper_fund_executions WHERE user_id=? AND id=?",FundExecutions::map,owner(email,false).getId(),id);
        if(rows.isEmpty())throw fail(HttpStatus.NOT_FOUND,"Fund execution not found.");
        var p=rows.getFirst();verifyCash(owner(email,false).getId(),p);return p;
    }
    public Posted apply(String email,Request request){
        if(request==null)throw fail(HttpStatus.BAD_REQUEST,"Fund request required.");
        var user=owner(email,true);long uid=user.getId();
        var prior=replay(uid,request);if(prior.isPresent())return prior.get();
        Instant now=clock.instant();var reviewed=source.current(uid,request,now).orElseThrow(FundExecutions::unavailable);
        if(reviewed.owner()!=uid||!request.equals(reviewed.request())||reviewed.executionId()==null||!reviewed.executionId().matches("[a-z0-9_.:-]{1,120}")||reviewed.evidence()==null)
            throw unavailable();
        if(!db.queryForList("SELECT id FROM paper_fund_executions WHERE user_id=? AND execution_id=? FOR UPDATE",String.class,uid,reviewed.executionId()).isEmpty())
            throw fail(HttpStatus.CONFLICT,"Reviewed execution already posted.");
        var e=reviewed.evidence();var b=balance(uid,request.scheme(),true);
        if(e.nav()==null||e.postedAt()==null||(b.scale()!=null&&!b.scale().equals(e.nav().unitScale()))||
            (b.latest()!=null&&stamp(e.postedAt()).toInstant().isBefore(b.latest())))throw unavailable();
        if(e.nav().unitScale()<0||e.nav().unitScale()>6)throw unavailable();
        var result=request.action()==FundExecutionPolicy.Action.PURCHASE?
            FundExecutionPolicy.purchase(request.scheme(),request.amount(),reviewed.navDate(),reviewed.settlementDate(),e,now,true):
            FundExecutionPolicy.redemption(request.scheme(),request.amount(),b.units().setScale(e.nav().unitScale(),RoundingMode.UNNECESSARY),reviewed.navDate(),reviewed.settlementDate(),e,now,true);
        if(result==null)throw unavailable();
        BigDecimal after=b.units().add(request.action()==FundExecutionPolicy.Action.PURCHASE?result.units():result.units().negate());
        if(after.signum()<0||after.setScale(6).precision()>19)throw unavailable();
        var cash=settlement.summary(uid);
        if(!cash.initialized()||cash.settled()==null)throw unavailable();
        if(request.action()==FundExecutionPolicy.Action.PURCHASE&&cash.settled().compareTo(result.cash())<0)
            throw fail(HttpStatus.BAD_REQUEST,"Insufficient settled cash for fund purchase.");
        Instant checked=clock.instant();
        if(checked.isBefore(now)||!reviewed.equals(source.current(uid,request,checked).orElse(null)))throw unavailable();
        String id=UUID.randomUUID().toString();
        accounting.prepare(user);
        if(request.action()==FundExecutionPolicy.Action.PURCHASE)accounting.pay(user,"FUND:"+id,result.cash(),true);
        else accounting.credit(user,"FUND:"+id,result.cash());
        db.update("""
            INSERT INTO paper_fund_executions(id,user_id,request_id,execution_id,scheme,action_code,requested_amount,units,unit_scale,
            nav_price,gross,fees,cash,unused_budget,nav_date,settlement_date,nav_version,terms_version,execution_version,cash_rounding,
            nav_published_at,posted_at,applied_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,id,uid,request.requestId(),reviewed.executionId(),request.scheme(),request.action().name(),request.amount(),result.units(),e.nav().unitScale(),
            e.nav().price(),result.gross(),result.fees(),result.cash(),result.unusedBudget(),result.navDate(),result.settlementDate(),e.navVersion(),
            e.termsVersion(),e.executionVersion(),e.cashRounding().name(),stamp(e.navPublishedAt()),stamp(e.postedAt()),stamp(checked));
        return replay(uid,request).orElseThrow();
    }
    private static Timestamp stamp(Instant value){return Timestamp.from(value.truncatedTo(ChronoUnit.MICROS));}
}
