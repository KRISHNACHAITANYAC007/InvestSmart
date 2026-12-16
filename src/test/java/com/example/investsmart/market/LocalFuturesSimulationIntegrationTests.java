package com.example.investsmart.market;

import com.example.investsmart.entity.User;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import com.example.investsmart.trading.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

/** Disposable H2 and explicit test-only bean; never enables the owner-local HTTP routes or provider. */
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:local-futures-simulation-${random.uuid};MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"})
@ActiveProfiles("test") @Import(LocalFuturesSimulationIntegrationTests.Config.class) @DirtiesContext
class LocalFuturesSimulationIntegrationTests {
    static final LocalDate DAY=LocalDate.of(2026,12,16), EXPIRY=DAY.plusDays(2);
    static final Instant START=Instant.parse("2026-12-16T05:00:00Z");
    static final String KEY="NSE_FO|12345";
    static BigDecimal money(String s){return new BigDecimal(s);}
    static final class MutableClock extends Clock{
        volatile Instant now=START;
        public Instant instant(){return now;}
        public ZoneId getZone(){return ZoneOffset.UTC;}
        public Clock withZone(ZoneId zone){return Clock.fixed(now,zone);}
    }
    @TestConfiguration static class Config{
        @Bean @Primary MutableClock simulationTestClock(){return new MutableClock();}
        @Bean LocalFuturesSimulation localSimulationTest(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,
                SettlementStatus settlement,SettlementFunds funds,Clock clock){
            return new LocalFuturesSimulation(users,db,accounting,settlement,funds,clock,2000,5,2000);
        }
    }
    @Autowired MutableClock clock; @Autowired LocalFuturesSimulation simulation;
    @Autowired UserRepository users; @Autowired SettlementCalendar calendar;
    @Autowired SettlementAccounting accounting; @Autowired SettlementStatus settlement;
    @Autowired PlatformTransactionManager transactions; @Autowired JdbcTemplate db;
    @Autowired com.example.investsmart.security.AdminService admin;
    User owner,other;
    User account(){
        var user=new User();user.setEmail(UUID.randomUUID()+"@example.invalid");user.setRole("USER");
        user.setEmailVerified(true);user.setVirtualBalance(money("1000.00"));
        var saved=users.saveAndFlush(user);
        new TransactionTemplate(transactions).executeWithoutResult(s->accounting.prepare(users.findByIdForUpdate(saved.getId()).orElseThrow()));
        return saved;
    }
    @BeforeEach void setup(){
        clock.now=START;owner=account();other=account();
        calendar.activate(new ReviewedCalendar("NSE","FNO","https://example.invalid/synthetic.csv","e".repeat(64),
            List.of(new ReviewedCalendar.Day(DAY,true,true,"synthetic"),
                    new ReviewedCalendar.Day(DAY.plusDays(1),false,false,"synthetic"),
                    new ReviewedCalendar.Day(EXPIRY,true,true,"synthetic"))),"TEST","Synthetic simulation calendar");
    }
    PrivateFuturesCatalog.Contract contract(){
        return new PrivateFuturesCatalog.Contract(KEY,"NSE_INDEX|Nifty 50","NIFTY FUT 18 DEC 26",EXPIRY,5,"5","UNVERIFIED");
    }
    PrivateFuturesDisplay.Quote quote(String price){
        return new PrivateFuturesDisplay.Quote(KEY,money(price),clock.now.minusSeconds(1),clock.now,null,null,null);
    }
    FuturesPositions.Request request(FuturesMarkPolicy.Side side){return new FuturesPositions.Request(UUID.randomUUID().toString(),KEY,side,10);}
    void cash(User user,String settled,String reserved){
        var summary=settlement.summary(user.getId());
        assertEquals(0,money(settled).compareTo(summary.settled()));
        assertEquals(0,money(reserved).compareTo(summary.reserved()));
    }
    int status(Runnable call){return assertThrows(ResponseStatusException.class,call::run).getStatusCode().value();}
    LocalFuturesSimulation.View open(FuturesPositions.Request request){
        var q=quote("100.00");var p=simulation.preview(owner.getEmail(),contract(),request,q);
        assertTrue(p.affordable());assertEquals(money("200.00"),p.margin());assertEquals(money("20.50"),p.fee());
        return simulation.open(owner.getEmail(),contract(),request,q,p.price(),p.total(),p.policy());
    }
    @Test void longOpeningReplayIsolationAndFullClose(){
        var request=request(FuturesMarkPolicy.Side.LONG);
        var p=open(request);assertEquals("OPEN",p.status());cash(owner,"779.50","200.00");cash(other,"1000.00","0.00");
        var q=quote("100.00");
        var again=simulation.open(owner.getEmail(),contract(),request,q,money("100.00"),money("220.50"),p.policy());
        assertEquals(p.id(),again.id());
        assertEquals(p.id(),simulation.positionByRequest(owner.getEmail(),request.requestId()).id());
        assertEquals(404,status(()->simulation.positionByRequest(other.getEmail(),request.requestId())));
        assertEquals(400,status(()->simulation.positionByRequest(owner.getEmail(),"invalid")));
        assertEquals(409,status(()->simulation.recover(owner.getEmail(),request,money("100.05"),money("220.50"),p.policy())));
        assertEquals(404,status(()->simulation.position(other.getEmail(),p.id())));
        assertTrue(simulation.history(other.getEmail(),0).positions().isEmpty());
        var exposure=settlement.futuresExposure(owner.getId(),owner.getEmail());
        assertTrue(exposure.reconciled());assertEquals(1,exposure.activeCount());assertEquals(money("200.00"),exposure.reservedMargin());
        clock.now=START.plusSeconds(120);
        var closed=simulation.close(owner.getEmail(),p.id(),quote("110.00"),money("110.00"));
        assertEquals("CLOSED",closed.status());assertEquals(money("58.95"),closed.postedNet());
        cash(owner,"1058.95","0.00");cash(other,"1000.00","0.00");
        assertEquals(closed.id(),simulation.close(owner.getEmail(),p.id(),null,money("110.00")).id());
        assertEquals(409,status(()->simulation.close(owner.getEmail(),p.id(),null,money("110.05"))));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_futures_positions WHERE user_id=?",Integer.class,owner.getId()));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_futures_closures WHERE user_id=?",Integer.class,owner.getId()));
        cash(owner,"1058.95","0.00");
        assertEquals("CLOSED",simulation.positionByRequest(owner.getEmail(),request.requestId()).status());
    }
    @Test void shortScenarioLossAndExpiryReleaseAreSequentialAndIdempotent(){
        var p=open(request(FuturesMarkPolicy.Side.SHORT));
        assertEquals(503,status(()->simulation.mark(owner.getEmail(),p.id(),DAY,money("110.00"))));
        clock.now=DAY.atTime(16,0).atZone(LocalFuturesSimulationPolicy.INDIA).toInstant();
        var mark=simulation.mark(owner.getEmail(),p.id(),DAY,money("110.00"));
        assertEquals("OPEN",mark.status());assertEquals(money("-100.00"),mark.postedVariation());
        assertEquals(EXPIRY,mark.nextMarkDate());cash(owner,"659.50","220.00");
        assertEquals(mark.id(),simulation.mark(owner.getEmail(),p.id(),DAY,money("110.00")).id());
        assertEquals(409,status(()->simulation.mark(owner.getEmail(),p.id(),DAY,money("111.00"))));
        clock.now=EXPIRY.atTime(16,0).atZone(LocalFuturesSimulationPolicy.INDIA).toInstant();
        var settled=simulation.mark(owner.getEmail(),p.id(),EXPIRY,money("90.00"));
        assertEquals("SETTLED",settled.status());assertEquals(money("100.00"),settled.postedVariation());
        assertEquals(money("59.05"),settled.postedNet());cash(owner,"1059.05","0.00");
        assertEquals(2,settled.marks().size());assertNull(settled.nextMarkDate());
        cash(other,"1000.00","0.00");
    }
    private <T> List<T> concurrent(java.util.concurrent.Callable<T> a,java.util.concurrent.Callable<T> b)throws Exception{
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        var barrier=new java.util.concurrent.CyclicBarrier(2);
        try{
            var first=pool.submit(()->{barrier.await(10,java.util.concurrent.TimeUnit.SECONDS);return a.call();});
            var second=pool.submit(()->{barrier.await(10,java.util.concurrent.TimeUnit.SECONDS);return b.call();});
            return List.of(first.get(30,java.util.concurrent.TimeUnit.SECONDS),second.get(30,java.util.concurrent.TimeUnit.SECONDS));
        }finally{pool.shutdownNow();assertTrue(pool.awaitTermination(30,java.util.concurrent.TimeUnit.SECONDS));}
    }
    @Test @Timeout(90) void simultaneousIdenticalConfirmationsAndClosuresPostOnlyOnce()throws Exception{
        var request=request(FuturesMarkPolicy.Side.LONG);var q=quote("100.00");
        var preview=simulation.preview(owner.getEmail(),contract(),request,q);
        java.util.concurrent.Callable<LocalFuturesSimulation.View> opening=()->simulation.open(owner.getEmail(),contract(),request,q,preview.price(),preview.total(),preview.policy());
        var opened=concurrent(opening,opening);
        assertEquals(opened.get(0).id(),opened.get(1).id());
        var id=opened.getFirst().id();cash(owner,"779.50","200.00");
        clock.now=START.plusSeconds(120);var exit=quote("110.00");
        java.util.concurrent.Callable<LocalFuturesSimulation.View> closing=()->simulation.close(owner.getEmail(),id,exit,money("110.00"));
        var closed=concurrent(closing,closing);
        assertEquals("CLOSED",closed.get(0).status());assertEquals(closed.get(0),closed.get(1));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_futures_positions WHERE user_id=?",Integer.class,owner.getId()));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_futures_closures WHERE user_id=?",Integer.class,owner.getId()));
        cash(owner,"1058.95","0.00");cash(other,"1000.00","0.00");
    }
    @Test void lotBatchIsAtomicReplayableAndSupportsClosingOneLot(){
        var request=new FuturesPositions.Request("batch-"+UUID.randomUUID(),KEY,FuturesMarkPolicy.Side.LONG,10);
        var q=quote("100.00");var preview=simulation.previewLots(owner.getEmail(),contract(),request,q);
        assertEquals(money("200.00"),preview.margin());assertEquals(money("40.50"),preview.fee());
        assertEquals(money("240.50"),preview.total());
        var batch=simulation.openLots(owner.getEmail(),contract(),request,q,preview.price(),preview.total(),preview.policy());
        assertEquals(2,batch.positions().size());assertEquals(10,batch.units());cash(owner,"759.50","200.00");
        var replay=simulation.openLots(owner.getEmail(),contract(),request,null,preview.price(),preview.total(),preview.policy());
        assertEquals(batch,replay);
        assertEquals(409,status(()->simulation.recoverLots(owner.getEmail(),request,preview.price(),money("220.50"),preview.policy())));
        assertEquals(404,status(()->simulation.lotBatch(other.getEmail(),request.requestId())));
        assertEquals(400,status(()->simulation.open(owner.getEmail(),contract(),request,q,preview.price(),preview.total(),preview.policy())));
        clock.now=START.plusSeconds(120);
        var closed=simulation.close(owner.getEmail(),batch.positions().getFirst().id(),quote("110.00"),money("110.00"));
        assertEquals("CLOSED",closed.status());assertEquals(money("9.47"),closed.postedNet());
        var recovered=simulation.lotBatch(owner.getEmail(),request.requestId());
        assertEquals("CLOSED",recovered.positions().getFirst().status());
        assertEquals("OPEN",recovered.positions().getLast().status());
        cash(owner,"889.22","100.00");cash(other,"1000.00","0.00");
    }
    @Test void insufficientBatchFundsCannotCreateAnyTranche(){
        var request=new FuturesPositions.Request("batch-"+UUID.randomUUID(),KEY,FuturesMarkPolicy.Side.SHORT,25);
        var q=quote("300.00");var preview=simulation.previewLots(owner.getEmail(),contract(),request,q);
        assertFalse(preview.affordable());
        assertEquals(400,status(()->simulation.openLots(owner.getEmail(),contract(),request,q,preview.price(),preview.total(),preview.policy())));
        assertTrue(simulation.history(owner.getEmail(),0).positions().isEmpty());cash(owner,"1000.00","0.00");
    }
    @Test void manualLimitIntentPersistsWithoutReservingAndFillsOnlyInsideLimit(){
        var request=new FuturesPositions.Request("limit-"+UUID.randomUUID(),KEY,FuturesMarkPolicy.Side.LONG,10);
        var limit=simulation.createLimit(owner.getEmail(),contract(),request,money("100.00"));
        assertEquals("PENDING",limit.status());cash(owner,"1000.00","0.00");
        assertEquals(limit,simulation.createLimit(owner.getEmail(),contract(),request,money("100.00")));
        assertEquals(409,status(()->simulation.createLimit(owner.getEmail(),contract(),request,money("101.00"))));
        assertEquals(404,status(()->simulation.limit(other.getEmail(),request.requestId())));
        assertEquals(503,status(()->simulation.previewLimit(owner.getEmail(),request.requestId(),contract(),quote("101.00"))));
        assertTrue(simulation.history(owner.getEmail(),0).positions().isEmpty());
        var q=quote("100.00");var preview=simulation.previewLimit(owner.getEmail(),request.requestId(),contract(),q);
        assertEquals(409,status(()->simulation.fillLimit(owner.getEmail(),request.requestId(),contract(),q,preview.price(),money("221.00"),preview.policy())));
        cash(owner,"1000.00","0.00");
        var fill=simulation.fillLimit(owner.getEmail(),request.requestId(),contract(),q,preview.price(),preview.total(),preview.policy());
        assertEquals("FILLED",fill.status());assertNotNull(fill.position());cash(owner,"779.50","200.00");
        assertEquals(fill,simulation.fillLimit(owner.getEmail(),request.requestId(),null,null,preview.price(),preview.total(),preview.policy()));
        assertEquals(409,status(()->simulation.cancelLimit(owner.getEmail(),request.requestId())));
        assertEquals(1,simulation.limits(owner.getEmail(),0).size());assertTrue(simulation.limits(other.getEmail(),0).isEmpty());
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_futures_positions WHERE user_id=?",Integer.class,owner.getId()));
    }
    @Test void shortLimitCancellationExpiryAndNoAutomaticFill(){
        var a=new FuturesPositions.Request("limit-"+UUID.randomUUID(),KEY,FuturesMarkPolicy.Side.SHORT,10);
        var b=new FuturesPositions.Request("limit-"+UUID.randomUUID(),KEY,FuturesMarkPolicy.Side.SHORT,10);
        simulation.createLimit(owner.getEmail(),contract(),a,money("100.00"));simulation.createLimit(owner.getEmail(),contract(),b,money("100.00"));
        assertEquals(503,status(()->simulation.previewLimit(owner.getEmail(),a.requestId(),contract(),quote("99.00"))));
        assertTrue(simulation.previewLimit(owner.getEmail(),a.requestId(),contract(),quote("101.00")).affordable());
        assertEquals("CANCELLED",simulation.cancelLimit(owner.getEmail(),a.requestId()).status());
        assertEquals("CANCELLED",simulation.cancelLimit(owner.getEmail(),a.requestId()).status());
        clock.now=DAY.atTime(15,30).atZone(LocalFuturesSimulationPolicy.INDIA).toInstant();
        assertEquals("EXPIRED",simulation.limit(owner.getEmail(),b.requestId()).status());
        assertEquals("EXPIRED",simulation.cancelLimit(owner.getEmail(),b.requestId()).status());
        assertEquals("EXPIRED",db.queryForObject("SELECT status FROM paper_local_futures_limits WHERE user_id=? AND request_id=?",String.class,owner.getId(),b.requestId()));
        assertTrue(simulation.history(owner.getEmail(),0).positions().isEmpty());cash(owner,"1000.00","0.00");
    }
    @Test @Timeout(90) void limitFillAndCancellationRaceCannotBothCommit()throws Exception{
        var r=new FuturesPositions.Request("limit-"+UUID.randomUUID(),KEY,FuturesMarkPolicy.Side.LONG,10);
        simulation.createLimit(owner.getEmail(),contract(),r,money("100.00"));var q=quote("100.00");
        var p=simulation.previewLimit(owner.getEmail(),r.requestId(),contract(),q);
        var results=concurrent(()->{
            try{return simulation.fillLimit(owner.getEmail(),r.requestId(),contract(),q,p.price(),p.total(),p.policy()).status();}
            catch(ResponseStatusException rejected){assertEquals(503,rejected.getStatusCode().value());return "REJECTED";}
        },()->{
            try{return simulation.cancelLimit(owner.getEmail(),r.requestId()).status();}
            catch(ResponseStatusException rejected){assertEquals(409,rejected.getStatusCode().value());return "REJECTED";}
        });
        assertTrue(results.contains("REJECTED"));var saved=simulation.limit(owner.getEmail(),r.requestId());
        if(saved.status().equals("FILLED")){assertEquals(List.of("FILLED","REJECTED"),results);cash(owner,"779.50","200.00");}
        else{assertEquals("CANCELLED",saved.status());assertEquals(List.of("REJECTED","CANCELLED"),results);cash(owner,"1000.00","0.00");}
        cash(other,"1000.00","0.00");
    }
    @Test void adminDeletionRemovesFilledAndPendingIntentsAtomicallyAndPreservesOtherOwner(){
        var filledRequest=new FuturesPositions.Request("limit-"+UUID.randomUUID(),KEY,FuturesMarkPolicy.Side.LONG,10);
        var pendingRequest=new FuturesPositions.Request("limit-"+UUID.randomUUID(),KEY,FuturesMarkPolicy.Side.SHORT,10);
        var otherRequest=new FuturesPositions.Request("limit-"+UUID.randomUUID(),KEY,FuturesMarkPolicy.Side.LONG,10);
        simulation.createLimit(owner.getEmail(),contract(),filledRequest,money("100.00"));
        simulation.createLimit(owner.getEmail(),contract(),pendingRequest,money("100.00"));
        simulation.createLimit(other.getEmail(),contract(),otherRequest,money("100.00"));
        var q=quote("100.00");var preview=simulation.previewLimit(owner.getEmail(),filledRequest.requestId(),contract(),q);
        simulation.fillLimit(owner.getEmail(),filledRequest.requestId(),contract(),q,preview.price(),preview.total(),preview.policy());
        var actor=account();actor.setRole("ADMIN");actor=users.saveAndFlush(actor);
        String actorEmail=actor.getEmail(),session=UUID.randomUUID().toString();
        Instant current=Instant.now();var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var request=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+owner.getId());
        request.setAttribute("sessionId",session);
        long uid=owner.getId();
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            admin.deleteUser(actorEmail,uid,owner.getEmail(),"synthetic rollback",request);
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_local_futures_limits WHERE user_id=?",Integer.class,uid));
            tx.setRollbackOnly();
        });
        assertTrue(users.existsById(uid));assertEquals("FILLED",simulation.limit(owner.getEmail(),filledRequest.requestId()).status());
        assertEquals("PENDING",simulation.limit(owner.getEmail(),pendingRequest.requestId()).status());cash(owner,"779.50","200.00");
        admin.deleteUser(actorEmail,uid,owner.getEmail(),"synthetic deletion",request);
        assertFalse(users.existsById(uid));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_local_futures_limits WHERE user_id=?",Integer.class,uid));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_positions WHERE user_id=?",Integer.class,uid));
        assertEquals("PENDING",simulation.limit(other.getEmail(),otherRequest.requestId()).status());cash(other,"1000.00","0.00");
    }
    @Test void invalidOrStaleInputsNeverReserveCash(){
        var request=request(FuturesMarkPolicy.Side.LONG);
        var stale=new PrivateFuturesDisplay.Quote(KEY,money("100.00"),clock.now.minusSeconds(61),clock.now,null,null,null);
        assertEquals(503,status(()->simulation.preview(owner.getEmail(),contract(),request,stale)));
        var stock=new PrivateFuturesCatalog.Contract(KEY,"NSE_EQ|INE000000001","STOCK FUT 18 DEC 26",EXPIRY,5,"5","UNVERIFIED");
        assertEquals(400,status(()->simulation.preview(owner.getEmail(),stock,request,quote("100.00"))));
        var tooLarge=new FuturesPositions.Request(UUID.randomUUID().toString(),KEY,FuturesMarkPolicy.Side.LONG,100);
        var preview=simulation.preview(owner.getEmail(),contract(),tooLarge,quote("100.00"));assertFalse(preview.affordable());
        assertEquals(400,status(()->simulation.open(owner.getEmail(),contract(),tooLarge,quote("100.00"),preview.price(),preview.total(),preview.policy())));
        assertTrue(simulation.history(owner.getEmail(),0).positions().isEmpty());
        cash(owner,"1000.00","0.00");
    }
}
