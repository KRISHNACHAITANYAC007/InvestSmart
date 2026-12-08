package com.example.investsmart.settlement;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import com.example.investsmart.trading.*;
import com.example.investsmart.dto.*;
import com.example.investsmart.reports.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

/** Full service path on a unique disposable loopback MySQL container. No real market or retained-account inputs. */
@SpringBootTest(properties={"spring.sql.init.mode=always","spring.sql.init.schema-locations=file:deploy/mysql-init/001-app-schema.sql,file:deploy/mysql-init/002-security-schema.sql","spring.jpa.hibernate.ddl-auto=validate","investsmart.security.initialize-schema=false"})
@ActiveProfiles("test") @Import(BasketServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_BASKET_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class BasketServiceMySqlTests {
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00Z");
    static String databaseUrl;
    static class Source implements AfterMarketListingEligibility,AfterMarketExecution.Sessions {
        public Optional<Evidence> current(String exchange,String key){
            return Optional.of(new Evidence(exchange,key,exchange+"_EQ","EQ","amo-listing-v1:"+"a".repeat(64),NOW,NOW.plusSeconds(600),true));
        }
        public BrokerOrderRules.Terms requireOrder(String exchange,AfterMarketSubmission request,Instant now){
            var result=new BrokerOrderRules.Terms(requireVersion(exchange,request.instrumentKey(),now),BrokerOrderRules.TickUnit.RUPEES,new BigDecimal("0.05"),1,10000);
            result.validate(request);return result;
        }
        public Optional<AfterMarketOrders.Session> current(String exchange,Instant now){
            return Optional.of(new AfterMarketOrders.Session(exchange,"synthetic-session",new AfterMarketDispatchPolicy.Window(NOW.minusSeconds(600),NOW.plusSeconds(600))));
        }
    }
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry)throws Exception{
        SettlementJournalMySqlTests.startStable();var source=SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120));databaseUrl=source.getUrl();
        registry.add("spring.datasource.url",source::getUrl);registry.add("spring.datasource.username",source::getUsername);
        registry.add("spring.datasource.password",source::getPassword);registry.add("spring.datasource.driver-class-name",()->"com.mysql.cj.jdbc.Driver");
        registry.add("spring.jpa.database-platform",()->"org.hibernate.dialect.MySQLDialect");
    }
    @AfterAll static void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    @org.springframework.boot.test.context.TestConfiguration static class Config {
        @Bean Source basketSource(){return new Source();}
        @Bean @Primary Clock basketClock(){return Clock.fixed(NOW,ZoneOffset.UTC);}
        @Bean BasketOrders basketOrders(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,PaperPolicy policy,Clock clock,Source source){
            return new BasketOrders(users,stocks,db,accounting,settlement,policy,clock,source,source);
        }
        @Bean BasketExecution basketExecution(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,SettlementCalendar calendar,Clock clock,Source source,BasketOrders orders){
            return new BasketExecution(users,db,accounting,settlement,calendar,source,source,clock,orders);
        }
        @Bean AfterMarketOrders basketCompetingAmo(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting accounting,PaperPolicy policy,Clock clock,Source source){
            return new AfterMarketOrders(users,stocks,db,accounting,policy,clock,exchange->Optional.of(new AfterMarketOrders.Session(exchange,"synthetic-next-session",new AfterMarketDispatchPolicy.Window(NOW.plusSeconds(86400),NOW.plusSeconds(87000)))),source);
        }
    }
    @MockitoBean com.example.investsmart.market.MarketDataService market;
    @MockitoBean com.example.investsmart.service.NseMarketSessionService sessions;
    @MockitoBean com.example.investsmart.options.OptionMarket options;
    @Autowired BasketOrders baskets;@Autowired BasketExecution execution;@Autowired AfterMarketOrders amo;
    @Autowired UserRepository users;@Autowired StockRepository stocks;@Autowired JdbcTemplate db;@Autowired javax.sql.DataSource pooledSource;
    @Autowired SettlementStatus settlement;@Autowired SettlementAccounting accounting;@Autowired SettlementCalendar calendar;
    @Autowired PlatformTransactionManager transactions;@Autowired JournalPeriodService periods;@Autowired JournalPeriodReportMapper reports;
    @Autowired ExecutionFeePeriodService fees;
    @Autowired com.example.investsmart.security.AdminService admin;
    private User user(){
        var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(new BigDecimal("1000.00"));
        return users.saveAndFlush(u);
    }
    private Stock stock(String symbol,String isin){
        var s=new Stock();s.setSymbol(symbol);s.setInstrumentKey("NSE_EQ|"+symbol);s.setExchange("NSE");s.setIsin(isin);return stocks.saveAndFlush(s);
    }
    private int count(String table,long id){return db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,id);}
    private BasketSubmission input(String request,Stock first,Stock second,int quantity){
        return new BasketSubmission(request,List.of(new PaperBasketPreview.Leg(first.getId(),first.getInstrumentKey(),quantity,new BigDecimal("100.00")),
                new PaperBasketPreview.Leg(second.getId(),second.getInstrumentKey(),1,new BigDecimal("200.00"))));
    }
    private <T> List<T> race(Callable<T> one,Callable<T> two)throws Exception{
        var pool=Executors.newFixedThreadPool(2);var barrier=new CyclicBarrier(2);
        try{
            var a=pool.submit(()->{barrier.await(10,TimeUnit.SECONDS);return one.call();});
            var b=pool.submit(()->{barrier.await(10,TimeUnit.SECONDS);return two.call();});
            return List.of(a.get(30,TimeUnit.SECONDS),b.get(30,TimeUnit.SECONDS));
        }finally{pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
    }
    private int attempt(Runnable action){try{action.run();return 200;}catch(ResponseStatusException rejected){return rejected.getStatusCode().value();}}
    private byte[] backup()throws Exception{return SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),null,"exec","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysqldump","--user=journal_test","--single-transaction","--skip-lock-tables","--no-tablespaces","--set-gtid-purged=OFF",SettlementJournalMySqlTests.DATABASE).getBytes(StandardCharsets.UTF_8);}
    private void restore(byte[] dump)throws Exception{SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),dump,"exec","--interactive","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysql","--user=journal_test",SettlementJournalMySqlTests.DATABASE);}
    private Map<String,Object> snapshot(long owner){
        var result=new LinkedHashMap<String,Object>();
        for(String table:List.of("paper_baskets","paper_basket_legs","paper_amo_queue","paper_tickets","paper_fills","orders","holdings","settlement_accounts","settlement_journal","settlement_allocations","settlement_allocation_events","settlement_lots","settlement_lot_events","settlement_obligations"))
            result.put(table,db.queryForList("SELECT * FROM "+table+" WHERE user_id=? ORDER BY 1,2",owner));
        result.put("wallet",db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,owner));return result;
    }
    private JournalPeriodReport report(String email){return reports.map(periods.read(email,NOW,NOW.plusSeconds(1)));}
    private void cash(long owner,String available,String reserved){
        assertEquals(new BigDecimal(available),settlement.summary(owner).purchasable());
        assertEquals(new BigDecimal(reserved),settlement.summary(owner).reserved());
        assertEquals(new BigDecimal(available),db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,owner));
    }
    private void exactReport(String email,String otherEmail){
        var report=report(email);
        for(var changes:List.of(report.directChanges(),report.groupedChanges())){
            assertEquals("-180.05",changes.getFirst().change(),changes::toString);assertEquals("0.00",changes.getLast().change(),changes::toString);
            assertTrue(changes.stream().allMatch(c->"VERIFIED_SUPPLIED_CHANGE".equals(c.status())));
        }
        assertEquals(1,report.rows().stream().filter(row->"PURCHASE_LOT".equals(row.action())&&"LOT_ACQUISITION_METADATA".equals(row.interpretationStatus())).count());
        assertFalse(report.coverage().completeFinancialHistory());
        assertTrue(report.unavailableScopes().stream().allMatch(s->"UNAVAILABLE".equals(s.status())));
        assertTrue(periods.read(otherEmail,NOW,NOW.plusSeconds(1)).entries().isEmpty());
        var evidence=fees.read(email,NOW,NOW.plusSeconds(1));
        assertEquals(1,evidence.selectedFills().size());assertEquals(1,evidence.tickets().size());
        assertEquals(TicketFeeSliceEvidence.Status.MATCHED_TICKET_SLICE,evidence.tickets().getFirst().status());
        assertEquals(new BigDecimal("0.05"),evidence.tickets().getFirst().selectedFee());
        assertTrue(fees.read(otherEmail,NOW,NOW.plusSeconds(1)).selectedFills().isEmpty());
        assertFalse(evidence.completeFinancialHistory());
    }
    @Test @Timeout(120) void simultaneousAmoAndBasketReservationsConserveSharedCashThroughPartialFill()throws Exception{
        var owner=user();var foreign=user();long uid=owner.getId();String email=owner.getEmail();
        var first=stock("MIXEDBASKETA","INE000000091");var second=stock("MIXEDBASKETB","INE000000092");
        new TransactionTemplate(transactions).executeWithoutResult(tx->accounting.prepare(users.findByIdForUpdate(uid).orElseThrow()));
        var day=LocalDate.of(2026,12,7);
        calendar.activate(new ReviewedCalendar("NSE","EQUITY","https://example.invalid/basket-synthetic.csv","d".repeat(64),
            List.of(new ReviewedCalendar.Day(day,true,true,"synthetic"),new ReviewedCalendar.Day(day.plusDays(1),true,true,"synthetic"))),"TEST_OPERATOR","Synthetic basket dates");
        var basketRequest=input("mixed-basket-reserve-01",first,second,2);
        var amoRequest=new AfterMarketSubmission("mixed-amo-reserve-0001",first.getId(),first.getInstrumentKey(),3,new BigDecimal("100.00"));
        new TransactionTemplate(transactions).executeWithoutResult(tx->accounting.prepare(users.findByIdForUpdate(foreign.getId()).orElseThrow()));
        var foreignRequest=new AfterMarketSubmission("retained-amo-reserve-01",first.getId(),first.getInstrumentKey(),1,new BigDecimal("100.00"));
        var retainedOrder=amo.submit(foreign.getEmail(),foreignRequest);
        var retained=snapshot(foreign.getId());var retainedReport=report(foreign.getEmail());
        var outcomes=race(()->attempt(()->baskets.submit(email,basketRequest)),()->attempt(()->amo.submit(email,amoRequest)));
        assertEquals(List.of(200,200),outcomes);
        cash(uid,"299.79","700.21");
        var basket=baskets.submit(email,basketRequest);var queued=amo.submit(email,amoRequest);
        assertEquals(1,count("paper_baskets",uid));assertEquals(1,count("paper_amo_queue",uid));
        cash(uid,"299.79","700.21");
        var quote=new AfterMarketExecution.Evidence("NSE",first.getInstrumentKey(),AfterMarketDispatchPolicy.LiveSession.OPEN,NOW,new BigDecimal("90.00"),NOW);
        assertEquals("EXECUTED",execution.execute(uid,basket.id(),basket.legs().getFirst().id(),quote).reason());
        cash(uid,"319.80","500.15");
        var actor=user();actor.setRole("ADMIN");actor=users.saveAndFlush(actor);
        String actorEmail=actor.getEmail(),session=UUID.randomUUID().toString();Instant current=Instant.now();
        var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var deletion=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+uid);
        deletion.setAttribute("sessionId",session);
        var mixed=snapshot(uid);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            assertTrue(admin.deleteUser(actorEmail,uid,email,"synthetic mixed reservation rollback",deletion)>0);
            for(String table:List.of("paper_baskets","paper_basket_legs","paper_amo_queue","paper_fills","settlement_allocations","settlement_journal"))
                assertEquals(0,count(table,uid));
            tx.setRollbackOnly();
        });
        assertTrue(users.existsById(uid));assertEquals(mixed,snapshot(uid));assertEquals(retained,snapshot(foreign.getId()));
        assertEquals("PARTIAL_SUCCESS",baskets.cancel(email,basket.id()).status());
        cash(uid,"519.86","300.09");
        assertEquals(queued,amo.submit(email,amoRequest));
        assertEquals("CANCELLED",amo.cancel(email,queued.id()).status());
        cash(uid,"819.95","0.00");
        var terminal=snapshot(uid);
        assertEquals("PARTIAL_SUCCESS",baskets.cancel(email,basket.id()).status());
        assertEquals("CANCELLED",amo.cancel(email,queued.id()).status());
        assertEquals(terminal,snapshot(uid));
        assertEquals(retained,snapshot(foreign.getId()));
        assertEquals(retainedReport,report(foreign.getEmail()));
        assertTrue(fees.read(foreign.getEmail(),NOW,NOW.plusSeconds(1)).selectedFills().isEmpty());
        var untouched=user();exactReport(email,untouched.getEmail());
        assertEquals(1,count("paper_fills",uid));assertEquals(1,count("settlement_lots",uid));
        var nextBasket=baskets.submit(email,input("mixed-delete-basket-01",first,second,1));
        var nextAmo=amo.submit(email,new AfterMarketSubmission("mixed-delete-amo-0001",first.getId(),first.getInstrumentKey(),1,new BigDecimal("100.00")));
        assertEquals("RESERVED",nextBasket.status());assertEquals("QUEUED",nextAmo.status());
        assertTrue(admin.deleteUser(actorEmail,uid,email,"synthetic mixed reservation deletion",deletion)>0);
        assertFalse(users.existsById(uid));
        for(String table:List.of("paper_baskets","paper_basket_legs","paper_amo_queue","paper_tickets","paper_fills","orders","holdings","settlement_accounts","settlement_journal","settlement_allocations","settlement_allocation_events","settlement_lots","settlement_lot_events","settlement_obligations"))
            assertEquals(0,count(table,uid));
        assertEquals(retained,snapshot(foreign.getId()));
        assertEquals(retainedOrder,amo.submit(foreign.getEmail(),foreignRequest));
        assertEquals("CANCELLED",amo.cancel(foreign.getEmail(),retainedOrder.id()).status());
        cash(foreign.getId(),"1000.00","0.00");
    }

    @Test @Timeout(300) void competingCashDuplicateFillAndQueuedAndFilledRestoreReconcile()throws Exception{
        assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        var owner=user();var other=user();var first=stock("BASKETA","INE000000001");var second=stock("BASKETB","INE000000002");
        long id=owner.getId();String email=owner.getEmail();
        new TransactionTemplate(transactions).executeWithoutResult(tx->accounting.prepare(users.findByIdForUpdate(id).orElseThrow()));
        var day=LocalDate.of(2026,12,7);
        calendar.activate(new ReviewedCalendar("NSE","EQUITY","https://example.invalid/basket-synthetic.csv","d".repeat(64),List.of(new ReviewedCalendar.Day(day,true,true,"synthetic"),new ReviewedCalendar.Day(day.plusDays(1),true,true,"synthetic"))),"TEST_OPERATOR","Synthetic basket dates");
        var large=input("basket-mysql-compete-01",first,second,4);
        var queuedAmo=new AfterMarketSubmission("amo-mysql-compete-0001",first.getId(),first.getInstrumentKey(),6,new BigDecimal("100.00"));
        var competed=race(()->attempt(()->baskets.submit(email,large)),()->attempt(()->amo.submit(email,queuedAmo)));
        assertEquals(List.of(200,400),competed.stream().sorted().toList());
        assertEquals(1,count("paper_baskets",id)+count("paper_amo_queue",id));cash(id,"399.82","600.18");
        if(competed.getFirst()==200){var winner=baskets.submit(email,large);assertEquals("CANCELLED",baskets.cancel(email,winner.id()).status());}
        else{var winner=amo.submit(email,queuedAmo);assertEquals("CANCELLED",amo.cancel(email,winner.id()).status());}
        cash(id,"1000.00","0.00");
        var request=input("basket-mysql-recovery-01",first,second,2);
        var submitted=race(()->baskets.submit(email,request),()->baskets.submit(email,request));
        assertEquals(submitted.getFirst(),submitted.getLast());var basket=submitted.getFirst();String leg=basket.legs().getFirst().id();
        cash(id,"599.88","400.12");var original=snapshot(id);
        var savedQueued=baskets.inspect(email,basket.id());assertEquals("RESERVED",savedQueued.status());
        assertEquals("100.00",savedQueued.legs().getFirst().limitPrice());assertEquals(2,savedQueued.legs().getFirst().quantity());
        assertTrue(baskets.list(email,25,0).contains(savedQueued));assertTrue(baskets.list(other.getEmail(),25,0).isEmpty());
        assertEquals(404,attempt(()->baskets.inspect(other.getEmail(),basket.id())));
        assertEquals(savedQueued,baskets.inspectRequest(email,request.requestId()));
        assertEquals(404,attempt(()->baskets.inspectRequest(other.getEmail(),request.requestId())));
        String fingerprint=db.queryForObject("SELECT payload_sha256 FROM paper_baskets WHERE id=?",String.class,basket.id());
        db.update("UPDATE paper_baskets SET payload_sha256=? WHERE id=?","0".repeat(64),basket.id());
        try{assertEquals(503,attempt(()->baskets.inspectRequest(email,request.requestId())));
            assertEquals(503,attempt(()->baskets.list(email,25,0)));}
        finally{db.update("UPDATE paper_baskets SET payload_sha256=? WHERE id=?",fingerprint,basket.id());}
        assertEquals(original,snapshot(id));byte[] queued=backup();assertTrue(queued.length>1000);
        var quote=new AfterMarketExecution.Evidence("NSE",first.getInstrumentKey(),AfterMarketDispatchPolicy.LiveSession.OPEN,NOW,new BigDecimal("90.00"),NOW);
        var fills=race(()->execution.execute(id,basket.id(),leg,quote),()->execution.execute(id,basket.id(),leg,quote));
        assertEquals(List.of("EXECUTED","TERMINAL"),fills.stream().map(BasketExecution.Outcome::reason).sorted().toList());
        assertTrue(fills.stream().allMatch(f->"FILLED".equals(f.status())));
        cash(id,"619.89","200.06");assertEquals(1,count("paper_fills",id));assertEquals(1,count("settlement_lots",id));
        var completed=baskets.cancel(email,basket.id());assertEquals("PARTIAL_SUCCESS",completed.status());cash(id,"819.95","0.00");
        var savedFinished=baskets.inspect(email,basket.id());assertEquals("PARTIAL_SUCCESS",savedFinished.status());
        assertEquals("FILLED",savedFinished.legs().getFirst().status());assertEquals("CANCELLED",savedFinished.legs().getLast().status());
        assertEquals("90.00",savedFinished.legs().getFirst().fillPrice());assertEquals("180.00",savedFinished.legs().getFirst().fillValue());assertEquals("0.05",savedFinished.legs().getFirst().fillFee());assertNull(savedFinished.legs().getLast().fillPrice());
        exactReport(email,other.getEmail());var selected=report(email);var finished=snapshot(id);byte[] filled=backup();
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(finished,snapshot(id));assertEquals(savedFinished,baskets.inspectRequest(email,request.requestId()));assertEquals(completed,baskets.submit(email,request));
        assertEquals("TERMINAL",execution.execute(id,basket.id(),leg,null).reason());assertEquals(finished,snapshot(id));
        assertEquals(selected,report(email));exactReport(email,other.getEmail());
        restore(queued);assertEquals(original,snapshot(id));assertEquals(savedQueued,baskets.inspect(email,basket.id()));assertEquals(savedQueued,baskets.inspectRequest(email,request.requestId()));assertEquals(basket,baskets.submit(email,request));cash(id,"599.88","400.12");
        var sourceReads=new java.util.concurrent.atomic.AtomicInteger();
        AfterMarketWorker.Sources source=(stockId,key)->{
            assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());
            sourceReads.incrementAndGet();
            return first.getInstrumentKey().equals(key)?quote:null;
        };
        var page=new BasketWorker(db,execution,source,Clock.fixed(NOW,ZoneOffset.UTC)).run(1,null);
        assertEquals(1,page.selected());assertNotNull(page.next());
        var resumed=new BasketWorker(db,execution,source,Clock.fixed(NOW,ZoneOffset.UTC)).run(1,page.next());
        assertEquals(1,resumed.selected());assertNull(resumed.next());
        assertEquals(1,page.filled()+resumed.filled());assertEquals(1,page.waiting()+resumed.waiting());
        assertEquals(0,page.failed()+resumed.failed());assertEquals(2,sourceReads.get());
        cash(id,"619.89","200.06");
        assertEquals(completed,baskets.cancel(email,basket.id()));cash(id,"819.95","0.00");
        assertEquals(0,new BasketWorker(db,execution,source,Clock.fixed(NOW,ZoneOffset.UTC)).run(100,null).selected());
        assertEquals(2,sourceReads.get());
        assertEquals(1,count("orders",id));assertEquals(1,count("paper_tickets",id));assertEquals(1,count("paper_fills",id));assertEquals(1,count("settlement_lots",id));
        exactReport(email,other.getEmail());
        restore(filled);assertEquals(finished,snapshot(id));assertEquals(savedFinished,baskets.inspect(email,basket.id()));assertEquals(savedFinished,baskets.inspectRequest(email,request.requestId()));assertEquals(404,attempt(()->baskets.inspectRequest(other.getEmail(),request.requestId())));assertEquals(completed,baskets.cancel(email,basket.id()));
        assertEquals("TERMINAL",execution.execute(id,basket.id(),leg,null).reason());assertEquals(finished,snapshot(id));assertEquals(selected,report(email));
        exactReport(email,other.getEmail());
    }
}
