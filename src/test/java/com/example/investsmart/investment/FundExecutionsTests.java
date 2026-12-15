package com.example.investsmart.investment;

import com.example.investsmart.entity.User;
import com.example.investsmart.security.SecurityAccounts;
import jakarta.servlet.http.Cookie;
import org.springframework.boot.webmvc.test.autoconfigure.*;
import org.springframework.mock.web.*;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:fund-executions;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE","investsmart.paper.funds.api-enabled=true"})
@AutoConfigureMockMvc(print=MockMvcPrint.NONE)
@ActiveProfiles("test") @Import(FundExecutionsTests.Config.class)
class FundExecutionsTests {
    static final LocalDate NAV=LocalDate.of(2026,12,7),SETTLED=NAV.plusDays(2);
    static final Instant POSTED=Instant.parse("2026-12-09T05:00:00Z");
    static BigDecimal n(String v){return new BigDecimal(v);}
    static class ReviewSource implements FundExecutions.Source {
        volatile FundExecutions.Reviewed value;
        public Optional<FundExecutions.Reviewed> current(long owner,FundExecutions.Request request,Instant now){return Optional.ofNullable(value);}
    }
    static class SipSource implements SipSchedules.Source {
        volatile SipSchedules.Review value;
        public Optional<SipSchedules.Review> current(SipSchedules.Schedule schedule,Instant now){return Optional.ofNullable(value);}
    }
    @TestConfiguration static class Config {
        @Bean SipSource sipSource(){return new SipSource();}
        @Bean SipSchedules sipSchedules(UserRepository users,JdbcTemplate db,FundExecutions funds,Clock c,SipSource source,PlatformTransactionManager tx){
            return new SipSchedules(users,db,funds,c,source,tx);
        }
        @Bean ReviewSource fundReviewSource(){return new ReviewSource();}
        @Bean @Primary Clock fundClock(){return Clock.fixed(POSTED,ZoneOffset.UTC);}
        @Bean FundExecutions fundExecutions(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock c,ReviewSource source){
            return new FundExecutions(users,db,a,s,c,source);
        }
    }
    @Autowired MockMvc mvc;@Autowired SecurityAccounts security;
    @Autowired UserRepository users;@Autowired JdbcTemplate db;@Autowired SettlementAccounting accounting;
    @Autowired SettlementStatus settlement;@Autowired PlatformTransactionManager transactions;
    @Autowired FundExecutions funds;@Autowired ReviewSource source;
    @Autowired SipSchedules sip;@Autowired SipSource sipSource;
    User owner,other;
    User user(){
        var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(n("1000.00"));
        u=users.saveAndFlush(u);long uid=u.getId();
        new TransactionTemplate(transactions).executeWithoutResult(t->accounting.prepare(users.findByIdForUpdate(uid).orElseThrow()));
        return u;
    }
    @BeforeEach void setup(){source.value=null;owner=user();other=user();}
    @AfterEach void cleanup(){
        source.value=null;sipSource.value=null;for(var u:List.of(owner,other)){
            db.update("DELETE FROM paper_sip_occurrences WHERE user_id=?",u.getId());db.update("DELETE FROM paper_sip_schedules WHERE user_id=?",u.getId());
            db.update("DELETE FROM paper_fund_executions WHERE user_id=?",u.getId());
            db.update("DELETE FROM trusted_device_locks WHERE session_id IN (SELECT id FROM auth_sessions WHERE user_id=?)",u.getId());
            db.update("DELETE FROM auth_sessions WHERE user_id=?",u.getId());db.update("DELETE FROM security_events WHERE user_id=?",u.getId());
            SettlementTestCleanup.account(db,u.getId());users.deleteById(u.getId());
        }
    }
    FundExecutions.Request buy(String id,String amount){return new FundExecutions.Request(id,"synthetic-1",FundExecutionPolicy.Action.PURCHASE,n(amount));}
    FundExecutions.Request sell(String id,String amount){return new FundExecutions.Request(id,"synthetic-1",FundExecutionPolicy.Action.REDEMPTION,n(amount));}
    void review(User u,FundExecutions.Request request,String execution,String units,String gross,String fee){
        var e=new FundExecutionPolicy.Evidence(request.action(),request.scheme(),new FundPurchasePolicy.Nav(request.scheme(),NAV,n("12.345678"),3),
            true,"nav","terms","execution",n(units),RoundingMode.HALF_UP,n(gross),n(fee),SETTLED,POSTED.minusSeconds(86400),POSTED,true);
        source.value=new FundExecutions.Reviewed(u.getId(),request,execution,NAV,SETTLED,e);
    }
    long count(User u){return db.queryForObject("SELECT COUNT(*) FROM paper_fund_executions WHERE user_id=?",Long.class,u.getId());}
    void cash(User u,String value){assertEquals(n(value),settlement.summary(u.getId()).settled());}
    @Test void purchaseRedemptionOwnerReplayAndDuplicateExecution(){
        var buy=buy("fund-purchase-0001","100.00");review(owner,buy,"posted-buy","8.019","99.00","1.00");
        var p=funds.apply(owner.getEmail(),buy);cash(owner,"900.00");assertEquals(n("8.019000"),funds.holding(owner.getEmail(),buy.scheme()));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->funds.inspect(other.getEmail(),p.id())).getStatusCode().value());
        assertEquals(n("0.000000"),funds.holding(other.getEmail(),buy.scheme()));cash(other,"1000.00");
        String event="SPEND:PAYMENT:FUND:"+p.id()+":FULL";
        var fingerprint=db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,owner.getId(),event);
        db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?","0".repeat(64),owner.getId(),event);
        assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.inspect(owner.getEmail(),p.id())).getStatusCode().value());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),buy)).getStatusCode().value());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.holding(owner.getEmail(),buy.scheme())).getStatusCode().value());
        db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",fingerprint,owner.getId(),event);
        db.update("UPDATE paper_fund_executions SET nav_price=13 WHERE id=?",p.id());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.holding(owner.getEmail(),buy.scheme())).getStatusCode().value());
        db.update("UPDATE paper_fund_executions SET nav_price=12.345678 WHERE id=?",p.id());
        source.value=null;assertEquals(p,funds.apply(owner.getEmail(),buy));assertEquals(1,count(owner));cash(owner,"900.00");
        assertEquals(409,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),buy(buy.requestId(),"101.00"))).getStatusCode().value());
        var duplicate=buy("fund-purchase-0002","100.00");review(owner,duplicate,"posted-buy","8.019","99.00","1.00");
        assertEquals(409,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),duplicate)).getStatusCode().value());
        var sell=sell("fund-redemption-001","1.001");review(owner,sell,"posted-sell","1.001","12.36","0.36");
        var r=funds.apply(owner.getEmail(),sell);assertEquals(n("12.00"),r.cash());cash(owner,"912.00");
        assertEquals(n("7.018000"),funds.holding(owner.getEmail(),buy.scheme()));
        source.value=null;assertEquals(r,funds.apply(owner.getEmail(),sell));assertEquals(2,count(owner));cash(owner,"912.00");
    }
    @Test void savedPurchaseRequiresExactClosedSettledAllocation(){
        var buy=buy("fund-allocation-buy-01","100.00");review(owner,buy,"allocation-buy","8.019","99.00","1.00");
        var p=funds.apply(owner.getEmail(),buy);source.value=null;
        String ref="FUND:"+p.id();long uid=owner.getId();
        String where=" WHERE user_id=? AND reference_kind='PAYMENT' AND reference_id=?";
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_allocations"+where,Integer.class,uid,ref));
        Runnable rejected=()->{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.inspect(owner.getEmail(),p.id())).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),buy)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.holding(owner.getEmail(),buy.scheme())).getStatusCode().value());
        };
        db.update("UPDATE settlement_allocations SET amount=99.00"+where,uid,ref);
        try{rejected.run();}
        finally{db.update("UPDATE settlement_allocations SET amount=100.00"+where,uid,ref);}
        db.update("UPDATE settlement_allocations SET status='RESERVED'"+where,uid,ref);
        try{rejected.run();}
        finally{db.update("UPDATE settlement_allocations SET status='CLOSED'"+where,uid,ref);}
        db.update("UPDATE settlement_allocations SET source_key='OPENING_SETTLED'"+where,uid,ref);
        try{rejected.run();}
        finally{db.update("UPDATE settlement_allocations SET source_key='SETTLED'"+where,uid,ref);}
        String hidden="FUND:synthetic-missing-"+p.id();
        db.update("UPDATE settlement_allocations SET reference_id=?"+where,hidden,uid,ref);
        try{rejected.run();}
        finally{db.update("UPDATE settlement_allocations SET reference_id=?"+where,ref,uid,hidden);}
        assertEquals(p,funds.apply(owner.getEmail(),buy));assertEquals(1,count(owner));
        assertEquals(n("8.019000"),funds.holding(owner.getEmail(),buy.scheme()));
        cash(owner,"900.00");cash(other,"1000.00");
    }
    @Test void orphanFundAllocationBlocksDifferentSchemeButNotOtherOwner(){
        var buy=buy("fund-orphan-buy-001","100.00");review(owner,buy,"orphan-buy","8.019","99.00","1.00");
        var p=funds.apply(owner.getEmail(),buy);source.value=null;
        long uid=owner.getId();String ref="FUND:"+p.id(),hidden="FUND:synthetic-orphan-"+p.id();
        String where=" WHERE user_id=? AND reference_kind='PAYMENT' AND reference_id=?";
        assertEquals(n("0.000000"),funds.holding(owner.getEmail(),"synthetic-2"));
        assertEquals(1,db.update("UPDATE settlement_allocations SET reference_id=?"+where,hidden,uid,ref));
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.holding(owner.getEmail(),"synthetic-2")).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.history(owner.getEmail(),"synthetic-2",0,10)).getStatusCode().value());
            assertEquals(n("0.000000"),funds.holding(other.getEmail(),"synthetic-2"));
        }finally{db.update("UPDATE settlement_allocations SET reference_id=?"+where,ref,uid,hidden);}
        assertEquals(n("0.000000"),funds.holding(owner.getEmail(),"synthetic-2"));
        assertEquals(p,funds.apply(owner.getEmail(),buy));assertEquals(1,count(owner));
        cash(owner,"900.00");cash(other,"1000.00");
    }
    @Test void boundedSavedHistoryIsOwnedReconciledAndSourceIndependent(){
        var buy=buy("fund-history-buy-01","100.00");review(owner,buy,"history-buy","8.019","99.00","1.00");
        var p=funds.apply(owner.getEmail(),buy);
        var sell=sell("fund-history-sell-01","1.001");review(owner,sell,"history-sell","1.001","12.36","0.36");
        var r=funds.apply(owner.getEmail(),sell);source.value=null;
        var first=funds.history(owner.getEmail(),buy.scheme(),0,1);
        var second=funds.history(owner.getEmail(),buy.scheme(),1,1);
        assertTrue(first.hasMore());assertFalse(second.hasMore());
        assertEquals(Set.of(p.id(),r.id()),Set.of(first.executions().getFirst().id(),second.executions().getFirst().id()));
        assertTrue(funds.history(other.getEmail(),buy.scheme(),0,1).executions().isEmpty());
        assertEquals(400,assertThrows(ResponseStatusException.class,()->funds.history(owner.getEmail(),buy.scheme(),0,51)).getStatusCode().value());
        String key="SPEND:PAYMENT:FUND:"+p.id()+":FULL";
        var fingerprint=db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,owner.getId(),key);
        db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?","0".repeat(64),owner.getId(),key);
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.history(owner.getEmail(),buy.scheme(),0,1)).getStatusCode().value());}
        finally{db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",fingerprint,owner.getId(),key);}
        cash(owner,"912.00");assertEquals(2,count(owner));
    }
    @Test void missingForeignEvidenceAndExcessRedemptionCannotMutate(){
        var buy=buy("fund-purchase-0003","100.00");
        assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),buy)).getStatusCode().value());
        review(other,buy,"foreign-buy","8.019","99.00","1.00");
        assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),buy)).getStatusCode().value());
        var sell=sell("fund-redemption-002","1.001");review(owner,sell,"unowned-sell","1.001","12.36","0.36");
        assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),sell)).getStatusCode().value());
        assertEquals(0,count(owner));assertEquals(0,count(other));cash(owner,"1000.00");cash(other,"1000.00");
    }
    @Test void rollbackAndConcurrentDuplicateAreAtomic()throws Exception{
        var buy=buy("fund-purchase-0004","100.00");review(owner,buy,"atomic-buy","8.019","99.00","1.00");
        db.execute("ALTER TABLE paper_fund_executions ADD CONSTRAINT synthetic_fund_failure CHECK(execution_id<>'atomic-buy')");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->funds.apply(owner.getEmail(),buy));}
        finally{db.execute("ALTER TABLE paper_fund_executions DROP CONSTRAINT synthetic_fund_failure");}
        assertEquals(0,count(owner));cash(owner,"1000.00");assertEquals(n("0.000000"),funds.holding(owner.getEmail(),buy.scheme()));
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{
            Callable<FundExecutions.Posted> call=()->{assertTrue(start.await(10,TimeUnit.SECONDS));return funds.apply(owner.getEmail(),buy);};
            var a=pool.submit(call);var b=pool.submit(call);start.countDown();
            assertEquals(a.get(30,TimeUnit.SECONDS),b.get(30,TimeUnit.SECONDS));
            assertEquals(1,count(owner));cash(owner,"900.00");
            assertEquals(n("8.019000"),funds.holding(owner.getEmail(),buy.scheme()));
        }finally{start.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
        var sell=sell("fund-redemption-003","1.001");review(owner,sell,"atomic-sell","1.001","12.36","0.36");
        new TransactionTemplate(transactions).executeWithoutResult(tx->{funds.apply(owner.getEmail(),sell);tx.setRollbackOnly();});
        assertEquals(1,count(owner));cash(owner,"900.00");assertEquals(n("8.019000"),funds.holding(owner.getEmail(),buy.scheme()));
    }
    @Test void sipOccurrenceRetriesAndPostsOnceWithReviewedDates()throws Exception{
        var id=UUID.randomUUID();var p=sip.create(owner.getEmail(),id,"synthetic-1",n("100.00"),SETTLED);
        assertEquals(p,sip.create(owner.getEmail(),id,"synthetic-1",n("100.00"),SETTLED));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->sip.inspect(other.getEmail(),id)).getStatusCode().value());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->sip.prepare(owner.getEmail(),id,0,SETTLED)).getStatusCode().value());
        sipSource.value=new SipSchedules.Review(owner.getId(),id,0,p.scheme(),p.amount(),SETTLED,SETTLED,SETTLED.plusDays(30),"reviewed-schedule");
        var pending=sip.prepare(owner.getEmail(),id,0,SETTLED);assertEquals("PENDING",pending.status());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->sip.execute(owner.getEmail(),id,SETTLED)).getStatusCode().value());
        assertEquals(503,sip.inspectOccurrence(owner.getEmail(),id,SETTLED).lastFailure());cash(owner,"1000.00");
        var request=new FundExecutions.Request(pending.requestId(),pending.scheme(),FundExecutionPolicy.Action.PURCHASE,pending.amount());
        assertEquals(400,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),request)).getStatusCode().value());
        var e=new FundExecutionPolicy.Evidence(request.action(),request.scheme(),new FundPurchasePolicy.Nav(request.scheme(),SETTLED,n("12.345678"),3),
            true,"nav","terms","execution",n("8.019"),RoundingMode.HALF_UP,n("99.00"),n("1.00"),SETTLED,POSTED.minusSeconds(60),POSTED,true);
        source.value=new FundExecutions.Reviewed(owner.getId(),request,"sip-posted",SETTLED,SETTLED,e);
        var pool=Executors.newFixedThreadPool(2);
        try{
            var a=pool.submit(()->sip.execute(owner.getEmail(),id,SETTLED));var b=pool.submit(()->sip.execute(owner.getEmail(),id,SETTLED));
            var posted=a.get(30,TimeUnit.SECONDS);assertEquals(posted,b.get(30,TimeUnit.SECONDS));assertEquals("POSTED",posted.status());assertNull(posted.lastFailure());
            assertEquals(1,count(owner));cash(owner,"900.00");assertEquals(SETTLED.plusDays(30),sip.inspect(owner.getEmail(),id).nextDue());
            source.value=null;sipSource.value=null;assertEquals(posted,sip.execute(owner.getEmail(),id,SETTLED));
        }finally{pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
    }
    @Test void savedCashRejectsChargeReservationWithWrongFundingPolicy(){
        long uid=owner.getId();
        new TransactionTemplate(transactions).executeWithoutResult(t->
            accounting.fee(users.findByIdForUpdate(uid).orElseThrow(),"cash-policy-guard",n("50.00")));
        cash(owner,"950.00");
        String reference=UUID.nameUUIDFromBytes("CHARGE:cash-policy-guard".getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
        String key="CHARGE_RESERVE:"+reference;
        String correct=SettlementFunds.journalFingerprint("RESERVE",n("50.00"),"CHARGE",reference,"true");
        String wrong=SettlementFunds.journalFingerprint("RESERVE",n("50.00"),"CHARGE",reference,"false");
        assertEquals(correct,db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,uid,key));
        assertTrue(SavedCashConservation.reconciles(db,uid,n("950.00")));
        assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,uid).status());
        assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",wrong,uid,key));
        try{
            assertFalse(SavedCashConservation.reconciles(db,uid,n("950.00")));
            assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status());
            assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,other.getId()).status());
            cash(owner,"950.00");cash(other,"1000.00");
        }finally{db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",correct,uid,key);}
        assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,uid).status());
    }
    @Test void sipSavedProgressRejectsDivergentNextDueAndAmount(){
        var id=UUID.randomUUID();var p=sip.create(owner.getEmail(),id,"synthetic-1",n("100.00"),SETTLED);
        LocalDate next=SETTLED.plusDays(30);
        sipSource.value=new SipSchedules.Review(owner.getId(),id,0,p.scheme(),p.amount(),SETTLED,SETTLED,next,"reviewed-schedule");
        var pending=sip.prepare(owner.getEmail(),id,0,SETTLED);
        var request=new FundExecutions.Request(pending.requestId(),pending.scheme(),FundExecutionPolicy.Action.PURCHASE,pending.amount());
        var e=new FundExecutionPolicy.Evidence(request.action(),request.scheme(),new FundPurchasePolicy.Nav(request.scheme(),SETTLED,n("12.345678"),3),
            true,"nav","terms","execution",n("8.019"),RoundingMode.HALF_UP,n("99.00"),n("1.00"),SETTLED,POSTED.minusSeconds(60),POSTED,true);
        source.value=new FundExecutions.Reviewed(owner.getId(),request,"sip-progress-posted",SETTLED,SETTLED,e);
        var posted=sip.execute(owner.getEmail(),id,SETTLED);source.value=null;sipSource.value=null;
        assertEquals(next,sip.inspect(owner.getEmail(),id).nextDue());
        assertEquals(1,db.update("UPDATE paper_sip_schedules SET next_due=? WHERE user_id=? AND id=?",next.plusDays(1),owner.getId(),id.toString()));
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->sip.inspect(owner.getEmail(),id)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->sip.inspectOccurrence(owner.getEmail(),id,SETTLED)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->sip.execute(owner.getEmail(),id,SETTLED)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->sip.prepare(owner.getEmail(),id,0,SETTLED)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->sip.revise(owner.getEmail(),id,0,n("200.00"),next.plusDays(2))).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->sip.cancel(owner.getEmail(),id,0)).getStatusCode().value());
            assertEquals(404,assertThrows(ResponseStatusException.class,()->sip.inspect(other.getEmail(),id)).getStatusCode().value());
        }finally{db.update("UPDATE paper_sip_schedules SET next_due=? WHERE user_id=? AND id=?",next,owner.getId(),id.toString());}
        assertEquals(1,db.update("UPDATE paper_sip_schedules SET amount=101 WHERE user_id=? AND id=?",owner.getId(),id.toString()));
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->sip.inspectOccurrence(owner.getEmail(),id,SETTLED)).getStatusCode().value());}
        finally{db.update("UPDATE paper_sip_schedules SET amount=100 WHERE user_id=? AND id=?",owner.getId(),id.toString());}
        assertEquals(posted,sip.execute(owner.getEmail(),id,SETTLED));assertEquals(1,count(owner));cash(owner,"900.00");cash(other,"1000.00");
    }
    @Test void sipManagementListsOnlyOwnedSchedulesIncludingInactiveAndPreservesCash(){
        UUID a=UUID.fromString("00000000-0000-0000-0000-000000000011"),b=UUID.fromString("00000000-0000-0000-0000-000000000012");
        sip.create(owner.getEmail(),a,"synthetic-1",n("100.00"),SETTLED);
        sip.create(owner.getEmail(),b,"synthetic-1",n("50.00"),SETTLED.plusDays(1));
        sip.create(other.getEmail(),UUID.randomUUID(),"synthetic-1",n("99.00"),SETTLED);
        sip.cancel(owner.getEmail(),a,0);
        var first=sip.list(owner.getEmail(),null,1);assertEquals(a,first.nextCursor());
        assertFalse(first.schedules().getFirst().active());
        var second=sip.list(owner.getEmail(),first.nextCursor(),1);assertNull(second.nextCursor());
        assertEquals(b,second.schedules().getFirst().id());assertEquals(1,sip.list(other.getEmail(),null,50).schedules().size());
        assertEquals(400,assertThrows(ResponseStatusException.class,()->sip.list(owner.getEmail(),null,51)).getStatusCode().value());
        cash(owner,"1000.00");cash(other,"1000.00");assertEquals(0,count(owner));
    }
    @Test void sipManagementParserRequiresExactStringFieldsAndRejectsAuthority(){
        assertEquals(n("100.25"),SipScheduleController.amount("100.25"));
        assertEquals(Long.MAX_VALUE,SipScheduleController.revision("9223372036854775807"));
        for(String value:List.of("1e2","0","-1","1.001","01","100000000000000000"))
            assertEquals(400,assertThrows(ResponseStatusException.class,()->SipScheduleController.amount(value)).getStatusCode().value());
        assertThrows(ResponseStatusException.class,()->SipScheduleController.revision("9223372036854775808"));
        assertThrows(ResponseStatusException.class,()->SipScheduleController.date("2026-02-30"));
        assertThrows(ResponseStatusException.class,()->SipScheduleController.input("{\"revision\":\"0\",\"owner\":\"1\"}",Set.of("revision")));
        assertThrows(ResponseStatusException.class,()->SipScheduleController.input("{\"revision\":\"0\",\"revision\":\"1\"}",Set.of("revision")));
        assertThrows(ResponseStatusException.class,()->SipScheduleController.input("{\"revision\":0}",Set.of("revision")));
    }
    @Test void sipRevisionCancelsPendingAndPreventsDuplicateDate(){
        var id=UUID.randomUUID();var p=sip.create(owner.getEmail(),id,"synthetic-1",n("100.00"),SETTLED);
        sipSource.value=new SipSchedules.Review(owner.getId(),id,0,p.scheme(),p.amount(),SETTLED,SETTLED,SETTLED.plusDays(30),"reviewed-schedule");
        sip.prepare(owner.getEmail(),id,0,SETTLED);
        assertEquals(409,assertThrows(ResponseStatusException.class,()->sip.revise(owner.getEmail(),id,0,n("200.00"),SETTLED)).getStatusCode().value());
        var revised=sip.revise(owner.getEmail(),id,0,n("200.00"),SETTLED.plusDays(1));assertEquals(1,revised.revision());
        assertEquals("CANCELLED",sip.inspectOccurrence(owner.getEmail(),id,SETTLED).status());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->sip.execute(owner.getEmail(),id,SETTLED)).getStatusCode().value());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->sip.cancel(owner.getEmail(),id,0)).getStatusCode().value());
        assertFalse(sip.cancel(owner.getEmail(),id,1).active());cash(owner,"1000.00");assertEquals(0,count(owner));
    }

    @Test void boundedRecoveryPagesOnlyOwnedDueSchedulesAndReplaysSafely(){
        var a=UUID.fromString("00000000-0000-0000-0000-000000000001");
        var b=UUID.fromString("00000000-0000-0000-0000-000000000002");
        var future=UUID.fromString("00000000-0000-0000-0000-000000000003");
        var foreign=UUID.fromString("00000000-0000-0000-0000-000000000004");
        var first=sip.create(owner.getEmail(),a,"synthetic-1",n("100.00"),SETTLED);
        sip.create(owner.getEmail(),b,"synthetic-1",n("100.00"),SETTLED);
        sip.create(owner.getEmail(),future,"synthetic-1",n("100.00"),SETTLED.plusDays(1));
        sip.create(other.getEmail(),foreign,"synthetic-1",n("100.00"),SETTLED);
        var worker=new SipRecoveryWorker(sip);
        sipSource.value=null;source.value=null;
        assertEquals(400,assertThrows(ResponseStatusException.class,()->worker.recover(owner.getEmail(),null,51)).getStatusCode().value());
        var page=worker.recover(owner.getEmail(),null,1);
        assertEquals(a,page.nextCursor());assertEquals(a,page.outcomes().getFirst().scheduleId());assertEquals(503,page.outcomes().getFirst().failure());
        var last=worker.recover(owner.getEmail(),page.nextCursor(),1);
        assertNull(last.nextCursor());assertEquals(b,last.outcomes().getFirst().scheduleId());
        sipSource.value=new SipSchedules.Review(owner.getId(),a,0,first.scheme(),first.amount(),SETTLED,SETTLED,SETTLED.plusDays(30),"review");
        var pending=sip.prepare(owner.getEmail(),a,0,SETTLED);
        var request=new FundExecutions.Request(pending.requestId(),pending.scheme(),FundExecutionPolicy.Action.PURCHASE,pending.amount());
        var e=new FundExecutionPolicy.Evidence(request.action(),request.scheme(),new FundPurchasePolicy.Nav(request.scheme(),SETTLED,n("12.345678"),3),
            true,"nav","terms","execution",n("8.019"),RoundingMode.HALF_UP,n("99.00"),n("1.00"),SETTLED,POSTED.minusSeconds(60),POSTED,true);
        source.value=new FundExecutions.Reviewed(owner.getId(),request,"sip-worker-posted",SETTLED,SETTLED,e);
        var result=worker.recover(owner.getEmail(),null,1);assertEquals("POSTED",result.outcomes().getFirst().status());assertEquals(a,result.nextCursor());
        assertEquals(1,count(owner));cash(owner,"900.00");cash(other,"1000.00");
        assertEquals(b,worker.recover(owner.getEmail(),null,1).outcomes().getFirst().scheduleId());
        assertEquals(1,count(owner));assertEquals(0,count(other));
    }

    private Cookie fundCookie(User user){return new Cookie(SecurityAccounts.COOKIE,security.issue(user,new MockHttpServletRequest(),new MockHttpServletResponse()));}
    private String fundBody(String key,String action,String amount){return "{\"requestId\":\""+key+"\",\"scheme\":\"synthetic-1\",\"action\":\""+action+"\",\"amount\":\""+amount+"\"}";}
    @Test void reviewedFundHttpBoundarySupportsExactPurchaseRedemptionAndSavedReplay()throws Exception{
        String root="/investments/fund-executions",key="fund-http-purchase-01",body=fundBody(key,"PURCHASE","100.00");
        var a=fundCookie(owner);var b=fundCookie(other);
        mvc.perform(get(root+"/requests/"+key)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(root).cookie(a).contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(post(root).cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isServiceUnavailable());
        cash(owner,"1000.00");assertEquals(0,count(owner));
        review(owner,buy(key,"100.00"),"http-posted-buy","8.019","99.00","1.00");
        mvc.perform(post(root).cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk())
            .andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.units").value("8.019000")).andExpect(jsonPath("$.cash").value("100.00")).andExpect(jsonPath("$.owner").doesNotExist());
        source.value=null;
        mvc.perform(get(root+"/requests/"+key).cookie(a)).andExpect(status().isOk()).andExpect(jsonPath("$.requestId").value(key));
        mvc.perform(get(root+"/requests/"+key).cookie(b)).andExpect(status().isNotFound());
        mvc.perform(post(root).cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk());
        mvc.perform(post(root).cookie(a).with(csrf().asHeader()).contentType("application/json").content(fundBody(key,"PURCHASE","101.00"))).andExpect(status().isConflict());
        cash(owner,"900.00");assertEquals(1,count(owner));
        String sellKey="fund-http-redemption-01";
        review(owner,sell(sellKey,"1.000"),"http-posted-sell","1.000","12.35","0.35");
        mvc.perform(post(root).cookie(a).with(csrf().asHeader()).contentType("application/json").content(fundBody(sellKey,"REDEMPTION","1.000"))).andExpect(status().isOk())
            .andExpect(jsonPath("$.requested").value("1.000000")).andExpect(jsonPath("$.cash").value("12.00"));
        cash(owner,"912.00");cash(other,"1000.00");assertEquals(2,count(owner));assertEquals(0,count(other));
        mvc.perform(get(root+"?scheme=synthetic-1&limit=1").cookie(a)).andExpect(status().isOk())
            .andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.executions.length()").value(1)).andExpect(jsonPath("$.hasMore").value(true));
        mvc.perform(get(root+"?scheme=synthetic-1&limit=1&offset=1").cookie(a)).andExpect(status().isOk())
            .andExpect(jsonPath("$.executions.length()").value(1)).andExpect(jsonPath("$.hasMore").value(false));
        mvc.perform(get(root+"?scheme=synthetic-1").cookie(b)).andExpect(status().isOk()).andExpect(jsonPath("$.executions.length()").value(0));
        mvc.perform(get(root+"?scheme=synthetic-1&limit=51").cookie(a)).andExpect(status().isBadRequest());

    }
    @Test void lockedFundSessionCannotReadOrApplyEvenWithReviewedEvidence()throws Exception{
        String root="/investments/fund-executions",key="fund-http-locked-0001";
        var a=fundCookie(owner);var b=fundCookie(other);
        review(owner,buy(key,"100.00"),"locked-posted-buy","8.019","99.00","1.00");
        long uid=owner.getId();String sid=db.queryForObject("SELECT id FROM auth_sessions WHERE user_id=?",String.class,uid);
        db.update("INSERT INTO trusted_device_locks(session_id,locked_at) VALUES(?,?)",sid,java.sql.Timestamp.from(POSTED));
        for(String endpoint:List.of(root+"?scheme=synthetic-1",root+"/requests/"+key))
            mvc.perform(get(endpoint).cookie(a)).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(root).cookie(a).with(csrf().asHeader()).contentType("application/json").content(fundBody(key,"PURCHASE","100.00"))).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        cash(owner,"1000.00");cash(other,"1000.00");assertEquals(0,count(owner));assertEquals(0,count(other));
        var fresh=fundCookie(owner);
        mvc.perform(post(root).cookie(fresh).with(csrf().asHeader()).contentType("application/json").content(fundBody(key,"PURCHASE","100.00"))).andExpect(status().isOk()).andExpect(jsonPath("$.cash").value("100.00"));
        source.value=null;
        mvc.perform(get(root+"/requests/"+key).cookie(fresh)).andExpect(status().isOk()).andExpect(jsonPath("$.requestId").value(key));
        mvc.perform(get(root+"/requests/"+key).cookie(b)).andExpect(status().isNotFound());
        cash(owner,"900.00");assertEquals(1,count(owner));
    }
    @Test void directFundHttpParserRefusesAuthorityAndReservedSipIdentity()throws Exception{
        String root="/investments/fund-executions",body=fundBody("fund-http-invalid-01","PURCHASE","100.00");var a=fundCookie(owner);
        for(String invalid:List.of(body.replace("\"100.00\"","100.00"),body.replace("100.00","100.001"),body.replace("fund-http-invalid-01","sip-invalid-request-01"),
            body.substring(0,body.length()-1)+",\"nav\":\"12.00\"}",body.substring(0,body.length()-1)+",\"amount\":\"1.00\"}",body+" {}")){
            mvc.perform(post(root).cookie(a).with(csrf().asHeader()).contentType("application/json").content(invalid)).andExpect(status().isBadRequest());
        }
        mvc.perform(get(root+"/requests/fund-http-invalid-01?owner=1").cookie(a)).andExpect(status().isBadRequest());
        cash(owner,"1000.00");assertEquals(0,count(owner));
    }
    @Test void savedCashRejectsUnrecognizedAndSynchronousOrphanReservations(){
        long uid=owner.getId();
        for(String kind:List.of("UNKNOWN_KIND","PAYMENT")){
            String ref="SYNTHETIC:"+UUID.randomUUID();
            new TransactionTemplate(transactions).executeWithoutResult(tx->{
                var u=users.findByIdForUpdate(uid).orElseThrow();
                accounting.reserve(u,kind,ref,n("50.00"),false);
            });
            try{
                assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status());
                assertNull(SavedCashPortfolioEvidence.read(db,uid).amounts());
                assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,other.getId()).status());
            }finally{
                new TransactionTemplate(transactions).executeWithoutResult(tx->{
                    var u=users.findByIdForUpdate(uid).orElseThrow();
                    accounting.release(u,kind,ref,n("50.00"),"SYNTHETIC_RESTORE");
                });
            }
            if("UNKNOWN_KIND".equals(kind)){
                assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status());
                removeSyntheticReleasedReference(uid,kind,ref);
            }
            assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,uid).status());
        }
    }
    @Test void savedCashWithholdsOrphanOwnedOrderReservationsAcrossKinds(){
        long uid=owner.getId();
        assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,uid).status());
        for(String scope:List.of("EQUITY_ORDER","OPTION_ORDER","PAPER_TICKET","IPO_APPLICATION","PAPER_AMO","PAPER_BASKET",
                "PAPER_FUTURES","SECURED_PUT","COVERED_CALL","LISTED","FUND")){
            String kind=Set.of("LISTED","FUND").contains(scope)?"PAYMENT":scope;
            String ref=(kind.equals("PAYMENT")?scope+":":"")+UUID.randomUUID();
            new TransactionTemplate(transactions).executeWithoutResult(tx->{
                var u=users.findByIdForUpdate(uid).orElseThrow();
                accounting.reserve(u,kind,ref,n("50.00"),false);
            });
            try{
                assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status(),kind);
                assertNull(SavedCashPortfolioEvidence.read(db,uid).amounts());
                assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,other.getId()).status());
                assertEquals(0,n("950.00").compareTo(users.findById(uid).orElseThrow().getVirtualBalance()));
            }finally{
                new TransactionTemplate(transactions).executeWithoutResult(tx->{
                    var u=users.findByIdForUpdate(uid).orElseThrow();
                    accounting.release(u,kind,ref,n("50.00"),"SYNTHETIC_RESTORE");
                });
            }
            assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status(),scope);
            assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,other.getId()).status());
            removeSyntheticReleasedReference(uid,kind,ref);
            assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,uid).status());
        }
    }
    @Test void orphanIntradayReturnCannotCertifyCashEvenWhenWalletAndJournalAgree(){
        long uid=owner.getId();
        assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,uid).status());
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            var u=users.findByIdForUpdate(uid).orElseThrow();
            accounting.credit(u,"MIS_RETURN:"+UUID.randomUUID(),n("50.00"));
        });
        cash(owner,"1050.00");
        assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status());
        assertNull(SavedCashPortfolioEvidence.read(db,uid).amounts());
        assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,other.getId()).status());
        cash(owner,"1050.00");
    }

    @Test void closedNamedPaymentWithoutProductCannotCertifySavedCash(){
        long uid=owner.getId();
        for(String prefix:List.of("FINANCE_OPEN:","MIS_OPEN:","FUTURES_OPEN:","SECURED_PUT_OPEN:",
                "COVERED_CALL_OPEN:","SECURED_CLOSE:","SECURED_EXPIRY:","SECURED_ASSIGN:")){
            String ref=prefix+UUID.randomUUID();
            new TransactionTemplate(transactions).executeWithoutResult(tx->{
                var u=users.findByIdForUpdate(uid).orElseThrow();
                accounting.reserve(u,"PAYMENT",ref,n("50.00"),false);
                accounting.release(u,"PAYMENT",ref,n("50.00"),"SYNTHETIC_RESTORE");
            });
            assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status(),prefix);
            assertNull(SavedCashPortfolioEvidence.read(db,uid).amounts());
            assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,other.getId()).status());
            cash(owner,"1000.00");
            removeSyntheticReleasedReference(uid,"PAYMENT",ref);
            assertEquals("SAVED_BALANCE_PROJECTION",SavedCashPortfolioEvidence.read(db,uid).status());
        }
    }

    @Test void namedOptionSaleMustMatchOwnedExecutedAmount(){
        long uid=owner.getId();String id=UUID.randomUUID().toString();
        var at=java.sql.Timestamp.from(POSTED);
        db.update("""
            INSERT INTO option_orders(id,user_id,request_id,instrument_key,symbol,expiry,strike_price,option_type,
                lot_size,units,side,order_kind,reserved_cash,status,fill_price,realized_pnl,created_at,filled_at)
            VALUES(?,?,?,?,?,?,?,'CE',1,2,'SELL','MARKET',0,'FILLED',50,10,?,?)
            """,id,uid,id,"synthetic-option","SYNTHETIC",java.sql.Date.valueOf(NAV),n("100.00"),at,at);
        try{
            new TransactionTemplate(transactions).executeWithoutResult(tx->{
                var u=users.findByIdForUpdate(uid).orElseThrow();
                accounting.pending(u,"OPTION_SELL:"+id,"NSE","FNO",NAV,n("100.00"),true);
            });
            assertTrue(SavedProductCashIdentity.reconciles(db,uid));
            db.update("UPDATE option_orders SET fill_price=49 WHERE user_id=? AND id=?",uid,id);
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
            assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status());
            assertTrue(SavedProductCashIdentity.reconciles(db,other.getId()));
            db.update("UPDATE option_orders SET fill_price=50 WHERE user_id=? AND id=?",uid,id);
            assertTrue(SavedProductCashIdentity.reconciles(db,uid));
        }finally{db.update("DELETE FROM option_orders WHERE user_id=? AND id=?",uid,id);}
    }

    @Test void namedIntradayCashMustMatchSavedCloseAmounts(){
        long uid=owner.getId();String position=UUID.randomUUID().toString(),event=UUID.randomUUID().toString();
        var at=java.sql.Timestamp.from(POSTED);
        db.update("""
            INSERT INTO paper_intraday_positions(id,user_id,stock_id,direction,quantity,entry_price,collateral,
                realized_pnl,trade_date,created_at) VALUES(?,?,1,'LONG',0,50,0,20,?,?)
            """,position,uid,java.sql.Date.valueOf(NAV),at);
        try{
            db.update("""
                INSERT INTO paper_intraday_events(event_key,user_id,position_id,event_type,units,
                    collateral_delta,realized_pnl,fee,occurred_at) VALUES(?,?,?,'CLOSE',2,-100,20,5,?)
                """,event,uid,position,at);
            new TransactionTemplate(transactions).executeWithoutResult(tx->{
                var u=users.findByIdForUpdate(uid).orElseThrow();
                accounting.credit(u,"MIS_RETURN:"+event,n("100.00"));
                accounting.pending(u,"MIS_PROFIT:"+event,"NSE","EQUITY",NAV,n("20.00"),true);
                accounting.fee(u,"MIS_FEE:"+event,n("5.00"));
            });
            assertTrue(SavedProductCashIdentity.reconciles(db,uid));
            for(String field:List.of("collateral_delta","realized_pnl","fee")){
                db.update("UPDATE paper_intraday_events SET "+field+"="+field+"+1 WHERE user_id=? AND event_key=?",uid,event);
                assertFalse(SavedProductCashIdentity.reconciles(db,uid),field);
                assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status());
                assertTrue(SavedProductCashIdentity.reconciles(db,other.getId()));
                db.update("UPDATE paper_intraday_events SET "+field+"="+field+"-1 WHERE user_id=? AND event_key=?",uid,event);
                assertTrue(SavedProductCashIdentity.reconciles(db,uid),field);
            }
        }finally{
            db.update("DELETE FROM paper_intraday_events WHERE user_id=? AND event_key=?",uid,event);
            db.update("DELETE FROM paper_intraday_positions WHERE user_id=? AND id=?",uid,position);
        }
    }

    // Remove only the deliberately fabricated, fully refunded fixture history, not real ledger rows.
    private void removeSyntheticReleasedReference(long uid,String kind,String ref){
        db.update("DELETE FROM settlement_allocation_events WHERE user_id=? AND allocation_id IN (SELECT id FROM settlement_allocations WHERE user_id=? AND reference_kind=? AND reference_id=?)",uid,uid,kind,ref);
        db.update("DELETE FROM settlement_allocations WHERE user_id=? AND reference_kind=? AND reference_id=?",uid,kind,ref);
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND reference_kind=? AND reference_id=?",uid,kind,ref);
    }

    @Test void linkedFinanceRepaymentRejectsMissingOrContradictoryCashEvidence(){
        long uid=owner.getId();String position=UUID.randomUUID().toString(),ticket=UUID.randomUUID().toString(),fill=UUID.randomUUID().toString(),event="FILL:"+fill;
        var at=java.sql.Timestamp.from(POSTED);
        db.update("""
            INSERT INTO paper_financing(id,user_id,stock_id,product,quantity,cost_amount,principal,interest_rate,created_at,last_accrued_date)
            VALUES(?,?,1,'MTF',0,0,0,0,?,?)
            """,position,uid,at,java.sql.Date.valueOf(NAV));
        try{
            db.update("""
                INSERT INTO paper_tickets(id,user_id,request_id,stock_id,position_id,side,product,variety,order_kind,validity,
                    quantity,filled_units,legs,filled_legs,lot_size,ceiling_price,reserved_cash,status,fill_value,fees,policy_version,expires_at,created_at)
                VALUES(?,?,?,1,?,'SELL','MTF','REGULAR','MARKET','DAY',2,2,1,1,1,100,0,'FILLED',200,5,'synthetic',?,?)
                """,ticket,uid,ticket,position,at,at);
            db.update("INSERT INTO paper_fills(id,ticket_id,user_id,leg_number,quantity,price,fee,created_at) VALUES(?,?,?,0,2,100,5,?)",fill,ticket,uid,at);
            db.update("INSERT INTO paper_finance_events(event_key,position_id,user_id,event_type,principal_delta,amount,occurred_at) VALUES(?,?,?,'REPAY',-100,10,?)",event,position,uid,at);
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
            new TransactionTemplate(transactions).executeWithoutResult(tx->{
                var u=users.findByIdForUpdate(uid).orElseThrow();
                accounting.pending(u,"FINANCE_CLOSE:"+event,"NSE","EQUITY",NAV,n("85.00"),false);
            });
            assertTrue(SavedProductCashIdentity.reconciles(db,uid));
            db.update("UPDATE paper_finance_events SET amount=11 WHERE event_key=?",event);
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
            assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status());
            assertTrue(SavedProductCashIdentity.reconciles(db,other.getId()));
            db.update("UPDATE paper_finance_events SET amount=10 WHERE event_key=?",event);
            assertTrue(SavedProductCashIdentity.reconciles(db,uid));
            db.update("UPDATE paper_fills SET user_id=? WHERE id=?",other.getId(),fill);
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
            assertTrue(SavedProductCashIdentity.reconciles(db,other.getId()));
        }finally{
            db.update("DELETE FROM paper_finance_events WHERE event_key=?",event);
            db.update("DELETE FROM paper_fills WHERE id=?",fill);
            db.update("DELETE FROM paper_tickets WHERE id=?",ticket);
            db.update("DELETE FROM paper_financing WHERE id=?",position);
        }
    }


    @Test void reverseOptionSaleRequiresJournalAndObligationAfterOpening(){
        long uid=owner.getId();String id=UUID.randomUUID().toString();
        var at=java.sql.Timestamp.from(POSTED);
        db.update("""
            INSERT INTO option_orders(id,user_id,request_id,instrument_key,symbol,expiry,strike_price,option_type,
                lot_size,units,side,order_kind,reserved_cash,status,fill_price,realized_pnl,created_at,filled_at)
            VALUES(?,?,?,?,?,?,?,'CE',1,2,'SELL','MARKET',0,'FILLED',50,10,?,?)
            """,id,uid,id,"synthetic-option","SYNTHETIC",java.sql.Date.valueOf(NAV),n("100.00"),at,at);
        try{
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
            assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status());
            assertTrue(SavedProductCashIdentity.reconciles(db,other.getId()));
            db.update("UPDATE option_orders SET filled_at=? WHERE id=?",java.sql.Timestamp.from(POSTED.minusSeconds(1)),id);
            assertTrue(SavedProductCashIdentity.reconciles(db,uid));
            db.update("UPDATE option_orders SET filled_at=? WHERE id=?",at,id);
            new TransactionTemplate(transactions).executeWithoutResult(tx->{
                var u=users.findByIdForUpdate(uid).orElseThrow();
                accounting.pending(u,"OPTION_SELL:"+id,"NSE","FNO",NAV,n("100.00"),true);
            });
            assertTrue(SavedProductCashIdentity.reconciles(db,uid));
            db.update("UPDATE settlement_obligations SET credit_policy='REUSABLE' WHERE user_id=? AND source_key=?",uid,"OPTION_SELL:"+id);
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
            db.update("UPDATE settlement_obligations SET credit_policy='RESTRICTED' WHERE user_id=? AND source_key=?",uid,"OPTION_SELL:"+id);
            db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",uid,"PENDING:OPTION_SELL:"+id);
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
        }finally{db.update("DELETE FROM option_orders WHERE user_id=? AND id=?",uid,id);}
    }

    @Test void reverseMisCloseRequiresEveryNonzeroCashEvent(){
        long uid=owner.getId();String position=UUID.randomUUID().toString(),event=UUID.randomUUID().toString();
        var at=java.sql.Timestamp.from(POSTED);
        db.update("""
            INSERT INTO paper_intraday_positions(id,user_id,stock_id,direction,quantity,entry_price,collateral,
                realized_pnl,trade_date,created_at) VALUES(?,?,1,'LONG',0,50,0,20,?,?)
            """,position,uid,java.sql.Date.valueOf(NAV),at);
        try{
            db.update("""
                INSERT INTO paper_intraday_events(event_key,user_id,position_id,event_type,units,
                    collateral_delta,realized_pnl,fee,occurred_at) VALUES(?,?,?,'CLOSE',2,-100,20,5,?)
                """,event,uid,position,at);
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
            new TransactionTemplate(transactions).executeWithoutResult(tx->{
                var u=users.findByIdForUpdate(uid).orElseThrow();
                accounting.credit(u,"MIS_RETURN:"+event,n("100.00"));
                accounting.pending(u,"MIS_PROFIT:"+event,"NSE","EQUITY",NAV,n("20.00"),true);
            });
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
            new TransactionTemplate(transactions).executeWithoutResult(tx->{
                var u=users.findByIdForUpdate(uid).orElseThrow();
                accounting.fee(u,"MIS_FEE:"+event,n("5.00"));
            });
            assertTrue(SavedProductCashIdentity.reconciles(db,uid));
            assertTrue(SavedProductCashIdentity.reconciles(db,other.getId()));
            db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",uid,"CREDIT:MIS_RETURN:"+event);
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
            assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status());
            assertTrue(SavedProductCashIdentity.reconciles(db,other.getId()));
        }finally{
            db.update("DELETE FROM paper_intraday_events WHERE user_id=? AND event_key=?",uid,event);
            db.update("DELETE FROM paper_intraday_positions WHERE user_id=? AND id=?",uid,position);
        }
    }


    @Test void exactExpiryBasisRequiresItsCashEvenWhenRoundedUnitPayoutIsZero(){
        long uid=owner.getId();String id=UUID.randomUUID().toString();var at=java.sql.Timestamp.from(POSTED);
        db.update("""
            INSERT INTO option_orders(id,user_id,request_id,instrument_key,symbol,expiry,strike_price,option_type,
                lot_size,units,side,order_kind,reserved_cash,status,fill_price,realized_pnl,created_at,filled_at,expiry_close_basis,expiry_cost_basis)
            VALUES(?,?,?,?,?,?,24000,'CE',50,50,'SETTLEMENT','EXPIRY_CLOSE',0,'FILLED',0,-499.80,?,?,'24000.004',500)
            """,id,uid,id,"synthetic-expiry","SYNTHETIC",java.sql.Date.valueOf(NAV),at,at);
        try{
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
            new TransactionTemplate(transactions).executeWithoutResult(tx->{
                var u=users.findByIdForUpdate(uid).orElseThrow();
                accounting.pending(u,"OPTION_EXPIRY:"+id,"NSE","FNO",NAV,n("0.20"),true);
            });
            assertTrue(SavedProductCashIdentity.reconciles(db,uid));
            db.update("UPDATE option_orders SET expiry_close_basis='24000.003' WHERE id=?",id);
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
            assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status());
            assertTrue(SavedProductCashIdentity.reconciles(db,other.getId()));
            db.update("UPDATE option_orders SET expiry_close_basis=NULL,expiry_cost_basis=NULL WHERE id=?",id);
            assertTrue(SavedProductCashIdentity.reconciles(db,uid)); // compatible legacy interval, not exact provenance
            db.update("UPDATE option_orders SET fill_price=1 WHERE id=?",id);
            assertFalse(SavedProductCashIdentity.reconciles(db,uid));
        }finally{db.update("DELETE FROM option_orders WHERE id=?",id);}
    }


    @Test void cashTicketFeeRequiresOwnedFillAndNamedChargeInBothDirections(){
        long uid=owner.getId();String id=UUID.randomUUID().toString(),fill=UUID.randomUUID().toString();
        var at=java.sql.Timestamp.from(POSTED);
        db.update("""
            INSERT INTO paper_tickets(id,user_id,request_id,stock_id,side,product,variety,order_kind,validity,
                quantity,filled_units,legs,filled_legs,lot_size,ceiling_price,reserved_cash,status,fill_value,fees,policy_version,expires_at,created_at)
            VALUES(?,?,?,1,'BUY','CASH','REGULAR','MARKET','DAY',2,2,1,1,1,100,0,'FILLED',200,5,'synthetic',?,?)
            """,id,uid,id,at,at);
        try{
            db.update("INSERT INTO paper_fills(id,ticket_id,user_id,leg_number,quantity,price,fee,created_at) VALUES(?,?,?,0,2,100,5,?)",fill,id,uid,at);
            assertFalse(SavedPaperFeeCashEvidence.reconciles(db,uid));
            assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status());
            new TransactionTemplate(transactions).executeWithoutResult(tx->{
                var u=users.findByIdForUpdate(uid).orElseThrow();
                accounting.fee(u,"PAPER_FEE:"+id+":0",n("5.00"));
            });
            assertTrue(SavedPaperFeeCashEvidence.reconciles(db,uid));
            assertTrue(SavedPaperFeeCashEvidence.reconciles(db,other.getId()));
            db.update("UPDATE paper_fills SET fee=4 WHERE id=?",fill);
            db.update("UPDATE paper_tickets SET fees=4 WHERE id=?",id);
            assertFalse(SavedPaperFeeCashEvidence.reconciles(db,uid)); // matching receipt fields alone are not cash proof
            db.update("UPDATE paper_fills SET fee=5 WHERE id=?",fill);
            db.update("UPDATE paper_tickets SET fees=5 WHERE id=?",id);
            assertTrue(SavedPaperFeeCashEvidence.reconciles(db,uid));
            db.update("DELETE FROM paper_fills WHERE id=?",fill);
            assertFalse(SavedPaperFeeCashEvidence.reconciles(db,uid));
            db.update("DELETE FROM paper_tickets WHERE id=?",id);
            assertFalse(SavedPaperFeeCashEvidence.reconciles(db,uid)); // orphan ledger charge
            assertTrue(SavedPaperFeeCashEvidence.reconciles(db,other.getId()));
        }finally{
            db.update("DELETE FROM paper_fills WHERE id=?",fill);
            db.update("DELETE FROM paper_tickets WHERE id=?",id);
        }
    }


    @Test void cashReceiptRejectsIncorrectLegDistributionAndImpossibleTerminalState(){
        long uid=owner.getId();String id=UUID.randomUUID().toString(),first=UUID.randomUUID().toString(),second=UUID.randomUUID().toString();
        var at=java.sql.Timestamp.from(POSTED);
        db.update("""
            INSERT INTO paper_tickets(id,user_id,request_id,stock_id,side,product,variety,order_kind,validity,
                quantity,filled_units,legs,filled_legs,lot_size,ceiling_price,reserved_cash,status,fill_value,fees,policy_version,expires_at,created_at)
            VALUES(?,?,?,1,'BUY','CASH','ICEBERG','LIMIT','DAY',10,10,2,2,2,100,0,'FILLED',1000,0,'synthetic',?,?)
            """,id,uid,id,at,at);
        try{
            db.update("INSERT INTO paper_fills(id,ticket_id,user_id,leg_number,quantity,price,fee,created_at) VALUES(?,?,?,0,6,100,0,?)",first,id,uid,at);
            db.update("INSERT INTO paper_fills(id,ticket_id,user_id,leg_number,quantity,price,fee,created_at) VALUES(?,?,?,1,4,100,0,?)",second,id,uid,at);
            assertTrue(SavedPaperFeeCashEvidence.reconciles(db,uid));
            db.update("UPDATE paper_fills SET quantity=4 WHERE id=?",first);
            db.update("UPDATE paper_fills SET quantity=6 WHERE id=?",second);
            assertFalse(SavedPaperFeeCashEvidence.reconciles(db,uid));
            db.update("UPDATE paper_fills SET quantity=6 WHERE id=?",first);
            db.update("UPDATE paper_fills SET quantity=4 WHERE id=?",second);
            assertTrue(SavedPaperFeeCashEvidence.reconciles(db,uid));
            for(String status:List.of("CANCELLED","EXPIRED","OCO_CANCELLED","POLICY_CHANGED")){
                db.update("UPDATE paper_tickets SET status=? WHERE id=?",status,id);
                assertFalse(SavedPaperFeeCashEvidence.reconciles(db,uid),status);
            }
            db.update("UPDATE paper_tickets SET status='FILLED' WHERE id=?",id);
            assertTrue(SavedPaperFeeCashEvidence.reconciles(db,uid));
            assertTrue(SavedPaperFeeCashEvidence.reconciles(db,other.getId()));
        }finally{db.update("DELETE FROM paper_fills WHERE ticket_id=?",id);db.update("DELETE FROM paper_tickets WHERE id=?",id);}
    }

    @Test void orphanFillWithoutFeeCannotCertifySavedCash(){
        long uid=owner.getId();String id=UUID.randomUUID().toString(),fill=UUID.randomUUID().toString();
        db.update("INSERT INTO paper_fills(id,ticket_id,user_id,leg_number,quantity,price,fee,created_at) VALUES(?,?,?,0,1,100,0,?)",fill,id,uid,java.sql.Timestamp.from(POSTED));
        try{
            assertFalse(SavedPaperFeeCashEvidence.reconciles(db,uid));
            assertEquals("INCOMPLETE_EVIDENCE",SavedCashPortfolioEvidence.read(db,uid).status());
            assertTrue(SavedPaperFeeCashEvidence.reconciles(db,other.getId()));
        }finally{db.update("DELETE FROM paper_fills WHERE id=?",fill);}
        assertTrue(SavedPaperFeeCashEvidence.reconciles(db,uid));
    }

}
