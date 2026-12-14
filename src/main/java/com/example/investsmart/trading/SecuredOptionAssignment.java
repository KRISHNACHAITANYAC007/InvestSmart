package com.example.investsmart.trading;

import com.example.investsmart.entity.*;
import com.example.investsmart.investment.ListedIdentityBoundary;
import com.example.investsmart.repository.*;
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

/** Full physical assignment with explicitly reviewed final assignment AND posted cash/share transfer.
 * No price, exercise, partial delivery, settlement-date or deficit inference. Unregistered paper-only service.
 */
@Transactional
public class SecuredOptionAssignment {
    private static final BigDecimal ZERO=new BigDecimal("0.00");
    private final UserRepository users;private final StockRepository stocks;private final HoldingRepository holdings;private final OrderRepository orders;
    private final JdbcTemplate db;private final SettlementAccounting accounting;private final SettlementStatus settlement;private final SettlementLots lots;
    private final Clock clock;private final Source source;
    public SecuredOptionAssignment(UserRepository users,StockRepository stocks,HoldingRepository holdings,OrderRepository orders,JdbcTemplate db,
            SettlementAccounting accounting,SettlementStatus settlement,SettlementLots lots,Clock clock,Source source){
        this.users=users;this.stocks=stocks;this.holdings=holdings;this.orders=orders;this.db=db;this.accounting=accounting;this.settlement=settlement;this.lots=lots;this.clock=clock;this.source=source;
    }
    public record Evidence(long ownerId,Kind kind,String positionId,String contractKey,String contractVersion,String deliverableKey,int units,
        LocalDate expiry,LocalDate settlementDate,BigDecimal strike,BigDecimal cashPaid,BigDecimal cashReceived,int sharesDelivered,int sharesReceived,
        boolean finalAssigned,boolean cashAndSharesPosted,BigDecimal fee,String feeVersion,String calendarVersion,String executionVersion,String transferVersion,
        Instant cutoff,Instant finalizedAt,Instant postedAt,Instant publishedAt){}
    @FunctionalInterface public interface Source{Optional<Evidence> current(long owner,Kind kind,String id,Instant now);}
    public record Assigned(String positionId,Kind kind,long stockId,int units,LocalDate settlementDate,BigDecimal strike,BigDecimal notional,
        BigDecimal spent,BigDecimal released,BigDecimal additionalPaid,BigDecimal received,BigDecimal fee,BigDecimal netPremium,long equityOrderId){}
    private record Position(String key,String version,String deliverable,int units,LocalDate expiry,BigDecimal strike,BigDecimal premium,
        BigDecimal cash,BigDecimal openingFee,Long stock,String share,Instant openedAt){}
    private static ResponseStatusException fail(HttpStatus status,String message){return new ResponseStatusException(status,message);}
    private static ResponseStatusException unavailable(){return fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed final physical assignment and posted transfer evidence unavailable or inconsistent.");}
    private static boolean version(String x){return x!=null&&x.matches("[A-Za-z0-9_.:-]{1,120}");}
    private static boolean money(BigDecimal x){return x!=null&&x.scale()>=0&&x.scale()<=2&&x.setScale(2).precision()<=19&&x.signum()>=0;}
    private static Timestamp stamp(Instant x){return Timestamp.from(x.truncatedTo(ChronoUnit.MICROS));}
    private Optional<Assigned> history(long owner,Kind kind,String id){
        return db.query("SELECT * FROM paper_secured_option_assignments WHERE user_id=? AND kind=? AND position_id=?",
            (rs,n)->new Assigned(id,kind,rs.getLong("stock_id"),rs.getInt("units"),rs.getDate("settlement_date").toLocalDate(),rs.getBigDecimal("strike_price"),
                rs.getBigDecimal("notional"),rs.getBigDecimal("cash_spent"),rs.getBigDecimal("cash_released"),rs.getBigDecimal("additional_paid"),
                rs.getBigDecimal("cash_received"),rs.getBigDecimal("assignment_fee"),rs.getBigDecimal("net_premium"),rs.getLong("equity_order_id")),owner,kind.name(),id).stream().findFirst();
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Assigned inspect(String email,Kind kind,String id){
        if(email==null||email.isBlank()||kind==null||id==null)throw fail(HttpStatus.NOT_FOUND,"Assignment unavailable.");
        var user=users.findByEmailIgnoreCase(email).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"Assignment unavailable."));user.requireActive();
        var saved=history(user.getId(),kind,id).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"Assignment unavailable."));
        SecuredOptionStatus.requireTerminal(db,user.getId(),kind,id,SecuredOptionStatus.State.ASSIGNED);
        return saved;
    }
    public Assigned assign(String email,Kind kind,String id){
        if(email==null||email.isBlank()||kind==null||id==null)throw fail(HttpStatus.NOT_FOUND,"Position unavailable.");
        var user=users.findByEmailForUpdate(email).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"Position unavailable."));user.requireActive();long owner=user.getId();
        // Match the user -> identity -> opening order used by new physical positions.
        ListedIdentityBoundary.lock(db);
        boolean call=kind==Kind.COVERED_CALL;String table=call?"paper_covered_call_openings":"paper_secured_put_openings";
        var rows=db.query("SELECT * FROM "+table+" WHERE user_id=? AND id=? FOR UPDATE",(rs,n)->new Position(
            rs.getString("contract_key"),rs.getString("contract_version"),rs.getString("deliverable_key"),rs.getInt("units"),rs.getDate("expiry_date").toLocalDate(),
            rs.getBigDecimal("strike_price"),rs.getBigDecimal("premium_price"),rs.getBigDecimal("collateral_cash"),rs.getBigDecimal("opening_fee"),
            call?rs.getLong("stock_id"):null,call?rs.getString("share_collateral_id"):null,rs.getTimestamp("opened_at").toInstant()),owner,id);
        if(rows.size()!=1)throw fail(HttpStatus.NOT_FOUND,"Position unavailable.");var p=rows.getFirst();
        var prior=history(owner,kind,id);
        if(prior.isPresent()){
            SecuredOptionStatus.requireTerminal(db,owner,kind,id,SecuredOptionStatus.State.ASSIGNED);
            return prior.get();
        }
        for(String t:List.of("paper_secured_option_closures","paper_secured_option_expiries"))
            if(db.queryForObject("SELECT COUNT(*) FROM "+t+" WHERE user_id=? AND position_id=?",Integer.class,owner,id)>0)throw fail(HttpStatus.CONFLICT,"Position already terminal.");
        Instant now=clock.instant();var e=source.current(owner,kind,id,now).orElseThrow(SecuredOptionAssignment::unavailable);
        BigDecimal notional=p.strike().multiply(BigDecimal.valueOf(p.units())).setScale(2);
        validate(owner,kind,id,p,e,notional,now);
        for(String t:List.of("paper_covered_call_openings","paper_secured_put_openings","paper_secured_option_closures","paper_secured_option_expiries","paper_secured_option_assignments"))
            if(db.queryForObject("SELECT COUNT(*) FROM "+t+" WHERE user_id=? AND execution_version=?",Integer.class,owner,e.executionVersion())>0)
                throw fail(HttpStatus.CONFLICT,"Reviewed execution already used.");
        if(db.queryForObject("SELECT COUNT(*) FROM paper_secured_option_assignments WHERE user_id=? AND transfer_version=?",Integer.class,owner,e.transferVersion())>0)
            throw fail(HttpStatus.CONFLICT,"Reviewed transfer already used.");
        String exchange=p.key().substring(0,3);
        var active=db.queryForList("SELECT version_id FROM settlement_calendar_active WHERE exchange_code=? AND segment_code='FNO' FOR UPDATE",String.class,exchange);
        if(active.size()!=1||!e.calendarVersion().equals(active.getFirst())||
            db.queryForObject("SELECT COUNT(*) FROM settlement_calendar_days WHERE version_id=? AND calendar_date=? AND trading_open=TRUE",Integer.class,e.calendarVersion(),p.expiry())!=1||
            db.queryForObject("SELECT COUNT(*) FROM settlement_calendar_days WHERE version_id=? AND calendar_date=? AND settlement_open=TRUE",Integer.class,e.calendarVersion(),e.settlementDate())!=1)throw unavailable();
        var stock=stocks.findByInstrumentKey(p.deliverable()).orElseThrow(SecuredOptionAssignment::unavailable);
        if(!exchange.equals(stock.getExchange())||!p.deliverable().equals(stock.getInstrumentKey())||(call&&!Objects.equals(p.stock(),stock.getId())))throw unavailable();
        long sid=stock.getId();
        if(!ListedIdentityBoundary.currentDeliverable(db,sid,p.deliverable(),exchange))throw unavailable();
        // An existing covered call delivers already pledged shares; a put receives new shares.
        // Conflicting evidence must not convert the put obligation into an unreviewed acquisition.
        if(!call&&!ListedIdentityBoundary.availableForDerivative(db,p.deliverable()))throw unavailable();
        var balance=settlement.summary(owner);
        if(!balance.initialized()||allocation(owner,kind,id).compareTo(p.cash())!=0)throw unavailable();
        if(db.queryForObject("SELECT COUNT(*) FROM settlement_allocations WHERE user_id=? AND reference_kind=? AND reference_id=? AND remaining_amount>0 AND source_key<>'SETTLED'",Integer.class,owner,kind.name(),id)!=0)throw unavailable();
        var holding=holdings.findByUserIdAndStockId(owner,sid);long aggregate=holding.map(Holding::getQuantity).orElse(0);
        var held=lots.units(owner,sid);
        if(aggregate!=held.settled()+held.unsettled()||aggregate<0||(!call&&aggregate+p.units()>Integer.MAX_VALUE))throw unavailable();
        if(call){
            if(db.queryForObject("SELECT COUNT(*) FROM paper_share_collateral WHERE id=? AND user_id=? AND stock_id=? AND reference_id=? AND units=?",Integer.class,p.share(),owner,sid,id,p.units())!=1)throw unavailable();
            long eligible=db.queryForObject("SELECT COALESCE(SUM(remaining_units),0) FROM settlement_lots WHERE user_id=? AND stock_id=? AND settled=TRUE AND cost_amount IS NOT NULL",Long.class,owner,sid);
            long pledged=lots.protectedUnits(owner,sid);
            if(eligible<pledged||pledged<p.units()||aggregate<p.units())throw unavailable();
        }else if(p.cash().compareTo(notional)<0)throw unavailable();
        Instant checked=clock.instant();if(checked.isBefore(now)||!e.equals(source.current(owner,kind,id,checked).orElse(null)))throw unavailable();
        validate(owner,kind,id,p,e,notional,checked);
        BigDecimal total=e.cashPaid().add(e.fee()),spent=p.cash().min(total),released=p.cash().subtract(spent),additional=total.subtract(spent);
        BigDecimal premium=p.premium().multiply(BigDecimal.valueOf(p.units())).subtract(p.openingFee()).subtract(e.fee()).setScale(2);
        if(total.precision()>19||premium.precision()>19)throw unavailable();
        // Do not infer debt or permission to fund fees from a simultaneously posted receipt.
        if(balance.settled()==null||balance.settled().compareTo(additional)<0)throw fail(HttpStatus.BAD_REQUEST,"Insufficient settled cash for reviewed assignment.");
        accounting.prepare(user);
        accounting.spend(user,kind.name(),id,spent,"ASSIGNMENT:PAY");
        accounting.pay(user,"SECURED_ASSIGN:"+id,additional,true);
        accounting.release(user,kind.name(),id,released,"ASSIGNMENT:FINAL");
        if(allocation(owner,kind,id).signum()!=0)throw new IllegalStateException("Secured assignment allocation did not reconcile.");
        var order=new Order();order.setUser(user);order.setStock(stock);order.setOrderType(call?OrderType.SELL:OrderType.BUY);
        order.setQuantity(p.units());order.setPrice(p.strike());order.setTotalAmount(notional);order.setStatus(OrderStatus.COMPLETED);order.setSource("OPTION_ASSIGNMENT");order.setCreatedAt(checked);
        order=orders.saveAndFlush(order);
        db.update("""
            INSERT INTO paper_secured_option_assignments(position_id,user_id,kind,stock_id,units,expiry_date,settlement_date,strike_price,notional,
              cash_before,cash_spent,cash_released,additional_paid,cash_received,assignment_fee,net_premium,share_collateral_id,shares_delivered,shares_received,
              equity_order_id,contract_version,calendar_version,execution_version,fee_version,transfer_version,expiry_cutoff,finalized_at,posted_at,published_at,applied_at)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,id,owner,kind.name(),sid,p.units(),p.expiry(),e.settlementDate(),p.strike(),notional,p.cash(),spent,released,additional,e.cashReceived(),e.fee(),premium,p.share(),
            e.sharesDelivered(),e.sharesReceived(),order.getId(),p.version(),e.calendarVersion(),e.executionVersion(),e.feeVersion(),e.transferVersion(),
            stamp(e.cutoff()),stamp(e.finalizedAt()),stamp(e.postedAt()),stamp(e.publishedAt()),stamp(checked));
        if(call){
            lots.disposeAssignedCollateral(owner,id,p.share(),sid,p.units());
            accounting.credit(user,"SECURED_ASSIGN_RECEIPT:"+id,e.cashReceived());
        }else accounting.deliver(user,"SECURED_ASSIGN_DELIVERY:"+id,sid,p.units(),notional);
        var projection=holding.orElseGet(()->{var x=new Holding();x.setUser(user);x.setStock(stock);return x;});
        projection.setQuantity(Math.toIntExact(aggregate+(call?-p.units():p.units())));holdings.saveAndFlush(projection);
        var after=lots.units(owner,sid);
        if(projection.getQuantity()!=after.settled()+after.unsettled())throw new IllegalStateException("Assigned holding and settlement lots did not reconcile.");
        return history(owner,kind,id).orElseThrow();
    }
    private BigDecimal allocation(long owner,Kind kind,String id){
        return db.queryForObject("SELECT COALESCE(SUM(remaining_amount),0) FROM settlement_allocations WHERE user_id=? AND reference_kind=? AND reference_id=?",BigDecimal.class,owner,kind.name(),id).setScale(2);
    }
    private static void validate(long owner,Kind kind,String id,Position p,Evidence e,BigDecimal notional,Instant now){
        boolean call=kind==Kind.COVERED_CALL;
        if(e.ownerId()!=owner||e.kind()!=kind||!id.equals(e.positionId())||!p.key().equals(e.contractKey())||!p.version().equals(e.contractVersion())||
            !p.deliverable().equals(e.deliverableKey())||e.units()!=p.units()||!p.expiry().equals(e.expiry())||e.settlementDate()==null||e.settlementDate().isBefore(p.expiry())||
            !e.finalAssigned()||!e.cashAndSharesPosted()||!money(e.strike())||e.strike().compareTo(p.strike())!=0||notional.precision()>19||
            !money(e.cashPaid())||!money(e.cashReceived())||e.cashPaid().compareTo(call?ZERO:notional)!=0||e.cashReceived().compareTo(call?notional:ZERO)!=0||
            e.sharesDelivered()!=(call?p.units():0)||e.sharesReceived()!=(call?0:p.units())||!money(e.fee())||
            !version(e.feeVersion())||!version(e.calendarVersion())||!version(e.executionVersion())||!version(e.transferVersion())||
            e.cutoff()==null||e.finalizedAt()==null||e.postedAt()==null||e.publishedAt()==null||
            !e.cutoff().atZone(SettlementCalendar.INDIA).toLocalDate().equals(p.expiry())||e.cutoff().isBefore(p.openedAt())||
            e.finalizedAt().isBefore(e.cutoff())||e.postedAt().isBefore(e.finalizedAt())||
            !e.postedAt().atZone(SettlementCalendar.INDIA).toLocalDate().equals(e.settlementDate())||
            e.publishedAt().isBefore(e.postedAt())||e.publishedAt().isAfter(now))throw unavailable();
    }
}
