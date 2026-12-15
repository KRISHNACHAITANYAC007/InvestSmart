package com.example.investsmart.trading;
import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import com.example.investsmart.settlement.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest @ActiveProfiles("test") @Import({AfterMarketOrdersTests.Config.class,AfterMarketExecutionTests.Config.class})
class AfterMarketExecutionTests {
    @org.springframework.boot.test.context.TestConfiguration static class Config {
        @Bean AfterMarketExecution execution(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementCalendar calendar,AfterMarketOrdersTests.Listings listings,AfterMarketOrdersTests.Windows windows,Clock clock,AfterMarketOrders orders){return new AfterMarketExecution(users,db,accounting,calendar,listings,(exchange,now)->windows.value,clock,orders);}
    }
    @Autowired AfterMarketExecution execution;@Autowired AfterMarketOrders orders;@Autowired UserRepository users;
    @Autowired StockRepository stocks;@Autowired JdbcTemplate db;@Autowired SettlementCalendar calendar;
    @Autowired AfterMarketOrdersTests.Windows windows;@Autowired AfterMarketOrdersTests.Listings listings;
    User owner;Stock stock;String id;AfterMarketOrders.Session session;
    @BeforeEach void setup(){
        windows.now=AfterMarketOrdersTests.NOW;windows.reviewed=null;listings.source=null;listings.override=null;listings.missing=false;
        session=new AfterMarketOrders.Session("NSE","synthetic-execution-v1",new AfterMarketDispatchPolicy.Window(windows.now.plusSeconds(86400),windows.now.plusSeconds(100000)));windows.value=Optional.of(session);
        owner=new User();owner.setEmail(UUID.randomUUID()+"@example.invalid");owner.setRole("USER");owner.setEmailVerified(true);owner.setVirtualBalance(new BigDecimal("10000"));owner=users.saveAndFlush(owner);
        stock=new Stock();stock.setSymbol(UUID.randomUUID().toString());stock.setInstrumentKey("NSE_EQ|INE000000001");stock.setIsin("INE000000001");stock.setExchange("NSE");stock=stocks.saveAndFlush(stock);
        calendar.activate(new ReviewedCalendar("NSE","EQUITY","https://example.invalid/synthetic-amo.csv","c".repeat(64),List.of(new ReviewedCalendar.Day(LocalDate.of(2026,11,30),true,true,"synthetic"),new ReviewedCalendar.Day(LocalDate.of(2026,12,1),true,true,"synthetic"))),"SYNTHETIC_TEST","Explicit synthetic reviewed dates");
        id=orders.submit(owner.getEmail(),new AfterMarketSubmission(UUID.randomUUID().toString(),stock.getId(),stock.getInstrumentKey(),2,new BigDecimal("100"))).id();windows.now=session.window().open();
    }
    @AfterEach void cleanup(){for(String table:List.of("paper_fills","paper_tickets","orders","holdings","paper_amo_queue"))db.update("DELETE FROM "+table+" WHERE user_id=?",owner.getId());SettlementTestCleanup.account(db,owner.getId());users.deleteById(owner.getId());stocks.deleteById(stock.getId());}
    AfterMarketExecution.Evidence quote(String price){return new AfterMarketExecution.Evidence("NSE",stock.getInstrumentKey(),AfterMarketDispatchPolicy.LiveSession.OPEN,windows.now,new BigDecimal(price),windows.now);}
    BigDecimal cash(){return users.findById(owner.getId()).orElseThrow().getVirtualBalance();}
    int count(String table){return db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,owner.getId());}
    int journal(String action){return db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action=?",Integer.class,owner.getId(),action);}
    @Test void atomicFillUsesSavedReservationReturnsImprovementAndRetriesNeverDuplicate(){
        assertEquals("FILLED",execution.execute(owner.getId(),id,quote("90")).status());assertEquals(new BigDecimal("9819.95"),cash());
        assertEquals(1,count("paper_fills"));assertEquals(1,count("orders"));assertEquals(2,db.queryForObject("SELECT quantity FROM holdings WHERE user_id=?",Integer.class,owner.getId()));
        assertEquals(1,count("settlement_lots"));assertEquals(1,journal("SPEND"));assertEquals(1,journal("RELEASE"));
        assertEquals(new BigDecimal("0.05"),db.queryForObject("SELECT fee FROM paper_fills WHERE ticket_id=?",BigDecimal.class,id));
        assertEquals(id,db.queryForObject("SELECT execution_ticket_id FROM paper_amo_queue WHERE id=?",String.class,id));
        assertEquals("FILLED",execution.execute(owner.getId(),id,null).status());assertEquals("FILLED",orders.cancel(owner.getEmail(),id).status());
        windows.now=session.window().close();assertEquals("FILLED",execution.execute(owner.getId(),id,null).status());assertEquals(1,count("orders"));assertEquals(new BigDecimal("9819.95"),cash());
    }
    @Test void changedQueueFingerprintCannotFillButExpiryStillRefunds(){
        db.update("UPDATE paper_amo_queue SET payload_sha256=? WHERE id=?","0".repeat(64),id);
        var failure=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->execution.execute(owner.getId(),id,quote("90")));
        assertEquals(503,failure.getStatusCode().value());assertEquals(0,count("orders"));assertEquals(0,journal("SPEND"));assertEquals(new BigDecimal("9799.94"),cash());
        windows.now=session.window().close();
        assertEquals("EXPIRED",execution.execute(owner.getId(),id,null).status());assertEquals(new BigDecimal("10000.00"),cash());assertEquals(1,journal("RELEASE"));
    }
    @Test void mismatchedOwnedReservationCannotFillEvenWithFreshQuote(){
        db.update("UPDATE paper_amo_queue SET reserved_cash=reserved_cash-1 WHERE id=?",id);
        try{
            assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->execution.execute(owner.getId(),id,quote("90"))).getStatusCode().value());
            assertEquals(0,count("orders"));assertEquals(0,count("paper_fills"));assertEquals(0,journal("SPEND"));assertEquals(new BigDecimal("9799.94"),cash());
        }finally{db.update("UPDATE paper_amo_queue SET reserved_cash=reserved_cash+1 WHERE id=?",id);}
        assertEquals("FILLED",execution.execute(owner.getId(),id,quote("90")).status());
        assertEquals(new BigDecimal("9819.95"),cash());assertEquals(1,journal("SPEND"));
    }
    @Test void unavailableOrStaleSourcesAndLimitPreventFills(){
        assertEquals("LIVE_SESSION",execution.execute(owner.getId(),id,null).reason());
        var stale=new AfterMarketExecution.Evidence("NSE",stock.getInstrumentKey(),AfterMarketDispatchPolicy.LiveSession.OPEN,windows.now,new BigDecimal("90"),windows.now.minusSeconds(61));
        assertEquals("FRESH_QUOTE",execution.execute(owner.getId(),id,stale).reason());assertEquals("LIMIT_PRICE",execution.execute(owner.getId(),id,quote("101")).reason());
        listings.missing=true;assertEquals("CURRENT_RULES",execution.execute(owner.getId(),id,quote("90")).reason());
        assertEquals(0,count("orders"));assertEquals(0,count("paper_fills"));assertEquals(0,journal("SPEND"));assertEquals(new BigDecimal("9799.94"),cash());
    }
    @Test void reviewedSessionAndSettlementCoverageAreMandatory(){
        windows.value=Optional.empty();assertEquals("REVIEWED_SESSION",execution.execute(owner.getId(),id,quote("90")).reason());windows.value=Optional.of(session);
        db.update("DELETE FROM settlement_calendar_active WHERE exchange_code='NSE' AND segment_code='EQUITY'");
        assertEquals("SETTLEMENT_CALENDAR",execution.execute(owner.getId(),id,quote("90")).reason());assertEquals(0,count("orders"));assertEquals(0,journal("SPEND"));
    }
    @Test void legacyUnknownTermsCannotFillAndExpiryReturnsCash(){
        db.update("UPDATE paper_amo_queue SET contract_version=NULL,tick_unit=NULL,price_tick=NULL,quantity_step=NULL,maximum_quantity=NULL WHERE id=?",id);
        assertEquals("FROZEN_RULES",execution.execute(owner.getId(),id,quote("90")).reason());windows.now=session.window().close();
        assertEquals("EXPIRED",execution.execute(owner.getId(),id,null).status());assertEquals(new BigDecimal("10000.00"),cash());assertEquals(0,count("orders"));
    }
    @Test void receiptFailureRollsBackEveryFinancialWriteAndRetryRecovers(){
        db.execute("ALTER TABLE paper_fills ADD CONSTRAINT amo_fill_test_failure CHECK(quantity<>2)");
        try{assertThrows(org.springframework.dao.DataIntegrityViolationException.class,()->execution.execute(owner.getId(),id,quote("90")));
            assertEquals(new BigDecimal("9799.94"),cash());assertEquals(0,count("orders"));assertEquals(0,count("paper_fills"));assertEquals(0,count("holdings"));assertEquals(0,count("settlement_lots"));assertEquals(0,journal("SPEND"));assertEquals("QUEUED",db.queryForObject("SELECT status FROM paper_amo_queue WHERE id=?",String.class,id));
        }finally{db.execute("ALTER TABLE paper_fills DROP CONSTRAINT amo_fill_test_failure");}
        assertEquals("FILLED",execution.execute(owner.getId(),id,quote("90")).status());assertEquals(new BigDecimal("9819.95"),cash());
    }
    @Test void competingExecutionsMakeOneFillAndCancellationCannotRefundIt()throws Exception{
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);Callable<String> call=()->{assertTrue(start.await(10,TimeUnit.SECONDS));return execution.execute(owner.getId(),id,quote("90")).status();};
        try{var a=pool.submit(call);var b=pool.submit(call);start.countDown();assertEquals("FILLED",a.get(30,TimeUnit.SECONDS));assertEquals("FILLED",b.get(30,TimeUnit.SECONDS));assertEquals(1,count("orders"));assertEquals(1,journal("SPEND"));
        }finally{pool.shutdownNow();assertTrue(pool.awaitTermination(10,TimeUnit.SECONDS));}
        assertEquals("FILLED",orders.cancel(owner.getEmail(),id).status());assertEquals(new BigDecimal("9819.95"),cash());
    }
    @Test void cancelRacingExecutionConservesCashAndCannotProduceOrphanFill()throws Exception{
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{var a=pool.submit(()->{start.await();return execution.execute(owner.getId(),id,quote("90")).status();});var b=pool.submit(()->{start.await();return orders.cancel(owner.getEmail(),id).status();});start.countDown();String result=a.get(30,TimeUnit.SECONDS);b.get(30,TimeUnit.SECONDS);
            if("FILLED".equals(result)){assertEquals(new BigDecimal("9819.95"),cash());assertEquals(1,count("orders"));assertEquals(1,journal("SPEND"));}
            else{assertEquals("CANCELLED",result);assertEquals(new BigDecimal("10000.00"),cash());assertEquals(0,count("orders"));assertEquals(0,journal("SPEND"));}
        }finally{pool.shutdownNow();assertTrue(pool.awaitTermination(10,TimeUnit.SECONDS));}
    }
    @Test void workerRecoveryAfterSourceFailureAndRestartCannotDuplicateFill(){
        var failed=new AfterMarketWorker(db,execution,(stock,key)->{assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());throw new IllegalStateException("synthetic source outage");},java.time.Clock.fixed(windows.now,java.time.ZoneOffset.UTC));
        assertEquals(1,failed.run(10,null).failed());assertEquals(0,count("orders"));assertEquals(new BigDecimal("9799.94"),cash());
        var restarted=new AfterMarketWorker(db,execution,(stock,key)->quote("90"),java.time.Clock.fixed(windows.now,java.time.ZoneOffset.UTC));
        assertEquals(1,restarted.run(10,null).filled());assertEquals(0,restarted.run(10,null).selected());assertEquals(1,count("orders"));assertEquals(1,journal("SPEND"));
    }
    @Test void workerExpiryNeedsNoProviderAndBatchesResumeFromStableCursor(){
        windows.now=session.window().close();var expired=new AfterMarketWorker(db,execution,(stock,key)->{fail("Expired orders must not request source data");return null;},java.time.Clock.fixed(windows.now,java.time.ZoneOffset.UTC));
        assertEquals(1,expired.run(1,null).expired());assertEquals(new BigDecimal("10000.00"),cash());assertEquals(0,expired.run(1,null).selected());
    }
    @Test void batchSharesOneListingReadAndRefreshesAfterOutage(){
        windows.now=AfterMarketOrdersTests.NOW;
        for(int i=0;i<2;i++)orders.submit(owner.getEmail(),new AfterMarketSubmission(UUID.randomUUID().toString(),stock.getId(),stock.getInstrumentKey(),1,new BigDecimal("100")));
        windows.now=session.window().open();
        var reads=new java.util.concurrent.atomic.AtomicInteger();
        var worker=new AfterMarketWorker(db,execution,(stock,key)->{
            assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());
            if(reads.incrementAndGet()==1)throw new IllegalStateException("synthetic outage");
            return quote("90");
        },Clock.fixed(windows.now,ZoneOffset.UTC));
        var failed=worker.run(10,null);assertEquals(3,failed.failed());assertEquals(1,reads.get());assertEquals(0,count("orders"));
        var recovered=worker.run(10,null);assertEquals(3,recovered.filled());assertEquals(2,reads.get());
        assertEquals(3,count("orders"));assertEquals(new BigDecimal("9639.89"),cash());
        assertEquals(0,worker.run(10,null).selected());assertEquals(2,reads.get());
    }
    @Test void concurrentTerminalFillIsNotCountedAsNewWorkerFill(){
        var worker=new AfterMarketWorker(db,execution,(stock,key)->{
            assertEquals("FILLED",execution.execute(owner.getId(),id,quote("90")).status());return quote("90");
        },Clock.fixed(windows.now,ZoneOffset.UTC));
        var result=worker.run(10,null);assertEquals(1,result.terminal());assertEquals(0,result.filled());
        assertEquals(1,count("orders"));assertEquals(new BigDecimal("9819.95"),cash());
    }
    @Test void boundedWorkerCursorProcessesEachQueuedRowOnceAcrossInstances(){
        windows.now=AfterMarketOrdersTests.NOW;
        for(int i=0;i<2;i++)orders.submit(owner.getEmail(),new AfterMarketSubmission(UUID.randomUUID().toString(),stock.getId(),stock.getInstrumentKey(),1,new BigDecimal("100")));
        windows.now=session.window().open();AfterMarketWorker.Cursor cursor=null;int filled=0;
        do{var worker=new AfterMarketWorker(db,execution,(stock,key)->quote("90"),java.time.Clock.fixed(windows.now,java.time.ZoneOffset.UTC));var batch=worker.run(1,cursor);assertEquals(1,batch.selected());filled+=batch.filled();cursor=batch.next();}while(cursor!=null);
        assertEquals(3,filled);assertEquals(3,count("orders"));assertEquals(new BigDecimal("9639.89"),cash());
        assertThrows(IllegalArgumentException.class,()->new AfterMarketWorker(db,execution,(stock,key)->null,java.time.Clock.systemUTC()).run(101,null));
    }
    @Test void savedTerminalReplayRejectsCorruptedFillWithoutRepeatingMoney(){
        String requestId=db.queryForObject("SELECT request_id FROM paper_amo_queue WHERE id=?",String.class,id);
        var input=new AfterMarketSubmission(requestId,stock.getId(),stock.getInstrumentKey(),2,new BigDecimal("100"));
        execution.execute(owner.getId(),id,quote("90"));
        var before=orders.submit(owner.getEmail(),input);var balance=cash();
        db.update("UPDATE paper_fills SET fee=fee+0.01 WHERE ticket_id=?",id);
        try{
            assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->orders.replay(owner.getEmail(),input)).getStatusCode().value());
            assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->orders.submit(owner.getEmail(),input)).getStatusCode().value());
            assertEquals(balance,cash());assertEquals(1,count("orders"));assertEquals(1,journal("SPEND"));
        }finally{db.update("UPDATE paper_fills SET fee=fee-0.01 WHERE ticket_id=?",id);}
        listings.missing=true;windows.value=Optional.empty();
        assertEquals(before,orders.submit(owner.getEmail(),input));assertEquals(balance,cash());
    }
    @Test void ownedProjectionShowsActualFillAndRejectsForeignReceiptAndUnknownReason(){
        execution.execute(owner.getId(),id,quote("90"));var detail=orders.inspect(owner.getEmail(),id);
        assertEquals(new BigDecimal("90.00"),detail.fillPrice());assertEquals(new BigDecimal("0.05"),detail.fillFee());assertEquals(detail,orders.list(owner.getEmail(),25,0).getFirst());
        db.update("UPDATE paper_fills SET user_id=? WHERE ticket_id=?",owner.getId()+10000,id);
        try{assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->orders.inspect(owner.getEmail(),id)).getStatusCode().value());}
        finally{db.update("UPDATE paper_fills SET user_id=? WHERE ticket_id=?",owner.getId(),id);}
        db.update("UPDATE paper_fills SET fee=fee+0.01 WHERE ticket_id=?",id);
        try{assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->orders.list(owner.getEmail(),25,0)).getStatusCode().value());}
        finally{db.update("UPDATE paper_fills SET fee=fee-0.01 WHERE ticket_id=?",id);}
        assertEquals(detail,orders.inspect(owner.getEmail(),id));
        db.update("UPDATE paper_amo_queue SET last_reason='private arbitrary text' WHERE id=?",id);assertNull(orders.inspect(owner.getEmail(),id).waitingReason());
        assertEquals(new BigDecimal("9819.95"),cash());assertEquals(1,journal("SPEND"));
    }

    @Test void savedAmoFeeIsEmbeddedInExactSpendNotASeparateCharge(){
        assertEquals("FILLED",execution.execute(owner.getId(),id,quote("90")).status());
        long uid=owner.getId();String key="SPEND:PAPER_AMO:"+id+":FILL";
        assertTrue(com.example.investsmart.investment.SavedPaperFeeCashEvidence.reconciles(db,uid));
        db.update("UPDATE settlement_journal SET amount=amount-0.05 WHERE user_id=? AND event_key=?",uid,key);
        try{assertFalse(com.example.investsmart.investment.SavedPaperFeeCashEvidence.reconciles(db,uid));}
        finally{db.update("UPDATE settlement_journal SET amount=amount+0.05 WHERE user_id=? AND event_key=?",uid,key);}
        assertTrue(com.example.investsmart.investment.SavedPaperFeeCashEvidence.reconciles(db,uid));
        assertEquals(new BigDecimal("9819.95"),cash());
    }

}
