package com.example.investsmart.market;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import com.example.investsmart.trading.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Owner-only explicit simulation. Existing transactional futures/settlement engine is the sole writer.
 * Provider I/O is performed by the controller before entering this service. No scheduled work.
 */
@Service
@Profile("local-market-preview & !private-market & !prod & !production & !test")
@ConditionalOnProperty(name="investsmart.local-futures.simulation-enabled",havingValue="true")
public class LocalFuturesSimulation {
    private final UserRepository users;private final JdbcTemplate db;private final SettlementAccounting accounting;
    private final SettlementStatus settlement;private final SettlementFunds funds;private final Clock clock;
    private final LocalFuturesSimulationPolicy.Policy policy;
    public LocalFuturesSimulation(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,
            SettlementFunds funds,Clock clock,
            @Value("${investsmart.local-futures.margin-bps:2000}") int margin,
            @Value("${investsmart.local-futures.fee-bps:5}") int fee,
            @Value("${investsmart.local-futures.flat-fee-paise:2000}") int flat){
        this.users=users;this.db=db;this.accounting=accounting;this.settlement=settlement;this.funds=funds;this.clock=clock;
        policy=new LocalFuturesSimulationPolicy.Policy(margin,fee,flat);
    }
    record Preview(String instrumentKey,int units,String side,BigDecimal price,BigDecimal notional,BigDecimal margin,BigDecimal fee,
                   BigDecimal total,BigDecimal settled,boolean initialized,boolean affordable,String policy,Instant lastTradeAt){}
    record Row(String id,String requestId,String key,String side,int units,int lot,LocalDate opened,LocalDate expiry,
               LocalDate last,BigDecimal entry,BigDecimal lastPrice,BigDecimal tick,BigDecimal initialMargin,BigDecimal openingFee,String version,String policy,
               Instant openedAt,Instant updatedAt){}
    record View(String id,String requestId,String instrumentKey,String side,int units,int lotSize,LocalDate openedDate,LocalDate expiry,
                BigDecimal entryPrice,BigDecimal lastPrice,String policy,String status,BigDecimal reservedMargin,
                BigDecimal postedVariation,BigDecimal recordedFees,BigDecimal postedNet,BigDecimal openingFee,Instant openedAt,LocalDate nextMarkDate,
                List<FuturesPositionReport.Mark> marks,FuturesPositionReport.Closure closure){}
    record History(BigDecimal settled,BigDecimal reserved,boolean initialized,List<View> positions){}
    record LotBatch(String requestId,String instrumentKey,String side,int units,List<View> positions){
        LotBatch{positions=List.copyOf(positions);}
    }
    private static ResponseStatusException fail(HttpStatus status,String message){return new ResponseStatusException(status,message);}
    private static BigDecimal checkedPrice(BigDecimal price){try{return LocalFuturesSimulationPolicy.price(price);}catch(ArithmeticException|IllegalArgumentException invalid){throw fail(HttpStatus.BAD_REQUEST,"Unsupported simulation price.");}}
    private static ResponseStatusException unavailable(String message){return fail(HttpStatus.SERVICE_UNAVAILABLE,message);}
    private com.example.investsmart.entity.User user(String email,boolean lock){
        var u=(lock?users.findByEmailForUpdate(email):users.findByEmailIgnoreCase(email))
            .orElseThrow(()->fail(HttpStatus.UNAUTHORIZED,"Owner unavailable."));u.requireActive();return u;
    }
    private static Row row(java.sql.ResultSet r,int n)throws java.sql.SQLException{
        return new Row(r.getString("id"),r.getString("request_id"),r.getString("contract_key"),r.getString("side_code"),
            r.getInt("units"),r.getInt("lot_size"),r.getDate("opened_date").toLocalDate(),r.getDate("expiry_date").toLocalDate(),
            r.getDate("last_mark_date").toLocalDate(),r.getBigDecimal("entry_price"),r.getBigDecimal("last_price"),
            r.getBigDecimal("price_tick"),r.getBigDecimal("initial_margin"),r.getBigDecimal("opening_fee"),r.getString("contract_version"),r.getString("margin_version"),
            r.getTimestamp("opened_at").toInstant(),r.getTimestamp("updated_at").toInstant());
    }
    private static boolean simulation(Row p){
        return p.version()!=null&&(p.version().equals("SIM_INDEX_V1:NIFTY")||p.version().equals("SIM_INDEX_V1:BANKNIFTY"))
            &&p.tick().compareTo(LocalFuturesSimulationPolicy.TICK)==0;
    }
    private Row owned(long owner,String id,boolean lock){
        if(id==null||!id.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))
            throw fail(HttpStatus.BAD_REQUEST,"Invalid position ID.");
        var rows=db.query("SELECT * FROM paper_futures_positions WHERE user_id=? AND id=?"+(lock?" FOR UPDATE":""),LocalFuturesSimulation::row,owner,id);
        if(rows.size()!=1||!simulation(rows.getFirst()))throw fail(HttpStatus.NOT_FOUND,"Simulation position unavailable.");
        return rows.getFirst();
    }
    private Optional<Row> prior(long owner,FuturesPositions.Request request,boolean lock){
        var rows=db.query("SELECT * FROM paper_futures_positions WHERE user_id=? AND request_id=?"+(lock?" FOR UPDATE":""),LocalFuturesSimulation::row,owner,request.requestId());
        if(rows.isEmpty())return Optional.empty();
        var p=rows.getFirst();
        if(!simulation(p)||!p.key().equals(request.contractKey())||!p.side().equals(request.side().name())||p.units()!=request.units())
            throw fail(HttpStatus.CONFLICT,"Request ID belongs to a different position or intent.");
        return Optional.of(p);
    }
    private String calendar(LocalDate start,LocalDate end,boolean lock){
        var ids=db.queryForList("SELECT version_id FROM settlement_calendar_active WHERE exchange_code='NSE' AND segment_code='FNO'"+(lock?" FOR UPDATE":""),String.class);
        if(ids.size()!=1)throw unavailable("Reviewed NSE FNO calendar is not active.");
        String id=ids.getFirst();
        int coverage=db.queryForObject("SELECT COUNT(*) FROM settlement_calendar_versions WHERE id=? AND first_date<=? AND last_date>=?",Integer.class,id,start,end);
        if(coverage!=1)throw unavailable("Reviewed FNO calendar does not cover the position dates.");
        return id;
    }
    private void requireTradingDay(String calendar,LocalDate day){
        int open=db.queryForObject("SELECT COUNT(*) FROM settlement_calendar_days WHERE version_id=? AND calendar_date=? AND trading_open=TRUE",Integer.class,calendar,day);
        if(open!=1)throw unavailable("Date is not a reviewed trading day.");
    }
    private String underlying(PrivateFuturesCatalog.Contract contract){
        if(contract==null)throw unavailable("Search the contract again.");
        return switch(contract.underlyingKey()){
            case "NSE_INDEX|Nifty 50" -> "NIFTY";
            case "NSE_INDEX|Nifty Bank" -> "BANKNIFTY";
            default -> throw fail(HttpStatus.BAD_REQUEST,"Stock futures are display-only; physical delivery is unsupported.");
        };
    }
    private LocalFuturesSimulationPolicy.Cost validate(PrivateFuturesCatalog.Contract c,FuturesPositions.Request r,PrivateFuturesDisplay.Quote q,Instant now){
        underlying(c);
        if(!c.instrumentKey().equals(r.contractKey())||q==null||!r.contractKey().equals(q.instrumentKey())
            ||r.units()%c.lotSize()!=0||!c.expiry().isAfter(now.atZone(LocalFuturesSimulationPolicy.INDIA).toLocalDate())
            ||!LocalFuturesSimulationPolicy.fresh(q.lastTradeAt(),q.receivedAt(),now))
            throw unavailable("Fresh selected index-futures trade and open simulation window required.");
        try{return LocalFuturesSimulationPolicy.cost(policy,q.lastPrice(),r.units());}
        catch(ArithmeticException|IllegalArgumentException invalid){throw unavailable("Price or simulation cost is unsupported.");}
    }
    private static boolean batchId(String id){return id!=null&&id.matches("batch-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");}
    private static void ordinary(FuturesPositions.Request r){
        if(r.requestId().startsWith("batch-")||r.requestId().startsWith("limit-"))
            throw fail(HttpStatus.BAD_REQUEST,"Use the dedicated endpoint for reserved request identifiers.");
    }
    private static int trancheCount(FuturesPositions.Request r,int lot){
        if(!batchId(r.requestId())||lot<1||r.units()%lot!=0||r.units()/lot<2||r.units()/lot>5)
            throw fail(HttpStatus.BAD_REQUEST,"Lot batch requires two to five whole lots.");
        return r.units()/lot;
    }
    private static String childId(String batch,int index,int count){return batch+"-lot-"+index+"-of-"+count;}
    private LocalFuturesSimulationPolicy.Cost batchCost(BigDecimal price,int lot,int count){
        var one=LocalFuturesSimulationPolicy.cost(policy,price,lot);var n=BigDecimal.valueOf(count);
        return new LocalFuturesSimulationPolicy.Cost(one.notional().multiply(n),one.margin().multiply(n),one.fee().multiply(n),one.total().multiply(n));
    }
    @Transactional(readOnly=true)
    public Preview preview(String email,PrivateFuturesCatalog.Contract c,FuturesPositions.Request r,PrivateFuturesDisplay.Quote q){
        ordinary(r);return previewInternal(email,c,r,q,false);
    }
    @Transactional(readOnly=true)
    public Preview previewLots(String email,PrivateFuturesCatalog.Contract c,FuturesPositions.Request r,PrivateFuturesDisplay.Quote q){
        return previewInternal(email,c,r,q,true);
    }
    private Preview previewInternal(String email,PrivateFuturesCatalog.Contract c,FuturesPositions.Request r,PrivateFuturesDisplay.Quote q,boolean batch){
        var u=user(email,false);Instant now=clock.instant();var cost=validate(c,r,q,now);
        if(batch)cost=batchCost(q.lastPrice(),c.lotSize(),trancheCount(r,c.lotSize()));
        var day=now.atZone(LocalFuturesSimulationPolicy.INDIA).toLocalDate();
        String cal=calendar(day,c.expiry(),false);requireTradingDay(cal,day);requireTradingDay(cal,c.expiry());
        var cash=settlement.summary(u.getId());
        // Match the engine's account-wide margin-deficit opening restriction.
        boolean deficit=db.queryForObject("SELECT COUNT(*) FROM paper_futures_positions p WHERE p.user_id=? AND p.status='MARGIN_DEFICIT' AND NOT EXISTS (SELECT 1 FROM paper_futures_closures c WHERE c.position_id=p.id AND c.user_id=p.user_id)",Integer.class,u.getId())>0;
        return new Preview(r.contractKey(),r.units(),r.side().name(),LocalFuturesSimulationPolicy.price(q.lastPrice()),cost.notional(),cost.margin(),
            cost.fee(),cost.total(),cash.settled(),cash.initialized(),!deficit&&cash.initialized()&&cash.settled()!=null&&cash.settled().compareTo(cost.total())>=0,
            policy.version(),q.lastTradeAt());
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Optional<View> recover(String email,FuturesPositions.Request request,BigDecimal price,BigDecimal total,String version){
        ordinary(request);var u=user(email,false);return prior(u.getId(),request,false).map(p->{confirmReplay(p,price,total,version);return view(u.getId(),email,p,false);});
    }
    @Transactional
    public View open(String email,PrivateFuturesCatalog.Contract c,FuturesPositions.Request r,PrivateFuturesDisplay.Quote q,
                     BigDecimal confirmedPrice,BigDecimal confirmedTotal,String confirmedPolicy){
        ordinary(r);return openOne(email,c,r,q,confirmedPrice,confirmedTotal,confirmedPolicy);
    }
    private View openOne(String email,PrivateFuturesCatalog.Contract c,FuturesPositions.Request r,PrivateFuturesDisplay.Quote q,
                     BigDecimal confirmedPrice,BigDecimal confirmedTotal,String confirmedPolicy){
        var u=user(email,true);long uid=u.getId();
        var existing=prior(uid,r,true);if(existing.isPresent()){confirmReplay(existing.get(),confirmedPrice,confirmedTotal,confirmedPolicy);return view(uid,email,existing.get(),true);}
        Instant now=clock.instant();var cost=validate(c,r,q,now);
        if(!policy.version().equals(confirmedPolicy)||q.lastPrice().compareTo(confirmedPrice)!=0||cost.total().compareTo(confirmedTotal)!=0)
            throw fail(HttpStatus.CONFLICT,"Quote or simulation estimate changed; preview and confirm again.");
        var date=now.atZone(LocalFuturesSimulationPolicy.INDIA).toLocalDate();
        String cal=calendar(date,c.expiry(),true);requireTradingDay(cal,date);requireTradingDay(cal,c.expiry());
        var e=new FuturesPositions.Evidence(c.instrumentKey(),r.side(),r.units(),c.lotSize(),date,c.expiry(),
            LocalFuturesSimulationPolicy.price(q.lastPrice()),LocalFuturesSimulationPolicy.TICK,cost.margin(),cost.fee(),
            LocalFuturesSimulationPolicy.PREFIX+underlying(c),"SIM_SESSION_V1:"+cal,policy.version(),true,q.lastTradeAt(),
            LocalFuturesSimulationPolicy.open(date),LocalFuturesSimulationPolicy.tradeEnd(date));
        // One immutable, local, request-bound simulated execution assumption. No remote I/O under lock.
        var engine=new FuturesPositions(users,db,accounting,settlement,clock,(intent,at)->
            intent.equals(r)&&LocalFuturesSimulationPolicy.fresh(q.lastTradeAt(),q.receivedAt(),at)?Optional.of(e):Optional.empty());
        var position=engine.open(email,r);
        return view(uid,email,owned(uid,position.id(),true),true);
    }
    // A batch is an atomic set of independently funded one-lot positions. Existing multi-lot
    // positions remain indivisible. The reserved request namespace carries durable membership.
    private List<Row> batchRows(long owner,String id,boolean lock){
        if(!batchId(id))throw fail(HttpStatus.BAD_REQUEST,"Invalid lot-batch request ID.");
        return db.query("SELECT * FROM paper_futures_positions WHERE user_id=? AND (request_id=? OR request_id LIKE ?) ORDER BY request_id LIMIT 6"+(lock?" FOR UPDATE":""),
            LocalFuturesSimulation::row,owner,id,id+"-lot-%");
    }
    private LotBatch verifiedBatch(long owner,String email,String id,List<Row> rows,boolean lock){
        if(rows.size()<2||rows.size()>5)throw fail(HttpStatus.CONFLICT,"Incomplete or conflicting lot-batch evidence.");
        var first=rows.getFirst();int count=rows.size();
        var views=new ArrayList<View>();
        for(int i=0;i<count;i++){
            var row=rows.get(i);
            if(!simulation(row)||!childId(id,i+1,count).equals(row.requestId())||row.units()!=row.lot()
                ||row.lot()!=first.lot()||!row.key().equals(first.key())||!row.side().equals(first.side())
                ||!row.opened().equals(first.opened())||!row.expiry().equals(first.expiry())||!row.policy().equals(first.policy())
                ||row.entry().compareTo(first.entry())!=0||row.initialMargin().compareTo(first.initialMargin())!=0
                ||row.openingFee().compareTo(first.openingFee())!=0)
                throw fail(HttpStatus.CONFLICT,"Incomplete or conflicting lot-batch evidence.");
            views.add(view(owner,email,row,lock));
        }
        return new LotBatch(id,first.key(),first.side(),Math.multiplyExact(first.lot(),count),views);
    }
    private LotBatch confirmBatch(long uid,String email,FuturesPositions.Request r,List<Row> rows,BigDecimal price,BigDecimal total,String version,boolean lock){
        var batch=verifiedBatch(uid,email,r.requestId(),rows,lock);var first=rows.getFirst();
        if(!batch.instrumentKey().equals(r.contractKey())||!batch.side().equals(r.side().name())||batch.units()!=r.units()
            ||!first.policy().equals(version)||first.entry().compareTo(price)!=0
            ||first.initialMargin().add(first.openingFee()).multiply(BigDecimal.valueOf(rows.size())).compareTo(total)!=0)
            throw fail(HttpStatus.CONFLICT,"Lot-batch request already used with different confirmation terms.");
        return batch;
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Optional<LotBatch> recoverLots(String email,FuturesPositions.Request r,BigDecimal price,BigDecimal total,String version){
        long uid=user(email,false).getId();var rows=batchRows(uid,r.requestId(),false);
        return rows.isEmpty()?Optional.empty():Optional.of(confirmBatch(uid,email,r,rows,price,total,version,false));
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public LotBatch lotBatch(String email,String id){
        long uid=user(email,false).getId();var rows=batchRows(uid,id,false);
        if(rows.isEmpty())throw fail(HttpStatus.NOT_FOUND,"Lot batch unavailable.");
        return verifiedBatch(uid,email,id,rows,false);
    }
    @Transactional
    public LotBatch openLots(String email,PrivateFuturesCatalog.Contract c,FuturesPositions.Request r,PrivateFuturesDisplay.Quote q,
                              BigDecimal confirmedPrice,BigDecimal confirmedTotal,String confirmedPolicy){
        long uid=user(email,true).getId();var rows=batchRows(uid,r.requestId(),true);
        if(!rows.isEmpty())return confirmBatch(uid,email,r,rows,confirmedPrice,confirmedTotal,confirmedPolicy,true);
        validate(c,r,q,clock.instant());int count=trancheCount(r,c.lotSize());
        var aggregate=batchCost(q.lastPrice(),c.lotSize(),count);
        if(!policy.version().equals(confirmedPolicy)||q.lastPrice().compareTo(confirmedPrice)!=0||aggregate.total().compareTo(confirmedTotal)!=0)
            throw fail(HttpStatus.CONFLICT,"Quote or lot-batch estimate changed; preview again.");
        var cash=settlement.summary(uid);
        if(!cash.initialized()||cash.settled()==null||cash.settled().compareTo(aggregate.total())<0)
            throw fail(HttpStatus.BAD_REQUEST,"Insufficient settled cash for all lots.");
        var one=LocalFuturesSimulationPolicy.cost(policy,q.lastPrice(),c.lotSize());
        for(int i=1;i<=count;i++){
            var child=new FuturesPositions.Request(childId(r.requestId(),i,count),r.contractKey(),r.side(),c.lotSize());
            openOne(email,c,child,q,confirmedPrice,one.total(),confirmedPolicy);
        }
        // The outer Spring transaction rolls back every tranche on any failure.
        return confirmBatch(uid,email,r,batchRows(uid,r.requestId(),true),confirmedPrice,confirmedTotal,confirmedPolicy,true);
    }
    /** Durable manual DAY limit intent. No funds reservation or automatic matching. */
    record LimitView(String requestId,String instrumentKey,String side,int units,int lotSize,BigDecimal limitPrice,
                     LocalDate sessionDate,LocalDate expiry,Instant createdAt,Instant expiresAt,String status,View position){}
    private record LimitRow(String id,String key,String side,int units,int lot,BigDecimal limit,LocalDate day,LocalDate expiry,
                            Instant created,Instant expires,String status,String position){}
    private static boolean limitId(String id){return id!=null&&id.matches("limit-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");}
    private static LimitRow limitRow(java.sql.ResultSet r,int n)throws java.sql.SQLException{
        return new LimitRow(r.getString("request_id"),r.getString("contract_key"),r.getString("side_code"),r.getInt("units"),r.getInt("lot_size"),
            r.getBigDecimal("limit_price"),r.getDate("session_date").toLocalDate(),r.getDate("expiry_date").toLocalDate(),
            r.getTimestamp("created_at").toInstant(),r.getTimestamp("expires_at").toInstant(),r.getString("status"),r.getString("position_id"));
    }
    private Optional<LimitRow> findLimit(long uid,String id,boolean lock){
        if(!limitId(id))throw fail(HttpStatus.BAD_REQUEST,"Invalid limit intent identifier.");
        return db.query("SELECT * FROM paper_local_futures_limits WHERE user_id=? AND request_id=?"+(lock?" FOR UPDATE":""),LocalFuturesSimulation::limitRow,uid,id).stream().findFirst();
    }
    private LimitRow requireLimit(long uid,String id,boolean lock){
        return findLimit(uid,id,lock).orElseThrow(()->fail(HttpStatus.NOT_FOUND,"Limit intent unavailable."));
    }
    private static FuturesPositions.Request limitRequest(LimitRow row){
        return new FuturesPositions.Request(row.id(),row.key(),FuturesMarkPolicy.Side.valueOf(row.side()),row.units());
    }
    private static boolean limitSatisfied(LimitRow row,BigDecimal price){
        return price!=null&&("LONG".equals(row.side())?price.compareTo(row.limit())<=0:price.compareTo(row.limit())>=0);
    }
    private static String effectiveLimitStatus(LimitRow row,Instant now){
        return row.status().equals("PENDING")&&!now.isBefore(row.expires())?"EXPIRED":row.status();
    }
    private LimitView limitView(long uid,String email,LimitRow row,boolean lock,Instant now){
        View position=null;
        if(row.status().equals("FILLED")){
            var p=owned(uid,row.position(),lock);
            if(!p.requestId().equals(row.id())||!p.key().equals(row.key())||!p.side().equals(row.side())||p.units()!=row.units()
                ||p.lot()!=row.lot()||!p.opened().equals(row.day())||!p.expiry().equals(row.expiry())||!limitSatisfied(row,p.entry()))
                throw fail(HttpStatus.CONFLICT,"Saved limit execution does not reconcile.");
            position=view(uid,email,p,lock);
        }else if(prior(uid,limitRequest(row),lock).isPresent()){
            throw fail(HttpStatus.CONFLICT,"Limit intent has an unexpected position.");
        }
        return new LimitView(row.id(),row.key(),row.side(),row.units(),row.lot(),row.limit(),row.day(),row.expiry(),
            row.created(),row.expires(),effectiveLimitStatus(row,now),position);
    }
    private static void sameLimit(LimitRow row,FuturesPositions.Request r,BigDecimal price){
        if(!row.key().equals(r.contractKey())||!row.side().equals(r.side().name())||row.units()!=r.units()||row.limit().compareTo(price)!=0)
            throw fail(HttpStatus.CONFLICT,"Limit request ID already used with different terms.");
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Optional<LimitView> recoverLimitCreation(String email,FuturesPositions.Request r,BigDecimal price){
        long uid=user(email,false).getId();
        return findLimit(uid,r.requestId(),false).map(row->{sameLimit(row,r,price);return limitView(uid,email,row,false,clock.instant());});
    }
    @Transactional
    public LimitView createLimit(String email,PrivateFuturesCatalog.Contract c,FuturesPositions.Request r,BigDecimal limit){
        long uid=user(email,true).getId();var existing=findLimit(uid,r.requestId(),true);
        if(existing.isPresent()){sameLimit(existing.get(),r,limit);return limitView(uid,email,existing.get(),true,clock.instant());}
        if(prior(uid,r,true).isPresent())throw fail(HttpStatus.CONFLICT,"Limit request ID already belongs to a position.");
        underlying(c);var price=checkedPrice(limit);Instant now=clock.instant();
        var day=now.atZone(LocalFuturesSimulationPolicy.INDIA).toLocalDate();
        if(!c.instrumentKey().equals(r.contractKey())||c.lotSize()<1||r.units()%c.lotSize()!=0||!c.expiry().isAfter(day)
            ||now.isBefore(LocalFuturesSimulationPolicy.open(day))||!now.isBefore(LocalFuturesSimulationPolicy.tradeEnd(day)))
            throw unavailable("Open reviewed session and selected index contract required.");
        String cal=calendar(day,c.expiry(),true);requireTradingDay(cal,day);requireTradingDay(cal,c.expiry());
        db.update("INSERT INTO paper_local_futures_limits(request_id,user_id,contract_key,side_code,units,lot_size,limit_price,session_date,expiry_date,created_at,expires_at,status) VALUES(?,?,?,?,?,?,?,?,?,?,?,'PENDING')",
            r.requestId(),uid,r.contractKey(),r.side().name(),r.units(),c.lotSize(),price,day,c.expiry(),
            java.sql.Timestamp.from(now.truncatedTo(java.time.temporal.ChronoUnit.MICROS)),java.sql.Timestamp.from(LocalFuturesSimulationPolicy.tradeEnd(day)));
        return limitView(uid,email,requireLimit(uid,r.requestId(),true),true,now);
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public LimitView limit(String email,String id){
        long uid=user(email,false).getId();return limitView(uid,email,requireLimit(uid,id,false),false,clock.instant());
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public List<LimitView> limits(String email,int offset){
        if(offset<0||offset>10000)throw fail(HttpStatus.BAD_REQUEST,"Invalid limit history offset.");
        long uid=user(email,false).getId();Instant now=clock.instant();
        return db.query("SELECT * FROM paper_local_futures_limits WHERE user_id=? ORDER BY created_at DESC,request_id DESC LIMIT 10 OFFSET ?",LocalFuturesSimulation::limitRow,uid,offset)
            .stream().map(row->limitView(uid,email,row,false,now)).toList();
    }
    private void requirePendingLimit(LimitRow row,PrivateFuturesCatalog.Contract c,PrivateFuturesDisplay.Quote q,Instant now){
        if(!effectiveLimitStatus(row,now).equals("PENDING")||c==null||!row.key().equals(c.instrumentKey())
            ||row.lot()!=c.lotSize()||!row.expiry().equals(c.expiry())||!row.day().equals(now.atZone(LocalFuturesSimulationPolicy.INDIA).toLocalDate())
            ||q==null||!limitSatisfied(row,q.lastPrice()))throw unavailable("Pending same-session intent, matching contract and fresh reference satisfying the limit required.");
        validate(c,limitRequest(row),q,now);
    }
    @Transactional(readOnly=true)
    public Preview previewLimit(String email,String id,PrivateFuturesCatalog.Contract c,PrivateFuturesDisplay.Quote q){
        long uid=user(email,false).getId();var row=requireLimit(uid,id,false);requirePendingLimit(row,c,q,clock.instant());
        return previewInternal(email,c,limitRequest(row),q,false);
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Optional<LimitView> recoverLimitFill(String email,String id,BigDecimal price,BigDecimal total,String version){
        long uid=user(email,false).getId();var row=requireLimit(uid,id,false);
        if(!row.status().equals("FILLED"))return Optional.empty();
        confirmReplay(owned(uid,row.position(),false),price,total,version);
        return Optional.of(limitView(uid,email,row,false,clock.instant()));
    }
    @Transactional
    public LimitView fillLimit(String email,String id,PrivateFuturesCatalog.Contract c,PrivateFuturesDisplay.Quote q,
                               BigDecimal confirmedPrice,BigDecimal confirmedTotal,String version){
        long uid=user(email,true).getId();var row=requireLimit(uid,id,true);
        if(row.status().equals("FILLED")){
            confirmReplay(owned(uid,row.position(),true),confirmedPrice,confirmedTotal,version);
            return limitView(uid,email,row,true,clock.instant());
        }
        requirePendingLimit(row,c,q,clock.instant());
        if(prior(uid,limitRequest(row),true).isPresent())
            throw fail(HttpStatus.CONFLICT,"Pending limit has an unexpected saved position; reconcile before executing.");
        var position=openOne(email,c,limitRequest(row),q,confirmedPrice,confirmedTotal,version);
        Instant ended=clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        if(!ended.isBefore(row.expires()))throw unavailable("Limit session ended before confirmation.");
        if(db.update("UPDATE paper_local_futures_limits SET status='FILLED',position_id=?,ended_at=? WHERE user_id=? AND request_id=? AND status='PENDING'",
            position.id(),java.sql.Timestamp.from(ended),uid,id)!=1)throw fail(HttpStatus.CONFLICT,"Limit intent changed.");
        return limitView(uid,email,requireLimit(uid,id,true),true,ended);
    }
    @Transactional
    public LimitView cancelLimit(String email,String id){
        long uid=user(email,true).getId();var row=requireLimit(uid,id,true);Instant now=clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        if(row.status().equals("FILLED"))throw fail(HttpStatus.CONFLICT,"Already filled; manage the saved position instead.");
        if(row.status().equals("PENDING")){
            String state=now.isBefore(row.expires())?"CANCELLED":"EXPIRED";
            if(db.update("UPDATE paper_local_futures_limits SET status=?,ended_at=? WHERE user_id=? AND request_id=? AND status='PENDING'",state,java.sql.Timestamp.from(now),uid,id)!=1)
                throw fail(HttpStatus.CONFLICT,"Limit intent changed.");
        }
        return limitView(uid,email,requireLimit(uid,id,true),true,now);
    }

    private LocalDate next(long uid,Row p,String cal){
        int count=db.queryForObject("SELECT COUNT(*) FROM paper_futures_marks WHERE user_id=? AND position_id=?",Integer.class,uid,p.id());
        var dates=db.query("SELECT calendar_date FROM settlement_calendar_days WHERE version_id=? AND trading_open=TRUE AND calendar_date "+(count==0?">=":">")+" ? AND calendar_date<=? ORDER BY calendar_date LIMIT 1",
            (rs,n)->rs.getDate(1).toLocalDate(),cal,p.last(),p.expiry());
        return dates.isEmpty()?null:dates.getFirst();
    }
    private static void confirmReplay(Row p,BigDecimal price,BigDecimal total,String version){
        if(!p.policy().equals(version)||p.entry().compareTo(price)!=0||p.initialMargin().add(p.openingFee()).compareTo(total)!=0)
            throw fail(HttpStatus.CONFLICT,"Request ID already used with different confirmation terms.");
    }
    private View view(long uid,String email,Row p,boolean locked){
        var report=locked?FuturesPositionReport.readUnderOwnerLock(db,uid,p.id()):new FuturesPositionReport(users,db).read(email,p.id());
        LocalDate next=null;
        if(Set.of("OPEN","MARGIN_DEFICIT").contains(report.status())){
            try{next=next(uid,p,calendar(p.last(),p.expiry(),false));}
            catch(ResponseStatusException noCalendar){if(noCalendar.getStatusCode().value()!=503)throw noCalendar;}
        }
        return new View(p.id(),p.requestId(),p.key(),p.side(),p.units(),p.lot(),p.opened(),p.expiry(),p.entry(),
            p.lastPrice(),p.policy(),report.status(),report.reservedMargin(),report.postedVariation(),report.recordedFees(),
            report.postedVariationLessFees(),p.openingFee(),p.openedAt(),next,report.marks(),report.closure());
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public History history(String email,int offset){
        if(offset<0||offset>10000)throw fail(HttpStatus.BAD_REQUEST,"Invalid history offset.");
        var u=user(email,false);long uid=u.getId();
        var rows=db.query("SELECT * FROM paper_futures_positions WHERE user_id=? AND contract_version IN ('SIM_INDEX_V1:NIFTY','SIM_INDEX_V1:BANKNIFTY') ORDER BY opened_at DESC,id DESC LIMIT 10 OFFSET ?",LocalFuturesSimulation::row,uid,offset);
        var cash=settlement.summary(uid);
        return new History(cash.settled(),cash.reserved(),cash.initialized(),rows.stream().map(p->view(uid,email,p,false)).toList());
    }
    /** Recover a committed opening by owner-scoped request ID, even when the browser or provider is unavailable. */
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public View positionByRequest(String email,String requestId){
        if(requestId==null||!requestId.matches("[a-z0-9-]{16,80}"))
            throw fail(HttpStatus.BAD_REQUEST,"Invalid simulation request ID.");
        var u=user(email,false);long uid=u.getId();
        var rows=db.query("SELECT * FROM paper_futures_positions WHERE user_id=? AND request_id=?",LocalFuturesSimulation::row,uid,requestId);
        if(rows.size()!=1||!simulation(rows.getFirst()))throw fail(HttpStatus.NOT_FOUND,"Simulation position unavailable.");
        return view(uid,email,rows.getFirst(),false);
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public View position(String email,String id){
        var u=user(email,false);return view(u.getId(),email,owned(u.getId(),id,false),false);
    }
    @Transactional
    public View close(String email,String id,PrivateFuturesDisplay.Quote q,BigDecimal confirmedPrice){
        var u=user(email,true);long uid=u.getId();var p=owned(uid,id,true);
        var before=view(uid,email,p,true);
        if(before.closure()!=null){
            if(before.closure().price().compareTo(confirmedPrice)!=0)throw fail(HttpStatus.CONFLICT,"Position already closed at a different price.");
            return before;
        }
        Instant now=clock.instant();var date=now.atZone(LocalFuturesSimulationPolicy.INDIA).toLocalDate();
        if(!Set.of("OPEN","MARGIN_DEFICIT").contains(before.status())||!date.isBefore(p.expiry())
            ||q==null||!p.key().equals(q.instrumentKey())||!LocalFuturesSimulationPolicy.fresh(q.lastTradeAt(),q.receivedAt(),now)
            ||q.lastPrice().compareTo(confirmedPrice)!=0)
            throw unavailable("Fresh confirmed quote and an open pre-expiry position required.");
        String cal=calendar(p.last(),p.expiry(),true);requireTradingDay(cal,date);
        if(!date.equals(next(uid,p,cal)))throw unavailable("Complete earlier simulation marks before closing.");
        var price=checkedPrice(q.lastPrice());
        var cost=LocalFuturesSimulationPolicy.cost(LocalFuturesSimulationPolicy.Policy.parse(p.policy()),price,p.units());
        var side="LONG".equals(p.side())?FuturesMarkPolicy.Side.SHORT:FuturesMarkPolicy.Side.LONG;
        var e=new FuturesEarlyClosure.Evidence(id,p.key(),p.version(),side,p.units(),date,price,cost.fee(),cal,
            "SIM_CLOSE_LTP_V1:"+q.lastTradeAt().toEpochMilli(),true,LocalFuturesSimulationPolicy.open(date),
            LocalFuturesSimulationPolicy.tradeEnd(date),now,now);
        // Explicit simulation choice, mutually exclusive with after-cutoff marks; fixed exact decision.
        var proposal=FuturesTransitionReview.Proposal.close(uid,id,e);
        var decision=new FuturesTransitionReview.Decision(proposal,FuturesTransitionReview.Action.CLOSE,"SIM_OWNER_CLOSE_V1",now);
        var engine=new FuturesEarlyClosure(users,db,accounting,settlement,clock,(key,at)->
            key.equals(id)&&LocalFuturesSimulationPolicy.fresh(q.lastTradeAt(),q.receivedAt(),at)?Optional.of(e):Optional.empty(),
            (candidate,at)->candidate.equals(proposal)&&at.isBefore(LocalFuturesSimulationPolicy.tradeEnd(date))?Optional.of(decision):Optional.empty());
        engine.close(email,id);
        return view(uid,email,owned(uid,id,true),true);
    }
    /** Explicit scenario-only daily/final input. Not a provider or clearing receipt, never automatic. */
    @Transactional
    public View mark(String email,String id,LocalDate date,BigDecimal scenarioPrice){
        var u=user(email,true);long uid=u.getId();var p=owned(uid,id,true);var before=view(uid,email,p,true);
        var price=checkedPrice(scenarioPrice);
        var prior=before.marks().stream().filter(m->m.date().equals(date)).findFirst();
        if(prior.isPresent()){
            if(prior.get().price().compareTo(price)!=0)throw fail(HttpStatus.CONFLICT,"Simulation date already marked at a different price.");
            return before;
        }
        Instant now=clock.instant();
        if(!Set.of("OPEN","MARGIN_DEFICIT").contains(before.status())||date.isAfter(p.expiry())
            ||now.isBefore(LocalFuturesSimulationPolicy.markAfter(date)))
            throw unavailable("Only after-cutoff scenario marks on open positions are allowed.");
        String cal=calendar(p.last(),p.expiry(),true);requireTradingDay(cal,date);
        if(!date.equals(next(uid,p,cal)))throw unavailable("Mark must be the next reviewed trading date.");
        boolean terminal=date.equals(p.expiry());
        var cost=LocalFuturesSimulationPolicy.cost(LocalFuturesSimulationPolicy.Policy.parse(p.policy()),price,p.units());
        var e=new FuturesMarking.Evidence(p.key(),p.version(),date,price,terminal,true,
            terminal?LocalFuturesSimulationPolicy.ZERO:cost.margin(),terminal?cost.fee():LocalFuturesSimulationPolicy.ZERO,
            cal,"SIM_USER_SCENARIO_V1",p.policy(),LocalFuturesSimulationPolicy.markAfter(date),now);
        var proposal=FuturesTransitionReview.Proposal.mark(uid,id,e);
        var decision=new FuturesTransitionReview.Decision(proposal,FuturesTransitionReview.Action.MARK,"SIM_OWNER_SCENARIO_V1",now);
        var engine=new FuturesMarking(users,db,accounting,funds,settlement,clock,
            (key,day,at)->key.equals(p.key())&&day.equals(date)?Optional.of(e):Optional.empty(),
            (candidate,at)->candidate.equals(proposal)&&!at.isBefore(LocalFuturesSimulationPolicy.markAfter(date))?Optional.of(decision):Optional.empty());
        engine.apply(uid,id,date);
        return view(uid,email,owned(uid,id,true),true);
    }
}
