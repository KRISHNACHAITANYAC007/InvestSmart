package com.example.investsmart.settlement;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import com.example.investsmart.trading.*;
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
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.sql.init.mode=always","spring.sql.init.schema-locations=file:deploy/mysql-init/001-app-schema.sql,file:deploy/mysql-init/002-security-schema.sql","spring.jpa.hibernate.ddl-auto=validate","investsmart.security.initialize-schema=false","spring.mail.host="})
@ActiveProfiles("test") @Import(SecuredOptionAssignmentServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_SECURED_ASSIGN_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class SecuredOptionAssignmentServiceMySqlTests {
    static String databaseUrl;
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00Z");
    static final LocalDate DATE=LocalDate.of(2026,12,7);
    static final String KEY="NSE_EQ|INE123456789";
    static class Source implements CoveredCallPositions.EvidenceSource{
        volatile boolean unavailable;
        volatile String calendar;
        volatile String execution="synthetic-execution";
        public Optional<CoveredCallPositions.Evidence> current(long uid,CoveredCallPositions.Request r,Instant now){
            if(unavailable)return Optional.empty();
            return Optional.of(new CoveredCallPositions.Evidence(uid,r.requestId(),new SecuredOptionCoverage.Contract(r.contractKey(),KEY,SecuredOptionCoverage.Type.COVERED_CALL,5,100,money("50.00"),DATE.plusDays(10),true),
                r.units(),DATE,money("2.00"),money("0.05"),r.units(),money("25.00"),money("3.00"),"contract","session","collateral",execution,calendar,true,NOW,NOW.minusSeconds(600),NOW.plusSeconds(600)));
        }
    }
    static class CloseSource implements SecuredOptionEarlyClosure.Source{
        volatile boolean unavailable;
        volatile String calendar,execution="synthetic-close";
        public Optional<SecuredOptionEarlyClosure.Evidence> current(long uid,SecuredOptionEarlyClosure.Kind kind,String id,Instant now){
            if(unavailable)return Optional.empty();
            String key=kind==SecuredOptionEarlyClosure.Kind.COVERED_CALL?"NSE_FO|12345":"NSE_FO|12346";
            return Optional.of(new SecuredOptionEarlyClosure.Evidence(uid,id,kind,key,"contract",10,DATE,money("4.00"),money("2.00"),"fee",calendar,execution,true,NOW.minusSeconds(600),NOW.plusSeconds(600),NOW,NOW));
        }
    }
    static final Instant EXPIRY_NOW=Instant.parse("2026-12-17T12:00:00Z");
    static class ExpirySource implements SecuredOptionExpiry.Source{
        volatile boolean unavailable,assigned;
        volatile String calendar,execution="synthetic-expiry";
        public Optional<SecuredOptionExpiry.Evidence> current(long uid,SecuredOptionEarlyClosure.Kind kind,String id,Instant now){
            if(unavailable)return Optional.empty();
            String key=kind==SecuredOptionEarlyClosure.Kind.COVERED_CALL?"NSE_FO|12345":"NSE_FO|12346";
            return Optional.of(new SecuredOptionExpiry.Evidence(uid,kind,id,key,"contract",10,DATE.plusDays(10),!assigned,money("2.00"),"fee",calendar,execution,
                EXPIRY_NOW.minusSeconds(600),EXPIRY_NOW.minusSeconds(300),EXPIRY_NOW));
        }
    }
    static class AssignmentSource implements SecuredOptionAssignment.Source{
        volatile boolean missing,unposted;
        volatile String calendar,execution="assignment-execution",transfer="assignment-transfer";
        public Optional<SecuredOptionAssignment.Evidence> current(long uid,SecuredOptionEarlyClosure.Kind kind,String id,Instant now){
            if(missing)return Optional.empty();
            boolean call=kind==SecuredOptionEarlyClosure.Kind.COVERED_CALL;
            return Optional.of(new SecuredOptionAssignment.Evidence(uid,kind,id,call?"NSE_FO|12345":"NSE_FO|12346","contract",KEY,10,DATE.plusDays(10),DATE.plusDays(10),
                money("50.00"),money(call?"0.00":"500.00"),money(call?"500.00":"0.00"),call?10:0,call?0:10,true,!unposted,money("2.00"),
                "fee",calendar,execution,transfer,EXPIRY_NOW.minusSeconds(900),EXPIRY_NOW.minusSeconds(600),EXPIRY_NOW.minusSeconds(300),EXPIRY_NOW));
        }
    }
    // Controlled synthetic ledger time: later paper sale occurs after the reviewed assignment date.
    static final class TestClock extends Clock{
        private volatile Instant current=NOW;
        public ZoneId getZone(){return ZoneOffset.UTC;}
        public Clock withZone(ZoneId zone){return Clock.fixed(current,zone);}
        public Instant instant(){return current;}
        void at(Instant instant){current=instant;}
    }
    static class MixedFutureSource extends FuturesServiceMySqlTests.Source{
        volatile String calendar;
        Optional<FuturesEarlyClosure.Evidence> closing(String id,Instant now){
            if(unavailable)return Optional.empty();
            // Previously executed reviewed closure posted during later recovery; do not invent a new expiry-day price.
            return Optional.of(new FuturesEarlyClosure.Evidence(id,"NSE_FO|12347","synthetic-contract",
                FuturesMarkPolicy.Side.SHORT,10,DATE,money("90.00"),money("3.00"),calendar,
                "mixed-reviewed-future-close",true,NOW.minusSeconds(600),NOW.plusSeconds(600),NOW,NOW));
        }
    }
    @TestConfiguration static class Config{
        @Bean MixedFutureSource mixedFutureSource(){return new MixedFutureSource();}
        @Bean FuturesPositions mixedFutures(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,Clock clock,MixedFutureSource source){
            return new FuturesPositions(u,d,a,s,clock,source);
        }
        @Bean FuturesEarlyClosure mixedFutureClosure(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,Clock clock,MixedFutureSource source){
            return new FuturesEarlyClosure(u,d,a,s,clock,source::closing,source::review);
        }
        @Bean SecuredOptionStatus positionStatus(UserRepository u,JdbcTemplate d){return new SecuredOptionStatus(u,d);}
        @Bean AssignmentSource assignmentSource(){return new AssignmentSource();}
        @Bean SecuredOptionAssignment assignments(UserRepository u,StockRepository stocks,HoldingRepository h,OrderRepository o,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementLots lots,AssignmentSource source){
            return new SecuredOptionAssignment(u,stocks,h,o,d,a,s,lots,Clock.fixed(EXPIRY_NOW,ZoneOffset.UTC),source);
        }
        @Bean ExpirySource expirySource(){return new ExpirySource();}
        @Bean SecuredOptionExpiry expiries(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementLots lots,ExpirySource source){
            return new SecuredOptionExpiry(u,d,a,s,lots,Clock.fixed(EXPIRY_NOW,ZoneOffset.UTC),source);
        }
        @Bean CloseSource closeSource(){return new CloseSource();}
        @Bean SecuredOptionEarlyClosure closures(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementCalendar c,Clock clock,CloseSource source){
            return new SecuredOptionEarlyClosure(u,d,a,s,c,clock,source);
        }
        @Bean Source callSource(){return new Source();}
        @Bean @Primary TestClock callClock(){return new TestClock();}
        @Bean CoveredCallPositions callPositions(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementCalendar c,Clock clock,Source source,StockRepository stocks,SettlementLots lots){
            return new CoveredCallPositions(u,d,a,s,c,clock,source,stocks,lots);
        }
        @Bean SecuredPutPositions putPositions(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementCalendar c,Clock clock,Source source){
            return new SecuredPutPositions(u,d,a,s,c,clock,(uid,r,now)->Optional.of(new SecuredPutPositions.Evidence(uid,r.requestId(),
                new SecuredOptionCoverage.Contract(r.contractKey(),KEY,SecuredOptionCoverage.Type.CASH_SECURED_PUT,5,100,money("50.00"),DATE.plusDays(10),true),
                r.units(),DATE,money("2.00"),money("0.05"),money("500.00"),money("3.00"),"contract","session","collateral",source.execution,source.calendar,true,NOW,NOW.minusSeconds(600),NOW.plusSeconds(600))));
        }
    }
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry)throws Exception{
        SettlementJournalMySqlTests.startStable();var source=SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120));databaseUrl=source.getUrl();
        registry.add("spring.datasource.url",source::getUrl);registry.add("spring.datasource.username",source::getUsername);
        registry.add("spring.datasource.password",source::getPassword);registry.add("spring.datasource.driver-class-name",()->"com.mysql.cj.jdbc.Driver");
        registry.add("spring.jpa.database-platform",()->"org.hibernate.dialect.MySQLDialect");
    }
    @AfterAll static void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}

    @MockitoBean com.example.investsmart.market.MarketDataService market;
    @MockitoBean com.example.investsmart.service.NseMarketSessionService sessions;
    @MockitoBean com.example.investsmart.options.OptionMarket options;
    @Autowired UserRepository users;@Autowired JdbcTemplate db;@Autowired SettlementAccounting accounting;@Autowired SettlementStatus settlement;
    @Autowired TestClock testClock;
    @Autowired SettlementFunds funds;
    @Autowired SettlementCalendar calendar;@Autowired PlatformTransactionManager transactions;@Autowired CoveredCallPositions calls;@Autowired SecuredPutPositions puts;
    @Autowired SecuredOptionStatus positionStatus;
    @Autowired com.example.investsmart.investment.ListedPortfolioService savedPortfolio;
    @Autowired com.example.investsmart.investment.SavedDerivativeService savedDerivatives;
    @Autowired CombinedTradeService combinedTrades;
    @Autowired CombinedFinancialService combinedFinancial;
    @Autowired MixedFutureSource mixedFutureSource;@Autowired FuturesPositions mixedFutures;@Autowired FuturesEarlyClosure mixedFutureClosure;
    @Autowired com.example.investsmart.reports.CombinedFinancialReportMapper combinedMapper;
    @Autowired SecuredOptionAssignment assignments;@Autowired AssignmentSource assignmentSource;
    @Autowired SecuredOptionExpiry expiries;@Autowired ExpirySource expirySource;
    @Autowired SecuredOptionEarlyClosure closures;@Autowired CloseSource closeSource;
    @Autowired Source source;@Autowired javax.sql.DataSource pooledSource;@Autowired StockRepository stocks;@Autowired HoldingRepository holdings;
    @Autowired com.example.investsmart.security.AdminService admin;
    @Autowired SettlementLots lots;@Autowired com.example.investsmart.service.OrderService orders;
    static BigDecimal money(String value){return new BigDecimal(value);}
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(money("1000.00"));return users.saveAndFlush(u);}
    void initialize(User u){new TransactionTemplate(transactions).executeWithoutResult(s->accounting.prepare(users.findByIdForUpdate(u.getId()).orElseThrow()));}
    int count(String table,long uid){return db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,uid);}
    // These are ledger chronology fixtures, not an order-service execution claim.
    // Give each outstanding reservation its own durable owned pending equity record.
    void seedFundingOrder(User owner,String ref,String amount){
        var listing=new Stock();listing.setSymbol("FUNDING"+owner.getId()+ref.hashCode());
        listing.setInstrumentKey("NSE_EQ|FUNDING"+UUID.randomUUID().toString().replace("-","").toUpperCase(java.util.Locale.ROOT));
        listing.setExchange("NSE");listing.setCurrentPrice(money(amount));listing=stocks.saveAndFlush(listing);
        assertEquals(1,db.update("""
            INSERT INTO equity_pending_orders(id,user_id,request_id,stock_id,units,side,order_kind,
                trigger_price,reserved_cash,status,created_at,valid_date)
            VALUES(?,?,?,?,1,'BUY','LIMIT',?,?,'PENDING',?,?)
            """,ref,owner.getId(),ref,listing.getId(),money(amount),money(amount),
            java.sql.Timestamp.from(testClock.instant()),DATE.plusDays(10)));
    }
    void fundingOrderRemaining(long uid,String ref,String remaining){
        var value=money(remaining);
        assertEquals(1,db.update("UPDATE equity_pending_orders SET reserved_cash=?,status=? WHERE user_id=? AND id=?",
            value,value.signum()==0?"CANCELLED":"PENDING",uid,ref));
    }
    void addIndependentShareFixture(long uid){
        new TransactionTemplate(transactions).executeWithoutResult(t->lots.reserveDeliveredCollateral(uid,stock.getId(),"independent-share-reservation",5));
    }
    void removeIndependentShareFixture(long uid){
        // Deliberately unlinked synthetic collateral is not a valid saved portfolio.
        assertEquals(1,db.update("DELETE FROM paper_share_collateral WHERE user_id=? AND reference_id=?",uid,"independent-share-reservation"));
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
    Stock stock;
    void quote(String price){
        org.mockito.Mockito.when(market.getQuote(org.mockito.ArgumentMatchers.any(com.example.investsmart.market.MarketInstrument.class)))
            .thenAnswer(c->new com.example.investsmart.market.MarketQuote(stock.getSymbol(),money(price),null,testClock.instant().atZone(SettlementCalendar.INDIA).toLocalDateTime())
                .withInstrument(new com.example.investsmart.market.MarketInstrument(stock.getInstrumentKey(),stock.getSymbol(),"Synthetic","NSE")));
    }
    void delivered(User u,int count){
        // Synthetic paper acquisition, recorded in the normal delivered-lot ledger, with an exact aggregate projection.
        new TransactionTemplate(transactions).executeWithoutResult(s->{
            var locked=users.findByIdForUpdate(u.getId()).orElseThrow();accounting.prepare(locked);
            accounting.deliver(locked,"synthetic-delivery-"+u.getId(),stock.getId(),count,money("100.00").multiply(BigDecimal.valueOf(count)));
            var h=new Holding();h.setUser(locked);h.setStock(stock);h.setQuantity(count);holdings.saveAndFlush(h);
        });
    }
    long pledged(long uid){return new TransactionTemplate(transactions).execute(s->lots.protectedUnits(uid,stock.getId()));}
    CoveredCallPositions.Request req(String id){return new CoveredCallPositions.Request(id,"NSE_FO|12345",10);}
    SecuredPutPositions.Request putReq(String id){return new SecuredPutPositions.Request(id,"NSE_FO|12346",10);}
    void cash(long uid,String settled,String reserved,String restricted){
        cash(uid,settled,reserved,restricted,"0.00");
    }
    void cash(long uid,String settled,String reserved,String restricted,String reusable){
        var b=settlement.summary(uid);
        assertEquals(money(settled),b.settled());assertEquals(money(reserved),b.reserved());assertEquals(money(restricted),b.restricted());
        assertEquals(money(reusable),b.reusable());
        assertEquals(money(settled).add(money(reusable)),db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,uid));
    }
    Map<String,Object> snapshot(long uid){
        var rows=new LinkedHashMap<String,Object>();
        for(String table:List.of("equity_pending_orders","paper_futures_positions","paper_futures_marks","paper_futures_closures","paper_futures_decisions","paper_secured_option_assignments","paper_secured_option_expiries","paper_secured_option_closures","paper_covered_call_openings","paper_secured_put_openings","paper_share_collateral","holdings","settlement_lots","settlement_lot_events","settlement_accounts","settlement_journal","settlement_allocations","settlement_allocation_events","settlement_obligations","settlement_dependencies","orders"))
            rows.put(table,db.queryForList("SELECT * FROM "+table+" WHERE user_id=? ORDER BY 1,2,3",uid));
        rows.put("wallet",db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,uid));return rows;
    }
    @Test @Timeout(300) void savedCashMixedSourcesRollbackRestartAndRestore()throws Exception{
        var u=user();initialize(u);long uid=u.getId();
        var foreign=user();initialize(foreign);var foreignBefore=snapshot(foreign.getId());
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.withdraw(locked,"recovery-withdraw",money("980.00"));
            accounting.pending(locked,"recovery-credit-one","NSE","EQUITY",DATE,money("80.00"),false);
            accounting.pending(locked,"recovery-credit-two","NSE","EQUITY",DATE,money("70.00"),false);
            seedFundingOrder(locked,"recovery-payment","130.00");
            accounting.reserve(locked,"EQUITY_ORDER","recovery-payment",money("130.00"),true);
        });
        var initial=savedPortfolio.readCombined(u.getEmail()).cash();
        assertEquals("SAVED_BALANCE_PROJECTION",initial.status());assertEquals("0.00",initial.amounts().settledCash());
        assertEquals("40.00",initial.amounts().reusableCredit());assertEquals("130.00",initial.amounts().reservedCash());
        assertEquals(3,count("settlement_allocations",uid));
        var initialRows=snapshot(uid);
        assertThrows(IllegalStateException.class,()->new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.spend(locked,"EQUITY_ORDER","recovery-payment",money("75.00"),"PART");
            accounting.release(locked,"EQUITY_ORDER","recovery-payment",money("55.00"),"REST");
            fundingOrderRemaining(uid,"recovery-payment","0.00");
            throw new IllegalStateException("Synthetic enclosing transaction failure");
        }));
        assertEquals(initialRows,snapshot(uid));assertEquals(initial,savedPortfolio.readCombined(u.getEmail()).cash());
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.spend(locked,"EQUITY_ORDER","recovery-payment",money("75.00"),"PART");
            accounting.release(locked,"EQUITY_ORDER","recovery-payment",money("55.00"),"REST");
            fundingOrderRemaining(uid,"recovery-payment","0.00");
        });
        var closed=savedPortfolio.readCombined(u.getEmail()).cash();var closedRows=snapshot(uid);
        assertEquals("SAVED_BALANCE_PROJECTION",closed.status());assertEquals("0.00",closed.amounts().reservedCash());
        assertEquals("95.00",closed.amounts().reusableCredit());assertEquals("0.00",closed.amounts().settledCash());
        assertFalse(closed.completeFinancialHistory());assertEquals(foreignBefore,snapshot(foreign.getId()));
        byte[] dump=backup();assertTrue(dump.length>1000);
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(closedRows,snapshot(uid));assertEquals(closed,savedPortfolio.readCombined(u.getEmail()).cash());
        assertEquals(1,db.update("UPDATE settlement_accounts SET settled_cash=settled_cash+1 WHERE user_id=?",uid));
        assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());
        restore(dump);
        assertEquals(closedRows,snapshot(uid));assertEquals(closed,savedPortfolio.readCombined(u.getEmail()).cash());
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.spend(locked,"EQUITY_ORDER","recovery-payment",money("75.00"),"PART");
            accounting.release(locked,"EQUITY_ORDER","recovery-payment",money("55.00"),"REST");
            fundingOrderRemaining(uid,"recovery-payment","0.00");
        });
        assertEquals(closedRows,snapshot(uid));assertEquals(closed,savedPortfolio.readCombined(u.getEmail()).cash());
        assertEquals(foreignBefore,snapshot(foreign.getId()));
    }

    @Test @Timeout(120) void savedReusableSourceRejectsHistoricalOvercommit(){
        var u=user();initialize(u);long uid=u.getId();
        try{
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var locked=users.findByIdForUpdate(uid).orElseThrow();
                accounting.withdraw(locked,"source-prefix-withdraw",money("1000.00"));
                accounting.pending(locked,"source-prefix-credit","NSE","EQUITY",DATE,money("100.00"),false);
                seedFundingOrder(locked,"source-prefix-first","80.00");
                accounting.reserve(locked,"EQUITY_ORDER","source-prefix-first",money("80.00"),true);
            });
            testClock.at(NOW.plusSeconds(60));
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var locked=users.findByIdForUpdate(uid).orElseThrow();
                accounting.release(locked,"EQUITY_ORDER","source-prefix-first",money("80.00"),"REST");
                fundingOrderRemaining(uid,"source-prefix-first","0.00");
            });
            testClock.at(NOW.plusSeconds(120));
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var locked=users.findByIdForUpdate(uid).orElseThrow();
                seedFundingOrder(locked,"source-prefix-second","90.00");
                accounting.reserve(locked,"EQUITY_ORDER","source-prefix-second",money("90.00"),true);
            });
            var valid=savedPortfolio.readCombined(u.getEmail()).cash();var before=snapshot(uid);
            assertEquals("SAVED_BALANCE_PROJECTION",valid.status());assertEquals("10.00",valid.amounts().reusableCredit());
            assertEquals("90.00",valid.amounts().reservedCash());
            String event="RESERVE:EQUITY_ORDER:source-prefix-second";
            assertEquals(1,db.update("UPDATE settlement_journal SET occurred_at=? WHERE user_id=? AND event_key=?",java.sql.Timestamp.from(NOW.plusSeconds(30)),uid,event));
            try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
            finally{assertEquals(1,db.update("UPDATE settlement_journal SET occurred_at=? WHERE user_id=? AND event_key=?",java.sql.Timestamp.from(NOW.plusSeconds(120)),uid,event));}
            assertEquals(before,snapshot(uid));assertEquals(valid,savedPortfolio.readCombined(u.getEmail()).cash());
        }finally{testClock.at(NOW);}
    }

    @Test @Timeout(120) void savedFundingChronologyRejectsResolutionBeforeReservation(){
        var u=user();initialize(u);long uid=u.getId();
        try{
            testClock.at(NOW.plusSeconds(60));
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var locked=users.findByIdForUpdate(uid).orElseThrow();
                accounting.reserve(locked,"PAYMENT","chronology-payment",money("100.00"),false);
            });
            testClock.at(NOW.plusSeconds(120));
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var locked=users.findByIdForUpdate(uid).orElseThrow();
                accounting.spend(locked,"PAYMENT","chronology-payment",money("30.00"),"PART");
                accounting.release(locked,"PAYMENT","chronology-payment",money("70.00"),"REST");
            });
            var before=snapshot(uid);var valid=savedPortfolio.readCombined(u.getEmail()).cash();
            assertEquals("SAVED_BALANCE_PROJECTION",valid.status());assertEquals("970.00",valid.amounts().settledCash());
            String event="SPEND:PAYMENT:chronology-payment:PART";
            assertEquals(1,db.update("UPDATE settlement_journal SET occurred_at=? WHERE user_id=? AND event_key=?",java.sql.Timestamp.from(NOW.plusSeconds(30)),uid,event));
            try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
            finally{assertEquals(1,db.update("UPDATE settlement_journal SET occurred_at=? WHERE user_id=? AND event_key=?",java.sql.Timestamp.from(NOW.plusSeconds(120)),uid,event));}
            assertEquals(before,snapshot(uid));assertEquals(valid,savedPortfolio.readCombined(u.getEmail()).cash());
        }finally{testClock.at(NOW);}
    }

    @Test @Timeout(120) void savedCashConservationRejectsPairedBalanceTamperingAndPreservesDebt(){
        var u=user();initialize(u);long uid=u.getId();
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.credit(locked,"conservation-credit",money("50.00"));
            accounting.withdraw(locked,"conservation-withdraw",money("100.00"));
            accounting.pending(locked,"conservation-reusable","NSE","EQUITY",DATE,money("30.00"),false);
            accounting.fee(locked,"conservation-loss",money("1000.00"));
        });
        var before=snapshot(uid);var cash=savedPortfolio.readCombined(u.getEmail()).cash();
        assertEquals("SAVED_BALANCE_PROJECTION",cash.status());assertEquals("-20.00",cash.amounts().settledCash());
        assertEquals("20.00",cash.amounts().cashDebt());assertEquals("0.00",cash.amounts().purchasableCash());
        assertFalse(cash.completeFinancialHistory());
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            db.update("UPDATE settlement_accounts SET settled_cash=settled_cash+1 WHERE user_id=?",uid);
            db.update("UPDATE users SET virtual_balance=virtual_balance+1 WHERE id=?",uid);
        });
        try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
        finally{new TransactionTemplate(transactions).executeWithoutResult(t->{
            db.update("UPDATE settlement_accounts SET settled_cash=settled_cash-1 WHERE user_id=?",uid);
            db.update("UPDATE users SET virtual_balance=virtual_balance-1 WHERE id=?",uid);
        });}
        assertEquals(cash,savedPortfolio.readCombined(u.getEmail()).cash());assertEquals(before,snapshot(uid));
    }

    @Test @Timeout(120) void savedLegacyOpeningReservationAndExactResolution(){
        var u=user();long uid=u.getId();String ref=UUID.randomUUID().toString();
        db.update("""
            INSERT INTO option_orders(id,user_id,request_id,instrument_key,symbol,expiry,strike_price,option_type,
                lot_size,units,side,order_kind,reserved_cash,status,created_at)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """,ref,uid,"legacy-opening-fixture","NSE_FO|12345","Synthetic legacy option",DATE.plusDays(3),
            money("100.00"),"CE",1,2,"BUY","LIMIT",money("200.00"),"PENDING",java.sql.Timestamp.from(NOW));
        initialize(u);
        var initial=savedPortfolio.readCombined(u.getEmail()).cash();
        assertEquals("SAVED_BALANCE_PROJECTION",initial.status());assertFalse(initial.completeFinancialHistory());
        assertEquals("1000.00",initial.amounts().settledCash());assertEquals("200.00",initial.amounts().reservedCash());
        assertEquals(1,count("settlement_allocations",uid));assertEquals(0,count("settlement_journal",uid));
        var original=snapshot(uid);
        assertEquals(1,db.update("UPDATE settlement_allocations SET created_at=? WHERE user_id=? AND source_key='OPENING_SETTLED'",
            java.sql.Timestamp.from(NOW.plusSeconds(60)),uid));
        try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
        finally{assertEquals(1,db.update("UPDATE settlement_allocations SET created_at=? WHERE user_id=? AND source_key='OPENING_SETTLED'",
            java.sql.Timestamp.from(NOW),uid));}
        assertEquals(original,snapshot(uid));
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.spend(locked,"OPTION_ORDER",ref,money("75.00"),"LEGACY_PART");
            accounting.release(locked,"OPTION_ORDER",ref,money("125.00"),"LEGACY_REST");
            assertEquals(1,db.update("UPDATE option_orders SET reserved_cash=0,status='CANCELLED' WHERE id=? AND user_id=?",ref,uid));
        });
        var resolved=savedPortfolio.readCombined(u.getEmail()).cash();
        assertEquals("SAVED_BALANCE_PROJECTION",resolved.status());assertFalse(resolved.completeFinancialHistory());
        assertEquals("1125.00",resolved.amounts().settledCash());assertEquals("0.00",resolved.amounts().reservedCash());
        var closed=snapshot(uid);initialize(u);
        assertEquals(closed,snapshot(uid));assertEquals(resolved,savedPortfolio.readCombined(u.getEmail()).cash());
    }

    @Test @Timeout(120) void savedCashDebtRepaymentConcurrentCreditsAndReplay()throws Exception{
        var u=user();initialize(u);long uid=u.getId();
        var other=user();initialize(other);var foreign=snapshot(other.getId());
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.fee(locked,"repayment-loss",money("1030.00"));
        });
        var debt=savedPortfolio.readCombined(u.getEmail()).cash();
        assertEquals("SAVED_BALANCE_PROJECTION",debt.status());assertEquals("30.00",debt.amounts().cashDebt());
        race(()->{new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.credit(locked,"repayment-one",money("20.00"));
        });return true;},()->{new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.credit(locked,"repayment-two",money("25.00"));
        });return true;});
        var result=savedPortfolio.readCombined(u.getEmail()).cash();
        assertEquals("SAVED_BALANCE_PROJECTION",result.status());assertEquals("15.00",result.amounts().settledCash());
        assertEquals("0.00",result.amounts().cashDebt());assertEquals("15.00",result.amounts().withdrawableCash());
        var before=snapshot(uid);
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.credit(locked,"repayment-one",money("20.00"));
        });
        assertEquals(before,snapshot(uid));assertEquals(result,savedPortfolio.readCombined(u.getEmail()).cash());
        assertEquals(foreign,snapshot(other.getId()));
    }

    @Test @Timeout(120) void savedCashBoundedHistoryAndQueryScaling(){
        var small=user();var larger=user();var oversized=user();
        initialize(small);initialize(larger);initialize(oversized);
        for(var owner:List.of(small,larger)){
            int size=owner==small?1:7;
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var locked=users.findByIdForUpdate(owner.getId()).orElseThrow();
                for(int i=0;i<size;i++)accounting.credit(locked,"cash-scaling-"+i,money("1.00"));
            });
        }
        long one=measureCash(small.getId(),"SAVED_BALANCE_PROJECTION",1);
        long seven=measureCash(larger.getId(),"SAVED_BALANCE_PROJECTION",7);
        assertEquals(one,seven);
        // Populate an isolated valid, oversized direct-credit ledger with its exact balance.
        long uid=oversized.getId();
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            users.findByIdForUpdate(uid).orElseThrow();
            var args=new ArrayList<Object[]>();
            String fp=SettlementFunds.journalFingerprint("SETTLED_CREDIT",money("1.00"),null,null);
            for(int i=0;i<1001;i++)args.add(new Object[]{uid,"CREDIT:bounded-fixture-"+i,"SETTLED_CREDIT",fp,money("1.00"),java.sql.Timestamp.from(NOW)});
            db.batchUpdate("INSERT INTO settlement_journal(user_id,event_key,action,fingerprint,amount,occurred_at) VALUES(?,?,?,?,?,?)",args);
            assertEquals(1,db.update("UPDATE settlement_accounts SET settled_cash=2001 WHERE user_id=?",uid));
            assertEquals(1,db.update("UPDATE users SET virtual_balance=2001 WHERE id=?",uid));
        });
        assertEquals(2,measureCash(uid,"INCOMPLETE_EVIDENCE",1001));
        assertEquals(1001,count("settlement_journal",uid));
        assertEquals(money("2001.00"),db.queryForObject("SELECT settled_cash FROM settlement_accounts WHERE user_id=?",BigDecimal.class,uid));
        assertEquals(one,measureCash(small.getId(),"SAVED_BALANCE_PROJECTION",1));
    }
    private long measureCash(long uid,String expected,int size){
        var tx=new TransactionTemplate(transactions);tx.setReadOnly(true);
        tx.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ);
        return tx.execute(t->{
            long start=db.query("SHOW SESSION STATUS LIKE 'Com_select'",(rs,n)->Long.parseLong(rs.getString(2))).getFirst(),began=System.nanoTime();
            var result=com.example.investsmart.investment.SavedCashEvidenceTestAccess.read(db,uid);
            assertEquals(expected,result.status());
            if("INCOMPLETE_EVIDENCE".equals(expected))assertNull(result.amounts());
            long elapsed=System.nanoTime()-began,delta=db.query("SHOW SESSION STATUS LIKE 'Com_select'",(rs,n)->Long.parseLong(rs.getString(2))).getFirst()-start;
            System.out.printf("Saved cash reconciliation: journals=%d selects=%d elapsed_ms=%.3f%n",size,delta,elapsed/1000000.0);
            return delta;
        });
    }

    @Test @Timeout(120) void savedTerminalSettlementRejectsAlteredJournal(){
        var u=user();initialize(u);long uid=u.getId();
        // Use BSE to avoid replacing the independent NSE fixture's active calendar.
        var days=new ArrayList<ReviewedCalendar.Day>();
        for(int i=0;i<=4;i++)days.add(new ReviewedCalendar.Day(DATE.plusDays(i),true,true,"synthetic fixture only"));
        calendar.activate(new ReviewedCalendar("BSE","EQUITY","https://example.invalid/terminal.csv","a".repeat(64),days),"TEST","Synthetic terminal evidence");
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.pending(locked,"terminal-credit","BSE","EQUITY",DATE,money("100.00"),true);
        });
        String id=db.queryForObject("SELECT id FROM settlement_obligations WHERE user_id=? AND source_key=?",String.class,uid,"terminal-credit");
        try{
            testClock.at(DATE.plusDays(2).atTime(19,0).atZone(SettlementCalendar.INDIA).toInstant());
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var locked=users.findByIdForUpdate(uid).orElseThrow();
                assertTrue(funds.settle(uid,id));accounting.project(locked);assertFalse(funds.settle(uid,id));
            });
            var cash=savedPortfolio.readCombined(u.getEmail()).cash();
            assertEquals("SAVED_BALANCE_PROJECTION",cash.status());assertEquals("1100.00",cash.amounts().settledCash());
            assertEquals("0.00",cash.amounts().restrictedCredit());
            var before=snapshot(uid);
            var fp=db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,uid,"SETTLE:"+id);
            assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?","0".repeat(64),uid,"SETTLE:"+id));
            try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
            finally{assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",fp,uid,"SETTLE:"+id));}
            assertEquals(cash,savedPortfolio.readCombined(u.getEmail()).cash());assertEquals(before,snapshot(uid));
        }finally{testClock.at(NOW);}
    }

    @Test @Timeout(120) void savedReusableSettlementReleaseTimingAndReservePolicy(){
        var u=user();initialize(u);long uid=u.getId();
        var days=new ArrayList<ReviewedCalendar.Day>();
        for(int i=0;i<=4;i++)days.add(new ReviewedCalendar.Day(DATE.plusDays(i),true,true,"synthetic fixture only"));
        calendar.activate(new ReviewedCalendar("BSE","EQUITY","https://example.invalid/reusable.csv","b".repeat(64),days),"TEST","Synthetic reusable settlement");
        String ref="reusable-timing-payment",event="RESERVE:EQUITY_ORDER:"+ref;
        try{
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var locked=users.findByIdForUpdate(uid).orElseThrow();
                accounting.withdraw(locked,"reusable-timing-withdraw",money("900.00"));
                accounting.pending(locked,"reusable-timing-credit","BSE","EQUITY",DATE,money("100.00"),false);
                seedFundingOrder(locked,ref,"180.00");
                accounting.reserve(locked,"EQUITY_ORDER",ref,money("180.00"),true);
                accounting.release(locked,"EQUITY_ORDER",ref,money("110.00"),"BEFORE");
                fundingOrderRemaining(uid,ref,"70.00");
            });
            var pending=savedPortfolio.readCombined(u.getEmail()).cash();
            assertEquals("SAVED_BALANCE_PROJECTION",pending.status());
            assertEquals("100.00",pending.amounts().settledCash());assertEquals("30.00",pending.amounts().reusableCredit());
            assertEquals("70.00",pending.amounts().reservedCash());
            var fp=db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,uid,event);
            var before=snapshot(uid);
            assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",
                SettlementFunds.journalFingerprint("RESERVE",money("180.00"),"EQUITY_ORDER",ref,"false"),uid,event));
            try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
            finally{assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",fp,uid,event));}
            assertEquals(before,snapshot(uid));
            String id=db.queryForObject("SELECT id FROM settlement_obligations WHERE user_id=? AND source_key=?",String.class,uid,"reusable-timing-credit");
            var when=DATE.plusDays(2).atTime(19,0).atZone(SettlementCalendar.INDIA).toInstant();
            testClock.at(when);
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var locked=users.findByIdForUpdate(uid).orElseThrow();
                assertTrue(funds.settle(uid,id));accounting.project(locked);
                accounting.release(locked,"EQUITY_ORDER",ref,money("20.00"),"TIED");
                fundingOrderRemaining(uid,ref,"50.00");
            });
            testClock.at(when.plusSeconds(60));
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var locked=users.findByIdForUpdate(uid).orElseThrow();
                accounting.release(locked,"EQUITY_ORDER",ref,money("30.00"),"AFTER");
                fundingOrderRemaining(uid,ref,"20.00");
                assertFalse(funds.settle(uid,id));
            });
            var finalCash=savedPortfolio.readCombined(u.getEmail()).cash();
            assertEquals("SAVED_BALANCE_PROJECTION",finalCash.status());assertEquals("180.00",finalCash.amounts().settledCash());
            assertEquals("20.00",finalCash.amounts().reservedCash());assertEquals("0.00",finalCash.amounts().reusableCredit());
            var terminal="SETTLE:"+id;
            var posted=db.queryForObject("SELECT amount FROM settlement_journal WHERE user_id=? AND event_key=?",BigDecimal.class,uid,terminal);
            assertEquals(money("30.00"),posted);
            var terminalFp=db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,uid,terminal);
            var finalSnapshot=snapshot(uid);
            // A valid fingerprint alone cannot justify a posting outside the timestamp bounds.
            assertEquals(1,db.update("UPDATE settlement_journal SET amount=?,fingerprint=? WHERE user_id=? AND event_key=?",
                money("51.00"),SettlementFunds.journalFingerprint("SETTLE",money("51.00"),"OBLIGATION",id),uid,terminal));
            try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
            finally{assertEquals(1,db.update("UPDATE settlement_journal SET amount=?,fingerprint=? WHERE user_id=? AND event_key=?",posted,terminalFp,uid,terminal));}
            assertEquals(finalCash,savedPortfolio.readCombined(u.getEmail()).cash());assertEquals(finalSnapshot,snapshot(uid));
        }finally{testClock.at(NOW);}
    }

    @Test @Timeout(120) void savedEquityLegacyPartialAndReusedAcquisitionEvent(){
        var u=user();long uid=u.getId();
        var listing=new Stock();listing.setSymbol("COSTLEGACY");listing.setInstrumentKey("NSE_EQ|COSTLEGACY");
        listing.setExchange("NSE");listing.setCurrentPrice(money("100.00"));var saved=stocks.saveAndFlush(listing);
        var opening=new Holding();opening.setUser(u);opening.setStock(saved);opening.setQuantity(3);holdings.saveAndFlush(opening);
        initialize(u);
        var legacy=savedPortfolio.readCombined(u.getEmail()).equity();
        assertEquals("RECONCILED_SAVED_UNITS",legacy.status());
        assertEquals(3,legacy.positions().getFirst().ownedUnits());assertNull(legacy.positions().getFirst().acquisitionCash());
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.sell(locked,"legacy-cost-sale",saved.getId(),3,money("100.00"),"NSE");
            var holding=holdings.findByUserIdAndStockId(uid,saved.getId()).orElseThrow();
            holdings.delete(holding);holdings.flush();
            accounting.deliver(locked,"legacy-cost-delivery",saved.getId(),4,money("400.00"));
            var replacement=new Holding();replacement.setUser(locked);replacement.setStock(saved);replacement.setQuantity(4);holdings.saveAndFlush(replacement);
        });
        var intact=savedPortfolio.readCombined(u.getEmail()).equity();
        assertEquals("400.00",intact.positions().getFirst().acquisitionCash());
        var storedCost=db.queryForObject("SELECT cost_amount FROM settlement_lots WHERE user_id=? AND remaining_units>0",BigDecimal.class,uid);
        assertEquals(12,storedCost.scale());
        assertEquals(0,money("400.00").compareTo(storedCost));
        assertEquals(1,db.update("UPDATE settlement_lots SET cost_amount=cost_amount+0.000000000001 WHERE user_id=? AND remaining_units>0",uid));
        try{assertNull(savedPortfolio.readCombined(u.getEmail()).equity().positions().getFirst().acquisitionCash());}
        finally{assertEquals(1,db.update("UPDATE settlement_lots SET cost_amount=cost_amount-0.000000000001 WHERE user_id=? AND remaining_units>0",uid));}
        assertEquals(intact,savedPortfolio.readCombined(u.getEmail()).equity());
        var closedLot=db.queryForObject("SELECT id FROM settlement_lots WHERE user_id=? AND remaining_units=0",String.class,uid);
        String event="DELIVER:legacy-cost-delivery";var before=snapshot(uid);
        assertEquals(1,db.update("INSERT INTO settlement_lot_events(user_id,event_key,lot_id,action,units,settled_at_event) VALUES(?,?,?,?,?,TRUE)",uid,event,closedLot,"ACQUIRE",4));
        try{assertNull(savedPortfolio.readCombined(u.getEmail()).equity().positions().getFirst().acquisitionCash());}
        finally{assertEquals(1,db.update("DELETE FROM settlement_lot_events WHERE user_id=? AND event_key=? AND lot_id=?",uid,event,closedLot));}
        assertEquals(intact,savedPortfolio.readCombined(u.getEmail()).equity());assertEquals(before,snapshot(uid));
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.sell(locked,"partial-cost-sale",saved.getId(),1,money("100.00"),"NSE");
            var holding=holdings.findByUserIdAndStockId(uid,saved.getId()).orElseThrow();holding.setQuantity(3);holdings.saveAndFlush(holding);
        });
        var partial=savedPortfolio.readCombined(u.getEmail()).equity();
        assertEquals("RECONCILED_SAVED_UNITS",partial.status());assertEquals(3,partial.positions().getFirst().ownedUnits());
        assertNull(partial.positions().getFirst().acquisitionCash());
    }

    @Test @Timeout(120) void savedClosedAllocationReconcilesReusableCreditAndRejectsCorruption(){
        var u=user();initialize(u);long uid=u.getId();
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.withdraw(locked,"closed-credit-withdraw",money("1000.00"));
            accounting.pending(locked,"closed-credit-source","NSE","EQUITY",DATE,money("100.00"),false);
            accounting.reserve(locked,"PAYMENT","closed-credit-payment",money("80.00"),true);
            accounting.spend(locked,"PAYMENT","closed-credit-payment",money("30.00"),"PART");
            accounting.release(locked,"PAYMENT","closed-credit-payment",money("50.00"),"REST");
        });
        var before=snapshot(uid);var cash=savedPortfolio.readCombined(u.getEmail()).cash();
        assertEquals("SAVED_BALANCE_PROJECTION",cash.status());assertFalse(cash.completeFinancialHistory());
        assertEquals("0.00",cash.amounts().settledCash());assertEquals("70.00",cash.amounts().reusableCredit());
        assertEquals("0.00",cash.amounts().reservedCash());assertEquals("70.00",cash.amounts().purchasableCash());
        var event="SPEND:PAYMENT:closed-credit-payment:PART";
        assertEquals(1,db.update("UPDATE settlement_allocation_events SET amount=amount-1 WHERE user_id=? AND event_key=?",uid,event));
        try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
        finally{assertEquals(1,db.update("UPDATE settlement_allocation_events SET amount=amount+1 WHERE user_id=? AND event_key=?",uid,event));}
        assertEquals(cash,savedPortfolio.readCombined(u.getEmail()).cash());assertEquals(before,snapshot(uid));
        var fingerprint=db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,uid,event);
        assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?","0".repeat(64),uid,event));
        try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
        finally{assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",fingerprint,uid,event));}
        assertEquals(cash,savedPortfolio.readCombined(u.getEmail()).cash());assertEquals(before,snapshot(uid));
    }

    @Test @Timeout(120) void pendingDeliveryEvidenceIncludesFullyDisposedLots(){
        var u=user();initialize(u);long uid=u.getId();
        var listing=new Stock();listing.setSymbol("PENDDELIVERY");listing.setInstrumentKey("NSE_EQ|PENDDELIVERY");
        listing.setExchange("NSE");listing.setCurrentPrice(money("100.00"));var saved=stocks.saveAndFlush(listing);
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.purchase(locked,"pending-evidence-buy",saved.getId(),4,money("400.00"),"NSE");
            var holding=new Holding();holding.setUser(locked);holding.setStock(saved);holding.setQuantity(4);holdings.saveAndFlush(holding);
        });
        var initial=savedPortfolio.readCombined(u.getEmail());
        assertEquals("SAVED_BALANCE_PROJECTION",initial.cash().status());
        assertEquals(1,initial.cash().amounts().pendingDeliveryObligations());
        assertEquals(4,initial.equity().positions().getFirst().pendingDeliveryUnits());
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.sell(locked,"pending-evidence-sell",saved.getId(),4,money("100.00"),"NSE");
            var holding=holdings.findByUserIdAndStockId(uid,saved.getId()).orElseThrow();
            holdings.delete(holding);holdings.flush();
        });
        var before=snapshot(uid);var after=savedPortfolio.readCombined(u.getEmail());
        assertEquals("SAVED_BALANCE_PROJECTION",after.cash().status());
        assertEquals("400.00",after.cash().amounts().restrictedCredit());
        assertEquals(1,after.cash().amounts().pendingDeliveryObligations());
        assertTrue(after.equity().positions().isEmpty());
        assertEquals(1,db.update("UPDATE settlement_lot_events SET units=3 WHERE user_id=? AND event_key=?",uid,"SELL_LOTS:pending-evidence-sell"));
        try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
        finally{assertEquals(1,db.update("UPDATE settlement_lot_events SET units=4 WHERE user_id=? AND event_key=?",uid,"SELL_LOTS:pending-evidence-sell"));}
        assertEquals(after.cash(),savedPortfolio.readCombined(u.getEmail()).cash());assertEquals(before,snapshot(uid));
        var creditId=db.queryForObject("SELECT credit_obligation_id FROM settlement_dependencies WHERE user_id=?",String.class,uid);
        var deliveryId=db.queryForObject("SELECT delivery_obligation_id FROM settlement_dependencies WHERE user_id=?",String.class,uid);
        assertEquals(1,db.update("DELETE FROM settlement_dependencies WHERE user_id=? AND credit_obligation_id=? AND delivery_obligation_id=?",uid,creditId,deliveryId));
        try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
        finally{assertEquals(1,db.update("INSERT INTO settlement_dependencies(user_id,credit_obligation_id,delivery_obligation_id) VALUES(?,?,?)",uid,creditId,deliveryId));}
        var linkFingerprint=db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,uid,"BTST_DELIVERY:pending-evidence-sell");
        assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?","0".repeat(64),uid,"BTST_DELIVERY:pending-evidence-sell"));
        try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
        finally{assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",linkFingerprint,uid,"BTST_DELIVERY:pending-evidence-sell"));}
        assertEquals(after.cash(),savedPortfolio.readCombined(u.getEmail()).cash());assertEquals(before,snapshot(uid));
    }

    @Test @Timeout(120) void settledDeliveryAndBtstRetainOriginalEvidence(){
        var u=user();initialize(u);long uid=u.getId();
        var listing=new Stock();listing.setSymbol("TERMINALDELIVERY");listing.setInstrumentKey("BSE_EQ|TERMINALDELIVERY");
        listing.setExchange("BSE");listing.setCurrentPrice(money("100.00"));var saved=stocks.saveAndFlush(listing);
        var days=new ArrayList<ReviewedCalendar.Day>();
        for(int i=0;i<=4;i++)days.add(new ReviewedCalendar.Day(DATE.plusDays(i),true,true,"synthetic fixture only"));
        calendar.activate(new ReviewedCalendar("BSE","EQUITY","https://example.invalid/delivery-terminal.csv","c".repeat(64),days),"TEST","Synthetic delivery terminal evidence");
        try{
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var locked=users.findByIdForUpdate(uid).orElseThrow();
                accounting.purchase(locked,"terminal-delivery-buy",saved.getId(),4,money("400.00"),"BSE");
                var holding=new Holding();holding.setUser(locked);holding.setStock(saved);holding.setQuantity(4);holdings.saveAndFlush(holding);
                accounting.sell(locked,"terminal-delivery-sale",saved.getId(),4,money("100.00"),"BSE");
                holdings.delete(holding);holdings.flush();
            });
            String credit=db.queryForObject("SELECT id FROM settlement_obligations WHERE user_id=? AND source_key=?",String.class,uid,"terminal-delivery-sale:BTST");
            String delivery=db.queryForObject("SELECT delivery_obligation_id FROM settlement_dependencies WHERE user_id=?",String.class,uid);
            testClock.at(DATE.plusDays(2).atTime(19,0).atZone(SettlementCalendar.INDIA).toInstant());
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var locked=users.findByIdForUpdate(uid).orElseThrow();
                assertTrue(funds.settle(uid,credit));accounting.project(locked);
                assertFalse(funds.settle(uid,credit));assertFalse(funds.settle(uid,delivery));
            });
            var complete=savedPortfolio.readCombined(u.getEmail()).cash();
            assertEquals("SAVED_BALANCE_PROJECTION",complete.status());assertEquals("1400.00",complete.amounts().settledCash());
            assertEquals(0,complete.amounts().pendingDeliveryObligations());assertEquals(0,complete.amounts().pendingCashObligations());
            var before=snapshot(uid);
            var deliveryAt=db.queryForObject("SELECT settled_at FROM settlement_obligations WHERE user_id=? AND id=?",java.sql.Timestamp.class,uid,delivery);
            assertEquals(1,db.update("UPDATE settlement_obligations SET settled_at=? WHERE user_id=? AND id=?",
                java.sql.Timestamp.from(deliveryAt.toInstant().plusSeconds(60)),uid,delivery));
            try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
            finally{assertEquals(1,db.update("UPDATE settlement_obligations SET settled_at=? WHERE user_id=? AND id=?",deliveryAt,uid,delivery));}
            assertEquals(before,snapshot(uid));
            assertEquals(1,db.update("UPDATE settlement_lots SET cost_amount=cost_amount+0.000000000001 WHERE user_id=? AND obligation_id=?",uid,delivery));
            try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
            finally{assertEquals(1,db.update("UPDATE settlement_lots SET cost_amount=cost_amount-0.000000000001 WHERE user_id=? AND obligation_id=?",uid,delivery));}
            assertEquals(1,db.update("DELETE FROM settlement_dependencies WHERE user_id=? AND credit_obligation_id=? AND delivery_obligation_id=?",uid,credit,delivery));
            try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(u.getEmail()).cash().status());}
            finally{assertEquals(1,db.update("INSERT INTO settlement_dependencies(user_id,credit_obligation_id,delivery_obligation_id) VALUES(?,?,?)",uid,credit,delivery));}
            assertEquals(complete,savedPortfolio.readCombined(u.getEmail()).cash());assertEquals(before,snapshot(uid));
        }finally{testClock.at(NOW);}
    }

    @Test @Timeout(120) void savedEquityGroupedQueryBudgetAndOwnerIsolation(){
        var owner=user();initialize(owner);var foreign=user();initialize(foreign);
        long small=0,large=0;
        for(int i=1;i<=7;i++){
            var listing=new Stock();listing.setSymbol("EQBATCH"+i);listing.setInstrumentKey("NSE_EQ|EQBATCH"+i);
            listing.setExchange("NSE");listing.setCurrentPrice(money("100.00"));var saved=stocks.saveAndFlush(listing);
            for(var u:List.of(owner,foreign)){
                new TransactionTemplate(transactions).executeWithoutResult(t->{
                    var locked=users.findByIdForUpdate(u.getId()).orElseThrow();
                    accounting.deliver(locked,"batch-delivery-"+saved.getId(),saved.getId(),2,money("200.00"));
                    var holding=new Holding();holding.setUser(locked);holding.setStock(saved);holding.setQuantity(2);holdings.saveAndFlush(holding);
                });
            }
            if(i==1)small=measureSavedEquity(owner,1);
            if(i==7)large=measureSavedEquity(owner,7);
        }
        assertTrue(small>0&&small<=10,"bounded saved equity SELECTs");
        assertEquals(small,large,"no per-instrument SELECT growth");
        var before=snapshot(owner.getId());
        assertEquals(7,savedPortfolio.readCombined(owner.getEmail()).equity().positions().size());
        assertEquals(before,snapshot(owner.getId()));
    }
    private long measureSavedEquity(User owner,int expected){
        var tx=new TransactionTemplate(transactions);tx.setReadOnly(true);
        tx.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ);
        return tx.execute(t->{
            long start=db.query("SHOW SESSION STATUS LIKE 'Com_select'",(rs,n)->Long.parseLong(rs.getString(2))).getFirst(),began=System.nanoTime();
            var result=com.example.investsmart.investment.SavedEquityEvidenceTestAccess.read(db,owner.getId());
            assertEquals("RECONCILED_SAVED_UNITS",result.status());assertEquals(expected,result.positions().size());
            assertTrue(result.positions().stream().allMatch(p->p.ownedUnits()==2&&"200.00".equals(p.acquisitionCash())));
            long elapsed=System.nanoTime()-began,delta=db.query("SHOW SESSION STATUS LIKE 'Com_select'",(rs,n)->Long.parseLong(rs.getString(2))).getFirst()-start;
            System.out.printf("Saved equity reconciliation: instruments=%d selects=%d elapsed_ms=%.3f%n",expected,delta,elapsed/1000000.0);
            return delta;
        });
    }

    @Test @Timeout(300) void assignmentRaceRollbackOtherCollateralAndRestore()throws Exception{
        assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        stock=new Stock();stock.setSymbol("COVERED");stock.setInstrumentKey(KEY);stock.setExchange("NSE");stock.setCurrentPrice(money("100.00"));stock=stocks.saveAndFlush(stock);
        var days=new ArrayList<ReviewedCalendar.Day>();
        for(int i=0;i<=11;i++)days.add(new ReviewedCalendar.Day(DATE.plusDays(i),true,true,"synthetic fixture only"));
        source.calendar=calendar.activate(new ReviewedCalendar("NSE","FNO","https://example.invalid/synthetic.csv","e".repeat(64),days),"TEST","Synthetic option settlement calendar");
        closeSource.calendar=source.calendar;expirySource.calendar=source.calendar;assignmentSource.calendar=source.calendar;
        var owner=user();delivered(owner,15);long uid=owner.getId();String email=owner.getEmail();
        var call=calls.open(email,req("covered-call-assignment-01"));
        source.execution="put-open";var put=puts.open(email,putReq("secured-put-assignment-01"));
        addIndependentShareFixture(uid);
        assertEquals(15L,pledged(uid));
        // A standalone collateral row is deliberately orphaned. Prove the new guard,
        // then remove that synthetic corruption before checking valid saved projections.
        assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(email).securedOptions().status());
        assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(email).equity().status());
        removeIndependentShareFixture(uid);
        var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;var pk=SecuredOptionEarlyClosure.Kind.SECURED_PUT;
        cash(uid,"469.00","525.00","40.00");assertEquals(10L,pledged(uid));
        var derivativeOpen=savedDerivatives.option(email,k,call.id());
        var callOpening=savedDerivatives.optionRequest(email,k,"covered-call-assignment-01");
        var putOpening=savedDerivatives.optionRequest(email,pk,"secured-put-assignment-01");
        assertEquals(DATE,callOpening.openedDate());assertEquals(DATE,putOpening.openedDate());
        assertEquals(derivativeOpen,callOpening.position());assertEquals(put.id(),putOpening.position().id());
        assertEquals("OPEN",derivativeOpen.state());assertEquals("25.00",derivativeOpen.outstandingCashCollateral());
        assertEquals(10,derivativeOpen.outstandingShareCollateral());assertNull(derivativeOpen.assignmentNetPremium());
        assertEquals(2,savedDerivatives.options(email,10,0).size());assertEquals(1,savedDerivatives.options(email,1,1).size());
        var savedOptions=savedPortfolio.readCombined(email).securedOptions();
        assertEquals("VERIFIED_SAVED_POSITIONS",savedOptions.status());assertEquals(2,savedOptions.positions().size());
        var savedCall=savedOptions.positions().getFirst();var savedPut=savedOptions.positions().getLast();
        assertEquals("COVERED_CALL",savedCall.kind());assertEquals(10,savedCall.outstandingShareCollateral());
        assertEquals("25.00",savedCall.outstandingCashCollateral());assertEquals("20.00",savedCall.grossPremium());
        assertEquals("SECURED_PUT",savedPut.kind());assertEquals(0,savedPut.outstandingShareCollateral());
        assertEquals("500.00",savedPut.outstandingCashCollateral());assertEquals("3.00",savedPut.openingFee());
        var savedCash=savedPortfolio.readCombined(email).cash();
        assertEquals("SAVED_BALANCE_PROJECTION",savedCash.status());assertFalse(savedCash.completeFinancialHistory());
        assertEquals("469.00",savedCash.amounts().settledCash());assertEquals("525.00",savedCash.amounts().reservedCash());
        assertEquals("40.00",savedCash.amounts().restrictedCredit());assertEquals(2,savedCash.amounts().pendingCashObligations());
        assertEquals("469.00",savedCash.amounts().purchasableCash());
        var savedEquity=savedPortfolio.readCombined(email).equity();
        assertEquals("RECONCILED_SAVED_UNITS",savedEquity.status());
        var equity=savedEquity.positions().getFirst();assertEquals(KEY,equity.instrumentKey());
        assertEquals(15,equity.ownedUnits());assertEquals(15,equity.settledUnits());assertEquals(10,equity.protectedShareUnits());
        assertEquals(5,equity.unreservedUnits());assertEquals("1500.00",equity.acquisitionCash());
        var original=snapshot(uid);
        var lotEvent=db.queryForObject("SELECT event_key FROM settlement_lot_events WHERE user_id=? AND action='ACQUIRE'",String.class,uid);
        var fingerprint=db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,uid,lotEvent);
        assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?","0".repeat(64),uid,lotEvent));
        try{var rejectedCost=savedPortfolio.readCombined(email).equity();
            assertEquals("RECONCILED_SAVED_UNITS",rejectedCost.status());assertNull(rejectedCost.positions().getFirst().acquisitionCash());}
        finally{assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",fingerprint,uid,lotEvent));}
        assertEquals(savedEquity,savedPortfolio.readCombined(email).equity());assertEquals(original,snapshot(uid));
        var portfolioForeign=user();initialize(portfolioForeign);
        var foreignBefore=snapshot(portfolioForeign.getId());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->savedDerivatives.optionRequest(portfolioForeign.getEmail(),k,"covered-call-assignment-01")).getStatusCode().value());
        assertTrue(savedPortfolio.readCombined(portfolioForeign.getEmail()).securedOptions().positions().isEmpty());
        assertEquals(original,snapshot(uid));assertEquals(foreignBefore,snapshot(portfolioForeign.getId()));
        assertEquals(1,db.update("UPDATE paper_share_collateral SET units=9 WHERE user_id=? AND reference_id=?",uid,call.id()));
        try{
            var corrupt=snapshot(uid);
            assertEquals(503,assertThrows(ResponseStatusException.class,()->savedDerivatives.optionRequest(email,k,"covered-call-assignment-01")).getStatusCode().value());
            var rejected=savedPortfolio.readCombined(email).securedOptions();
            assertEquals("INCOMPLETE_EVIDENCE",rejected.status());assertTrue(rejected.positions().isEmpty());
            assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(email).equity().status());
            assertEquals(corrupt,snapshot(uid));assertEquals(foreignBefore,snapshot(portfolioForeign.getId()));
        }finally{assertEquals(1,db.update("UPDATE paper_share_collateral SET units=10 WHERE user_id=? AND reference_id=?",uid,call.id()));}
        assertEquals(savedOptions,savedPortfolio.readCombined(email).securedOptions());
        assertEquals(original,snapshot(uid));
        assertEquals(1,db.update("UPDATE users SET virtual_balance=virtual_balance+1 WHERE id=?",uid));
        try{var corruptCash=savedPortfolio.readCombined(email).cash();assertEquals("INCOMPLETE_EVIDENCE",corruptCash.status());assertNull(corruptCash.amounts());}
        finally{assertEquals(1,db.update("UPDATE users SET virtual_balance=virtual_balance-1 WHERE id=?",uid));}
        assertEquals(savedCash,savedPortfolio.readCombined(email).cash());assertEquals(original,snapshot(uid));
        var allocation=db.queryForObject("SELECT id FROM settlement_allocations WHERE user_id=? AND remaining_amount>0 ORDER BY id LIMIT 1",String.class,uid);
        assertEquals(1,db.update("UPDATE settlement_allocations SET remaining_amount=remaining_amount-1 WHERE user_id=? AND id=?",uid,allocation));
        try{var bad=savedPortfolio.readCombined(email).cash();assertEquals("INCOMPLETE_EVIDENCE",bad.status());assertNull(bad.amounts());}
        finally{assertEquals(1,db.update("UPDATE settlement_allocations SET remaining_amount=remaining_amount+1 WHERE user_id=? AND id=?",uid,allocation));}
        var reserveEvent=db.queryForObject("SELECT event_key FROM settlement_allocation_events WHERE user_id=? AND allocation_id=? AND action='RESERVE' ORDER BY event_key LIMIT 1",String.class,uid,allocation);
        var reserveFingerprint=db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,uid,reserveEvent);
        assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?","0".repeat(64),uid,reserveEvent));
        try{assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(email).cash().status());}
        finally{assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",reserveFingerprint,uid,reserveEvent));}
        assertEquals(savedCash,savedPortfolio.readCombined(email).cash());assertEquals(original,snapshot(uid));
        var credit=db.queryForObject("SELECT id FROM settlement_obligations WHERE user_id=? AND status='PENDING' AND credit_policy='RESTRICTED' ORDER BY id LIMIT 1",String.class,uid);
        assertEquals(1,db.update("UPDATE settlement_obligations SET amount=amount+1,remaining_credit=remaining_credit+1 WHERE user_id=? AND id=?",uid,credit));
        try{var bad=savedPortfolio.readCombined(email).cash();assertEquals("INCOMPLETE_EVIDENCE",bad.status());assertNull(bad.amounts());}
        finally{assertEquals(1,db.update("UPDATE settlement_obligations SET amount=amount-1,remaining_credit=remaining_credit-1 WHERE user_id=? AND id=?",uid,credit));}
        assertEquals(savedCash,savedPortfolio.readCombined(email).cash());assertEquals(original,snapshot(uid));
        // Preserve the original competing-collateral test during actual assignment.
        // This synthetic row is intentionally not a complete covered-call opening.
        addIndependentShareFixture(uid);
        assertEquals(15L,pledged(uid));
        original=snapshot(uid);
        // A legacy metadata bypass may introduce a conflicting explicit ISIN after an opening.
        // Neither physical transfer may post against that inconsistent stock; collateral stays intact.
        assertEquals(1,db.update("UPDATE stocks SET isin=? WHERE id=?","INE000000090",stock.getId()));
        try{
            assertEquals(503,attempt(()->assignments.assign(email,k,call.id())));
            assertEquals(503,attempt(()->assignments.assign(email,pk,put.id())));
            assertEquals(original,snapshot(uid));assertEquals(15L,pledged(uid));
        }finally{assertEquals(1,db.update("UPDATE stocks SET isin=? WHERE id=?",KEY.substring(7),stock.getId()));}
        assignmentSource.unposted=true;assertEquals(503,attempt(()->assignments.assign(email,k,call.id())));assignmentSource.unposted=false;
        db.execute("ALTER TABLE paper_secured_option_assignments ADD CONSTRAINT synthetic_assignment_failure CHECK(assignment_fee<>2)");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->assignments.assign(email,k,call.id()));}
        finally{db.execute("ALTER TABLE paper_secured_option_assignments DROP CHECK synthetic_assignment_failure");}
        assertEquals(original,snapshot(uid));
        var replay=race(()->assignments.assign(email,k,call.id()),()->assignments.assign(email,k,call.id()));
        var assigned=replay.getFirst();assertEquals(assigned,replay.getLast());assertEquals(money("500.00"),assigned.received());assertEquals(money("23.00"),assigned.released());
        cash(uid,"992.00","500.00","40.00");assertEquals(5L,pledged(uid));
        assertEquals(5,holdings.findByUserIdAndStockId(uid,stock.getId()).orElseThrow().getQuantity());
        assertEquals(409,attempt(()->assignments.assign(email,pk,put.id())));
        assignmentSource.execution="put-assignment-execution";
        assertEquals(409,attempt(()->assignments.assign(email,pk,put.id())));
        assignmentSource.transfer="put-assignment-transfer";
        var pa=assignments.assign(email,pk,put.id());assertEquals(money("500.00"),pa.spent());assertEquals(money("2.00"),pa.additionalPaid());
        cash(uid,"990.00","0.00","40.00");assertEquals(5L,pledged(uid));
        var cv=positionStatus.inspect(email,k,call.id());var pv=positionStatus.inspect(email,pk,put.id());
        assertEquals(SecuredOptionStatus.State.ASSIGNED,cv.state());assertEquals(SecuredOptionStatus.State.ASSIGNED,pv.state());
        var derivativeAssigned=savedDerivatives.option(email,k,call.id());
        var assignedCallOpening=savedDerivatives.optionRequest(email,k,"covered-call-assignment-01");
        var assignedPutOpening=savedDerivatives.optionRequest(email,pk,"secured-put-assignment-01");
        assertEquals(derivativeAssigned,assignedCallOpening.position());assertEquals("ASSIGNED",assignedPutOpening.position().state());
        assertEquals(callOpening.openedDate(),assignedCallOpening.openedDate());assertEquals(putOpening.openedDate(),assignedPutOpening.openedDate());
        assertEquals("ASSIGNED",derivativeAssigned.state());assertEquals("0.00",derivativeAssigned.outstandingCashCollateral());
        assertEquals(10,derivativeAssigned.sharesDelivered());assertNull(derivativeAssigned.netOptionPnl());
        assertEquals("15.00",derivativeAssigned.assignmentNetPremium());
        assertTrue(savedDerivatives.options(email,10,0).stream().allMatch(v->"ASSIGNED".equals(v.state())));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->savedDerivatives.option(portfolioForeign.getEmail(),k,call.id())).getStatusCode().value());
        assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readCombined(email).securedOptions().status());
        removeIndependentShareFixture(uid);
        var terminalOptions=savedPortfolio.readCombined(email).securedOptions();
        assertEquals("VERIFIED_SAVED_POSITIONS",terminalOptions.status());assertTrue(terminalOptions.positions().isEmpty());
        var afterAssignment=savedPortfolio.readCombined(email).equity().positions().getFirst();
        assertEquals(15,afterAssignment.ownedUnits());assertEquals(0,afterAssignment.protectedShareUnits());
        assertEquals(15,afterAssignment.unreservedUnits());assertNull(afterAssignment.acquisitionCash());
        assertEquals(money("15.00"),cv.assignmentNetPremium());assertEquals(money("15.00"),pv.assignmentNetPremium());
        assertNull(cv.netOptionPnl());assertNull(pv.netOptionPnl());assertEquals(10,cv.sharesDelivered());assertEquals(10,pv.sharesReceived());
        var combined=combinedTrades.read(email);
        assertEquals(com.example.investsmart.dto.CombinedTradeEvidence.Status.COMBINED_SUPPLIED_RECORDS,combined.status());
        assertEquals(2,combined.groups().size());assertTrue(combined.groups().stream().allMatch(g->g.records().size()==2));
        var assignmentSummary=combined.assignmentSummary();assertNotNull(assignmentSummary);assertEquals(2,assignmentSummary.assignments());
        assertEquals(money("40.00"),assignmentSummary.grossPremium());assertEquals(money("6.00"),assignmentSummary.openingFees());
        assertEquals(money("4.00"),assignmentSummary.assignmentFees());assertEquals(money("30.00"),assignmentSummary.netPremium());
        assertEquals(money("500.00"),assignmentSummary.equityPurchaseNotional());assertEquals(money("500.00"),assignmentSummary.equitySaleNotional());
        assertEquals(money("525.00"),assignmentSummary.originalCashCollateral());assertEquals(money("502.00"),assignmentSummary.collateralSpent());
        assertEquals(money("23.00"),assignmentSummary.collateralReleased());assertEquals(money("2.00"),assignmentSummary.additionalCashPaid());
        assertEquals(money("500.00"),assignmentSummary.assignmentCashReceived());
        var report=combinedMapper.map(combinedFinancial.read(email,Instant.parse("2026-12-01T00:00:00Z"),Instant.parse("2027-01-01T00:00:00Z")));
        assertEquals("VERIFIED_SELECTED_LIFECYCLES",report.assignment().status());assertEquals("30.00",report.assignment().amounts().netPremium());
        assertEquals("500.00",report.assignment().amounts().equityPurchaseNotional());assertEquals("500.00",report.assignment().amounts().equitySaleNotional());
        observeAssignmentQueryCost(email,k,call.id(),cv,pk,put.id(),pv);
        String receiptKey="CREDIT:SECURED_ASSIGN_RECEIPT:"+call.id();
        assertEquals(1,db.update("UPDATE settlement_journal SET amount=499 WHERE user_id=? AND event_key=?",uid,receiptKey));
        try{
            assertEquals(503,attempt(()->positionStatus.inspect(email,k,call.id())));
            var incomplete=combinedTrades.read(email);assertEquals(com.example.investsmart.dto.CombinedTradeEvidence.Status.INCOMPLETE,incomplete.status());
            assertEquals(3,incomplete.groups().size());assertNull(incomplete.assignmentSummary());
            var unavailable=combinedMapper.map(combinedFinancial.read(email,Instant.parse("2026-12-01T00:00:00Z"),Instant.parse("2027-01-01T00:00:00Z")));
            assertEquals("INCOMPLETE_EVIDENCE",unavailable.assignment().status());assertNull(unavailable.assignment().amounts());
        }
        finally{assertEquals(1,db.update("UPDATE settlement_journal SET amount=500 WHERE user_id=? AND event_key=?",uid,receiptKey));}
        String paymentKey="SPEND:PAYMENT:SECURED_ASSIGN:"+put.id()+":FULL";
        assertEquals(1,db.update("UPDATE settlement_journal SET amount=1 WHERE user_id=? AND event_key=?",uid,paymentKey));
        try{assertEquals(503,attempt(()->positionStatus.inspect(email,pk,put.id())));}
        finally{assertEquals(1,db.update("UPDATE settlement_journal SET amount=2 WHERE user_id=? AND event_key=?",uid,paymentKey));}
        assertEquals(cv,positionStatus.inspect(email,k,call.id()));assertEquals(pv,positionStatus.inspect(email,pk,put.id()));
        String callRelease="RELEASE:COVERED_CALL:"+call.id()+":ASSIGNMENT:FINAL";
        assertEquals(1,db.update("UPDATE settlement_allocation_events SET amount=22 WHERE user_id=? AND event_key=?",uid,callRelease));
        try{assertEquals(503,attempt(()->positionStatus.inspect(email,k,call.id())));}
        finally{assertEquals(1,db.update("UPDATE settlement_allocation_events SET amount=23 WHERE user_id=? AND event_key=?",uid,callRelease));}
        assertEquals(1,db.update("UPDATE settlement_allocation_events SET action='RELEASE' WHERE user_id=? AND event_key=?",uid,paymentKey));
        try{assertEquals(503,attempt(()->positionStatus.inspect(email,pk,put.id())));}
        finally{assertEquals(1,db.update("UPDATE settlement_allocation_events SET action='SPEND' WHERE user_id=? AND event_key=?",uid,paymentKey));}
        assertEquals(cv,positionStatus.inspect(email,k,call.id()));assertEquals(pv,positionStatus.inspect(email,pk,put.id()));
        assertEquals(1,db.update("UPDATE paper_share_collateral SET units=9 WHERE user_id=? AND reference_id=?",uid,call.id()));
        try{assertEquals(503,attempt(()->positionStatus.inspect(email,k,call.id())));}
        finally{assertEquals(1,db.update("UPDATE paper_share_collateral SET units=10 WHERE user_id=? AND reference_id=?",uid,call.id()));}
        assertEquals(cv,positionStatus.inspect(email,k,call.id()));
        assertEquals(1,db.update("UPDATE orders SET total_amount=499.00 WHERE id=? AND user_id=?",assigned.equityOrderId(),uid));
        try{assertEquals(503,attempt(()->positionStatus.inspect(email,k,call.id())));}
        finally{assertEquals(1,db.update("UPDATE orders SET total_amount=500.00 WHERE id=? AND user_id=?",assigned.equityOrderId(),uid));}
        assertEquals(cv,positionStatus.inspect(email,k,call.id()));
        assertEquals(1,db.update("UPDATE orders SET order_type='SELL' WHERE id=? AND user_id=?",pa.equityOrderId(),uid));
        try{assertEquals(503,attempt(()->positionStatus.inspect(email,pk,put.id())));}
        finally{assertEquals(1,db.update("UPDATE orders SET order_type='BUY' WHERE id=? AND user_id=?",pa.equityOrderId(),uid));}
        assertEquals(pv,positionStatus.inspect(email,pk,put.id()));
        String disposalKey="ASSIGNED_LOTS:"+call.id(),deliverySource="SECURED_ASSIGN_DELIVERY:"+put.id();
        assertEquals("1234567890123456789",db.queryForObject("SELECT CONCAT('',CAST(1234567890123456789 AS SIGNED))",String.class));
        assertEquals(Long.toString(stock.getId()),db.queryForObject("SELECT reference_id FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,uid,disposalKey));
        assertEquals(Long.toString(stock.getId()),db.queryForObject("SELECT reference_id FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,uid,"DELIVER:"+deliverySource));
        for(String event:List.of(disposalKey,"DELIVER:"+deliverySource,paymentKey)){
            String originalFingerprint=db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,uid,event);
            assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?","0".repeat(64),uid,event));
            try{assertEquals(503,event.equals(disposalKey)?attempt(()->positionStatus.inspect(email,k,call.id())):attempt(()->positionStatus.inspect(email,pk,put.id())));}
            finally{assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",originalFingerprint,uid,event));}
        }
        assertEquals(cv,positionStatus.inspect(email,k,call.id()));assertEquals(pv,positionStatus.inspect(email,pk,put.id()));
        assertEquals(1,db.update("UPDATE settlement_lot_events SET units=9 WHERE user_id=? AND event_key=?",uid,disposalKey));
        try{assertEquals(503,attempt(()->positionStatus.inspect(email,k,call.id())));}
        finally{assertEquals(1,db.update("UPDATE settlement_lot_events SET units=10 WHERE user_id=? AND event_key=?",uid,disposalKey));}
        assertEquals(1,db.update("UPDATE settlement_lots SET cost_amount=499 WHERE user_id=? AND source_key=?",uid,deliverySource));
        try{assertEquals(503,attempt(()->positionStatus.inspect(email,pk,put.id())));}
        finally{assertEquals(1,db.update("UPDATE settlement_lots SET cost_amount=500 WHERE user_id=? AND source_key=?",uid,deliverySource));}
        assertEquals(1,db.update("UPDATE settlement_lot_events SET action='DISPOSE' WHERE user_id=? AND event_key=?",uid,"DELIVER:"+deliverySource));
        try{assertEquals(503,attempt(()->positionStatus.inspect(email,pk,put.id())));}
        finally{assertEquals(1,db.update("UPDATE settlement_lot_events SET action='ACQUIRE' WHERE user_id=? AND event_key=?",uid,"DELIVER:"+deliverySource));}
        assertEquals(cv,positionStatus.inspect(email,k,call.id()));assertEquals(pv,positionStatus.inspect(email,pk,put.id()));
        assertEquals(15,holdings.findByUserIdAndStockId(uid,stock.getId()).orElseThrow().getQuantity());
        assertEquals("SELL",db.queryForObject("SELECT order_type FROM orders WHERE id=?",String.class,assigned.equityOrderId()));
        assertEquals("BUY",db.queryForObject("SELECT order_type FROM orders WHERE id=?",String.class,pa.equityOrderId()));
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id=? AND source='OPTION_ASSIGNMENT'",Integer.class,uid));
        assertEquals(409,attempt(()->expiries.expire(email,k,call.id())));assertEquals(409,attempt(()->closures.close(email,pk,put.id())));
        var competing=user();delivered(competing,15);source.execution="competing-open";var position=calls.open(competing.getEmail(),req("competing-assignment-01"));
        assertEquals(404,attempt(()->assignments.inspect(competing.getEmail(),k,call.id())));
        var outcomes=race(()->attempt(()->assignments.assign(competing.getEmail(),k,position.id())),()->attempt(()->expiries.expire(competing.getEmail(),k,position.id())));
        assertEquals(List.of(200,409),outcomes.stream().sorted().toList());
        assertEquals(1,count("paper_secured_option_assignments",competing.getId())+count("paper_secured_option_expiries",competing.getId()));
        // Real paper-sale service, never a direct edit of remaining lot units.
        LocalDate saleDate=DATE.plusDays(11);
        testClock.at(saleDate.atTime(10,30).atZone(SettlementCalendar.INDIA).toInstant());
        try{
            String equityCalendar=calendar.activate(new ReviewedCalendar("NSE","EQUITY","https://example.invalid/synthetic-equity.csv","f".repeat(64),
                List.of(new ReviewedCalendar.Day(saleDate,true,true,"synthetic sale"),new ReviewedCalendar.Day(saleDate.plusDays(1),false,false,"synthetic closed"),
                    new ReviewedCalendar.Day(saleDate.plusDays(2),false,false,"synthetic closed"),new ReviewedCalendar.Day(saleDate.plusDays(3),true,true,"synthetic settlement"))),
                "TEST","Synthetic post-assignment equity settlement calendar");
            quote("60.00");
            var sale=new com.example.investsmart.dto.OrderRequest();sale.setStockId(stock.getId());sale.setQuantity(10);
            var deliveredLot=db.queryForObject("SELECT id FROM settlement_lots WHERE user_id=? AND source_key=?",String.class,uid,deliverySource);
            var acquisitionBefore=db.queryForList("SELECT * FROM settlement_lot_events WHERE user_id=? AND event_key=?",uid,"DELIVER:"+deliverySource);
            var disposalBefore=db.queryForList("SELECT * FROM settlement_lot_events WHERE user_id=? AND event_key=?",uid,disposalKey);
            var assignmentJournalBefore=db.queryForList("SELECT * FROM settlement_journal WHERE user_id=? AND event_key IN (?,?) ORDER BY event_key",uid,disposalKey,"DELIVER:"+deliverySource);
            addIndependentShareFixture(uid);
            var sold=orders.sellStock(email,sale);
            assertEquals(5L,pledged(uid));
            removeIndependentShareFixture(uid);
            var afterSale=combinedTrades.read(email);
            assertEquals(com.example.investsmart.dto.CombinedTradeEvidence.Status.COMBINED_SUPPLIED_RECORDS,afterSale.status());
            assertEquals(3,afterSale.groups().size());assertEquals(2,afterSale.groups().stream().filter(g->g.records().size()==2).count());
            assertEquals(assignmentSummary,afterSale.assignmentSummary());
            assertEquals(OrderType.SELL,sold.getOrderType());assertEquals(OrderStatus.COMPLETED,sold.getStatus());
            assertEquals(10,sold.getQuantity());assertEquals(0,money("600.00").compareTo(sold.getTotalAmount()));
            assertEquals(5,holdings.findByUserIdAndStockId(uid,stock.getId()).orElseThrow().getQuantity());assertEquals(0L,pledged(uid));
            int left=db.queryForObject("SELECT remaining_units FROM settlement_lots WHERE user_id=? AND id=?",Integer.class,uid,deliveredLot);
            assertTrue(left>=0&&left<=5,"Subsequent sale must consume at least five assigned shares");
            assertEquals(10,db.queryForObject("SELECT initial_units FROM settlement_lots WHERE user_id=? AND id=?",Integer.class,uid,deliveredLot));
            assertEquals(0,money("500.00").compareTo(db.queryForObject("SELECT cost_amount FROM settlement_lots WHERE user_id=? AND id=?",BigDecimal.class,uid,deliveredLot)));
            assertEquals(10-left,db.queryForObject("SELECT COALESCE(SUM(units),0) FROM settlement_lot_events WHERE user_id=? AND lot_id=? AND event_key LIKE 'SELL_LOTS:%' AND action='DISPOSE' AND settled_at_event=TRUE",Integer.class,uid,deliveredLot));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_obligations WHERE user_id=? AND segment_code='EQUITY' AND credit_policy='REUSABLE' AND status='PENDING' AND amount=600 AND remaining_credit=600 AND trade_date=? AND expected_date=? AND calendar_version=?",Integer.class,uid,saleDate,saleDate.plusDays(3),equityCalendar));
            cash(uid,"990.00","0.00","40.00","600.00");
            assertEquals(acquisitionBefore,db.queryForList("SELECT * FROM settlement_lot_events WHERE user_id=? AND event_key=?",uid,"DELIVER:"+deliverySource));
            assertEquals(disposalBefore,db.queryForList("SELECT * FROM settlement_lot_events WHERE user_id=? AND event_key=?",uid,disposalKey));
            assertEquals(assignmentJournalBefore,db.queryForList("SELECT * FROM settlement_journal WHERE user_id=? AND event_key IN (?,?) ORDER BY event_key",uid,disposalKey,"DELIVER:"+deliverySource));
            assertEquals(cv,positionStatus.inspect(email,k,call.id()));assertEquals(pv,positionStatus.inspect(email,pk,put.id()));
        }finally{testClock.at(NOW);} // Independent opening/deletion fixture below starts at the original synthetic date.
        var saved=snapshot(uid);byte[] dump=backup();assertTrue(dump.length>1000);
        assignmentSource.missing=true;
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(saved,snapshot(uid));assertEquals(assigned,assignments.assign(email,k,call.id()));assertEquals(pa,assignments.assign(email,pk,put.id()));
        assertEquals(assignedCallOpening,savedDerivatives.optionRequest(email,k,"covered-call-assignment-01"));
        assertEquals(assignedPutOpening,savedDerivatives.optionRequest(email,pk,"secured-put-assignment-01"));
        db.update("DELETE FROM paper_secured_option_assignments WHERE user_id=?",uid);
        restore(dump);assertEquals(saved,snapshot(uid));assertEquals(assigned,assignments.inspect(email,k,call.id()));assertEquals(pa,assignments.inspect(email,pk,put.id()));
        assertEquals(cv,positionStatus.inspect(email,k,call.id()));assertEquals(pv,positionStatus.inspect(email,pk,put.id()));
        assertEquals(assignmentSummary,combinedTrades.read(email).assignmentSummary());
        assertEquals(assignedCallOpening,savedDerivatives.optionRequest(email,k,"covered-call-assignment-01"));
        assertEquals(assignedPutOpening,savedDerivatives.optionRequest(email,pk,"secured-put-assignment-01"));
        // Exercise the real transactional account-deletion service on this disposable database only.
        assignmentSource.missing=false;
        var retained=user();initialize(retained);
        assertTrue(settlement.summary(retained.getId()).initialized());
        source.execution="retained-put-open";
        var retainedPut=puts.open(retained.getEmail(),putReq("retained-assignment-put"));
        assignmentSource.execution="retained-assignment";assignmentSource.transfer="retained-transfer";
        var retainedAssignment=assignments.assign(retained.getEmail(),pk,retainedPut.id());
        var retainedBefore=snapshot(retained.getId());
        var actor=user();actor.setRole("ADMIN");actor=users.saveAndFlush(actor);
        String actorEmail=actor.getEmail(),session=UUID.randomUUID().toString();
        Instant current=Instant.now();var timestamp=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),timestamp,timestamp,timestamp);
        var request=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+uid);
        request.setAttribute("sessionId",session);
        assertEquals(400,attempt(()->admin.deleteUser(actorEmail,uid,"wrong@example.invalid","synthetic deletion",request)));
        assertEquals(saved,snapshot(uid));assertEquals(retainedBefore,snapshot(retained.getId()));
        long actorId=actor.getId();
        db.update("INSERT INTO security_events(occurred_at,event_type,user_id,subject_key,source_key,details) VALUES(?,?,?,?,?,?)",
            timestamp,"LOGIN_FAILURE",uid,"synthetic-target","synthetic-source","synthetic retained event");
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            assertTrue(admin.deleteUser(actorEmail,uid,email,"synthetic rollback",request)>0);
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM security_events WHERE user_id=? AND event_type='ADMIN_ACTION' AND details='DELETE_USER'",Integer.class,actorId));
            t.setRollbackOnly();
        });
        assertTrue(users.existsById(uid));assertEquals(saved,snapshot(uid));assertEquals(retainedBefore,snapshot(retained.getId()));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM security_events WHERE user_id=? AND subject_key='synthetic-target'",Integer.class,uid));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM security_events WHERE user_id=? AND event_type='ADMIN_ACTION' AND details='DELETE_USER'",Integer.class,actorId));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM admin_audit WHERE target_id=? AND action_name='DELETE_USER'",Integer.class,uid));
        assertTrue(admin.deleteUser(actorEmail,uid,email,"synthetic deletion",request)>0);
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM security_events WHERE user_id=? AND event_type='ADMIN_ACTION' AND details='DELETE_USER'",Integer.class,actorId));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM security_events WHERE user_id IS NULL AND subject_key='synthetic-target'",Integer.class));
        assertFalse(users.existsById(uid));
        for(String table:saved.keySet())if(!table.equals("wallet"))assertEquals(0,count(table,uid),table);
        assertEquals(retainedBefore,snapshot(retained.getId()));
        assertEquals(retainedAssignment,assignments.inspect(retained.getEmail(),pk,retainedPut.id()));
        assertEquals(SecuredOptionStatus.State.ASSIGNED,positionStatus.inspect(retained.getEmail(),pk,retainedPut.id()).state());
        assertEquals(404,attempt(()->positionStatus.inspect(email,k,call.id())));
        assertEquals(404,attempt(()->assignments.inspect(email,k,call.id())));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM admin_audit WHERE target_id=? AND action_name='DELETE_USER'",Integer.class,uid));

        // A different account holds three products; recover a previously executed futures close alongside
        // the reviewed option expiry/assignment. All three writes must serialize on the same owner lock.
        var mixed=user();mixed.setVirtualBalance(money("2000.00"));mixed=users.saveAndFlush(mixed);
        long mid=mixed.getId();String me=mixed.getEmail();
        testClock.at(NOW);
        try{
            delivered(mixed,15);
            source.execution="mixed-terminal-call-open";var mc=calls.open(me,req("mixed-terminal-call-01"));
            source.execution="mixed-terminal-put-open";var mp=puts.open(me,putReq("mixed-terminal-put-001"));
            mixedFutureSource.calendar=source.calendar;mixedFutureSource.unavailable=false;
            var mf=mixedFutures.open(me,new FuturesPositions.Request("mixed-terminal-future-01","NSE_FO|12347",FuturesMarkPolicy.Side.LONG,10));
            cash(mid,"867.00","1125.00","40.00");assertEquals(10L,pledged(mid));
            var unchanged=snapshot(mid);var retainedSnapshot=snapshot(retained.getId());
            testClock.at(EXPIRY_NOW);expirySource.assigned=false;expirySource.unavailable=false;expirySource.execution="mixed-terminal-expiry";
            assignmentSource.missing=false;assignmentSource.unposted=false;assignmentSource.execution="mixed-terminal-assign";assignmentSource.transfer="mixed-terminal-transfer";
            mixedFutureSource.unavailable=true;assertEquals(503,attempt(()->mixedFutureClosure.close(me,mf.id())));
            assertEquals(unchanged,snapshot(mid));mixedFutureSource.unavailable=false;
            var pool=Executors.newFixedThreadPool(3);var barrier=new CyclicBarrier(3);
            try{
                var future=pool.submit(()->{barrier.await(10,TimeUnit.SECONDS);return mixedFutureClosure.close(me,mf.id());});
                var expiry=pool.submit(()->{barrier.await(10,TimeUnit.SECONDS);return expiries.expire(me,k,mc.id());});
                var assignment=pool.submit(()->{barrier.await(10,TimeUnit.SECONDS);return assignments.assign(me,pk,mp.id());});
                assertEquals(money("-100.00"),future.get(30,TimeUnit.SECONDS).variation());
                assertEquals(money("15.00"),expiry.get(30,TimeUnit.SECONDS).netOptionPnl());
                assertEquals(money("500.00"),assignment.get(30,TimeUnit.SECONDS).notional());
            }finally{pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
            cash(mid,"1385.00","0.00","40.00");assertEquals(0L,pledged(mid));
            assertEquals(25,holdings.findByUserIdAndStockId(mid,stock.getId()).orElseThrow().getQuantity());
            assertEquals(1,count("paper_futures_closures",mid));assertEquals(1,count("paper_secured_option_expiries",mid));assertEquals(1,count("paper_secured_option_assignments",mid));
            var mixedTerminalReport=combinedFinancial.read(me,NOW.minusSeconds(1),EXPIRY_NOW.plusSeconds(1));
            assertEquals(money("-105.00"),mixedTerminalReport.futures().postedVariationLessFees());
            assertEquals(money("15.00"),mixedTerminalReport.optionTerminals().netOptionPnl());assertEquals(1,mixedTerminalReport.optionTerminals().expiryCount());
            assertEquals(money("15.00"),mixedTerminalReport.trades().assignmentSummary().netPremium());
            var terminal=snapshot(mid);
            mixedFutureSource.unavailable=true;expirySource.unavailable=true;assignmentSource.missing=true;
            assertEquals(money("-100.00"),mixedFutureClosure.close(me,mf.id()).variation());
            assertEquals(money("15.00"),expiries.expire(me,k,mc.id()).netOptionPnl());
            assertEquals(money("500.00"),assignments.assign(me,pk,mp.id()).notional());
            assertEquals(terminal,snapshot(mid));assertEquals(retainedSnapshot,snapshot(retained.getId()));
        }finally{testClock.at(NOW);mixedFutureSource.unavailable=false;expirySource.unavailable=false;assignmentSource.missing=false;}

    }
    // Exact query shape on a committed, disposable MySQL fixture. No production SLA claim.
    void observeAssignmentQueryCost(String email,SecuredOptionEarlyClosure.Kind callKind,String callId,SecuredOptionStatus.View call,
            SecuredOptionEarlyClosure.Kind putKind,String putId,SecuredOptionStatus.View put)throws Exception{
        var capture=new ReportingQueryCapture(pooledSource);
        var reader=new SecuredOptionStatus(users,new JdbcTemplate(capture));
        var observations=new ArrayList<Map<String,Object>>();
        var combinedCounts=new ArrayList<Map<String,Object>>();
        var requests=List.<java.util.function.Supplier<Object>>of(()->reader.inspect(email,callKind,callId),()->reader.inspect(email,putKind,putId));
        var owner=users.findByEmailIgnoreCase(email).orElseThrow();
        var foreign=user();
        long uid=owner.getId(),otherId=foreign.getId();
        var before=snapshot(uid);
        // Use a deliberately empty selected period. Owned noise is outside it;
        // foreign noise is inside it. Neither is evidence for the assigned positions.
        var from=Instant.parse("2027-02-01T00:00:00Z");var to=from.plusSeconds(60);
        var expected=combinedFinancial.read(email,from,to);
        String prefix="synthetic-cost-noise-"+UUID.randomUUID()+"-";
        try(var fixture=new JournalReportFixture(capture,false)){
            // JDBC transaction manager binds the SAME wrapped source used by every reader.
            // Identity is a test-only repository stub, not a production auth replacement.
            org.mockito.Mockito.when(fixture.users.findByEmailIgnoreCase(email)).thenReturn(Optional.of(owner));
            var combined=fixture.context.getBean(CombinedFinancialService.class);
            var trades=fixture.context.getBean(CombinedTradeService.class);
            int seeded=0;
            for(int target:List.of(0,100,1000)){
                var args=new ArrayList<Object[]>();
                for(int i=seeded;i<target;i++){
                    args.add(new Object[]{uid,prefix+i,"a".repeat(64),java.sql.Timestamp.from(from.minusSeconds(3600))});
                    args.add(new Object[]{otherId,prefix+i,"a".repeat(64),java.sql.Timestamp.from(from)});
                }
                if(!args.isEmpty())new TransactionTemplate(transactions).executeWithoutResult(t->
                    db.batchUpdate("INSERT INTO settlement_journal(user_id,event_key,action,fingerprint,amount,reference_kind,reference_id,occurred_at) VALUES(?,?,'WITHDRAW',?,1,NULL,NULL,?)",args));
                seeded=target;
                for(int i=0;i<requests.size();i++){
                    var request=requests.get(i);capture.clear();
                    assertEquals(i==0?call:put,request.get());
                    assertEquals(1,capture.snapshot().size());
                    ReportingQueryCostProbe.measure(pooledSource,capture,observations,i==0?"covered-call-assignment":"secured-put-assignment",target,request);
                }
                capture.clear();
                assertEquals(expected.trades(),trades.read(email));
                // Four identity lists + one nonempty equity reference query + two position projections.
                assertEquals(7,capture.snapshot().size(),"Assignment-only fixture trade projection SELECT budget");
                capture.clear();
                assertEquals(expected,combined.read(email,from,to));
                var queries=capture.snapshotIncludingCte();
                // 7 trade + 2 journal + 2 futures (identity and orphan check) + 2 option
                // terminal (identity and orphan CTE) + 4 bond + 4 fund + 8 listed reads.
                // The two new owner-wide integrity checks must not be hidden by a SELECT-prefix-only counter.
                assertEquals(28,capture.snapshot().size(),"Combined fixture SELECT-prefix budget");
                assertEquals(29,queries.size(),"Combined fixture prepared read budget including CTE (identity stub)");
                assertEquals(1,queries.stream().filter(q->q.sql().stripLeading().startsWith("WITH openings AS (")).count(),
                    "One owner-wide secured-option orphan integrity CTE");
                assertEquals(1,queries.stream().filter(q->q.sql().stripLeading().startsWith("SELECT CASE WHEN EXISTS(")&&q.sql().contains("paper_futures_positions p")&&q.sql().contains("FUTURES_OPEN:")).count(),
                    "One owner-wide futures orphan integrity read");
                for(String table:List.of("paper_bond_coupons","paper_bond_redemptions")){
                    assertEquals(1,queries.stream().filter(q->q.sql().contains("SELECT EXISTS(")&&q.sql().contains(table)).count(),
                        "One bidirectional journal integrity query for "+table);
                    assertEquals(1,queries.stream().filter(q->q.sql().contains("SELECT * FROM "+table+" WHERE user_id=? ORDER BY id LIMIT 21")).count(),
                        "One bounded owner receipt query for "+table);
                }
                combinedCounts.add(Map.of("foreignJournalRows",target,"ownedOutsidePeriodRows",target,
                    "tradeProjectionSelects",7,"combinedProjectionSelects",capture.snapshot().size(),"combinedProjectionReadsIncludingCte",queries.size(),"fullEvidenceEqual",true));
                System.out.println("Secured assignment combined synthetic budget: "+combinedCounts.getLast());
            }
        }finally{
            db.update("DELETE FROM settlement_journal WHERE user_id IN (?,?) AND event_key LIKE ?",uid,otherId,prefix+"%");
            users.deleteById(otherId);
        }
        assertEquals(before,snapshot(uid));
        assertEquals(6,observations.size());
        for(var observation:observations){
            assertNotNull(observation.get("estimatedPlan"));assertNotNull(observation.get("actualIteratorPlan"));
            System.out.println("Secured assignment synthetic query cost: "+observation.get("reader")+
                "; foreignRows="+observation.get("addedForeignRowsPerTable")+"; projectionQueries=1; repeatedMs="+observation.get("readerRepeatedMs")+
                "; observations="+observation.get("queryRepeats"));
        }
        java.nio.file.Files.createDirectories(java.nio.file.Path.of("target"));
        java.nio.file.Files.writeString(java.nio.file.Path.of("target/secured-assignment-query-cost.json"),
            new tools.jackson.databind.ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(Map.of(
                "scope","Disposable synthetic assigned call/put; 0/100/1000 unrelated journal rows per identity; no capacity or latency SLA.",
                "combinedCounts",combinedCounts,"observations",observations)));
    }
}
