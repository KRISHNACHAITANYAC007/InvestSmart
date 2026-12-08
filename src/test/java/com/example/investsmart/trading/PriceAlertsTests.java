package com.example.investsmart.trading;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:price-alerts;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@ActiveProfiles("test") @Import(PriceAlertsTests.Config.class)
class PriceAlertsTests {
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00.123456789Z");
    static class Time {volatile Instant value=NOW;}
    @TestConfiguration static class Config {
        @Bean Time alertTime(){return new Time();}
        @Bean @Primary Clock alertClock(Time time){return new Clock(){public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return Clock.fixed(time.value,zone);}public Instant instant(){return time.value;}};}
        @Bean PriceAlerts priceAlerts(UserRepository users,StockRepository stocks,JdbcTemplate db,Clock clock){return new PriceAlerts(users,stocks,db,clock);}
    }
    @Autowired PriceAlerts alerts;@Autowired Time time;@Autowired UserRepository users;
    @Autowired StockRepository stocks;@Autowired JdbcTemplate db;
    User owner,other;Stock stock;
    User user(){
        var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(new BigDecimal("1000.00"));return users.saveAndFlush(u);
    }
    @BeforeEach void setup(){
        time.value=NOW;owner=user();other=user();
        stock=new Stock();stock.setSymbol("SYNTHETIC");stock.setInstrumentKey("NSE_EQ|SYNTHETIC");stock.setExchange("NSE");stock=stocks.saveAndFlush(stock);
    }
    @AfterEach void cleanup(){
        for(var u:List.of(owner,other)){
            db.update("DELETE FROM paper_price_alert_history WHERE user_id=?",u.getId());
            db.update("DELETE FROM paper_price_alerts WHERE user_id=?",u.getId());users.deleteById(u.getId());
        }
        stocks.deleteById(stock.getId());
    }
    PriceAlerts.View create(String email,String key){
        return alerts.create(email,key,stock.getId(),PriceAlertPolicy.Condition.AT_OR_ABOVE,new BigDecimal("100.00"),NOW.plusSeconds(600));
    }
    UUID id(PriceAlerts.View v){return v.snapshot().definition().id();}
    PriceAlertPolicy.Observation quote(String price,Instant at){return new PriceAlertPolicy.Observation(stock.getInstrumentKey(),new BigDecimal(price),at);}
    int count(String table,long uid){return db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,uid);}
    @Test void ownedCreationReplayAndCancelDoNotInitializeMoneyOrLeakHistory(){
        String key="price-alert-create-0001";
        var first=create(owner.getEmail(),key);var separate=create(other.getEmail(),key);
        assertNotEquals(id(first),id(separate));
        assertEquals(first,create(owner.getEmail(),key.toUpperCase(Locale.ROOT)));
        assertEquals(NOW.truncatedTo(ChronoUnit.MICROS),first.snapshot().definition().createdAt());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->alerts.create(owner.getEmail(),key,stock.getId(),PriceAlertPolicy.Condition.AT_OR_BELOW,new BigDecimal("100.00"),NOW.plusSeconds(600))).getStatusCode().value());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->alerts.inspect(other.getEmail(),id(first))).getStatusCode().value());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->alerts.cancel(other.getEmail(),id(first))).getStatusCode().value());
        assertEquals(List.of(first),alerts.list(owner.getEmail(),10,0));
        assertThrows(ResponseStatusException.class,()->alerts.list(owner.getEmail(),101,0));
        var cancelled=alerts.cancel(owner.getEmail(),id(first));assertEquals(PriceAlertTransition.State.CANCELLED,cancelled.snapshot().state());
        assertEquals(cancelled,alerts.cancel(owner.getEmail(),id(first)));assertEquals(cancelled,create(owner.getEmail(),key));
        assertTrue(alerts.history(owner.getEmail(),10,0).isEmpty());
        assertEquals(0,count("settlement_accounts",owner.getId()));assertEquals(0,count("settlement_journal",owner.getId()));
        assertEquals(new BigDecimal("1000.00"),users.findById(owner.getId()).orElseThrow().getVirtualBalance());
    }
    @Test void acceptsOnlyFreshMonotonicServerQuotesAndWritesOneOwnedHistory(){
        var initial=create(owner.getEmail(),"price-alert-trigger-001");UUID id=id(initial);long uid=owner.getId();
        assertEquals(initial,alerts.evaluate(uid,id,quote("100.00",NOW.minusSeconds(61))));
        assertEquals(initial,alerts.evaluate(uid,id,quote("100.00",NOW.plusNanos(1))));
        assertEquals(initial,alerts.evaluate(uid,id,new PriceAlertPolicy.Observation("NSE_EQ|OTHER",new BigDecimal("100"),NOW)));
        assertThrows(ResponseStatusException.class,()->alerts.evaluate(other.getId(),id,quote("100.00",NOW)));
        var noMatch=alerts.evaluate(uid,id,quote("90.00",NOW));assertEquals(1,noMatch.snapshot().revision());assertEquals(PriceAlertTransition.State.ACTIVE,noMatch.snapshot().state());
        assertEquals(noMatch,alerts.evaluate(uid,id,quote("100.00",NOW)));
        time.value=NOW.plusSeconds(1);
        var triggered=alerts.evaluate(uid,id,quote("100.00",time.value));
        assertEquals(PriceAlertTransition.State.TRIGGERED,triggered.snapshot().state());assertEquals(2,triggered.snapshot().revision());
        var history=alerts.history(owner.getEmail(),10,0);assertEquals(1,history.size());assertEquals(id,history.getFirst().alertId());
        assertEquals(new BigDecimal("100.00"),history.getFirst().price());assertEquals(2,history.getFirst().revision());
        assertEquals(triggered.snapshot().lastAccepted(),history.getFirst().observedAt());assertTrue(alerts.history(other.getEmail(),10,0).isEmpty());
        assertEquals(triggered,alerts.evaluate(uid,id,null));assertEquals(triggered,alerts.cancel(owner.getEmail(),id));
        assertEquals(history,alerts.history(owner.getEmail(),10,0));assertEquals(0,count("settlement_journal",uid));
    }
    @Test void contradictorySavedLifecycleFailsUnavailableAcrossRecoveryAndNotifications(){
        var initial=create(owner.getEmail(),"price-alert-evidence-001");UUID id=id(initial);long uid=owner.getId();
        var foreign=create(other.getEmail(),"price-alert-evidence-002");
        db.update("UPDATE paper_price_alerts SET revision=1 WHERE id=?",id.toString());
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->alerts.inspect(owner.getEmail(),id)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->alerts.cancel(owner.getEmail(),id)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->alerts.inspectRequest(owner.getEmail(),initial.requestId())).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->alerts.list(owner.getEmail(),10,0)).getStatusCode().value());
        }finally{db.update("UPDATE paper_price_alerts SET revision=0 WHERE id=?",id.toString());}
        time.value=NOW.plusSeconds(1);
        var triggered=alerts.evaluate(uid,id,quote("100.00",time.value));
        var notices=alerts.notifications(owner.getEmail(),10,0);
        db.update("UPDATE paper_price_alerts SET updated_at=? WHERE id=?",java.sql.Timestamp.from(NOW.plusSeconds(2)),id.toString());
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->alerts.notifications(owner.getEmail(),10,0)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->alerts.history(owner.getEmail(),10,0)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->alerts.evaluate(uid,id,null)).getStatusCode().value());
            assertEquals(foreign,alerts.inspect(other.getEmail(),id(foreign)));
        }finally{db.update("UPDATE paper_price_alerts SET updated_at=? WHERE id=?",java.sql.Timestamp.from(time.value.truncatedTo(ChronoUnit.MICROS)),id.toString());}
        assertEquals(triggered,alerts.inspect(owner.getEmail(),id));assertEquals(notices,alerts.notifications(owner.getEmail(),10,0));
        assertEquals(1,count("paper_price_alert_history",uid));assertEquals(0,count("settlement_journal",uid));
    }
    @Test void historyFailureRollsBackClaimAndRetryIsSafe(){
        var initial=create(owner.getEmail(),"price-alert-rollback-01");long uid=owner.getId();UUID id=id(initial);
        db.execute("ALTER TABLE paper_price_alert_history ADD CONSTRAINT synthetic_history_failure CHECK(quote_price<>100)");
        try{
            assertThrows(org.springframework.dao.DataAccessException.class,()->alerts.evaluate(uid,id,quote("100.00",NOW)));
            assertEquals(initial,alerts.inspect(owner.getEmail(),id));assertEquals(0,count("paper_price_alert_history",uid));
        }finally{db.execute("ALTER TABLE paper_price_alert_history DROP CONSTRAINT synthetic_history_failure");}
        assertEquals(PriceAlertTransition.State.TRIGGERED,alerts.evaluate(uid,id,quote("100.00",NOW)).snapshot().state());
        assertEquals(1,count("paper_price_alert_history",uid));
    }
    @Test void concurrentEvaluationsAndCancellationHaveOnlyOneTerminalOutcome() throws Exception{
        var initial=create(owner.getEmail(),"price-alert-race-00001");long uid=owner.getId();UUID id=id(initial);
        var pool=Executors.newFixedThreadPool(3);var start=new CountDownLatch(1);
        try{
            Callable<PriceAlerts.View> trigger=()->{assertTrue(start.await(10,TimeUnit.SECONDS));return alerts.evaluate(uid,id,quote("100.00",NOW));};
            var a=pool.submit(trigger);var b=pool.submit(trigger);var cancel=pool.submit(()->{assertTrue(start.await(10,TimeUnit.SECONDS));return alerts.cancel(owner.getEmail(),id);});
            start.countDown();var result=a.get(30,TimeUnit.SECONDS);assertEquals(result,b.get(30,TimeUnit.SECONDS));assertEquals(result,cancel.get(30,TimeUnit.SECONDS));
            assertEquals(1,result.snapshot().revision());
            if(result.snapshot().state()==PriceAlertTransition.State.TRIGGERED)assertEquals(1,count("paper_price_alert_history",uid));
            else{assertEquals(PriceAlertTransition.State.CANCELLED,result.snapshot().state());assertEquals(0,count("paper_price_alert_history",uid));}
        }finally{start.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
    }
    @Test void durableWorkerResumesCursorAndDeduplicatesQuotesAndHistory(){
        var first=create(owner.getEmail(),"price-alert-worker-0001");var second=create(other.getEmail(),"price-alert-worker-0002");
        time.value=NOW.plusSeconds(1);var calls=new java.util.concurrent.atomic.AtomicInteger();
        PriceAlertWorker.Sources source=(stockId,key)->{assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());calls.incrementAndGet();return quote("100.00",time.value);};
        var clock=new Clock(){public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return Clock.fixed(time.value,zone);}public Instant instant(){return time.value;}};
        var worker=new PriceAlertWorker(db,alerts,source,clock);
        var batch=worker.run(1,null);assertEquals(1,batch.selected());assertEquals(1,batch.triggered());assertNotNull(batch.next());
        var restarted=new PriceAlertWorker(db,alerts,source,clock);var rest=restarted.run(1,batch.next());assertEquals(1,rest.triggered());assertNull(rest.next());
        assertEquals(0,restarted.run(100,null).selected());assertEquals(2,calls.get());
        assertEquals(1,alerts.history(owner.getEmail(),10,0).size());assertEquals(1,alerts.history(other.getEmail(),10,0).size());
        assertEquals(PriceAlertTransition.State.TRIGGERED,alerts.inspect(owner.getEmail(),id(first)).snapshot().state());assertEquals(PriceAlertTransition.State.TRIGGERED,alerts.inspect(other.getEmail(),id(second)).snapshot().state());
        create(owner.getEmail(),"price-alert-worker-0003");create(other.getEmail(),"price-alert-worker-0004");
        assertEquals(2,restarted.run(100,null).triggered());assertEquals(3,calls.get());
        assertEquals(2,count("paper_price_alert_history",owner.getId()));assertEquals(2,count("paper_price_alert_history",other.getId()));
    }
    @Test void workerDoesNotCountConcurrentTerminalTransitionAsNewTrigger(){
        var initial=create(owner.getEmail(),"price-alert-worker-race01");
        time.value=NOW.plusSeconds(1);
        var clock=new Clock(){public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return Clock.fixed(time.value,zone);}public Instant instant(){return time.value;}};
        var observation=quote("100.00",time.value);
        var worker=new PriceAlertWorker(db,alerts,(stockId,key)->{
            var posted=alerts.evaluateOutcome(owner.getId(),id(initial),observation);
            assertFalse(posted.alreadyTerminal());
            assertEquals(PriceAlertTransition.State.TRIGGERED,posted.view().snapshot().state());
            return observation;
        },clock);
        var batch=worker.run(10,null);
        assertEquals(1,batch.selected());assertEquals(0,batch.triggered());assertEquals(1,batch.terminal());
        assertEquals(0,batch.failed());assertEquals(1,count("paper_price_alert_history",owner.getId()));
        assertEquals(0,worker.run(10,null).selected());
    }
    @Test void workerFailureLeavesActiveAndExpiryNeedsNoProvider(){
        var initial=create(owner.getEmail(),"price-alert-worker-fail01");var calls=new java.util.concurrent.atomic.AtomicInteger();
        var clock=new Clock(){public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return Clock.fixed(time.value,zone);}public Instant instant(){return time.value;}};
        var worker=new PriceAlertWorker(db,alerts,(id,key)->{calls.incrementAndGet();throw new IllegalStateException("synthetic provider failure");},clock);
        assertEquals(1,worker.run(10,null).failed());assertEquals(initial,alerts.inspect(owner.getEmail(),id(initial)));assertEquals(1,calls.get());
        time.value=NOW.plusSeconds(600);assertEquals(1,worker.run(10,null).expired());assertEquals(1,calls.get());
        assertEquals(0,count("paper_price_alert_history",owner.getId()));
    }
    @Test void expiryOnlySweepIsBoundedAndNeverCallsQuoteSource(){
        var first=create(owner.getEmail(),"price-alert-expiry-job01");
        var second=create(other.getEmail(),"price-alert-expiry-job02");
        var later=alerts.create(owner.getEmail(),"price-alert-expiry-job03",stock.getId(),PriceAlertPolicy.Condition.AT_OR_ABOVE,new BigDecimal("100.00"),NOW.plusSeconds(1200));
        var calls=new java.util.concurrent.atomic.AtomicInteger();
        var clock=new Clock(){public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return Clock.fixed(time.value,zone);}public Instant instant(){return time.value;}};
        var worker=new PriceAlertWorker(db,alerts,(id,key)->{calls.incrementAndGet();return quote("100.00",time.value);},clock);
        assertEquals(0,worker.runExpired(1,null).selected());
        time.value=NOW.plusSeconds(600);
        var batch=worker.runExpired(1,null);assertEquals(1,batch.expired());assertNotNull(batch.next());
        var resumed=new PriceAlertWorker(db,alerts,(id,key)->{calls.incrementAndGet();return quote("100.00",time.value);},clock);
        var remaining=resumed.runExpired(1,batch.next());assertEquals(1,remaining.expired());assertNull(remaining.next());
        assertEquals(0,resumed.runExpired(100,null).selected());
        assertEquals(PriceAlertTransition.State.EXPIRED,alerts.inspect(owner.getEmail(),id(first)).snapshot().state());
        assertEquals(PriceAlertTransition.State.EXPIRED,alerts.inspect(other.getEmail(),id(second)).snapshot().state());
        assertEquals(later,alerts.inspect(owner.getEmail(),id(later)));
        new PriceAlertExpiryJobs(resumed).run();assertEquals(later,alerts.inspect(owner.getEmail(),id(later)));
        time.value=NOW.plusSeconds(1200);new PriceAlertExpiryJobs(resumed).run();
        assertEquals(PriceAlertTransition.State.EXPIRED,alerts.inspect(owner.getEmail(),id(later)).snapshot().state());
        assertEquals(0,calls.get());assertTrue(alerts.history(owner.getEmail(),10,0).isEmpty());assertTrue(alerts.history(other.getEmail(),10,0).isEmpty());
        assertEquals(0,count("settlement_journal",owner.getId()));
    }
    @Test void suspendedAccountsCannotTriggerButExpiryStillWorks(){
        var initial=create(owner.getEmail(),"price-alert-expire-0001");UUID id=id(initial);long uid=owner.getId();
        owner.setAccountStatus("SUSPENDED");users.saveAndFlush(owner);
        assertEquals(initial,alerts.evaluate(uid,id,quote("100.00",NOW)));
        time.value=NOW.plusSeconds(600);
        assertEquals(PriceAlertTransition.State.EXPIRED,alerts.evaluate(uid,id,null).snapshot().state());
        assertEquals(0,count("paper_price_alert_history",uid));assertEquals(0,count("settlement_journal",uid));
    }
}
