package com.example.investsmart.trading;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

/** Internal transactional fill. Evidence must be fetched outside this transaction; no remote reads here. */
@Transactional
public class AfterMarketExecution {
    @FunctionalInterface public interface Sessions { Optional<AfterMarketOrders.Session> current(String exchange,Instant now); }
    /** Server-only observed live status and provider quote, never an HTTP/model request. */
    public record Evidence(String exchange,String instrumentKey,AfterMarketDispatchPolicy.LiveSession liveSession,
                           Instant sessionObservedAt,BigDecimal price,Instant quoteAt) {}
    public record Outcome(String status,String reason) {}
    private final UserRepository users;private final JdbcTemplate db;private final SettlementAccounting accounting;
    private final SettlementCalendar calendar;private final AfterMarketListingEligibility listings;
    private final Sessions sessions;private final Clock clock;private final AfterMarketOrders orders;
    public AfterMarketExecution(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementCalendar calendar,
            AfterMarketListingEligibility listings,Sessions sessions,Clock clock,AfterMarketOrders orders){
        this.users=users;this.db=db;this.accounting=accounting;this.calendar=calendar;this.listings=listings;this.sessions=sessions;this.clock=clock;this.orders=orders;
    }
    public Outcome execute(long userId,String id,Evidence evidence){
        var user=users.findByIdForUpdate(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found."));
        var rows=db.queryForList("SELECT * FROM paper_amo_queue WHERE user_id=? AND id=? FOR UPDATE",userId,id);
        if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found.");var row=rows.getFirst();
        String status=(String)row.get("status");if(!"QUEUED".equals(status))return new Outcome(status,"TERMINAL");
        Instant now=clock.instant(),open=((Timestamp)row.get("session_open")).toInstant(),close=((Timestamp)row.get("session_close")).toInstant();
        if(!now.isBefore(close)){orders.expire(userId,id);return new Outcome("EXPIRED","SESSION_EXPIRED");}
        if(now.isBefore(open))return waitFor(id,now,"SCHEDULED_OPEN");
        orders.verifyExecutionEvidence(userId,row);
        if(!"ACTIVE".equals(user.getAccountStatus()))return waitFor(id,now,"ACCOUNT_UNAVAILABLE");
        long stock=((Number)row.get("stock_id")).longValue();String key=(String)row.get("instrument_key");
        var identities=db.queryForList("SELECT instrument_key,exchange FROM stocks WHERE id=?",stock);
        if(identities.size()!=1||!key.equals(identities.getFirst().get("instrument_key")))return waitFor(id,now,"LISTING_UNAVAILABLE");
        String exchange=(String)identities.getFirst().get("exchange");
        if(!Set.of("NSE","BSE").contains(exchange==null?"":exchange)||!key.startsWith(exchange+"_EQ|"))return waitFor(id,now,"LISTING_UNAVAILABLE");
        var current=sessions.current(exchange,now);
        if(current==null||current.isEmpty()||!exchange.equals(current.get().exchange())||!Objects.equals(row.get("session_version"),current.get().version())
                ||!new AfterMarketDispatchPolicy.Window(open,close).equals(current.get().window()))return waitFor(id,now,"REVIEWED_SESSION");
        if(evidence==null||!exchange.equals(evidence.exchange())||!key.equals(evidence.instrumentKey())||!fresh(evidence.sessionObservedAt(),now)
                ||evidence.liveSession()!=AfterMarketDispatchPolicy.LiveSession.OPEN)return waitFor(id,now,"LIVE_SESSION");
        if(!fresh(evidence.quoteAt(),now)||!price(evidence.price()))return waitFor(id,now,"FRESH_QUOTE");
        int quantity=((Number)row.get("quantity")).intValue();BigDecimal limit=(BigDecimal)row.get("limit_price");
        var request=new AfterMarketSubmission((String)row.get("request_id"),stock,key,quantity,limit);
        BrokerOrderRules.Terms terms;
        try{
            terms=listings.requireOrder(exchange,request,now);
            String version=listings.requireVersion(exchange,key,now);
            if(!terms.eligibilityVersion().equals(version))return waitFor(id,now,"CURRENT_RULES");
            terms.validate(request);
        }catch(ResponseStatusException unavailable){return waitFor(id,now,"CURRENT_RULES");}
        if(row.get("contract_version")==null||row.get("tick_unit")==null||row.get("price_tick")==null||row.get("quantity_step")==null||row.get("maximum_quantity")==null)
            return waitFor(id,now,"FROZEN_RULES");
        var frozen=new BrokerOrderRules.Terms((String)row.get("eligibility_version"),BrokerOrderRules.TickUnit.valueOf((String)row.get("tick_unit")),
                (BigDecimal)row.get("price_tick"),((Number)row.get("quantity_step")).intValue(),((Number)row.get("maximum_quantity")).intValue());
        if(!frozen.version().equals(row.get("contract_version"))||frozen.unit()!=terms.unit()||frozen.priceTick().compareTo(terms.priceTick())!=0
                ||frozen.quantityStep()!=terms.quantityStep()||frozen.maximumQuantity()!=terms.maximumQuantity())return waitFor(id,now,"CONTRACT_CHANGED");
        if(evidence.price().compareTo(limit)>0)return waitFor(id,now,"LIMIT_PRICE");
        if(evidence.price().remainder(terms.priceTick()).signum()!=0)return waitFor(id,now,"QUOTE_TICK");
        var settlement=calendar.next(exchange,"EQUITY",now.atZone(SettlementCalendar.INDIA).toLocalDate());
        if(!"READY".equals(settlement.status()))return waitFor(id,now,"SETTLEMENT_CALENDAR");
        BigDecimal rate=(BigDecimal)row.get("fee_rate"),cap=(BigDecimal)row.get("fee_cap"),reserved=(BigDecimal)row.get("reserved_cash");
        BigDecimal maxValue=PaperPolicy.money(limit.multiply(BigDecimal.valueOf(quantity))),expected=maxValue.add(fee(maxValue,rate,cap));
        if(reserved.compareTo(expected)!=0)throw new IllegalStateException("Queue reservation does not match frozen terms.");
        BigDecimal value=PaperPolicy.money(evidence.price().multiply(BigDecimal.valueOf(quantity))),fees=fee(value,rate,cap),spent=value.add(fees);
        if(spent.compareTo(reserved)>0)throw new IllegalStateException("Execution exceeds its reservation.");
        accounting.prepare(user);if(user.getVirtualBalance().signum()<0)return waitFor(id,now,"ACCOUNT_UNAVAILABLE");
        var held=db.queryForList("SELECT id,quantity FROM holdings WHERE user_id=? AND stock_id=?",userId,stock);
        if(held.size()>1)throw new IllegalStateException("Ambiguous aggregate holdings.");
        long previous=held.isEmpty()?0:((Number)held.getFirst().get("quantity")).longValue();
        if(previous<0||previous+quantity>Integer.MAX_VALUE)return waitFor(id,now,"HOLDING_LIMIT");
        String policy=(String)row.get("policy_version");if(policy==null||policy.length()>40)return waitFor(id,now,"FROZEN_RULES");
        var generated=new GeneratedKeyHolder();
        db.update(connection->{var statement=connection.prepareStatement("INSERT INTO orders(user_id,stock_id,order_type,quantity,price,total_amount,status,source,created_at) VALUES(?,?,'BUY',?,?,?,'COMPLETED','PAPER_AMO',?)",Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1,userId);statement.setLong(2,stock);statement.setInt(3,quantity);statement.setBigDecimal(4,evidence.price());statement.setBigDecimal(5,value);statement.setTimestamp(6,Timestamp.from(now));return statement;},generated);
        String legacy=Objects.requireNonNull(generated.getKey()).toString();
        accounting.spend(user,"PAPER_AMO",id,spent,"FILL");accounting.release(user,"PAPER_AMO",id,reserved.subtract(spent),"FILL_REMAINDER");
        // Capture pre-existing holdings before adding the newly purchased units.
        accounting.purchase(user,legacy,stock,quantity,value,exchange);
        if(held.isEmpty())db.update("INSERT INTO holdings(user_id,stock_id,quantity) VALUES(?,?,?)",userId,stock,quantity);
        else db.update("UPDATE holdings SET quantity=? WHERE id=? AND user_id=?",(int)(previous+quantity),held.getFirst().get("id"),userId);
        db.update("INSERT INTO paper_tickets(id,user_id,request_id,stock_id,instrument_key,side,product,variety,order_kind,validity,quantity,filled_units,legs,filled_legs,lot_size,limit_price,ceiling_price,reserved_cash,status,fill_value,fees,policy_version,expires_at,created_at,last_checked_at) VALUES(?,?,?,?,?,'BUY','CASH','AMO','LIMIT','DAY',?,?,1,1,1,?,?,0,'FILLED',?,?,?,?,?,?)",
                id,userId,"AMO-"+id,stock,key,quantity,quantity,limit,limit,value,fees,policy,Timestamp.from(close),Timestamp.from(now),Timestamp.from(now));
        db.update("INSERT INTO paper_fills(id,ticket_id,user_id,leg_number,quantity,price,fee,legacy_order_id,created_at) VALUES(?,?,?,0,?,?,?,?,?)",UUID.randomUUID().toString(),id,userId,quantity,evidence.price(),fees,legacy,Timestamp.from(now));
        if(db.update("UPDATE paper_amo_queue SET status='FILLED',reserved_cash=0,execution_ticket_id=?,last_reason=NULL,updated_at=? WHERE id=? AND user_id=? AND status='QUEUED'",id,Timestamp.from(now),id,userId)!=1)
            throw new IllegalStateException("Queue execution transition was not recorded.");
        return new Outcome("FILLED","EXECUTED");
    }
    private Outcome waitFor(String id,Instant now,String reason){db.update("UPDATE paper_amo_queue SET last_reason=?,updated_at=? WHERE id=? AND status='QUEUED'",reason,Timestamp.from(now),id);return new Outcome("QUEUED",reason);}
    private static boolean fresh(Instant at,Instant now){return at!=null&&!at.isBefore(now.minusSeconds(60))&&!at.isAfter(now.plusSeconds(5));}
    private static boolean price(BigDecimal value){return value!=null&&value.signum()>0&&value.scale()>=0&&value.scale()<=2&&value.precision()<=19&&value.compareTo(new BigDecimal("10000000"))<=0;}
    private static BigDecimal fee(BigDecimal value,BigDecimal rate,BigDecimal cap){return PaperPolicy.money(value.multiply(rate).min(cap));}
}
