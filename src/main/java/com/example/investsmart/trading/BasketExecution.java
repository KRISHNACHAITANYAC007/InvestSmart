package com.example.investsmart.trading;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

/** Internal, deliberately unregistered. Evidence must be prepared by a trusted server source outside the user transaction. */
@Transactional
public class BasketExecution {
    private static final String KIND="PAPER_BASKET";
    public record Outcome(String status,String reason) {}
    private final UserRepository users;
    private final JdbcTemplate db;
    private final SettlementAccounting accounting;
    private final SettlementStatus settlement;
    private final SettlementCalendar calendar;
    private final AfterMarketListingEligibility listings;
    private final AfterMarketExecution.Sessions sessions;
    private final Clock clock;
    private final BasketOrders orders;
    public BasketExecution(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,
            SettlementCalendar calendar,AfterMarketListingEligibility listings,AfterMarketExecution.Sessions sessions,Clock clock,BasketOrders orders){
        this.users=users;this.db=db;this.accounting=accounting;this.settlement=settlement;this.calendar=calendar;
        this.listings=listings;this.sessions=sessions;this.clock=clock;this.orders=orders;
    }
    public Outcome execute(long userId,String basketId,String legId,AfterMarketExecution.Evidence evidence){
        var user=users.findByIdForUpdate(userId).orElseThrow(BasketExecution::notFound);
        var rows=db.queryForList("SELECT * FROM paper_basket_legs WHERE user_id=? AND basket_id=? AND id=? FOR UPDATE",userId,basketId,legId);
        if(rows.isEmpty())throw notFound();
        var row=rows.getFirst();String state=(String)row.get("status");
        if(!"RESERVED".equals(state))return new Outcome(state,"TERMINAL");
        var now=clock.instant();var open=((Timestamp)row.get("session_open")).toInstant();var close=((Timestamp)row.get("session_close")).toInstant();
        if(!now.isBefore(close)){orders.expire(userId,basketId);return new Outcome("EXPIRED","SESSION_EXPIRED");}
        if(now.isBefore(open))return waiting("SCHEDULED_OPEN");
        orders.verifyExecutionDefinition(userId,basketId);
        if(!"ACTIVE".equals(user.getAccountStatus()))return waiting("ACCOUNT_UNAVAILABLE");
        long stock=((Number)row.get("stock_id")).longValue();String key=(String)row.get("instrument_key");
        var identities=db.queryForList("SELECT instrument_key,exchange FROM stocks WHERE id=?",stock);
        if(identities.size()!=1||!key.equals(identities.getFirst().get("instrument_key"))||key.length()>100)return waiting("LISTING_UNAVAILABLE");
        String exchange=(String)identities.getFirst().get("exchange");
        if(!Set.of("NSE","BSE").contains(exchange==null?"":exchange)||!key.startsWith(exchange+"_EQ|"))return waiting("LISTING_UNAVAILABLE");
        var current=sessions.current(exchange,now);
        if(current==null||current.isEmpty()||!exchange.equals(current.get().exchange())||!Objects.equals(row.get("session_version"),current.get().version())
                ||!new AfterMarketDispatchPolicy.Window(open,close).equals(current.get().window()))return waiting("REVIEWED_SESSION");
        if(evidence==null||!exchange.equals(evidence.exchange())||!key.equals(evidence.instrumentKey())||
                evidence.liveSession()!=AfterMarketDispatchPolicy.LiveSession.OPEN||!fresh(evidence.sessionObservedAt(),now))return waiting("LIVE_SESSION");
        if(!fresh(evidence.quoteAt(),now)||!price(evidence.price()))return waiting("FRESH_QUOTE");
        int quantity=((Number)row.get("quantity")).intValue();BigDecimal limit=(BigDecimal)row.get("limit_price");
        var request=new AfterMarketSubmission(legId,stock,key,quantity,limit);
        BrokerOrderRules.Terms terms;
        try{
            terms=listings.requireOrder(exchange,request,now);
            if(!terms.eligibilityVersion().equals(listings.requireVersion(exchange,key,now)))return waiting("CURRENT_RULES");
            terms.validate(request);
        }catch(ResponseStatusException unavailable){return waiting("CURRENT_RULES");}
        var frozen=new BrokerOrderRules.Terms((String)row.get("eligibility_version"),BrokerOrderRules.TickUnit.valueOf((String)row.get("tick_unit")),
                (BigDecimal)row.get("price_tick"),((Number)row.get("quantity_step")).intValue(),((Number)row.get("maximum_quantity")).intValue());
        if(!frozen.version().equals(row.get("contract_version"))||frozen.unit()!=terms.unit()||frozen.priceTick().compareTo(terms.priceTick())!=0||
                frozen.quantityStep()!=terms.quantityStep()||frozen.maximumQuantity()!=terms.maximumQuantity())return waiting("CONTRACT_CHANGED");
        if(evidence.price().compareTo(limit)>0)return waiting("LIMIT_PRICE");
        if(evidence.price().remainder(terms.priceTick()).signum()!=0)return waiting("QUOTE_TICK");
        if(!"READY".equals(calendar.next(exchange,"EQUITY",now.atZone(SettlementCalendar.INDIA).toLocalDate()).status()))return waiting("SETTLEMENT_CALENDAR");
        var summary=settlement.summary(userId);
        if(!summary.initialized()||summary.settled()==null||summary.settled().signum()<0)return waiting("ACCOUNT_UNAVAILABLE");
        BigDecimal rate=(BigDecimal)row.get("fee_rate"),cap=(BigDecimal)row.get("fee_cap"),reserved=(BigDecimal)row.get("reserved_cash");
        BigDecimal maxValue=PaperPolicy.money(limit.multiply(BigDecimal.valueOf(quantity))),expected=maxValue.add(fee(maxValue,rate,cap));
        if(reserved.compareTo(expected)!=0)throw new IllegalStateException("Basket reservation does not match frozen terms.");
        BigDecimal value=PaperPolicy.money(evidence.price().multiply(BigDecimal.valueOf(quantity))),fees=fee(value,rate,cap),spent=value.add(fees);
        if(spent.compareTo(reserved)>0)throw new IllegalStateException("Execution exceeds its reservation.");
        var held=db.queryForList("SELECT id,quantity FROM holdings WHERE user_id=? AND stock_id=?",userId,stock);
        if(held.size()>1)throw new IllegalStateException("Ambiguous aggregate holdings.");
        long previous=held.isEmpty()?0:((Number)held.getFirst().get("quantity")).longValue();
        if(previous<0||previous+quantity>Integer.MAX_VALUE)return waiting("HOLDING_LIMIT");
        String policy=(String)row.get("policy_version");
        if(policy==null||policy.length()>40)return waiting("FROZEN_RULES");
        accounting.prepare(user);
        var generated=new GeneratedKeyHolder();
        db.update(connection->{var statement=connection.prepareStatement("INSERT INTO orders(user_id,stock_id,order_type,quantity,price,total_amount,status,source,created_at) VALUES(?,?,'BUY',?,?,?,'COMPLETED','PAPER_BASKET',?)",Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1,userId);statement.setLong(2,stock);statement.setInt(3,quantity);statement.setBigDecimal(4,evidence.price());statement.setBigDecimal(5,value);statement.setTimestamp(6,Timestamp.from(now));return statement;},generated);
        String legacy=Objects.requireNonNull(generated.getKey()).toString();
        accounting.spend(user,KIND,legId,spent,"FILL");accounting.release(user,KIND,legId,reserved.subtract(spent),"FILL_REMAINDER");
        // Same lot and wallet path as AMO and other settled-cash equity purchases.
        accounting.purchase(user,legacy,stock,quantity,value,exchange);
        if(held.isEmpty())db.update("INSERT INTO holdings(user_id,stock_id,quantity) VALUES(?,?,?)",userId,stock,quantity);
        else if(db.update("UPDATE holdings SET quantity=? WHERE id=? AND user_id=?",(int)(previous+quantity),held.getFirst().get("id"),userId)!=1)
            throw new IllegalStateException("Basket holding update missing.");
        // Colon in the generated receipt request ID keeps it outside the client ticket request namespace.
        db.update("INSERT INTO paper_tickets(id,user_id,request_id,stock_id,instrument_key,side,product,variety,order_kind,validity,quantity,filled_units,legs,filled_legs,lot_size,limit_price,ceiling_price,reserved_cash,status,fill_value,fees,policy_version,expires_at,created_at,last_checked_at) VALUES(?,?,?,?,?,'BUY','CASH','REGULAR','LIMIT','DAY',?,?,1,1,1,?,?,0,'FILLED',?,?,?,?,?,?)",
                legId,userId,"BASKET:"+legId,stock,key,quantity,quantity,limit,limit,value,fees,policy,Timestamp.from(close),Timestamp.from(now),Timestamp.from(now));
        db.update("INSERT INTO paper_fills(id,ticket_id,user_id,leg_number,quantity,price,fee,legacy_order_id,created_at) VALUES(?,?,?,0,?,?,?,?,?)",UUID.randomUUID().toString(),legId,userId,quantity,evidence.price(),fees,legacy,Timestamp.from(now));
        if(db.update("UPDATE paper_basket_legs SET status='FILLED',reserved_cash=0,execution_ticket_id=?,updated_at=? WHERE id=? AND basket_id=? AND user_id=? AND status='RESERVED'",
                legId,Timestamp.from(now),legId,basketId,userId)!=1)throw new IllegalStateException("Basket fill transition missing.");
        return new Outcome("FILLED","EXECUTED");
    }
    private static ResponseStatusException notFound(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"Basket leg not found.");}
    private static Outcome waiting(String reason){return new Outcome("RESERVED",reason);}
    private static boolean fresh(Instant at,Instant now){return at!=null&&!at.isBefore(now.minusSeconds(60))&&!at.isAfter(now.plusSeconds(5));}
    private static boolean price(BigDecimal value){return value!=null&&value.signum()>0&&value.scale()>=0&&value.scale()<=2&&value.precision()<=19&&value.compareTo(new BigDecimal("10000000"))<=0;}
    private static BigDecimal fee(BigDecimal value,BigDecimal rate,BigDecimal cap){return PaperPolicy.money(value.multiply(rate).min(cap));}
}
