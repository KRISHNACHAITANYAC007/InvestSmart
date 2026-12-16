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
                BigDecimal postedVariation,BigDecimal recordedFees,BigDecimal postedNet,LocalDate nextMarkDate,
                List<FuturesPositionReport.Mark> marks,FuturesPositionReport.Closure closure){}
    record History(BigDecimal settled,boolean initialized,List<View> positions){}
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
    @Transactional(readOnly=true)
    public Preview preview(String email,PrivateFuturesCatalog.Contract c,FuturesPositions.Request r,PrivateFuturesDisplay.Quote q){
        var u=user(email,false);Instant now=clock.instant();var cost=validate(c,r,q,now);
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
        var u=user(email,false);return prior(u.getId(),request,false).map(p->{confirmReplay(p,price,total,version);return view(u.getId(),email,p,false);});
    }
    @Transactional
    public View open(String email,PrivateFuturesCatalog.Contract c,FuturesPositions.Request r,PrivateFuturesDisplay.Quote q,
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
            report.postedVariationLessFees(),next,report.marks(),report.closure());
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public History history(String email,int offset){
        if(offset<0||offset>10000)throw fail(HttpStatus.BAD_REQUEST,"Invalid history offset.");
        var u=user(email,false);long uid=u.getId();
        var rows=db.query("SELECT * FROM paper_futures_positions WHERE user_id=? AND contract_version IN ('SIM_INDEX_V1:NIFTY','SIM_INDEX_V1:BANKNIFTY') ORDER BY opened_at DESC,id DESC LIMIT 10 OFFSET ?",LocalFuturesSimulation::row,uid,offset);
        var cash=settlement.summary(uid);
        return new History(cash.settled(),cash.initialized(),rows.stream().map(p->view(uid,email,p,false)).toList());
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
