package com.example.investsmart.trading;

import com.example.investsmart.entity.User;
import com.example.investsmart.repository.*;
import com.example.investsmart.settlement.*;
import java.math.*;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Internal service only. Source preparation must happen outside this transaction; no runtime bean or HTTP route. */
@Transactional
public class BasketOrders {
    private static final String KIND="PAPER_BASKET";
    private final UserRepository users;
    private final StockRepository stocks;
    private final JdbcTemplate db;
    private final SettlementAccounting accounting;
    private final SettlementStatus settlement;
    private final PaperPolicy policy;
    private final Clock clock;
    private final AfterMarketListingEligibility listings;
    private final AfterMarketExecution.Sessions sessions;
    public BasketOrders(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting accounting,
            SettlementStatus settlement,PaperPolicy policy,Clock clock,AfterMarketListingEligibility listings,AfterMarketExecution.Sessions sessions){
        this.users=users;this.stocks=stocks;this.db=db;this.accounting=accounting;this.settlement=settlement;
        this.policy=policy;this.clock=clock;this.listings=listings;this.sessions=sessions;
    }
    public record LegView(String id,int ordinal,String status,BigDecimal reservedCash){}
    public record View(String id,String requestId,List<LegView> legs){
        /** Derived from durable leg outcomes, not a second mutable parent state. */
        public String status(){
            long filled=legs.stream().filter(l->"FILLED".equals(l.status())).count();
            long reserved=legs.stream().filter(l->"RESERVED".equals(l.status())).count();
            if(filled==legs.size())return "FILLED";
            if(reserved>0)return filled>0?"PART_FILLED":"RESERVED";
            if(filled>0)return "PARTIAL_SUCCESS";
            String first=legs.getFirst().status();
            return legs.stream().allMatch(l->first.equals(l.status()))?first:"CLOSED_NO_FILL";
        }
    }
    private record Prepared(PaperBasketPreview.Leg leg,BrokerOrderRules.Terms terms,AfterMarketOrders.Session session,BigDecimal cash){}
    private static ResponseStatusException fail(HttpStatus code,String message){return new ResponseStatusException(code,message);}
    private User owner(String email){
        if(email==null||email.isBlank())throw fail(HttpStatus.UNAUTHORIZED,"Authenticated account required.");
        var user=users.findByEmailForUpdate(email).orElseThrow(()->fail(HttpStatus.UNAUTHORIZED,"Authenticated account required."));
        user.requireActive();return user;
    }
    private View view(long owner,Map<String,Object> parent){
        String id=(String)parent.get("id");
        var legs=db.query("SELECT id,leg_number,status,reserved_cash FROM paper_basket_legs WHERE basket_id=? AND user_id=? ORDER BY leg_number",
            (rs,n)->new LegView(rs.getString(1),rs.getInt(2),rs.getString(3),rs.getBigDecimal(4)),id,owner);
        if(legs.size()!=((Number)parent.get("leg_count")).intValue())throw new IllegalStateException("Incomplete basket.");
        for(int i=0;i<legs.size();i++)if(legs.get(i).ordinal()!=i)throw new IllegalStateException("Inconsistent basket ordinals.");
        return new View(id,(String)parent.get("request_id"),List.copyOf(legs));
    }
    private Map<String,Object> parent(long owner,String id){
        var rows=db.queryForList("SELECT * FROM paper_baskets WHERE id=? AND user_id=? FOR UPDATE",id,owner);
        if(rows.isEmpty())throw fail(HttpStatus.NOT_FOUND,"Basket not found.");return rows.getFirst();
    }
    /** Owner-bound replay before source preparation; no ledger initialization or provider access. */
    public Optional<View> replay(String email,BasketSubmission request){
        if(request==null)throw fail(HttpStatus.BAD_REQUEST,"Basket required.");
        return replayLocked(owner(email).getId(),request);
    }
    private Optional<View> replayLocked(long uid,BasketSubmission request){
        var prior=db.queryForList("SELECT * FROM paper_baskets WHERE user_id=? AND request_id=? FOR UPDATE",uid,request.requestId());
        if(prior.isEmpty())return Optional.empty();
        if(!request.payloadSha256().equals(prior.getFirst().get("payload_sha256")))throw fail(HttpStatus.CONFLICT,"Request ID already used for different basket details.");
        return Optional.of(view(uid,prior.getFirst()));
    }
    public View submit(String email,BasketSubmission request){
        if(request==null)throw fail(HttpStatus.BAD_REQUEST,"Basket required.");
        var user=owner(email);long uid=user.getId();
        var prior=replayLocked(uid,request);
        if(prior.isPresent())return prior.get();
        var now=clock.instant();
        var rate=policy.feeRate.setScale(6,RoundingMode.UNNECESSARY);var cap=policy.feeCap.setScale(2,RoundingMode.UNNECESSARY);
        var prepared=new ArrayList<Prepared>();BigDecimal total=new BigDecimal("0.00");
        for(var leg:request.legs()){
            var stock=stocks.findById(leg.stockId()).orElseThrow(()->fail(HttpStatus.BAD_REQUEST,"Listing unavailable."));
            accounting.requireLegacyAcquisition(user,stock.getId());
            String exchange=stock.getExchange();
            if(exchange==null||!Set.of("NSE","BSE").contains(exchange)||leg.instrumentKey().length()>100||!leg.instrumentKey().equals(stock.getInstrumentKey())||!leg.instrumentKey().startsWith(exchange+"_EQ|"))
                throw fail(HttpStatus.BAD_REQUEST,"Listing identity mismatch.");
            var session=sessions.current(exchange,now).orElseThrow(()->fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed current session unavailable."));
            if(!exchange.equals(session.exchange())||session.version()==null||!session.version().matches("[A-Za-z0-9_.:-]{1,120}")||
                session.window()==null||now.isBefore(session.window().open())||!now.isBefore(session.window().close())||
                session.window().open().getNano()!=0||session.window().close().getNano()!=0)
                throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed current session unavailable.");
            var single=new AfterMarketSubmission(request.requestId(),leg.stockId(),leg.instrumentKey(),leg.quantity(),leg.limitPrice());
            var terms=listings.requireOrder(exchange,single,now);
            if(!terms.eligibilityVersion().equals(listings.requireVersion(exchange,leg.instrumentKey(),now)))throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Listing evidence changed.");
            terms.validate(single);
            var value=PaperPolicy.money(leg.limitPrice().multiply(BigDecimal.valueOf(leg.quantity())));
            var reserve=value.add(policy.fee(value));total=total.add(reserve);
            if(reserve.precision()>19||total.precision()>19)throw fail(HttpStatus.BAD_REQUEST,"Basket amount exceeds supported bounds.");
            prepared.add(new Prepared(leg,terms,session,reserve));
        }
        var snapshot=settlement.summary(uid);
        if(!snapshot.initialized()||snapshot.purchasable()==null)throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Initialized settlement account required.");
        if(snapshot.purchasable().compareTo(total)<0)throw fail(HttpStatus.BAD_REQUEST,"Insufficient eligible cash.");
        // Recheck all local evidence before writing; the shared ledger independently enforces funds and debt.
        if(clock.instant().isBefore(now))throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Clock changed.");
        var checked=clock.instant();
        for(var item:prepared){
            var l=item.leg();var exchange=item.session().exchange();
            var single=new AfterMarketSubmission(request.requestId(),l.stockId(),l.instrumentKey(),l.quantity(),l.limitPrice());
            if(!item.session().equals(sessions.current(exchange,checked).orElse(null))||!item.terms().equals(listings.requireOrder(exchange,single,checked))||
                !item.terms().eligibilityVersion().equals(listings.requireVersion(exchange,l.instrumentKey(),checked)))
                throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed basket evidence changed.");
        }
        String id=UUID.randomUUID().toString();Timestamp at=Timestamp.from(checked);
        accounting.prepare(user);
        db.update("INSERT INTO paper_baskets(id,user_id,request_id,payload_sha256,leg_count,created_at) VALUES(?,?,?,?,?,?)",id,uid,request.requestId(),request.payloadSha256(),prepared.size(),at);
        for(int i=0;i<prepared.size();i++){
            var item=prepared.get(i);var l=item.leg();var t=item.terms();var s=item.session();
            String legId=UUID.randomUUID().toString();accounting.reserve(user,KIND,legId,item.cash(),true);
            db.update("""
                INSERT INTO paper_basket_legs(id,basket_id,user_id,leg_number,stock_id,instrument_key,quantity,limit_price,
                fee_rate,fee_cap,policy_version,eligibility_version,contract_version,tick_unit,price_tick,quantity_step,maximum_quantity,
                session_version,session_open,session_close,initial_cash,reserved_cash,status,updated_at)
                VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'RESERVED',?)
                """,legId,id,uid,i,l.stockId(),l.instrumentKey(),l.quantity(),l.limitPrice(),rate,cap,policy.version(),t.eligibilityVersion(),t.version(),t.unit().name(),t.priceTick(),t.quantityStep(),t.maximumQuantity(),
                s.version(),Timestamp.from(s.window().open()),Timestamp.from(s.window().close()),item.cash(),item.cash(),at);
        }
        return view(uid,parent(uid,id));
    }
    public View cancel(String email,String id){
        var user=owner(email);long uid=user.getId();var basket=parent(uid,id);var before=view(uid,basket);
        for(var leg:before.legs())if("RESERVED".equals(leg.status()))finish(user,id,leg,"CANCELLED","CANCEL");
        return view(uid,basket);
    }
    private void finish(User user,String basket,LegView leg,String status,String event){
        accounting.prepare(user);
        accounting.release(user,KIND,leg.id(),leg.reservedCash(),event);
        if(db.update("UPDATE paper_basket_legs SET status=?,reserved_cash=0,updated_at=? WHERE id=? AND basket_id=? AND user_id=? AND status='RESERVED'",
                status,Timestamp.from(clock.instant()),leg.id(),basket,user.getId())!=1)
            throw new IllegalStateException("Basket terminal transition was not recorded.");
    }
    /** Internal owner/id from a durable queue scan only; suspended accounts can recover their funds. */
    public View expire(long ownerId,String basketId){
        var user=users.findByIdForUpdate(ownerId).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"Basket not found."));
        var basket=parent(ownerId,basketId);var before=view(ownerId,basket);
        var now=clock.instant();
        var due=db.queryForList("SELECT id FROM paper_basket_legs WHERE basket_id=? AND user_id=? AND status='RESERVED' AND session_close<=?",
                String.class,basketId,ownerId,Timestamp.from(now));
        var dueIds=new HashSet<>(due);
        for(var leg:before.legs())if("RESERVED".equals(leg.status())&&dueIds.contains(leg.id()))finish(user,basketId,leg,"EXPIRED","EXPIRE");
        return view(ownerId,basket);
    }
    public record Due(long ownerId,String basketId){}
    /** Bounded recoverable work list; no scheduler or source calls. Recheck under the shared lock before releasing. */
    @Transactional(readOnly=true)
    public List<Due> due(int limit){
        if(limit<1||limit>100)throw fail(HttpStatus.BAD_REQUEST,"Use limit 1-100.");
        return List.copyOf(db.query("SELECT user_id,basket_id,MIN(session_close) AS first_close FROM paper_basket_legs WHERE status='RESERVED' AND session_close<=? GROUP BY user_id,basket_id ORDER BY first_close,basket_id LIMIT ?",
                (rs,n)->new Due(rs.getLong(1),rs.getString(2)),Timestamp.from(clock.instant()),limit));
    }
}
