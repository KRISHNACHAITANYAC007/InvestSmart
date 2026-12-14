package com.example.investsmart.trading;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import com.example.investsmart.trading.SecuredOptionEarlyClosure.Kind;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Explicit final unassigned expiry evidence only. No inferred moneyness, calendar deadline,
 * assignment or deficit policy. Internal paper service; not registered for runtime use.
 */
@Transactional
public class SecuredOptionExpiry {
    private final UserRepository users;private final JdbcTemplate db;private final SettlementAccounting accounting;
    private final SettlementStatus settlement;private final SettlementLots lots;private final Clock clock;private final Source source;
    public SecuredOptionExpiry(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,SettlementLots lots,Clock clock,Source source){
        this.users=users;this.db=db;this.accounting=accounting;this.settlement=settlement;this.lots=lots;this.clock=clock;this.source=source;
    }
    public record Evidence(long ownerId,Kind kind,String positionId,String contractKey,String contractVersion,int units,LocalDate date,
        boolean finalUnassigned,BigDecimal fee,String feeVersion,String calendarVersion,String executionVersion,
        Instant cutoff,Instant finalizedAt,Instant publishedAt){}
    @FunctionalInterface public interface Source{Optional<Evidence> current(long owner,Kind kind,String id,Instant now);}
    public record Expired(String positionId,Kind kind,LocalDate date,BigDecimal fee,BigDecimal spent,BigDecimal released,
        BigDecimal additionalPaid,BigDecimal netOptionPnl,int sharesReleased){}
    private record Position(String key,String version,int units,LocalDate expiry,BigDecimal premium,BigDecimal cash,BigDecimal openingFee,
        Long stock,String share,Instant openedAt){}
    private static ResponseStatusException fail(HttpStatus status,String message){return new ResponseStatusException(status,message);}
    private static ResponseStatusException unavailable(){return fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed final unassigned expiry evidence unavailable or inconsistent.");}
    private static boolean version(String x){return x!=null&&x.matches("[A-Za-z0-9_.:-]{1,120}");}
    private static boolean money(BigDecimal x){return x!=null&&x.scale()>=0&&x.scale()<=2&&x.setScale(2).precision()<=19&&x.signum()>=0;}
    private static Timestamp stamp(Instant x){return Timestamp.from(x.truncatedTo(ChronoUnit.MICROS));}
    private Optional<Expired> history(long owner,Kind kind,String id){
        return db.query("SELECT * FROM paper_secured_option_expiries WHERE user_id=? AND kind=? AND position_id=?",
            (rs,n)->new Expired(id,kind,rs.getDate("expiry_date").toLocalDate(),rs.getBigDecimal("expiry_fee"),rs.getBigDecimal("cash_spent"),
                rs.getBigDecimal("cash_released"),rs.getBigDecimal("additional_paid"),rs.getBigDecimal("net_option_pnl"),rs.getInt("shares_released")),owner,kind.name(),id).stream().findFirst();
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Expired inspect(String email,Kind kind,String id){
        if(email==null||email.isBlank()||kind==null||id==null)throw fail(HttpStatus.NOT_FOUND,"Expiry unavailable.");
        var user=users.findByEmailIgnoreCase(email).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"Expiry unavailable."));user.requireActive();
        var saved=history(user.getId(),kind,id).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"Expiry unavailable."));
        SecuredOptionStatus.requireTerminal(db,user.getId(),kind,id,SecuredOptionStatus.State.EXPIRED_UNASSIGNED);
        return saved;
    }
    public Expired expire(String email,Kind kind,String id){
        if(email==null||email.isBlank()||kind==null||id==null)throw fail(HttpStatus.NOT_FOUND,"Position unavailable.");
        var user=users.findByEmailForUpdate(email).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"Position unavailable."));user.requireActive();long owner=user.getId();
        String table=kind==Kind.COVERED_CALL?"paper_covered_call_openings":"paper_secured_put_openings";
        var rows=db.query("SELECT * FROM "+table+" WHERE user_id=? AND id=? FOR UPDATE",(rs,n)->new Position(
            rs.getString("contract_key"),rs.getString("contract_version"),rs.getInt("units"),rs.getDate("expiry_date").toLocalDate(),
            rs.getBigDecimal("premium_price"),rs.getBigDecimal("collateral_cash"),rs.getBigDecimal("opening_fee"),
            kind==Kind.COVERED_CALL?rs.getLong("stock_id"):null,kind==Kind.COVERED_CALL?rs.getString("share_collateral_id"):null,rs.getTimestamp("opened_at").toInstant()),owner,id);
        if(rows.size()!=1)throw fail(HttpStatus.NOT_FOUND,"Position unavailable.");var p=rows.getFirst();
        var prior=history(owner,kind,id);
        if(prior.isPresent()){
            SecuredOptionStatus.requireTerminal(db,owner,kind,id,SecuredOptionStatus.State.EXPIRED_UNASSIGNED);
            return prior.get();
        }
        if(db.queryForObject("SELECT COUNT(*) FROM paper_secured_option_assignments WHERE user_id=? AND position_id=?",Integer.class,owner,id)>0)throw fail(HttpStatus.CONFLICT,"Position already assigned.");
        if(db.queryForObject("SELECT COUNT(*) FROM paper_secured_option_closures WHERE user_id=? AND position_id=?",Integer.class,owner,id)>0)
            throw fail(HttpStatus.CONFLICT,"Position already closed.");
        Instant now=clock.instant();var e=source.current(owner,kind,id,now).orElseThrow(SecuredOptionExpiry::unavailable);
        validate(owner,kind,id,p,e,now);
        for(String t:List.of("paper_covered_call_openings","paper_secured_put_openings","paper_secured_option_closures","paper_secured_option_expiries","paper_secured_option_assignments"))
            if(db.queryForObject("SELECT COUNT(*) FROM "+t+" WHERE user_id=? AND execution_version=?",Integer.class,owner,e.executionVersion())>0)
                throw fail(HttpStatus.CONFLICT,"Reviewed terminal identity already used.");
        var active=db.queryForList("SELECT version_id FROM settlement_calendar_active WHERE exchange_code=? AND segment_code='FNO' FOR UPDATE",String.class,p.key().substring(0,3));
        if(active.size()!=1||!e.calendarVersion().equals(active.getFirst())||
            db.queryForObject("SELECT COUNT(*) FROM settlement_calendar_days WHERE version_id=? AND calendar_date=? AND trading_open=TRUE",Integer.class,e.calendarVersion(),p.expiry())!=1)throw unavailable();
        var balance=settlement.summary(owner);
        if(!balance.initialized()||allocation(owner,kind,id).compareTo(p.cash())!=0)throw unavailable();
        if(db.queryForObject("SELECT COUNT(*) FROM settlement_allocations WHERE user_id=? AND reference_kind=? AND reference_id=? AND remaining_amount>0 AND source_key<>'SETTLED'",Integer.class,owner,kind.name(),id)!=0)throw unavailable();
        if(kind==Kind.COVERED_CALL){
            if(db.queryForObject("SELECT COUNT(*) FROM paper_share_collateral WHERE id=? AND user_id=? AND stock_id=? AND reference_id=? AND units=?",Integer.class,p.share(),owner,p.stock(),id,p.units())!=1)throw unavailable();
            long eligible=db.queryForObject("SELECT COALESCE(SUM(remaining_units),0) FROM settlement_lots WHERE user_id=? AND stock_id=? AND settled=TRUE AND cost_amount IS NOT NULL",Long.class,owner,p.stock());
            long pledged=lots.protectedUnits(owner,p.stock());
            var held=lots.units(owner,p.stock());
            long aggregate=db.queryForObject("SELECT COALESCE(SUM(quantity),0) FROM holdings WHERE user_id=? AND stock_id=?",Long.class,owner,p.stock());
            if(eligible<pledged||pledged<p.units()||aggregate!=held.settled()+held.unsettled())throw unavailable();
        }
        Instant checked=clock.instant();if(checked.isBefore(now)||!e.equals(source.current(owner,kind,id,checked).orElse(null)))throw unavailable();
        validate(owner,kind,id,p,e,checked);
        BigDecimal spent=p.cash().min(e.fee()),released=p.cash().subtract(spent),additional=e.fee().subtract(spent);
        BigDecimal pnl=p.premium().multiply(BigDecimal.valueOf(p.units())).subtract(p.openingFee()).subtract(e.fee()).setScale(2);
        if(pnl.precision()>19)throw unavailable();
        if(balance.settled()==null||balance.settled().compareTo(additional)<0)throw fail(HttpStatus.BAD_REQUEST,"Insufficient settled cash for reviewed expiry fee.");
        accounting.prepare(user);
        accounting.spend(user,kind.name(),id,spent,"EXPIRY:FEE");
        accounting.pay(user,"SECURED_EXPIRY:"+id,additional,true);
        accounting.release(user,kind.name(),id,released,"EXPIRY:FINAL");
        if(allocation(owner,kind,id).signum()!=0)throw new IllegalStateException("Secured expiry allocation did not reconcile.");
        db.update("""
            INSERT INTO paper_secured_option_expiries(position_id,user_id,kind,expiry_date,units,cash_before,cash_spent,cash_released,
              additional_paid,expiry_fee,net_option_pnl,share_collateral_id,shares_released,contract_version,calendar_version,execution_version,
              fee_version,expiry_cutoff,finalized_at,published_at,applied_at)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,id,owner,kind.name(),p.expiry(),p.units(),p.cash(),spent,released,additional,e.fee(),pnl,p.share(),kind==Kind.COVERED_CALL?p.units():0,
            p.version(),e.calendarVersion(),e.executionVersion(),e.feeVersion(),stamp(e.cutoff()),stamp(e.finalizedAt()),stamp(e.publishedAt()),stamp(checked));
        return history(owner,kind,id).orElseThrow();
    }
    private BigDecimal allocation(long owner,Kind kind,String id){
        return db.queryForObject("SELECT COALESCE(SUM(remaining_amount),0) FROM settlement_allocations WHERE user_id=? AND reference_kind=? AND reference_id=?",BigDecimal.class,owner,kind.name(),id).setScale(2);
    }
    private static void validate(long owner,Kind kind,String id,Position p,Evidence e,Instant now){
        if(e.ownerId()!=owner||e.kind()!=kind||!id.equals(e.positionId())||!p.key().equals(e.contractKey())||!p.version().equals(e.contractVersion())||
            e.units()!=p.units()||!p.expiry().equals(e.date())||!e.finalUnassigned()||!money(e.fee())||!version(e.feeVersion())||
            !version(e.calendarVersion())||!version(e.executionVersion())||e.cutoff()==null||e.finalizedAt()==null||e.publishedAt()==null||
            !e.cutoff().atZone(SettlementCalendar.INDIA).toLocalDate().equals(p.expiry())||e.cutoff().isBefore(p.openedAt())||
            e.finalizedAt().isBefore(e.cutoff())||e.publishedAt().isBefore(e.finalizedAt())||e.publishedAt().isAfter(now))throw unavailable();
    }
}
