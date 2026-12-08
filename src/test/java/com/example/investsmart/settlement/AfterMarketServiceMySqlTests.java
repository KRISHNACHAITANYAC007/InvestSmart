package com.example.investsmart.settlement;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import com.example.investsmart.trading.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.sql.init.mode=always","spring.sql.init.schema-locations=file:deploy/mysql-init/001-app-schema.sql,file:deploy/mysql-init/002-security-schema.sql","spring.jpa.hibernate.ddl-auto=validate","investsmart.security.initialize-schema=false"})
@ActiveProfiles("test") @Import(AfterMarketServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_AMO_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class AfterMarketServiceMySqlTests {
    static final Instant NOW=Instant.parse("2026-11-29T05:00:00Z");
    static String databaseUrl;
    static class Time extends Clock {
        volatile Instant at=NOW;
        public ZoneId getZone(){return ZoneOffset.UTC;}
        public Clock withZone(ZoneId zone){return Clock.fixed(at,zone);}
        public Instant instant(){return at;}
    }
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry)throws Exception{
        SettlementJournalMySqlTests.startStable();var source=SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120));databaseUrl=source.getUrl();
        registry.add("spring.datasource.url",source::getUrl);registry.add("spring.datasource.username",source::getUsername);
        registry.add("spring.datasource.password",source::getPassword);registry.add("spring.datasource.driver-class-name",()->"com.mysql.cj.jdbc.Driver");
        registry.add("spring.jpa.database-platform",()->"org.hibernate.dialect.MySQLDialect");
    }
    @AfterAll static void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    @org.springframework.boot.test.context.TestConfiguration static class Config {
        @Bean @Primary Time amoTime(){return new Time();}
        @Bean AfterMarketOrders orders(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting accounting,PaperPolicy policy,Time time){
            return new AfterMarketOrders(users,stocks,db,accounting,policy,time,exchange->Optional.of(new AfterMarketOrders.Session(exchange,"synthetic-v1",new AfterMarketDispatchPolicy.Window(NOW.plusSeconds(86400),NOW.plusSeconds(100000)))),
                new AfterMarketListingEligibility(){
                    public Optional<Evidence> current(String exchange,String key){return Optional.of(new Evidence(exchange,key,exchange+"_EQ","EQ","amo-listing-v1:"+"a".repeat(64),time.at,time.at.plusSeconds(3600),true));}
                    public BrokerOrderRules.Terms requireOrder(String exchange,AfterMarketSubmission request,Instant now){var terms=new BrokerOrderRules.Terms(requireVersion(exchange,request.instrumentKey(),now),BrokerOrderRules.TickUnit.RUPEES,new BigDecimal("0.01"),1,1_000_000);terms.validate(request);return terms;}
                });
        }
        @Bean AfterMarketExecution openingExecution(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementCalendar calendar,Time time,AfterMarketOrders orders){
            var eligibility=new AfterMarketListingEligibility(){
                public Optional<Evidence> current(String exchange,String key){return Optional.of(new Evidence(exchange,key,exchange+"_EQ","EQ","amo-listing-v1:"+"a".repeat(64),time.at,time.at.plusSeconds(3600),true));}
                public BrokerOrderRules.Terms requireOrder(String exchange,AfterMarketSubmission request,Instant now){var terms=new BrokerOrderRules.Terms(requireVersion(exchange,request.instrumentKey(),now),BrokerOrderRules.TickUnit.RUPEES,new BigDecimal("0.01"),1,1_000_000);terms.validate(request);return terms;}
            };
            return new AfterMarketExecution(users,db,accounting,calendar,eligibility,(exchange,now)->Optional.of(new AfterMarketOrders.Session(exchange,"synthetic-v1",new AfterMarketDispatchPolicy.Window(NOW.plusSeconds(86400),NOW.plusSeconds(100000)))),time,orders);
        }
    }
    @MockitoBean com.example.investsmart.market.MarketDataService market;
    @MockitoBean com.example.investsmart.service.NseMarketSessionService sessions;
    @MockitoBean com.example.investsmart.options.OptionMarket options;
    @Autowired AfterMarketOrders service;@Autowired UserRepository users;@Autowired StockRepository stocks;@Autowired JdbcTemplate db;
    @Autowired Time time;@Autowired AfterMarketExecution openingExecution;
    @Autowired javax.sql.DataSource pooledSource;
    @Autowired SettlementFunds funds;@Autowired SettlementAccounting accounting;@Autowired SettlementCalendar calendar;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
    @Autowired JournalPeriodService periods;@Autowired com.example.investsmart.reports.JournalPeriodReportMapper reports;
    @BeforeEach void resetTime(){time.at=NOW;assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());}
    void awaitRestart()throws Exception{assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());}
    BigDecimal cash(long id){return db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,id);}
    SettlementFunds.Balances balances(long id){return new org.springframework.transaction.support.TransactionTemplate(transactions).execute(tx->{users.findByIdForUpdate(id).orElseThrow();return funds.balances(id);});}
    @Test @Timeout(240) void settledCreditRefundSurvivesRestartAndRestoredQueuedSnapshot()throws Exception{
        var user=new User();user.setEmail(UUID.randomUUID()+"@example.invalid");user.setRole("USER");user.setEmailVerified(true);user.setVirtualBalance(new BigDecimal("100"));user=users.saveAndFlush(user);
        var stock=new Stock();stock.setSymbol(UUID.randomUUID().toString());stock.setInstrumentKey("NSE_EQ|"+UUID.randomUUID());stock.setExchange("NSE");stock=stocks.saveAndFlush(stock);
        long id=user.getId();String email=user.getEmail();var trade=LocalDate.of(2026,11,28);
        // Fictional days exercise transitions only; never installed as an authorized exchange calendar.
        calendar.activate(new ReviewedCalendar("NSE","EQUITY","https://example.invalid/amo-synthetic.csv","c".repeat(64),
            List.of(new ReviewedCalendar.Day(trade,true,true,"synthetic"),new ReviewedCalendar.Day(trade.plusDays(1),true,true,"synthetic"),new ReviewedCalendar.Day(trade.plusDays(2),true,true,"synthetic"))),"TEST_OPERATOR","Synthetic AMO funding transition test");
        var tx=new org.springframework.transaction.support.TransactionTemplate(transactions);
        tx.executeWithoutResult(status->{var locked=users.findByIdForUpdate(id).orElseThrow();accounting.prepare(locked);
            accounting.pending(locked,"amo-mixed-reusable","NSE","EQUITY",trade,new BigDecimal("700"),false);
            accounting.pending(locked,"amo-mixed-restricted","NSE","EQUITY",trade,new BigDecimal("200"),true);
        });
        var opening=balances(id);assertEquals(new BigDecimal("800.00"),opening.purchasable());assertEquals(new BigDecimal("200.00"),opening.restricted());
        var tooLarge=new AfterMarketSubmission(UUID.randomUUID().toString(),stock.getId(),stock.getInstrumentKey(),9,new BigDecimal("100"));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(email,tooLarge));assertEquals(opening,balances(id));
        var input=new AfterMarketSubmission(UUID.randomUUID().toString(),stock.getId(),stock.getInstrumentKey(),5,new BigDecimal("100"));var order=service.submit(email,input);
        var reserved=balances(id);assertEquals(new BigDecimal("0.00"),reserved.settled());assertEquals(new BigDecimal("299.85"),reserved.reusable());assertEquals(new BigDecimal("200.00"),reserved.restricted());assertEquals(new BigDecimal("500.15"),reserved.reserved());
        time.at=Instant.parse("2026-11-29T12:30:00Z");
        var obligations=db.queryForList("SELECT id FROM settlement_obligations WHERE user_id=? AND obligation_kind='CASH_CREDIT'",String.class,id);assertEquals(2,obligations.size());
        tx.executeWithoutResult(status->{var locked=users.findByIdForUpdate(id).orElseThrow();for(String credit:obligations)assertTrue(funds.settle(id,credit));accounting.project(locked);});
        var settled=balances(id);assertEquals(new BigDecimal("499.85"),settled.settled());assertEquals(new BigDecimal("0.00"),settled.reusable());assertEquals(new BigDecimal("0.00"),settled.restricted());assertEquals(new BigDecimal("500.15"),settled.reserved());
        byte[] backup=SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),null,"exec","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysqldump","--user=journal_test","--single-transaction","--skip-lock-tables","--no-tablespaces","--set-gtid-purged=OFF",SettlementJournalMySqlTests.DATABASE).getBytes(StandardCharsets.UTF_8);
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);awaitRestart();
        assertEquals(settled,balances(id));assertEquals(order,service.submit(email,input));
        time.at=NOW.plusSeconds(100000);var recovery=new AfterMarketExpiryRecovery(db,service,time);
        assertEquals(new AfterMarketExpiryRecovery.Batch(1,1,0,0,0,null),recovery.run(100,null));
        var expired=service.expire(id,order.id());assertEquals("EXPIRED",expired.status());
        assertEquals(new BigDecimal("1000.00"),cash(id));assertEquals(new BigDecimal("0.00"),balances(id).reserved());
        var report=reports.map(periods.read(email,NOW,time.at.plusSeconds(1)));
        assertEquals("UNAVAILABLE",report.directChanges().getFirst().status());assertNull(report.directChanges().getFirst().change());
        assertEquals("0.00",report.directChanges().get(1).change());
        SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),backup,"exec","--interactive","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysql","--user=journal_test",SettlementJournalMySqlTests.DATABASE);
        assertEquals(settled,balances(id));assertEquals(order,service.submit(email,input));
        assertEquals(new AfterMarketExpiryRecovery.Batch(1,1,0,0,0,null),recovery.run(100,null));
        assertEquals(expired,service.expire(id,order.id()));assertEquals(expired,service.expire(id,order.id()));assertEquals(expired,service.cancel(email,order.id()));
        assertEquals(0,recovery.run(100,null).selected());
        assertEquals(new BigDecimal("1000.00"),cash(id));assertEquals(new BigDecimal("0.00"),balances(id).reserved());
        assertEquals(report,reports.map(periods.read(email,NOW,time.at.plusSeconds(1))));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RESERVE'",Integer.class,id));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,id));
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='SETTLE'",Integer.class,id));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id=?",Integer.class,id));
    }
    @Test @Timeout(240) void retriesAndCancellationRemainIdempotentAfterRestartAndRestore()throws Exception{
        var user=new User();user.setEmail(UUID.randomUUID()+"@example.invalid");user.setRole("USER");user.setEmailVerified(true);user.setVirtualBalance(new BigDecimal("10000"));user=users.saveAndFlush(user);
        var stock=new Stock();stock.setSymbol(UUID.randomUUID().toString());stock.setInstrumentKey("NSE_EQ|"+UUID.randomUUID());stock.setExchange("NSE");stock=stocks.saveAndFlush(stock);
        String email=user.getEmail();long id=user.getId();
        var input=new AfterMarketSubmission(UUID.randomUUID().toString(),stock.getId(),stock.getInstrumentKey(),10,new BigDecimal("100"));
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        AfterMarketOrders.View original;
        try{
            var gate=new java.util.concurrent.CyclicBarrier(2);java.util.concurrent.Callable<AfterMarketOrders.View> call=()->{gate.await(10,java.util.concurrent.TimeUnit.SECONDS);return service.submit(email,input);};
            var a=pool.submit(call);var b=pool.submit(call);original=a.get(30,java.util.concurrent.TimeUnit.SECONDS);assertEquals(original,b.get(30,java.util.concurrent.TimeUnit.SECONDS));
        }finally{pool.shutdownNow();}
        assertEquals(new BigDecimal("8999.70"),cash(id));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_amo_queue WHERE user_id=?",Integer.class,id));
        byte[] dump=SettlementJournalMySqlTests.docker(Map.of(),null,"exec",SettlementJournalMySqlTests.NAME,"sh","-c","MYSQL_PWD=\"$MYSQL_PASSWORD\" exec mysqldump --user=journal_test --single-transaction --skip-comments --no-tablespaces "+SettlementJournalMySqlTests.DATABASE).getBytes(StandardCharsets.UTF_8);
        assertTrue(dump.length>1000);
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);awaitRestart();
        assertEquals(original,service.submit(email,input));
        var cancelled=service.cancel(email,original.id());assertEquals("CANCELLED",cancelled.status());assertEquals(new BigDecimal("10000.00"),cash(id));
        assertEquals(cancelled,service.cancel(email,original.id()));
        SettlementJournalMySqlTests.docker(Map.of(),dump,"exec","--interactive",SettlementJournalMySqlTests.NAME,"sh","-c","MYSQL_PWD=\"$MYSQL_PASSWORD\" exec mysql --user=journal_test "+SettlementJournalMySqlTests.DATABASE);
        assertEquals(new BigDecimal("8999.70"),cash(id));assertEquals(original,service.submit(email,input));
        assertEquals(cancelled,service.cancel(email,original.id()));assertEquals(cancelled,service.cancel(email,original.id()));
        assertEquals(new BigDecimal("10000.00"),cash(id));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RESERVE'",Integer.class,id));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,id));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id=?",Integer.class,id));
        var expiryInput=new AfterMarketSubmission(UUID.randomUUID().toString(),stock.getId(),stock.getInstrumentKey(),1,new BigDecimal("100"));
        var expiring=service.submit(email,expiryInput);time.at=NOW.plusSeconds(100000).minusNanos(1);
        assertEquals(expiring,service.expire(id,expiring.id()));time.at=NOW.plusSeconds(100000);
        var racers=java.util.concurrent.Executors.newFixedThreadPool(2);var gate=new java.util.concurrent.CyclicBarrier(2);
        try{
            var cancel=racers.submit(()->{gate.await(10,java.util.concurrent.TimeUnit.SECONDS);return service.cancel(email,expiring.id());});
            var expire=racers.submit(()->{gate.await(10,java.util.concurrent.TimeUnit.SECONDS);return service.expire(id,expiring.id());});
            var terminal=cancel.get(30,java.util.concurrent.TimeUnit.SECONDS);assertEquals(terminal,expire.get(30,java.util.concurrent.TimeUnit.SECONDS));
            assertTrue(List.of("CANCELLED","EXPIRED").contains(terminal.status()));assertEquals(terminal,service.expire(id,expiring.id()));
        }finally{racers.shutdownNow();}
        assertEquals(new BigDecimal("10000.00"),cash(id));
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RESERVE'",Integer.class,id));
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,id));
    }
    Long openingOwner,openingStock;
    @AfterEach void cleanOpeningFixture(){if(openingOwner==null)return;for(String table:List.of("paper_fills","paper_tickets","orders","holdings","paper_amo_queue"))db.update("DELETE FROM "+table+" WHERE user_id=?",openingOwner);SettlementTestCleanup.account(db,openingOwner);users.deleteById(openingOwner);if(openingStock!=null)stocks.deleteById(openingStock);openingOwner=null;openingStock=null;}
    byte[] backup()throws Exception{return SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),null,"exec","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysqldump","--user=journal_test","--single-transaction","--skip-lock-tables","--no-tablespaces","--set-gtid-purged=OFF",SettlementJournalMySqlTests.DATABASE).getBytes(StandardCharsets.UTF_8);}
    void restore(byte[] snapshot)throws Exception{SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),snapshot,"exec","--interactive","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysql","--user=journal_test",SettlementJournalMySqlTests.DATABASE);}
    Map<String,List<Map<String,Object>>> executionSnapshot(long user){var result=new LinkedHashMap<String,List<Map<String,Object>>>();for(String table:List.of("paper_amo_queue","paper_tickets","paper_fills","orders","holdings","settlement_accounts","settlement_journal","settlement_allocations","settlement_lots","settlement_lot_events","settlement_obligations"))result.put(table,db.queryForList("SELECT * FROM "+table+" WHERE user_id=? ORDER BY 1,2",user));return result;}
    @Test @Timeout(300) void openingFillRollbackRestartAndQueuedAndFilledRestoreRemainExactlyOnce()throws Exception{
        var user=new User();user.setEmail(UUID.randomUUID()+"@example.invalid");user.setRole("USER");user.setEmailVerified(true);user.setVirtualBalance(new BigDecimal("10000"));user=users.saveAndFlush(user);
        var stock=new Stock();stock.setSymbol(UUID.randomUUID().toString());stock.setInstrumentKey("NSE_EQ|"+UUID.randomUUID());stock.setExchange("NSE");stock=stocks.saveAndFlush(stock);
        long owner=user.getId();String email=user.getEmail();openingOwner=owner;openingStock=stock.getId();
        var day=LocalDate.of(2026,11,30);calendar.activate(new ReviewedCalendar("NSE","EQUITY","https://example.invalid/amo-opening.csv","d".repeat(64),List.of(new ReviewedCalendar.Day(day,true,true,"synthetic"),new ReviewedCalendar.Day(day.plusDays(1),true,true,"synthetic"))),"TEST_OPERATOR","Synthetic opening-fill recovery dates");
        var request=new AfterMarketSubmission(UUID.randomUUID().toString(),stock.getId(),stock.getInstrumentKey(),2,new BigDecimal("100"));var queued=service.submit(email,request);time.at=NOW.plusSeconds(86400);
        var quote=new AfterMarketExecution.Evidence("NSE",stock.getInstrumentKey(),AfterMarketDispatchPolicy.LiveSession.OPEN,time.at,new BigDecimal("90.00"),time.at);
        var savedQueued=service.inspectRequest(email,request.requestId());assertEquals("QUEUED",savedQueued.status());assertEquals(savedQueued,service.inspect(email,queued.id()));
        var original=executionSnapshot(owner);byte[] queuedBackup=backup();
        db.execute("ALTER TABLE paper_fills ADD CONSTRAINT amo_mysql_fill_failure CHECK(quantity<>2)");
        try{var violation=assertThrows(org.springframework.dao.DataAccessException.class,()->openingExecution.execute(owner,queued.id(),quote));var sql=assertInstanceOf(java.sql.SQLException.class,violation.getMostSpecificCause());assertEquals(3819,sql.getErrorCode());assertEquals(original,executionSnapshot(owner));assertEquals(new BigDecimal("9799.94"),cash(owner));}
        finally{db.execute("ALTER TABLE paper_fills DROP CHECK amo_mysql_fill_failure");}
        assertEquals("FILLED",openingExecution.execute(owner,queued.id(),quote).status());assertEquals(new BigDecimal("9819.95"),cash(owner));assertEquals(new BigDecimal("0.00"),balances(owner).reserved());
        var savedFilled=service.inspectRequest(email,request.requestId());assertEquals("FILLED",savedFilled.status());
        db.update("UPDATE paper_fills SET fee=fee+0.01 WHERE ticket_id=?",queued.id());
        try{assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.inspectRequest(email,request.requestId())).getStatusCode().value());}
        finally{db.update("UPDATE paper_fills SET fee=fee-0.01 WHERE ticket_id=?",queued.id());}
        assertEquals(savedFilled,service.inspectRequest(email,request.requestId()));
        var filled=executionSnapshot(owner);byte[] filledBackup=backup();
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);awaitRestart();
        assertEquals(filled,executionSnapshot(owner));assertOpeningProjection(email,queued.id());assertEquals(savedFilled,service.inspectRequest(email,request.requestId()));assertEquals("FILLED",openingExecution.execute(owner,queued.id(),null).status());assertEquals("FILLED",service.cancel(email,queued.id()).status());assertEquals(filled,executionSnapshot(owner));
        restore(queuedBackup);assertEquals(original,executionSnapshot(owner));assertEquals(savedQueued,service.inspectRequest(email,request.requestId()));assertEquals(queued,service.submit(email,request));
        var sourceReads=new java.util.concurrent.atomic.AtomicInteger();
        AfterMarketWorker.Sources source=(stockId,key)->{
            assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());
            sourceReads.incrementAndGet();assertEquals(quote.instrumentKey(),key);return quote;
        };
        var batch=new AfterMarketWorker(db,openingExecution,source,time).run(1,null);
        assertEquals(1,batch.selected());assertEquals(1,batch.filled());assertEquals(0,batch.failed());assertNull(batch.next());
        assertEquals(0,new AfterMarketWorker(db,openingExecution,source,time).run(1,null).selected());
        assertEquals(1,sourceReads.get());
        assertEquals(new BigDecimal("9819.95"),cash(owner));assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id=?",Integer.class,owner));assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_fills WHERE user_id=?",Integer.class,owner));
        restore(filledBackup);assertEquals(filled,executionSnapshot(owner));assertEquals(savedFilled,service.inspectRequest(email,request.requestId()));assertEquals("FILLED",openingExecution.execute(owner,queued.id(),null).status());assertEquals(filled,executionSnapshot(owner));assertEquals(new BigDecimal("9819.95"),cash(owner));
    }
    void assertOpeningProjection(String email,String queue){
        var view=service.inspect(email,queue);assertEquals("FILLED",view.status());assertEquals(new BigDecimal("90.00"),view.fillPrice());assertEquals(new BigDecimal("0.05"),view.fillFee());assertEquals(new BigDecimal("0.00"),view.reservedCash());assertEquals(view,service.list(email,25,0).getFirst());
    }
}
