package com.example.investsmart.trading;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Internal full-position buyback only. Immutable opening and share reservation records survive closure.
 * No registered bean, provider calls, partial close, expiry, assignment or inferred deficit policy.
 */
@Transactional
public class SecuredOptionEarlyClosure {
    public enum Kind { COVERED_CALL, SECURED_PUT }
    private static final BigDecimal ZERO=new BigDecimal("0.00");
    private final UserRepository users;private final JdbcTemplate db;private final SettlementAccounting accounting;
    private final SettlementStatus settlement;private final SettlementCalendar calendar;private final Clock clock;private final Source source;
    public SecuredOptionEarlyClosure(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,SettlementCalendar calendar,Clock clock,Source source){
        this.users=users;this.db=db;this.accounting=accounting;this.settlement=settlement;this.calendar=calendar;this.clock=clock;this.source=source;
    }
    public record Evidence(long ownerId,String positionId,Kind kind,String contractKey,String contractVersion,int units,
        LocalDate date,BigDecimal price,BigDecimal fee,String feeVersion,String calendarVersion,String executionVersion,
        boolean executedBuy,Instant sessionOpen,Instant sessionClose,Instant executedAt,Instant publishedAt){}
    @FunctionalInterface public interface Source { Optional<Evidence> current(long owner,Kind kind,String id,Instant now); }
    public record Closed(String positionId,Kind kind,LocalDate date,BigDecimal price,BigDecimal buybackCost,BigDecimal fee,
        BigDecimal spent,BigDecimal released,BigDecimal additionalPaid,BigDecimal netOptionPnl,int sharesReleased){}
    private record Position(String key,String version,int units,LocalDate opened,LocalDate expiry,BigDecimal premium,BigDecimal tick,
        BigDecimal cash,BigDecimal openingFee,Long stock,String share,Instant openedAt){}
    private static ResponseStatusException fail(HttpStatus status,String message){return new ResponseStatusException(status,message);}
    private static ResponseStatusException unavailable(){return fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed full-position secured-option buyback evidence unavailable or inconsistent.");}
    private static boolean exact(BigDecimal x,boolean positive){return x!=null&&x.scale()>=0&&x.scale()<=2&&x.setScale(2).precision()<=19&&(positive?x.signum()>0:x.signum()>=0);}
    private static boolean version(String x){return x!=null&&x.matches("[A-Za-z0-9_.:-]{1,120}");}
    private static Timestamp stamp(Instant x){return Timestamp.from(x.truncatedTo(ChronoUnit.MICROS));}
    private Optional<Closed> history(long owner,Kind kind,String id){
        return db.query("SELECT * FROM paper_secured_option_closures WHERE user_id=? AND kind=? AND position_id=?",(rs,n)->new Closed(id,kind,
            rs.getDate("close_date").toLocalDate(),rs.getBigDecimal("close_price"),rs.getBigDecimal("buyback_cost"),rs.getBigDecimal("close_fee"),
            rs.getBigDecimal("cash_spent"),rs.getBigDecimal("cash_released"),rs.getBigDecimal("additional_paid"),rs.getBigDecimal("net_option_pnl"),rs.getInt("shares_released")),owner,kind.name(),id).stream().findFirst();
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Closed inspect(String email,Kind kind,String id){
        var user=users.findByEmailIgnoreCase(email).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"Closure unavailable."));user.requireActive();
        var saved=history(user.getId(),kind,id).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"Closure unavailable."));
        SecuredOptionStatus.requireTerminal(db,user.getId(),kind,id,SecuredOptionStatus.State.BOUGHT_BACK);
        return saved;
    }
    public Closed close(String email,Kind kind,String id){
        if(email==null||email.isBlank()||kind==null||id==null)throw fail(HttpStatus.NOT_FOUND,"Position unavailable.");
        var user=users.findByEmailForUpdate(email).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"Position unavailable."));user.requireActive();long owner=user.getId();
        String table=kind==Kind.COVERED_CALL?"paper_covered_call_openings":"paper_secured_put_openings";
        var rows=db.query("SELECT * FROM "+table+" WHERE user_id=? AND id=? FOR UPDATE",(rs,n)->new Position(
            rs.getString("contract_key"),rs.getString("contract_version"),rs.getInt("units"),rs.getDate("opened_date").toLocalDate(),rs.getDate("expiry_date").toLocalDate(),
            rs.getBigDecimal("premium_price"),rs.getBigDecimal("price_tick"),rs.getBigDecimal("collateral_cash"),rs.getBigDecimal("opening_fee"),
            kind==Kind.COVERED_CALL?rs.getLong("stock_id"):null,kind==Kind.COVERED_CALL?rs.getString("share_collateral_id"):null,rs.getTimestamp("opened_at").toInstant()),owner,id);
        if(rows.size()!=1)throw fail(HttpStatus.NOT_FOUND,"Position unavailable.");var p=rows.getFirst();
        var prior=history(owner,kind,id);
        if(prior.isPresent()){
            SecuredOptionStatus.requireTerminal(db,owner,kind,id,SecuredOptionStatus.State.BOUGHT_BACK);
            return prior.get();
        }
        if(db.queryForObject("SELECT COUNT(*) FROM paper_secured_option_assignments WHERE user_id=? AND position_id=?",Integer.class,owner,id)>0)throw fail(HttpStatus.CONFLICT,"Position already assigned.");
        if(db.queryForObject("SELECT COUNT(*) FROM paper_secured_option_expiries WHERE user_id=? AND position_id=?",Integer.class,owner,id)>0)throw fail(HttpStatus.CONFLICT,"Position already expired.");
        Instant now=clock.instant();var e=source.current(owner,kind,id,now).orElseThrow(SecuredOptionEarlyClosure::unavailable);
        validate(owner,kind,id,p,e,now);
        for(String t:List.of("paper_covered_call_openings","paper_secured_put_openings","paper_secured_option_closures","paper_secured_option_expiries","paper_secured_option_assignments"))
            if(db.queryForObject("SELECT COUNT(*) FROM "+t+" WHERE user_id=? AND execution_version=?",Integer.class,owner,e.executionVersion())>0)
                throw fail(HttpStatus.CONFLICT,"Reviewed execution already used.");
        var next=calendar.next(p.key().substring(0,3),"FNO",e.date());
        if(!"READY".equals(next.status())||!e.calendarVersion().equals(next.versionId()))throw unavailable();
        var active=db.queryForList("SELECT version_id FROM settlement_calendar_active WHERE exchange_code=? AND segment_code='FNO' FOR UPDATE",String.class,p.key().substring(0,3));
        if(active.size()!=1||!e.calendarVersion().equals(active.getFirst()))throw unavailable();
        var balance=settlement.summary(owner);
        if(!balance.initialized()||allocation(owner,kind,id).compareTo(p.cash())!=0)throw unavailable();
        if(db.queryForObject("SELECT COUNT(*) FROM settlement_allocations WHERE user_id=? AND reference_kind=? AND reference_id=? AND remaining_amount>0 AND source_key<>'SETTLED'",Integer.class,owner,kind.name(),id)!=0)throw unavailable();
        if(kind==Kind.COVERED_CALL){
            if(db.queryForObject("SELECT COUNT(*) FROM paper_share_collateral WHERE id=? AND user_id=? AND stock_id=? AND reference_id=? AND units=?",Integer.class,p.share(),owner,p.stock(),id,p.units())!=1)throw unavailable();
            long eligible=db.queryForObject("SELECT COALESCE(SUM(remaining_units),0) FROM settlement_lots WHERE user_id=? AND stock_id=? AND settled=TRUE AND cost_amount IS NOT NULL",Long.class,owner,p.stock());
            long pledged=db.queryForObject("SELECT COALESCE(SUM(s.units),0) FROM paper_share_collateral s WHERE s.user_id=? AND s.stock_id=? AND NOT EXISTS(SELECT 1 FROM paper_secured_option_closures c WHERE c.user_id=s.user_id AND c.position_id=s.reference_id AND c.share_collateral_id=s.id AND c.kind='COVERED_CALL') AND NOT EXISTS(SELECT 1 FROM paper_secured_option_expiries e WHERE e.user_id=s.user_id AND e.position_id=s.reference_id AND e.share_collateral_id=s.id AND e.kind='COVERED_CALL') AND NOT EXISTS(SELECT 1 FROM paper_secured_option_assignments a WHERE a.user_id=s.user_id AND a.position_id=s.reference_id AND a.share_collateral_id=s.id AND a.stock_id=s.stock_id AND a.kind='COVERED_CALL' AND a.shares_delivered=s.units)",Long.class,owner,p.stock());
            if(eligible<pledged||pledged<p.units())throw unavailable();
        }
        Instant checked=clock.instant();if(checked.isBefore(now)||!e.equals(source.current(owner,kind,id,checked).orElse(null)))throw unavailable();
        validate(owner,kind,id,p,e,checked);
        BigDecimal cost=e.price().multiply(BigDecimal.valueOf(p.units())).setScale(2),total=cost.add(e.fee());
        BigDecimal spent=p.cash().min(total),released=p.cash().subtract(spent),additional=total.subtract(spent);
        BigDecimal pnl=p.premium().multiply(BigDecimal.valueOf(p.units())).subtract(p.openingFee()).subtract(total).setScale(2);
        if(total.precision()>19||pnl.precision()>19)throw unavailable();
        // No guessed liquidation or debt policy: unsupported shortfall leaves position and collateral unchanged.
        if(balance.settled()==null||balance.settled().compareTo(additional)<0)throw fail(HttpStatus.BAD_REQUEST,"Insufficient settled cash for reviewed buyback.");
        accounting.prepare(user);
        accounting.spend(user,kind.name(),id,spent,"CLOSE:BUYBACK");
        accounting.pay(user,"SECURED_CLOSE:"+id,additional,true);
        accounting.release(user,kind.name(),id,released,"CLOSE:FINAL");
        if(allocation(owner,kind,id).signum()!=0)throw new IllegalStateException("Secured option allocation did not reconcile.");
        db.update("""
            INSERT INTO paper_secured_option_closures(position_id,user_id,kind,close_date,units,close_price,price_tick,buyback_cost,close_fee,
              cash_before,cash_spent,cash_released,additional_paid,net_option_pnl,share_collateral_id,shares_released,
              contract_version,calendar_version,execution_version,fee_version,executed_at,published_at,applied_at)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,id,owner,kind.name(),e.date(),p.units(),e.price(),p.tick(),cost,e.fee(),p.cash(),spent,released,additional,pnl,p.share(),
            kind==Kind.COVERED_CALL?p.units():0,p.version(),e.calendarVersion(),e.executionVersion(),e.feeVersion(),stamp(e.executedAt()),stamp(e.publishedAt()),stamp(checked));
        return history(owner,kind,id).orElseThrow();
    }
    private BigDecimal allocation(long owner,Kind kind,String id){
        return db.queryForObject("SELECT COALESCE(SUM(remaining_amount),0) FROM settlement_allocations WHERE user_id=? AND reference_kind=? AND reference_id=?",BigDecimal.class,owner,kind.name(),id).setScale(2);
    }
    private static void validate(long owner,Kind kind,String id,Position p,Evidence e,Instant now){
        if(e.ownerId()!=owner||e.kind()!=kind||!id.equals(e.positionId())||!p.key().equals(e.contractKey())||!p.version().equals(e.contractVersion())||
            e.units()!=p.units()||!e.executedBuy()||e.date()==null||e.date().isBefore(p.opened())||!e.date().isBefore(p.expiry())||
            !version(e.executionVersion())||!version(e.calendarVersion())||!version(e.feeVersion())||!exact(e.price(),true)||e.price().compareTo(new BigDecimal("10000000"))>0||
            e.price().remainder(p.tick()).signum()!=0||!exact(e.fee(),false)||e.sessionOpen()==null||e.sessionClose()==null||e.executedAt()==null||e.publishedAt()==null||
            !e.sessionOpen().isBefore(e.sessionClose())||e.executedAt().isBefore(e.sessionOpen())||!e.executedAt().isBefore(e.sessionClose())||
            e.executedAt().isBefore(p.openedAt())||e.publishedAt().isBefore(e.executedAt())||e.publishedAt().isAfter(now)||
            !e.sessionOpen().atZone(SettlementCalendar.INDIA).toLocalDate().equals(e.date())||!e.sessionClose().atZone(SettlementCalendar.INDIA).toLocalDate().equals(e.date()))throw unavailable();
    }
}
