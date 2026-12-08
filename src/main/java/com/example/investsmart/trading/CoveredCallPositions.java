package com.example.investsmart.trading;

import com.example.investsmart.entity.User;
import com.example.investsmart.investment.ListedIdentityBoundary;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.repository.StockRepository;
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

/** Internal physically settled covered call opening only.
 * Not registered: assignment, closure, release, reporting and source acceptance are separate gates.
 * The source supplies reviewed owner/request-bound local executed paper facts, never remote I/O under the user lock.
 * executionVersion is the unique immutable identity of that owner's execution, not a generic feed version.
 * Premium is a restricted settlement obligation, never available to fund its own collateral.
 */
@Transactional
public class CoveredCallPositions {
    public static final String KIND="COVERED_CALL";
    private final UserRepository users;
    private final JdbcTemplate db;
    private final SettlementAccounting accounting;
    private final StockRepository stocks;
    private final SettlementLots lots;
    private final SettlementStatus settlement;
    private final SettlementCalendar calendar;
    private final Clock clock;
    private final EvidenceSource source;
    public CoveredCallPositions(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,
            SettlementStatus settlement,SettlementCalendar calendar,Clock clock,EvidenceSource source,StockRepository stocks,SettlementLots lots){
        this.users=Objects.requireNonNull(users);this.db=Objects.requireNonNull(db);this.accounting=Objects.requireNonNull(accounting);
        this.settlement=Objects.requireNonNull(settlement);this.calendar=Objects.requireNonNull(calendar);
        this.clock=Objects.requireNonNull(clock);this.source=Objects.requireNonNull(source);this.stocks=Objects.requireNonNull(stocks);this.lots=Objects.requireNonNull(lots);
    }
    public record Request(String requestId,String contractKey,int units){
        public Request{
            if(requestId==null||!requestId.matches("[A-Za-z0-9-]{16,80}")||contractKey==null||
                !contractKey.matches("(NSE|BSE)_FO\\|[0-9]{1,30}")||units<1||units>1000000)
                throw new IllegalArgumentException("Invalid covered call request.");
            requestId=requestId.toLowerCase(Locale.ROOT);
        }
    }
    public record Evidence(long ownerId,String requestId,SecuredOptionCoverage.Contract contract,int executedUnits,
            LocalDate sessionDate,BigDecimal premiumPrice,BigDecimal tick,int requiredShares,BigDecimal requiredCash,BigDecimal openingFee,
            String contractVersion,String sessionVersion,String collateralVersion,String executionVersion,String calendarVersion,
            boolean executedSell,Instant observedAt,Instant sessionOpen,Instant sessionClose){}
    @FunctionalInterface public interface EvidenceSource { Optional<Evidence> current(long ownerId,Request request,Instant now); }
    public record Opening(String id,long ownerId,String requestId,String contractKey,String deliverableKey,int units,
            LocalDate expiry,BigDecimal strike,BigDecimal premium,long stockId,String shareCollateralId,int collateralUnits,BigDecimal cashCollateral,BigDecimal fee){}
    private static ResponseStatusException fail(HttpStatus status,String message){return new ResponseStatusException(status,message);}
    private User owner(String email,boolean lock){
        if(email==null||email.isBlank())throw fail(HttpStatus.UNAUTHORIZED,"Authenticated account required.");
        var u=(lock?users.findByEmailForUpdate(email):users.findByEmailIgnoreCase(email)).orElseThrow(()->fail(HttpStatus.UNAUTHORIZED,"Authenticated account required."));
        u.requireActive();return u;
    }
    private static Opening map(java.sql.ResultSet rs,int n)throws java.sql.SQLException{
        return new Opening(rs.getString("id"),rs.getLong("user_id"),rs.getString("request_id"),rs.getString("contract_key"),
            rs.getString("deliverable_key"),rs.getInt("units"),rs.getDate("expiry_date").toLocalDate(),
            rs.getBigDecimal("strike_price"),rs.getBigDecimal("premium_price"),rs.getLong("stock_id"),rs.getString("share_collateral_id"),rs.getInt("collateral_units"),rs.getBigDecimal("collateral_cash"),rs.getBigDecimal("opening_fee"));
    }
    private Optional<Opening> replay(long uid,Request r){
        var rows=db.query("SELECT * FROM paper_covered_call_openings WHERE user_id=? AND request_id=? FOR UPDATE",CoveredCallPositions::map,uid,r.requestId());
        if(rows.isEmpty())return Optional.empty();
        var row=rows.getFirst();
        if(!row.contractKey().equals(r.contractKey())||row.units()!=r.units())
            throw fail(HttpStatus.CONFLICT,"Request ID already used for different covered call details.");
        return Optional.of(row);
    }
    @Transactional(readOnly=true)
    public Opening inspect(String email,String id){
        var rows=db.query("SELECT * FROM paper_covered_call_openings WHERE user_id=? AND id=?",CoveredCallPositions::map,owner(email,false).getId(),id);
        if(rows.isEmpty())throw fail(HttpStatus.NOT_FOUND,"Covered call opening not found.");
        return rows.getFirst();
    }
    public Opening open(String email,Request r){
        if(r==null)throw fail(HttpStatus.BAD_REQUEST,"Covered call request required.");
        var user=owner(email,true);long uid=user.getId();
        ListedIdentityBoundary.lock(db);
        var prior=replay(uid,r);if(prior.isPresent())return prior.get();
        Instant now=clock.instant();
        var e=source.current(uid,r,now).orElseThrow(()->fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed covered call evidence unavailable."));
        validate(uid,r,e,now);
        if(!ListedIdentityBoundary.availableForDerivative(db,e.contract().deliverableKey()))
            throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed derivative deliverable conflicts with listed investment history.");
        if(db.queryForObject("SELECT COUNT(*) FROM paper_covered_call_openings WHERE user_id=? AND execution_version=?",Integer.class,uid,e.executionVersion())>0)
            throw fail(HttpStatus.CONFLICT,"Reviewed execution already used for a covered call opening.");
        // A reviewed immutable execution identity may not be reused in either secured option product.
        if(db.queryForObject("SELECT COUNT(*) FROM paper_secured_put_openings WHERE user_id=? AND execution_version=?",Integer.class,uid,e.executionVersion())>0)
            throw fail(HttpStatus.CONFLICT,"Reviewed execution already used for a secured put opening.");
        if(db.queryForObject("SELECT COUNT(*) FROM paper_secured_option_closures WHERE user_id=? AND execution_version=?",Integer.class,uid,e.executionVersion())>0)
            throw fail(HttpStatus.CONFLICT,"Reviewed execution already used for a secured option closure.");
        if(db.queryForObject("SELECT COUNT(*) FROM paper_secured_option_expiries WHERE user_id=? AND execution_version=?",Integer.class,uid,e.executionVersion())>0)
            throw fail(HttpStatus.CONFLICT,"Reviewed execution already used for a secured option expiry.");
        if(db.queryForObject("SELECT COUNT(*) FROM paper_secured_option_assignments WHERE user_id=? AND execution_version=?",Integer.class,uid,e.executionVersion())>0)
            throw fail(HttpStatus.CONFLICT,"Reviewed execution already used for a secured option assignment.");
        var balance=settlement.summary(uid);
        if(!balance.initialized()||balance.settled()==null)throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Initialized settlement account required.");
        if(balance.settled().compareTo(e.requiredCash().add(e.openingFee()))<0)
            throw fail(HttpStatus.BAD_REQUEST,"Insufficient settled cash for covered call collateral and fee.");
        Instant checked=clock.instant();
        if(checked.isBefore(now)||!e.equals(source.current(uid,r,checked).orElse(null)))throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed covered call evidence changed.");
        validate(uid,r,e,checked);
        String exchange=r.contractKey().substring(0,3);
        var next=calendar.next(exchange,"FNO",e.sessionDate());
        if(!"READY".equals(next.status())||!e.calendarVersion().equals(next.versionId()))
            throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed FNO settlement calendar unavailable or changed.");
        String id=UUID.randomUUID().toString(),premiumRef="COVERED_CALL_PREMIUM:"+id;
        var c=e.contract();
        var stock=stocks.findByInstrumentKey(c.deliverableKey()).orElseThrow(()->fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed deliverable listing unavailable."));
        if(!c.deliverableKey().equals(stock.getInstrumentKey())||!exchange.equals(stock.getExchange())||
            !ListedIdentityBoundary.currentDeliverable(db,stock.getId(),c.deliverableKey(),exchange))
            throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed deliverable listing inconsistent.");
        accounting.prepare(user);
        SettlementLots.Collateral share;
        try{share=lots.reserveDeliveredCollateral(uid,stock.getId(),id,e.requiredShares());}
        catch(IllegalArgumentException rejected){throw fail(HttpStatus.BAD_REQUEST,rejected.getMessage());}
        accounting.reserve(user,KIND,id,e.requiredCash(),false);
        accounting.pay(user,"COVERED_CALL_OPEN:"+id,e.openingFee(),true);
        accounting.pending(user,premiumRef,exchange,"FNO",e.sessionDate(),e.premiumPrice().multiply(BigDecimal.valueOf(r.units())),true);
        String postedCalendar=db.queryForObject("SELECT calendar_version FROM settlement_obligations WHERE user_id=? AND source_key=?",String.class,uid,premiumRef);
        if(!e.calendarVersion().equals(postedCalendar))throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed FNO settlement calendar changed.");
        db.update("""
            INSERT INTO paper_covered_call_openings(id,user_id,request_id,contract_key,deliverable_key,stock_id,share_collateral_id,collateral_units,units,lot_size,freeze_quantity,
              expiry_date,opened_date,strike_price,premium_price,price_tick,collateral_cash,opening_fee,
              contract_version,session_version,collateral_version,execution_version,calendar_version,observed_at,opened_at)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,id,uid,r.requestId(),r.contractKey(),c.deliverableKey(),stock.getId(),share.id(),share.units(),r.units(),c.lotSize(),c.freezeQuantity(),c.expiry(),e.sessionDate(),
            c.strike(),e.premiumPrice(),e.tick(),e.requiredCash(),e.openingFee(),e.contractVersion(),e.sessionVersion(),e.collateralVersion(),
            e.executionVersion(),e.calendarVersion(),Timestamp.from(e.observedAt().truncatedTo(ChronoUnit.MICROS)),Timestamp.from(checked.truncatedTo(ChronoUnit.MICROS)));
        return replay(uid,r).orElseThrow();
    }
    private static boolean exact(BigDecimal v,boolean positive){
        return v!=null&&v.scale()>=0&&v.scale()<=2&&v.precision()<=19&&v.setScale(2).precision()<=19&&(positive?v.signum()>0:v.signum()>=0);
    }
    private static boolean version(String s){return s!=null&&s.matches("[A-Za-z0-9_.:-]{1,120}");}
    private static void validate(long uid,Request r,Evidence e,Instant now){
        var c=e.contract();
        if(e.ownerId()!=uid||!r.requestId().equals(e.requestId())||c==null||c.type()!=SecuredOptionCoverage.Type.COVERED_CALL||!r.contractKey().equals(c.optionKey())||
            !e.executedSell()||e.executedUnits()!=r.units()||c.lotSize()<1||r.units()%c.lotSize()!=0||
            e.sessionDate()==null||!e.sessionDate().equals(now.atZone(SettlementCalendar.INDIA).toLocalDate())||
            !exact(e.premiumPrice(),true)||!exact(e.tick(),true)||e.premiumPrice().compareTo(new BigDecimal("10000000"))>0||
            e.premiumPrice().remainder(e.tick()).signum()!=0||e.requiredShares()!=r.units()||!exact(e.requiredCash(),false)||!exact(e.openingFee(),false)||
            e.requiredCash().add(e.openingFee()).setScale(2).precision()>19||
            e.premiumPrice().multiply(BigDecimal.valueOf(r.units())).setScale(2).precision()>19||
            !version(e.contractVersion())||!version(e.sessionVersion())||!version(e.collateralVersion())||!version(e.executionVersion())||!version(e.calendarVersion())||
            e.observedAt()==null||e.observedAt().isAfter(now)||e.observedAt().isBefore(now.minusSeconds(60))||
            e.sessionOpen()==null||e.sessionClose()==null||now.isBefore(e.sessionOpen())||!now.isBefore(e.sessionClose())||
            e.observedAt().isBefore(e.sessionOpen())||!e.sessionOpen().atZone(SettlementCalendar.INDIA).toLocalDate().equals(e.sessionDate())||
            !e.sessionClose().atZone(SettlementCalendar.INDIA).toLocalDate().equals(e.sessionDate()))
            throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed covered call evidence unavailable or inconsistent.");
        // Require the full deliverable quantity and explicitly reviewed additional cash (including explicit zero).
        var coverage=SecuredOptionCoverage.preview(uid,c,r.units()/c.lotSize(),
            new SecuredOptionCoverage.Snapshot(uid,c.deliverableKey(),e.requiredShares(),e.requiredCash()),e.sessionDate(),true);
        if(coverage.status()!=SecuredOptionCoverage.Status.FITS_SNAPSHOT)
            throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed share collateral does not cover the full call obligation.");
    }
}
