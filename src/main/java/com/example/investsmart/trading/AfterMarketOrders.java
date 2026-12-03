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
            BigDecimal limitPrice,BigDecimal reservedCash,String status) {}
    private static final String READ_COLUMNS="id,request_id,stock_id,instrument_key,quantity,limit_price,reserved_cash,status";
    private com.example.investsmart.entity.User reader(String email){
        if(email==null||email.isBlank())throw fail(HttpStatus.UNAUTHORIZED,"Authenticated account required.");
        var user=users.findByEmailIgnoreCase(email).orElseThrow(()->fail(HttpStatus.UNAUTHORIZED,"Authenticated account required."));
        user.requireActive();return user;
    }
    private Detail detail(java.sql.ResultSet row,int index)throws java.sql.SQLException{
        return new Detail(row.getString("id"),row.getString("request_id"),row.getLong("stock_id"),row.getString("instrument_key"),
                row.getInt("quantity"),row.getBigDecimal("limit_price"),row.getBigDecimal("reserved_cash"),row.getString("status"));
    }
    @Transactional(readOnly=true)
    public List<Detail> list(String email,int limit,int offset){
        var user=reader(email);
        if(limit<1||limit>100||offset<0||offset>10000)throw fail(HttpStatus.BAD_REQUEST,"Use limit 1-100 and offset 0-10000.");
        return List.copyOf(db.query("SELECT "+READ_COLUMNS+" FROM paper_amo_queue WHERE user_id=? ORDER BY created_at DESC,id DESC LIMIT ? OFFSET ?",this::detail,user.getId(),limit,offset));
    }
    @Transactional(readOnly=true)
    public Detail inspect(String email,String id){
        var user=reader(email);
        if(id==null||!id.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"))throw fail(HttpStatus.NOT_FOUND,"Order not found.");
        var rows=db.query("SELECT "+READ_COLUMNS+" FROM paper_amo_queue WHERE id=? AND user_id=?",this::detail,id,user.getId());
        if(rows.isEmpty())throw fail(HttpStatus.NOT_FOUND,"Order not found.");return rows.getFirst();
    }
    /** Non-mutating preflight for the source gateway. The write path still rechecks under lock. */
    @Transactional(readOnly=true)
    public Optional<View> replay(String email,AfterMarketSubmission request){
        if(request==null)throw fail(HttpStatus.BAD_REQUEST,"Order details required.");
        var user=reader(email);
        var rows=db.queryForList("SELECT id,request_id,status,reserved_cash,payload_sha256 FROM paper_amo_queue WHERE user_id=? AND request_id=?",user.getId(),request.requestId());
        if(rows.isEmpty())return Optional.empty();
        if(!request.payloadSha256().equals(rows.getFirst().get("payload_sha256")))throw fail(HttpStatus.CONFLICT,"Request ID was already used for different order details.");
        return Optional.of(view(rows.getFirst()));
    }
    public View submit(String email,AfterMarketSubmission request){
        if(request==null)throw fail(HttpStatus.BAD_REQUEST,"Order details required.");
        var user=lock(email);
        var prior=db.queryForList("SELECT * FROM paper_amo_queue WHERE user_id=? AND request_id=? FOR UPDATE",user.getId(),request.requestId());
        if(!prior.isEmpty()){
            var row=prior.getFirst();if(!request.payloadSha256().equals(row.get("payload_sha256")))throw fail(HttpStatus.CONFLICT,"Request ID was already used for different order details.");
            return view(row);
        }
        var stock=stocks.findById(request.stockId()).orElseThrow(()->fail(HttpStatus.BAD_REQUEST,"Listing unavailable."));
        if(!request.instrumentKey().equals(stock.getInstrumentKey())||!("NSE".equals(stock.getExchange())||"BSE".equals(stock.getExchange()))
                ||!request.instrumentKey().startsWith(stock.getExchange()+"_EQ|"))throw fail(HttpStatus.BAD_REQUEST,"Listing identity is inconsistent.");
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
        accounting.prepare(user);accounting.release(user,"PAPER_AMO",id,(BigDecimal)row.get("reserved_cash"),part);
        int changed=db.update("UPDATE paper_amo_queue SET status=?,reserved_cash=0,updated_at=? WHERE id=? AND user_id=? AND status='QUEUED'",status,Timestamp.from(clock.instant()),id,user.getId());
        if(changed!=1)throw new IllegalStateException("After-market terminal transition was not recorded.");
        return new View(id,(String)row.get("request_id"),status,new BigDecimal("0.00"));
    }
}
