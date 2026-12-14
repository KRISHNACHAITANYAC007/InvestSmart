package com.example.investsmart.trading;

import com.example.investsmart.repository.*;
import com.example.investsmart.settlement.SettlementAccounting;
import java.math.*;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Internal transactional service; deliberately NOT registered or exposed by an endpoint. */
@Transactional
public class AfterMarketOrders {
    public interface SessionWindows { Optional<Session> next(String exchange); }
    public record Session(String exchange,String version,AfterMarketDispatchPolicy.Window window) {}
    public record View(String id,String requestId,String status,BigDecimal reservedCash) {}
    private final UserRepository users;
    private final StockRepository stocks;
    private final org.springframework.jdbc.core.JdbcTemplate db;
    private final SettlementAccounting accounting;
    private final PaperPolicy policy;
    private final Clock clock;
    private final SessionWindows windows;
    private final AfterMarketListingEligibility listings;
    public AfterMarketOrders(UserRepository users,StockRepository stocks,org.springframework.jdbc.core.JdbcTemplate db,
            SettlementAccounting accounting,PaperPolicy policy,Clock clock,SessionWindows windows,AfterMarketListingEligibility listings) {
        this.users=users;this.stocks=stocks;this.db=db;this.accounting=accounting;this.policy=policy;this.clock=clock;this.windows=windows;this.listings=listings;
    }
    private ResponseStatusException fail(HttpStatus status,String text){return new ResponseStatusException(status,text);}
    private com.example.investsmart.entity.User lock(String email){
        if(email==null||email.isBlank())throw fail(HttpStatus.UNAUTHORIZED,"Authenticated account required.");
        var user=users.findByEmailForUpdate(email).orElseThrow(()->fail(HttpStatus.UNAUTHORIZED,"Authenticated account required."));
        user.requireActive();return user;
    }
    private View view(Map<String,Object> row){return new View((String)row.get("id"),(String)row.get("request_id"),(String)row.get("status"),(BigDecimal)row.get("reserved_cash"));}
    /** Owned snapshots only; no provider calls or accounting initialization. */
    public record Detail(String id,String requestId,long stockId,String instrumentKey,int quantity,
            BigDecimal limitPrice,BigDecimal reservedCash,String status,
            @com.fasterxml.jackson.annotation.JsonFormat(shape=com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) BigDecimal fillPrice,
            @com.fasterxml.jackson.annotation.JsonFormat(shape=com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING) BigDecimal fillFee,String waitingReason) {}
    private static final String READ_COLUMNS="q.id,q.request_id,q.stock_id,q.instrument_key,q.quantity,q.limit_price,q.reserved_cash,q.status,f.price AS fill_price,f.fee AS fill_fee,q.last_reason,q.payload_sha256,"+
        "q.execution_ticket_id,q.fee_rate,q.fee_cap,t.id AS ticket_id,t.fill_value AS ticket_value,t.fees AS ticket_fees,"+
        "(SELECT COUNT(*) FROM paper_fills x WHERE x.ticket_id=q.id) AS receipt_count,"+
        "(SELECT COUNT(*) FROM paper_tickets x WHERE x.id=q.id) AS ticket_count,"+
        "(SELECT COALESCE(SUM(a.remaining_amount),0) FROM settlement_allocations a WHERE a.user_id=q.user_id AND a.reference_kind='PAPER_AMO' AND a.reference_id=q.id) AS funding_remaining";
    private static final String READ_FROM=" FROM paper_amo_queue q LEFT JOIN paper_tickets t ON t.id=q.id AND t.user_id=q.user_id"+
        " AND t.stock_id=q.stock_id AND t.instrument_key=q.instrument_key AND t.variety='AMO' AND t.side='BUY' AND t.product='CASH'"+
        " AND t.status='FILLED' AND t.quantity=q.quantity AND t.filled_units=q.quantity AND t.request_id=CONCAT('AMO-',q.id)"+
        " LEFT JOIN paper_fills f ON f.ticket_id=t.id AND f.user_id=q.user_id AND f.leg_number=0 AND f.quantity=q.quantity";
    private static final Set<String> WAIT_REASONS=Set.of("SCHEDULED_OPEN","ACCOUNT_UNAVAILABLE","LISTING_UNAVAILABLE","REVIEWED_SESSION","LIVE_SESSION","FRESH_QUOTE","CURRENT_RULES","FROZEN_RULES","CONTRACT_CHANGED","LIMIT_PRICE","QUOTE_TICK","SETTLEMENT_CALENDAR","HOLDING_LIMIT");
    private com.example.investsmart.entity.User reader(String email){
        if(email==null||email.isBlank())throw fail(HttpStatus.UNAUTHORIZED,"Authenticated account required.");
        var user=users.findByEmailIgnoreCase(email).orElseThrow(()->fail(HttpStatus.UNAUTHORIZED,"Authenticated account required."));
        user.requireActive();return user;
    }
    private Detail detail(java.sql.ResultSet row,int index)throws java.sql.SQLException{
        verifyPayload(row.getString("request_id"),row.getLong("stock_id"),row.getString("instrument_key"),row.getInt("quantity"),row.getBigDecimal("limit_price"),row.getString("payload_sha256"));
        String state=row.getString("status"),id=row.getString("id"),ticket=row.getString("ticket_id"),execution=row.getString("execution_ticket_id");
        BigDecimal limit=row.getBigDecimal("limit_price"),reserve=row.getBigDecimal("reserved_cash"),price=row.getBigDecimal("fill_price"),fee=row.getBigDecimal("fill_fee");
        long receipts=row.getLong("receipt_count"),tickets=row.getLong("ticket_count");
        BigDecimal funding=row.getBigDecimal("funding_remaining");
        boolean filled="FILLED".equals(state);
        if(state==null||!Set.of("QUEUED","FILLED","CANCELLED","EXPIRED","REJECTED").contains(state)||reserve==null||
            ("QUEUED".equals(state)?reserve.signum()<=0:reserve.signum()!=0)||funding==null||reserve.compareTo(funding)!=0)
            throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Saved order evidence unavailable.");
        if(filled){
            var value=row.getBigDecimal("ticket_value");var fees=row.getBigDecimal("ticket_fees");
            var rate=row.getBigDecimal("fee_rate");var cap=row.getBigDecimal("fee_cap");
            if(!id.equals(execution)||!id.equals(ticket)||tickets!=1||receipts!=1||price==null||price.signum()<=0||price.compareTo(limit)>0||
                fee==null||fee.signum()<0||value==null||fees==null||rate==null||rate.signum()<0||cap==null||cap.signum()<0||
                value.compareTo(PaperPolicy.money(price.multiply(BigDecimal.valueOf(row.getInt("quantity")))))!=0||
                fee.compareTo(fees)!=0||fee.compareTo(PaperPolicy.money(value.multiply(rate).min(cap)))!=0)
                throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Saved order fill evidence unavailable.");
        }else if(execution!=null||ticket!=null||tickets!=0||receipts!=0||price!=null||fee!=null)
            throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Unexpected saved order fill evidence.");
        return new Detail(row.getString("id"),row.getString("request_id"),row.getLong("stock_id"),row.getString("instrument_key"),
                row.getInt("quantity"),row.getBigDecimal("limit_price"),row.getBigDecimal("reserved_cash"),row.getString("status"),row.getBigDecimal("fill_price"),row.getBigDecimal("fill_fee"),WAIT_REASONS.contains(Objects.toString(row.getString("last_reason"),""))?row.getString("last_reason"):null);
    }
    private void verifyPayload(String key,long stock,String instrument,int quantity,BigDecimal price,String fingerprint){
        try{
            var original=new AfterMarketSubmission(key,stock,instrument,quantity,price);
            if(!original.requestId().equals(key)||!original.payloadSha256().equals(fingerprint))throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Saved order evidence unavailable.");
        }catch(IllegalArgumentException e){throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Saved order evidence unavailable.");}
    }
    void verifyPayload(Map<String,Object> row){
        verifyPayload((String)row.get("request_id"),((Number)row.get("stock_id")).longValue(),(String)row.get("instrument_key"),((Number)row.get("quantity")).intValue(),(BigDecimal)row.get("limit_price"),(String)row.get("payload_sha256"));
    }
    @Transactional(readOnly=true)
    public List<Detail> list(String email,int limit,int offset){
        var user=reader(email);
        if(limit<1||limit>100||offset<0||offset>10000)throw fail(HttpStatus.BAD_REQUEST,"Use limit 1-100 and offset 0-10000.");
        return List.copyOf(db.query("SELECT "+READ_COLUMNS+READ_FROM+" WHERE q.user_id=? ORDER BY q.created_at DESC,q.id DESC LIMIT ? OFFSET ?",this::detail,user.getId(),limit,offset));
    }
    @Transactional(readOnly=true)
    public Detail inspect(String email,String id){
        var user=reader(email);
        if(id==null||!id.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"))throw fail(HttpStatus.NOT_FOUND,"Order not found.");
        var rows=db.query("SELECT "+READ_COLUMNS+READ_FROM+" WHERE q.id=? AND q.user_id=?",this::detail,id,user.getId());
        if(rows.isEmpty())throw fail(HttpStatus.NOT_FOUND,"Order not found.");return rows.getFirst();
    }
    /** Exact owned request recovery, including the original immutable economic fingerprint. */
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Detail inspectRequest(String email,String requestId){
        var user=reader(email);
        if(requestId==null||!requestId.matches("[a-z0-9-]{16,80}"))throw fail(HttpStatus.BAD_REQUEST,"Invalid order request ID.");
        var rows=db.query("SELECT "+READ_COLUMNS+READ_FROM+" WHERE q.user_id=? AND q.request_id=?",this::detail,user.getId(),requestId);
        if(rows.isEmpty())throw fail(HttpStatus.NOT_FOUND,"Order not found.");
        if(rows.size()!=1)throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Saved order evidence unavailable.");
        return rows.getFirst();
    }
    /** Caller holds the owner and queue locks before spending the saved reservation. */
    void verifyExecutionEvidence(long owner,Map<String,Object> row){checkedReplay(owner,row);}
    private View checkedReplay(long owner,Map<String,Object> row){
        var saved=db.query("SELECT "+READ_COLUMNS+READ_FROM+" WHERE q.id=? AND q.user_id=?",this::detail,row.get("id"),owner);
        if(saved.size()!=1)throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Saved order evidence unavailable.");
        var detail=saved.getFirst();
        var compact=new View(detail.id(),detail.requestId(),detail.status(),detail.reservedCash());
        if(!compact.equals(view(row)))throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Saved order evidence changed.");
        return compact;
    }
    /** Non-mutating preflight for the source gateway. The write path still rechecks under lock. */
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Optional<View> replay(String email,AfterMarketSubmission request){
        if(request==null)throw fail(HttpStatus.BAD_REQUEST,"Order details required.");
        var user=reader(email);
        var rows=db.queryForList("SELECT id,request_id,status,reserved_cash,payload_sha256,stock_id,instrument_key,quantity,limit_price FROM paper_amo_queue WHERE user_id=? AND request_id=?",user.getId(),request.requestId());
        if(rows.isEmpty())return Optional.empty();
        verifyPayload(rows.getFirst());
        if(!request.payloadSha256().equals(rows.getFirst().get("payload_sha256")))throw fail(HttpStatus.CONFLICT,"Request ID was already used for different order details.");
        return Optional.of(checkedReplay(user.getId(),rows.getFirst()));
    }
    public View submit(String email,AfterMarketSubmission request){
        if(request==null)throw fail(HttpStatus.BAD_REQUEST,"Order details required.");
        var user=lock(email);
        var prior=db.queryForList("SELECT * FROM paper_amo_queue WHERE user_id=? AND request_id=? FOR UPDATE",user.getId(),request.requestId());
        if(!prior.isEmpty()){
            var row=prior.getFirst();verifyPayload(row);if(!request.payloadSha256().equals(row.get("payload_sha256")))throw fail(HttpStatus.CONFLICT,"Request ID was already used for different order details.");
            return checkedReplay(user.getId(),row);
        }
        var stock=stocks.findById(request.stockId()).orElseThrow(()->fail(HttpStatus.BAD_REQUEST,"Listing unavailable."));
        if(!request.instrumentKey().equals(stock.getInstrumentKey())||!("NSE".equals(stock.getExchange())||"BSE".equals(stock.getExchange()))
                ||!request.instrumentKey().startsWith(stock.getExchange()+"_EQ|"))throw fail(HttpStatus.BAD_REQUEST,"Listing identity is inconsistent.");
        accounting.requireLegacyAcquisition(user,stock.getId());
        var session=windows.next(stock.getExchange()).orElseThrow(()->fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed next session unavailable."));
        var now=clock.instant();
        if(!stock.getExchange().equals(session.exchange())||session.version()==null||!session.version().matches("[A-Za-z0-9_.:-]{1,120}")
                ||session.window()==null||!now.isBefore(session.window().open())||session.window().open().getNano()!=0||session.window().close().getNano()!=0)
            throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed future session unavailable.");
        String eligibilityVersion=listings.requireVersion(stock.getExchange(),request.instrumentKey(),now);
        var contract=listings.requireOrder(stock.getExchange(),request,now);
        if(!eligibilityVersion.equals(contract.eligibilityVersion()))throw fail(HttpStatus.SERVICE_UNAVAILABLE,"Listing evidence changed; refresh before retrying.");
        contract.validate(request);
        var rate=policy.feeRate.setScale(6,RoundingMode.UNNECESSARY);var cap=policy.feeCap.setScale(2,RoundingMode.UNNECESSARY);
        var notional=PaperPolicy.money(request.limitPrice().multiply(BigDecimal.valueOf(request.quantity())));
        var reserve=notional.add(policy.fee(notional));
        accounting.prepare(user);
        if(user.getVirtualBalance()==null||user.getVirtualBalance().compareTo(reserve)<0)throw fail(HttpStatus.BAD_REQUEST,"Insufficient unreserved virtual cash.");
        String id=UUID.randomUUID().toString();accounting.reserve(user,"PAPER_AMO",id,reserve,true);
        db.update("INSERT INTO paper_amo_queue(id,user_id,request_id,payload_sha256,stock_id,instrument_key,quantity,limit_price,fee_rate,fee_cap,policy_version,eligibility_version,contract_version,tick_unit,price_tick,quantity_step,maximum_quantity,session_version,session_open,session_close,reserved_cash,status,created_at,updated_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,'QUEUED',?,?)",
                id,user.getId(),request.requestId(),request.payloadSha256(),request.stockId(),request.instrumentKey(),request.quantity(),request.limitPrice(),rate,cap,policy.version(),eligibilityVersion,contract.version(),contract.unit().name(),contract.priceTick(),contract.quantityStep(),contract.maximumQuantity(),session.version(),Timestamp.from(session.window().open()),Timestamp.from(session.window().close()),reserve,Timestamp.from(now),Timestamp.from(now));
        return new View(id,request.requestId(),"QUEUED",reserve);
    }
    public View cancel(String email,String id){
        var user=lock(email);
        var rows=db.queryForList("SELECT * FROM paper_amo_queue WHERE id=? AND user_id=? FOR UPDATE",id,user.getId());
        if(rows.isEmpty())throw fail(HttpStatus.NOT_FOUND,"Order not found.");
        return finish(user,rows.getFirst(),"CANCELLED","CANCEL");
    }
    /** Trusted internal lifecycle call only: userId must come from a server-owned queue scan, not HTTP input. */
    public View expire(long userId,String id){
        var user=users.findByIdForUpdate(userId).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"Order not found."));
        // Expiry returns reserved funds even if the owner was suspended after submission; it cannot trade.
        var rows=db.queryForList("SELECT * FROM paper_amo_queue WHERE id=? AND user_id=? FOR UPDATE",id,user.getId());
        if(rows.isEmpty())throw fail(HttpStatus.NOT_FOUND,"Order not found.");
        var row=rows.getFirst();
        if(!"QUEUED".equals(row.get("status"))||clock.instant().isBefore(((Timestamp)row.get("session_close")).toInstant()))return view(row);
        return finish(user,row,"EXPIRED","EXPIRE");
    }
    private View finish(com.example.investsmart.entity.User user,Map<String,Object> row,String status,String part){
        if(!"QUEUED".equals(row.get("status")))return view(row);
        String id=(String)row.get("id");
        BigDecimal reserve=(BigDecimal)row.get("reserved_cash");
        var funding=db.queryForObject("SELECT COALESCE(SUM(remaining_amount),0) FROM settlement_allocations WHERE user_id=? AND reference_kind='PAPER_AMO' AND reference_id=?",BigDecimal.class,user.getId(),id);
        // Refunds need no upstream listing evidence, but must release the full owned
        // reservation and must not coexist with execution receipts.
        if(reserve==null||reserve.signum()<=0||funding==null||reserve.compareTo(funding)!=0
                ||row.get("execution_ticket_id")!=null
                ||db.queryForObject("SELECT COUNT(*) FROM paper_tickets WHERE id=?",Long.class,id)!=0L
                ||db.queryForObject("SELECT COUNT(*) FROM paper_fills WHERE ticket_id=?",Long.class,id)!=0L)
            throw fail(HttpStatus.SERVICE_UNAVAILABLE,"After-market reservation evidence unavailable.");
        accounting.prepare(user);accounting.release(user,"PAPER_AMO",id,reserve,part);
        int changed=db.update("UPDATE paper_amo_queue SET status=?,reserved_cash=0,updated_at=? WHERE id=? AND user_id=? AND status='QUEUED'",status,Timestamp.from(clock.instant()),id,user.getId());
        if(changed!=1)throw new IllegalStateException("After-market terminal transition was not recorded.");
        return new View(id,(String)row.get("request_id"),status,new BigDecimal("0.00"));
    }
}
