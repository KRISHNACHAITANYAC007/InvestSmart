package com.example.investsmart.settlement;

import com.example.investsmart.entity.User;
import com.example.investsmart.entity.Stock;
import com.example.investsmart.repository.StockRepository;
import com.example.investsmart.trading.*;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.investment.*;
import com.example.investsmart.security.AdminService;
import java.math.*;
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

@SpringBootTest(properties={"spring.sql.init.mode=always","spring.sql.init.schema-locations=file:deploy/mysql-init/001-app-schema.sql,file:deploy/mysql-init/002-security-schema.sql","spring.jpa.hibernate.ddl-auto=validate","investsmart.security.initialize-schema=false"})
@ActiveProfiles("test") @Import(FundServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_FUND_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class FundServiceMySqlTests {
    static String databaseUrl;
    static final LocalDate NAV=LocalDate.of(2026,12,7),SETTLED=NAV.plusDays(2);
    static final Instant NOW=Instant.parse("2026-12-09T05:00:00Z");
    static BigDecimal n(String value){return new BigDecimal(value);}
    static class Source implements FundExecutions.Source{
        final Map<String,FundExecutions.Reviewed> reviews=new ConcurrentHashMap<>();
        public Optional<FundExecutions.Reviewed> current(long owner,FundExecutions.Request r,Instant now){
            return Optional.ofNullable(reviews.get(r.requestId()));
        }
    }
    static class SipSource implements SipSchedules.Source{
        final Map<UUID,SipSchedules.Review> reviews=new ConcurrentHashMap<>();
        public Optional<SipSchedules.Review> current(SipSchedules.Schedule schedule,Instant now){return Optional.ofNullable(reviews.get(schedule.id()));}
    }
    static class ListedSource implements ListedExecutions.Source{
        final Map<String,ListedExecutions.Review> reviews=new ConcurrentHashMap<>();
        final Map<String,ListedExecutions.Cancellation> cancellations=new ConcurrentHashMap<>();
        public Optional<ListedExecutions.Cancellation> cancellation(long owner,ListedExecutions.Request request,Instant now){
            return Optional.ofNullable(cancellations.get(request.requestId()));
        }
        public Optional<ListedExecutions.Review> current(long owner,ListedExecutions.Request request,Instant now){
            return Optional.ofNullable(reviews.get(request.requestId()));
        }
    }
    static class MixedOrderSource implements AfterMarketListingEligibility,AfterMarketExecution.Sessions {
        public Optional<Evidence> current(String exchange,String key){
            return Optional.of(new Evidence(exchange,key,exchange+"_EQ","EQ","amo-listing-v1:"+"a".repeat(64),NOW,NOW.plusSeconds(600),true));
        }
        public BrokerOrderRules.Terms requireOrder(String exchange,AfterMarketSubmission request,Instant now){
            var result=new BrokerOrderRules.Terms(requireVersion(exchange,request.instrumentKey(),now),BrokerOrderRules.TickUnit.RUPEES,n("0.05"),1,10000);
            result.validate(request);return result;
        }
        public Optional<AfterMarketOrders.Session> current(String exchange,Instant now){
            return Optional.of(new AfterMarketOrders.Session(exchange,"synthetic-session",new AfterMarketDispatchPolicy.Window(NOW.minusSeconds(600),NOW.plusSeconds(600))));
        }
    }
    static class MixedDerivativeSource {
        String calendarVersion;
        boolean available=true;
        static final String DELIVERABLE="NSE_EQ|INE000000085";
        Optional<FuturesPositions.Evidence> future(FuturesPositions.Request r,Instant now){
            return available?Optional.of(new FuturesPositions.Evidence(r.contractKey(),r.side(),r.units(),5,SETTLED,SETTLED.plusDays(10),
                n("100.00"),n("0.05"),n("600.00"),n("2.00"),"synthetic-contract","synthetic-session","synthetic-margin",true,NOW,NOW.minusSeconds(600),NOW.plusSeconds(600))):Optional.empty();
        }
        Optional<SecuredPutPositions.Evidence> put(long uid,SecuredPutPositions.Request r,Instant now){
            return available?Optional.of(new SecuredPutPositions.Evidence(uid,r.requestId(),
                new SecuredOptionCoverage.Contract(r.contractKey(),DELIVERABLE,SecuredOptionCoverage.Type.CASH_SECURED_PUT,5,100,n("50.00"),SETTLED.plusDays(10),true),
                r.units(),SETTLED,n("2.00"),n("0.05"),n("500.00"),n("3.00"),"contract","session","collateral",r.requestId(),calendarVersion,
                true,NOW,NOW.minusSeconds(600),NOW.plusSeconds(600))):Optional.empty();
        }
        Optional<CoveredCallPositions.Evidence> call(long uid,CoveredCallPositions.Request r,Instant now){
            return available?Optional.of(new CoveredCallPositions.Evidence(uid,r.requestId(),
                new SecuredOptionCoverage.Contract(r.contractKey(),DELIVERABLE,SecuredOptionCoverage.Type.COVERED_CALL,5,100,n("50.00"),SETTLED.plusDays(10),true),
                r.units(),SETTLED,n("2.00"),n("0.05"),r.units(),n("25.00"),n("3.00"),"contract","session","collateral",r.requestId(),calendarVersion,
                true,NOW,NOW.minusSeconds(600),NOW.plusSeconds(600))):Optional.empty();
        }
    }
    @TestConfiguration static class Config{
        @Bean MixedDerivativeSource mixedDerivativeSource(){return new MixedDerivativeSource();}
        @Bean FuturesPositions mixedFutures(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,Clock c,MixedDerivativeSource source){
            return new FuturesPositions(u,d,a,s,c,source::future);
        }
        @Bean SecuredPutPositions mixedPuts(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementCalendar cal,Clock c,MixedDerivativeSource source){
            return new SecuredPutPositions(u,d,a,s,cal,c,source::put);
        }
        @Bean CoveredCallPositions mixedCalls(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementCalendar cal,Clock c,MixedDerivativeSource source,StockRepository stocks,SettlementLots lots){
            return new CoveredCallPositions(u,d,a,s,cal,c,source::call,stocks,lots);
        }
        @Bean PriceAlerts mixedAlerts(UserRepository u,StockRepository stocks,JdbcTemplate d,Clock c){return new PriceAlerts(u,stocks,d,c);}
        @Bean MixedOrderSource mixedOrderSource(){return new MixedOrderSource();}
        @Bean BasketOrders mixedBaskets(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting a,SettlementStatus status,PaperPolicy policy,Clock clock,MixedOrderSource source){
            return new BasketOrders(users,stocks,db,a,status,policy,clock,source,source);
        }
        @Bean AfterMarketOrders mixedAmo(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting a,PaperPolicy policy,Clock clock,MixedOrderSource source){
            return new AfterMarketOrders(users,stocks,db,a,policy,clock,exchange->Optional.of(new AfterMarketOrders.Session(exchange,"synthetic-next-session",new AfterMarketDispatchPolicy.Window(NOW.plusSeconds(86400),NOW.plusSeconds(87000)))),source);
        }
        @Bean ListedSource mixedListedSource(){return new ListedSource();}
        @Bean ListedExecutions mixedListed(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock c,ListedSource source){
            return new ListedExecutions(users,db,a,s,c,source);
        }
        @Bean SipSource sipSource(){return new SipSource();}
        @Bean SipSchedules sipSchedules(UserRepository users,JdbcTemplate db,FundExecutions funds,Clock c,SipSource source,PlatformTransactionManager tx){
            return new SipSchedules(users,db,funds,c,source,tx);
        }
        @Bean Source fundSource(){return new Source();}
        @Bean @Primary Clock fundClock(){return Clock.fixed(NOW,ZoneOffset.UTC);}
        @Bean FundExecutions funds(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock c,Source source){
            return new FundExecutions(users,db,a,s,c,source);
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
    @Autowired UserRepository users;@Autowired JdbcTemplate db;@Autowired SettlementAccounting accounting;
    @Autowired SettlementStatus settlement;@Autowired PlatformTransactionManager transactions;@Autowired AdminService admin;
    @Autowired SipSchedules sip;@Autowired SipSource sipSource;
    @Autowired FundExecutions funds;@Autowired Source source;@Autowired javax.sql.DataSource pooledSource;
    User user(String role){
        var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole(role);u.setEmailVerified(true);u.setVirtualBalance(n("1000.00"));return users.saveAndFlush(u);
    }
    void initialize(User u){new TransactionTemplate(transactions).executeWithoutResult(t->accounting.prepare(users.findByIdForUpdate(u.getId()).orElseThrow()));}
    FundExecutions.Request review(User u,String id,FundExecutionPolicy.Action action,String amount,String units,String gross,String fee){
        var req=new FundExecutions.Request(id,"synthetic-1",action,n(amount));
        var e=new FundExecutionPolicy.Evidence(action,req.scheme(),new FundPurchasePolicy.Nav(req.scheme(),NAV,n("12.345678"),3),
            true,"nav","terms","execution",n(units),RoundingMode.HALF_UP,n(gross),n(fee),SETTLED,NOW.minusSeconds(86400),NOW,true);
        source.reviews.put(id,new FundExecutions.Reviewed(u.getId(),req,"posted-"+id,NAV,SETTLED,e));return req;
    }
    FundExecutions.Request buy(User u,String id){return review(u,id,FundExecutionPolicy.Action.PURCHASE,"100.00","8.019","99.00","1.00");}
    FundExecutions.Request sell(User u,String id){return review(u,id,FundExecutionPolicy.Action.REDEMPTION,"5.000","5.000","61.73","0.73");}
    void cash(User u,String v){assertEquals(n(v),settlement.summary(u.getId()).settled());assertEquals(n(v),db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,u.getId()));}
    void units(User u,String v){assertEquals(n(v),funds.holding(u.getEmail(),"synthetic-1"));}
    int count(User u){return db.queryForObject("SELECT COUNT(*) FROM paper_fund_executions WHERE user_id=?",Integer.class,u.getId());}
    Map<String,Object> snapshot(User u){
        var rows=new LinkedHashMap<String,Object>();
        for(String t:List.of("paper_sip_schedules","paper_sip_occurrences","paper_fund_executions","settlement_accounts","settlement_journal","settlement_allocations","settlement_allocation_events"))
            rows.put(t,db.queryForList("SELECT * FROM "+t+" WHERE user_id=? ORDER BY 1,2,3",u.getId()));
        rows.put("wallet",db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,u.getId()));return rows;
    }
    <T> List<T> race(Callable<T> one,Callable<T> two)throws Exception{
        var pool=Executors.newFixedThreadPool(2);var barrier=new CyclicBarrier(2);
        try{
            var a=pool.submit(()->{barrier.await(10,TimeUnit.SECONDS);return one.call();});
            var b=pool.submit(()->{barrier.await(10,TimeUnit.SECONDS);return two.call();});
            return List.of(a.get(30,TimeUnit.SECONDS),b.get(30,TimeUnit.SECONDS));
        }finally{pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
    }
    int attempt(Runnable action){try{action.run();return 200;}catch(ResponseStatusException rejected){return rejected.getStatusCode().value();}}
    byte[] backup()throws Exception{return SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),null,"exec","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysqldump","--user=journal_test","--single-transaction","--skip-lock-tables","--no-tablespaces","--set-gtid-purged=OFF",SettlementJournalMySqlTests.DATABASE).getBytes(StandardCharsets.UTF_8);}
    void restore(byte[] dump)throws Exception{SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),dump,"exec","--interactive","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysql","--user=journal_test",SettlementJournalMySqlTests.DATABASE);}
    @Autowired BasketOrders mixedBaskets;@Autowired AfterMarketOrders mixedAmo;@Autowired StockRepository stocks;
    @Autowired ListedPortfolioService savedPortfolio;
    @Autowired MixedDerivativeSource mixedDerivativeSource;@Autowired FuturesPositions mixedFutures;
    @Autowired SecuredPutPositions mixedPuts;@Autowired CoveredCallPositions mixedCalls;@Autowired PriceAlerts mixedAlerts;
    @Autowired SettlementCalendar calendar;@Autowired com.example.investsmart.repository.HoldingRepository holdings;
    @Autowired SavedDerivativeService savedDerivatives;
    Map<String,Object> allProductSnapshot(User owner){
        var result=mixedSnapshot(owner);
        for(String table:List.of("paper_futures_positions","paper_futures_marks","paper_futures_closures","paper_futures_decisions",
            "paper_secured_put_openings","paper_covered_call_openings","paper_secured_option_closures","paper_secured_option_expiries",
            "paper_secured_option_assignments","paper_share_collateral","paper_price_alerts","paper_price_alert_history",
            "paper_bond_coupons","paper_bond_redemptions","settlement_obligations","settlement_dependencies","settlement_lots","settlement_lot_events","holdings"))
            result.put(table,db.queryForList("SELECT * FROM "+table+" WHERE user_id=? ORDER BY 1,2,3",owner.getId()));
        return result;
    }
    @Autowired CombinedFinancialService combinedFinancial;
    @Autowired ListedExecutions mixedListed;@Autowired ListedSource mixedListedSource;
    ListedExecutions.Request etf(User owner,String id,String isin,int quantity,String price){
        var req=new ListedExecutions.Request(id,ListedInvestmentPreview.Product.ETF,"NSE_EQ|"+isin,ListedExecutions.Side.BUY,quantity);
        var evidence=new ListedInvestmentPreview.Evidence(req.product(),req.key(),isin,true,1,100,
            ListedInvestmentPreview.Basis.INR_PER_UNIT,n(price),NAV,SETTLED,null);
        mixedListedSource.reviews.put(id,new ListedExecutions.Review(owner.getId(),req,"posted-"+id,evidence,n("1.00"),
            "terms","execution","calendar",NOW.minusSeconds(172800),NOW,true));
        return req;
    }
    Map<String,Object> mixedSnapshot(User owner){
        var result=snapshot(owner);
        for(String table:List.of("paper_listed_executions","paper_listed_pending","paper_listed_sale_reservations","paper_baskets","paper_basket_legs","paper_amo_queue"))
            result.put(table,db.queryForList("SELECT * FROM "+table+" WHERE user_id=? ORDER BY 1,2",owner.getId()));
        return result;
    }
    @Test @Timeout(120) void combinedPortfolioKeepsBothProductScopesAndCorruptionSeparate(){
        var owner=user("USER");initialize(owner);var foreign=user("USER");initialize(foreign);
        var fund=funds.apply(owner.getEmail(),buy(owner,"mixed-fund-owner-01"));
        var listed=mixedListed.apply(owner.getEmail(),etf(owner,"mixed-etf-owner-01","INE000000071",2,"100.00"));
        mixedListed.apply(foreign.getEmail(),etf(foreign,"mixed-etf-foreign-01","INE000000072",1,"50.00"));
        cash(owner,"699.00");cash(foreign,"949.00");
        source.reviews.remove("mixed-fund-owner-01");mixedListedSource.reviews.remove("mixed-etf-owner-01");
        var before=mixedSnapshot(owner);var retained=mixedSnapshot(foreign);
        var from=NOW.minusSeconds(1);var to=NOW.plusSeconds(1);
        var financial=combinedFinancial.read(owner.getEmail(),from,to);
        assertEquals("VERIFIED_SAVED_EXECUTIONS",financial.funds().status());assertEquals(n("100.00"),financial.funds().directPurchaseCash());
        assertEquals("VERIFIED_SAVED_EXECUTIONS",financial.listed().status());assertEquals(n("201.00"),financial.listed().etf().purchaseCash());
        assertEquals(n("1.00"),financial.listed().etf().recordedFees());assertEquals(0,financial.listed().bond().purchaseCount());
        assertEquals(n("51.00"),combinedFinancial.read(foreign.getEmail(),from,to).listed().etf().purchaseCash());
        var result=savedPortfolio.readCombined(owner.getEmail());
        assertFalse(result.completeAccountPortfolio());
        assertEquals(List.of(new FundPortfolioEvidence.Position("synthetic-1","8.019000","100.00")),result.funds().positions());
        assertEquals(List.of(new ListedPortfolioEvidence.Position("ETF","INE000000071",2,0,2,0,"0.00","201.00")),result.listed().positions());
        assertEquals(before,mixedSnapshot(owner));assertEquals(retained,mixedSnapshot(foreign));
        var foreignEvidence=savedPortfolio.readCombined(foreign.getEmail());
        assertTrue(foreignEvidence.funds().positions().isEmpty());
        assertEquals("INE000000072",foreignEvidence.listed().positions().getFirst().isin());
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",owner.getId(),"SPEND:PAYMENT:FUND:"+fund.id()+":FULL");
        var corrupted=mixedSnapshot(owner);var partial=savedPortfolio.readCombined(owner.getEmail());
        assertEquals("INCOMPLETE_EVIDENCE",partial.funds().status());assertTrue(partial.funds().positions().isEmpty());
        assertEquals(result.listed(),partial.listed());
        var partialFinancial=combinedFinancial.read(owner.getEmail(),from,to);
        assertEquals("INCOMPLETE_EVIDENCE",partialFinancial.funds().status());assertNull(partialFinancial.funds().directPurchaseCash());
        assertEquals(financial.listed(),partialFinancial.listed());
        assertEquals(n("51.00"),combinedFinancial.read(foreign.getEmail(),from,to).listed().etf().purchaseCash());
        assertEquals(corrupted,mixedSnapshot(owner));assertEquals(retained,mixedSnapshot(foreign));
        assertEquals(listed.isin(),partial.listed().positions().getFirst().isin());
    }
    @Test @Timeout(120) void concurrentFundAndEtfPurchasesCannotDoubleSpendSharedSettledCash()throws Exception{
        var owner=user("USER");initialize(owner);var foreign=user("USER");initialize(foreign);
        funds.apply(owner.getEmail(),buy(owner,"mixed-race-seed-01"));
        var fund=buy(owner,"mixed-race-fund-01");
        var etf=etf(owner,"mixed-race-etf-01","INE000000073",2,"425.00");
        var retained=mixedSnapshot(foreign);
        var outcomes=race(()->attempt(()->funds.apply(owner.getEmail(),fund)),()->attempt(()->mixedListed.apply(owner.getEmail(),etf)));
        assertEquals(List.of(200,400),outcomes.stream().sorted().toList());
        var result=savedPortfolio.readCombined(owner.getEmail());
        assertEquals("VERIFIED_SAVED_HOLDINGS",result.funds().status());
        assertEquals("VERIFIED_SAVED_HOLDINGS",result.listed().status());
        if(outcomes.getFirst()==200){
            cash(owner,"800.00");assertEquals("16.038000",result.funds().positions().getFirst().ownedUnits());
            assertTrue(result.listed().positions().isEmpty());
        }else{
            cash(owner,"49.00");assertEquals("8.019000",result.funds().positions().getFirst().ownedUnits());
            assertEquals("851.00",result.listed().positions().getFirst().acquisitionCash());
        }
        assertEquals(retained,mixedSnapshot(foreign));
    }
    @Test @Timeout(120) void simultaneousSipAndEtfReservationConserveCashAndRecoverWithoutSources()throws Exception{
        var owner=user("USER");initialize(owner);var foreign=user("USER");initialize(foreign);
        var id=UUID.randomUUID();
        var schedule=sip.create(owner.getEmail(),id,"synthetic-1",n("100.00"),SETTLED);
        sipSource.reviews.put(id,new SipSchedules.Review(owner.getId(),id,0,schedule.scheme(),schedule.amount(),
            SETTLED,SETTLED,SETTLED.plusDays(30),"reviewed-schedule"));
        var occurrence=sip.prepare(owner.getEmail(),id,0,SETTLED);
        var fund=new FundExecutions.Request(occurrence.requestId(),occurrence.scheme(),FundExecutionPolicy.Action.PURCHASE,occurrence.amount());
        var evidence=new FundExecutionPolicy.Evidence(fund.action(),fund.scheme(),new FundPurchasePolicy.Nav(fund.scheme(),SETTLED,n("12.345678"),3),
            true,"nav","terms","execution",n("8.019"),RoundingMode.HALF_UP,n("99.00"),n("1.00"),SETTLED,NOW.minusSeconds(60),NOW,true);
        source.reviews.put(fund.requestId(),new FundExecutions.Reviewed(owner.getId(),fund,"posted-"+fund.requestId(),SETTLED,SETTLED,evidence));
        var listed=etf(owner,"sip-etf-reserve-0001","INE000000074",2,"400.00");
        var reviewed=mixedListedSource.reviews.get(listed.requestId());
        mixedListedSource.reviews.put(listed.requestId(),new ListedExecutions.Review(reviewed.owner(),listed,reviewed.executionId(),
            reviewed.evidence(),reviewed.fees(),reviewed.termsVersion(),reviewed.executionVersion(),reviewed.calendarVersion(),reviewed.executedAt(),null,false));
        var retained=mixedSnapshot(foreign);
        assertEquals(List.of(200,200),race(()->attempt(()->sip.execute(owner.getEmail(),id,SETTLED)),
            ()->attempt(()->mixedListed.stage(owner.getEmail(),listed))));
        var posted=sip.inspectOccurrence(owner.getEmail(),id,SETTLED);
        var pending=mixedListed.inspectRequest(owner.getEmail(),listed.requestId()).pending();
        assertEquals("POSTED",posted.status());assertEquals("PENDING",pending.status());
        cash(owner,"99.00");assertEquals(n("801.00"),settlement.summary(owner.getId()).reserved());assertEquals(1,count(owner));
        var combined=savedPortfolio.readCombined(owner.getEmail());
        assertEquals("SAVED_BALANCE_PROJECTION",combined.cash().status());
        assertEquals("99.00",combined.cash().amounts().settledCash());assertEquals("801.00",combined.cash().amounts().reservedCash());
        assertEquals(List.of(new FundPortfolioEvidence.Position("synthetic-1","8.019000","100.00")),combined.funds().positions());
        var rejected=etf(owner,"sip-etf-reject-0002","INE000000075",1,"100.00");
        var rejectedReview=mixedListedSource.reviews.get(rejected.requestId());
        mixedListedSource.reviews.put(rejected.requestId(),new ListedExecutions.Review(rejectedReview.owner(),rejected,rejectedReview.executionId(),
            rejectedReview.evidence(),rejectedReview.fees(),rejectedReview.termsVersion(),rejectedReview.executionVersion(),
            rejectedReview.calendarVersion(),rejectedReview.executedAt(),null,false));
        var before=mixedSnapshot(owner);
        assertEquals(400,attempt(()->mixedListed.stage(owner.getEmail(),rejected)));
        assertEquals(404,attempt(()->mixedListed.inspectRequest(owner.getEmail(),rejected.requestId())));
        assertEquals(before,mixedSnapshot(owner));assertEquals(retained,mixedSnapshot(foreign));
        mixedListedSource.cancellations.put(listed.requestId(),new ListedExecutions.Cancellation(owner.getId(),listed,reviewed.executionId(),"reviewed-cancel",NOW));
        var cancelled=mixedListed.cancel(owner.getEmail(),listed);assertEquals("CANCELLED",cancelled.status());
        cash(owner,"900.00");assertEquals(n("0.00"),settlement.summary(owner.getId()).reserved());
        source.reviews.remove(fund.requestId());sipSource.reviews.remove(id);mixedListedSource.reviews.remove(listed.requestId());
        mixedListedSource.cancellations.remove(listed.requestId());
        var settled=mixedSnapshot(owner);
        var integratedReport=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1));
        var period=integratedReport.funds();
        assertEquals("VERIFIED_SAVED_EXECUTIONS",integratedReport.listed().status());assertEquals(0,integratedReport.listed().etf().purchaseCount());
        assertEquals(n("0.00"),integratedReport.listed().etf().purchaseCash());assertEquals(n("0.00"),integratedReport.listed().etf().recordedFees());
        assertEquals("VERIFIED_SAVED_EXECUTIONS",period.status());assertEquals(1,period.sipPurchaseCount());
        assertEquals(n("100.00"),period.sipPurchaseCash());assertEquals(n("1.00"),period.recordedFees());
        assertEquals(posted,sip.execute(owner.getEmail(),id,SETTLED));
        assertEquals(cancelled,mixedListed.cancel(owner.getEmail(),listed));
        assertEquals(cancelled,mixedListed.inspectRequest(owner.getEmail(),listed.requestId()).pending());
        var recovered=savedPortfolio.readCombined(owner.getEmail());
        assertEquals("SAVED_BALANCE_PROJECTION",recovered.cash().status());
        assertEquals("900.00",recovered.cash().amounts().settledCash());assertEquals("0.00",recovered.cash().amounts().reservedCash());
        assertEquals(combined.funds(),recovered.funds());assertEquals(settled,mixedSnapshot(owner));assertEquals(retained,mixedSnapshot(foreign));
    }
    @Test @Timeout(300) void allApprovedProductsShareOneCashAccountAndRecover()throws Exception{
        var owner=user("USER");owner.setVirtualBalance(n("2500.00"));users.saveAndFlush(owner);initialize(owner);var foreign=user("USER");initialize(foreign);
        var stock=new Stock();stock.setSymbol("CROSSPRODUCTA");stock.setInstrumentKey("NSE_EQ|CROSSPRODUCTA");stock.setExchange("NSE");stock.setIsin("INE000000081");stock=stocks.saveAndFlush(stock);
        var second=new Stock();second.setSymbol("CROSSPRODUCTB");second.setInstrumentKey("NSE_EQ|CROSSPRODUCTB");second.setExchange("NSE");second.setIsin("INE000000082");second=stocks.saveAndFlush(second);
        String email=owner.getEmail();long uid=owner.getId();
        var fund=buy(owner,"cross-product-fund-001");var postedFund=funds.apply(email,fund);
        var listed=etf(owner,"cross-product-etf-0001","INE000000083",2,"100.00");
        var reviewed=mixedListedSource.reviews.get(listed.requestId());
        mixedListedSource.reviews.put(listed.requestId(),new ListedExecutions.Review(reviewed.owner(),listed,reviewed.executionId(),reviewed.evidence(),reviewed.fees(),reviewed.termsVersion(),reviewed.executionVersion(),reviewed.calendarVersion(),reviewed.executedAt(),null,false));
        var staged=mixedListed.stage(email,listed);
        var scheduleId=UUID.randomUUID();
        var schedule=sip.create(email,scheduleId,"synthetic-1",n("100.00"),SETTLED);
        sipSource.reviews.put(scheduleId,new SipSchedules.Review(uid,scheduleId,0,schedule.scheme(),schedule.amount(),SETTLED,SETTLED,SETTLED.plusDays(30),"reviewed-schedule"));
        var occurrence=sip.prepare(email,scheduleId,0,SETTLED);
        var sipFund=new FundExecutions.Request(occurrence.requestId(),occurrence.scheme(),FundExecutionPolicy.Action.PURCHASE,occurrence.amount());
        var sipEvidence=new FundExecutionPolicy.Evidence(sipFund.action(),sipFund.scheme(),new FundPurchasePolicy.Nav(sipFund.scheme(),SETTLED,n("12.345678"),3),
            true,"nav","terms","execution",n("8.019"),RoundingMode.HALF_UP,n("99.00"),n("1.00"),SETTLED,NOW.minusSeconds(60),NOW,true);
        source.reviews.put(sipFund.requestId(),new FundExecutions.Reviewed(uid,sipFund,"posted-"+sipFund.requestId(),SETTLED,SETTLED,sipEvidence));
        var postedSip=sip.execute(email,scheduleId,SETTLED);assertEquals("POSTED",postedSip.status());
        var bond=new ListedExecutions.Request("cross-product-bond-0001",ListedInvestmentPreview.Product.BOND,"NSE_EQ|INE000000086",ListedExecutions.Side.BUY,2);
        var bondEvidence=new ListedInvestmentPreview.Evidence(bond.product(),bond.key(),"INE000000086",true,1,100,ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("50.00"),NAV,SETTLED,SETTLED.plusYears(1));
        mixedListedSource.reviews.put(bond.requestId(),new ListedExecutions.Review(uid,bond,"posted-"+bond.requestId(),bondEvidence,n("1.00"),"terms","execution","calendar",NOW.minusSeconds(172800),NOW,true));
        var postedBond=mixedListed.apply(email,bond);
        var deliverable=new Stock();deliverable.setSymbol("CROSSPRODUCTCALL");deliverable.setInstrumentKey(MixedDerivativeSource.DELIVERABLE);
        deliverable.setExchange("NSE");deliverable.setIsin("INE000000085");
        final var deliveredStock=stocks.saveAndFlush(deliverable);
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            var locked=users.findByIdForUpdate(uid).orElseThrow();
            accounting.deliver(locked,"cross-product-delivery-"+uid,deliveredStock.getId(),10,n("1000.00"));
            var holding=new com.example.investsmart.entity.Holding();holding.setUser(locked);holding.setStock(deliveredStock);holding.setQuantity(10);
            holdings.saveAndFlush(holding);
        });
        mixedDerivativeSource.calendarVersion=calendar.activate(new ReviewedCalendar("NSE","FNO","https://example.invalid/cross-product.csv","e".repeat(64),
            List.of(new ReviewedCalendar.Day(SETTLED,true,true,"synthetic"),new ReviewedCalendar.Day(SETTLED.plusDays(1),true,true,"synthetic"))),"TEST","Synthetic cross-product settlement calendar");
        var futureRequest=new FuturesPositions.Request("cross-product-future-01","NSE_FO|12347",FuturesMarkPolicy.Side.LONG,10);
        var putRequest=new SecuredPutPositions.Request("cross-product-put-0001","NSE_FO|12346",10);
        var callRequest=new CoveredCallPositions.Request("cross-product-call-001","NSE_FO|12345",10);
        var future=mixedFutures.open(email,futureRequest);
        var put=mixedPuts.open(email,putRequest);
        var call=mixedCalls.open(email,callRequest);
        var alert=mixedAlerts.create(email,"cross-product-alert-01",deliveredStock.getId(),PriceAlertPolicy.Condition.AT_OR_ABOVE,n("100.05"),NOW.plusSeconds(600));
        var alertId=alert.snapshot().definition().id();
        var triggered=mixedAlerts.evaluate(uid,alertId,new PriceAlertPolicy.Observation(deliveredStock.getInstrumentKey(),n("101.00"),NOW));
        assertEquals(PriceAlertTransition.State.TRIGGERED,triggered.snapshot().state());
        assertEquals(1,mixedAlerts.notifications(email,25,0).size());
        assertEquals(n("40.00"),settlement.summary(uid).restricted());
        var basketRequest=new BasketSubmission("cross-product-basket-01",List.of(new PaperBasketPreview.Leg(stock.getId(),stock.getInstrumentKey(),1,n("100.00")),new PaperBasketPreview.Leg(second.getId(),second.getInstrumentKey(),1,n("100.00"))));
        var amoRequest=new AfterMarketSubmission("cross-product-amo-0001",stock.getId(),stock.getInstrumentKey(),2,n("100.00"));
        var foreignRequest=new AfterMarketSubmission("cross-product-foreign-01",stock.getId(),stock.getInstrumentKey(),1,n("100.00"));
        var foreignOrder=mixedAmo.submit(foreign.getEmail(),foreignRequest);
        var retained=allProductSnapshot(foreign);
        assertEquals(List.of(200,200),race(()->attempt(()->mixedBaskets.submit(email,basketRequest)),()->attempt(()->mixedAmo.submit(email,amoRequest))));
        var basket=mixedBaskets.submit(email,basketRequest);var amo=mixedAmo.submit(email,amoRequest);
        BigDecimal basketCash=basket.legs().stream().map(BasketOrders.LegView::reservedCash).reduce(n("0.00"),BigDecimal::add);
        BigDecimal derivativeReserve=n("1125.00");
        BigDecimal reserve=n("201.00").add(basketCash).add(amo.reservedCash()).add(derivativeReserve);
        assertEquals(reserve,settlement.summary(uid).reserved());cash(owner,n("2191.00").subtract(reserve).toPlainString());
        var rejected=etf(owner,"cross-product-overdraw-01","INE000000084",1,"10000.00");
        var before=allProductSnapshot(owner);
        assertEquals(400,attempt(()->mixedListed.apply(email,rejected)));
        assertEquals(before,allProductSnapshot(owner));assertEquals(retained,allProductSnapshot(foreign));
        assertEquals(404,attempt(()->mixedAmo.cancel(foreign.getEmail(),amo.id())));
        assertEquals(404,attempt(()->mixedBaskets.cancel(foreign.getEmail(),basket.id())));
        assertEquals(404,attempt(()->mixedAlerts.inspect(foreign.getEmail(),alertId)));
        assertEquals(404,attempt(()->sip.inspectOccurrence(foreign.getEmail(),scheduleId,SETTLED)));
        assertEquals(404,attempt(()->savedDerivatives.futureRequest(foreign.getEmail(),futureRequest.requestId())));
        assertEquals(404,attempt(()->mixedPuts.inspect(foreign.getEmail(),put.id())));
        assertEquals(404,attempt(()->mixedCalls.inspect(foreign.getEmail(),call.id())));
        assertEquals(before,allProductSnapshot(owner));assertEquals(retained,allProductSnapshot(foreign));
        byte[] openDump=backup();assertTrue(openDump.length>1000);
        source.reviews.remove(fund.requestId());source.reviews.remove(sipFund.requestId());sipSource.reviews.remove(scheduleId);
        mixedListedSource.reviews.remove(listed.requestId());mixedListedSource.reviews.remove(bond.requestId());
        mixedDerivativeSource.available=false;
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(before,allProductSnapshot(owner));assertEquals(retained,allProductSnapshot(foreign));
        assertEquals(postedFund,funds.apply(email,fund));assertEquals(staged,mixedListed.inspectRequest(email,listed.requestId()).pending());
        assertEquals(basket,mixedBaskets.submit(email,basketRequest));assertEquals(amo,mixedAmo.submit(email,amoRequest));
        assertEquals(postedSip,sip.execute(email,scheduleId,SETTLED));
        assertEquals(postedBond,mixedListed.apply(email,bond));
        assertEquals(future,mixedFutures.open(email,futureRequest));
        assertEquals(put,mixedPuts.open(email,putRequest));assertEquals(call,mixedCalls.open(email,callRequest));
        assertEquals(triggered,mixedAlerts.inspect(email,alertId));
        // The dump contains the actual posted purchases, alert receipt and all shared reservations.
        var actor=user("ADMIN");String session=UUID.randomUUID().toString();
        Instant current=Instant.now();var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var deletion=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+uid);deletion.setAttribute("sessionId",session);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            assertTrue(admin.deleteUser(actor.getEmail(),uid,email,"synthetic all product rollback",deletion)>0);
            for(String table:before.keySet())if(!table.equals("wallet"))
                assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,uid));
            tx.setRollbackOnly();
        });
        assertTrue(users.existsById(uid));assertEquals(before,allProductSnapshot(owner));assertEquals(retained,allProductSnapshot(foreign));
        assertTrue(admin.deleteUser(actor.getEmail(),uid,email,"synthetic all product deletion",deletion)>0);
        assertFalse(users.existsById(uid));assertEquals(retained,allProductSnapshot(foreign));
        restore(openDump);
        assertTrue(users.existsById(uid));assertEquals(before,allProductSnapshot(owner));assertEquals(retained,allProductSnapshot(foreign));
        assertEquals(reserve,settlement.summary(uid).reserved());assertEquals(postedFund,funds.inspectRequest(email,fund.requestId()));
        assertEquals(staged,mixedListed.inspectRequest(email,listed.requestId()).pending());
        assertEquals(basket,mixedBaskets.submit(email,basketRequest));assertEquals(amo,mixedAmo.submit(email,amoRequest));
        assertEquals(postedSip,sip.execute(email,scheduleId,SETTLED));
        assertEquals(postedBond,mixedListed.apply(email,bond));
        assertEquals(future,mixedFutures.open(email,futureRequest));
        assertEquals(put,mixedPuts.open(email,putRequest));assertEquals(call,mixedCalls.open(email,callRequest));
        assertEquals(triggered,mixedAlerts.inspect(email,alertId));
        assertEquals(List.of(200,200),race(()->attempt(()->mixedBaskets.cancel(email,basket.id())),()->attempt(()->mixedAmo.cancel(email,amo.id()))));
        cash(owner,"865.00");assertEquals(n("1326.00"),settlement.summary(uid).reserved());
        mixedListedSource.cancellations.put(listed.requestId(),new ListedExecutions.Cancellation(uid,listed,reviewed.executionId(),"reviewed-cancel",NOW));
        var cancelled=mixedListed.cancel(email,listed);assertEquals("CANCELLED",cancelled.status());
        cash(owner,"1066.00");assertEquals(derivativeReserve,settlement.summary(uid).reserved());
        var terminal=allProductSnapshot(owner);
        assertEquals("CANCELLED",mixedBaskets.cancel(email,basket.id()).status());
        assertEquals("CANCELLED",mixedAmo.cancel(email,amo.id()).status());
        assertEquals(cancelled,mixedListed.cancel(email,listed));
        assertEquals(terminal,allProductSnapshot(owner));assertEquals(retained,allProductSnapshot(foreign));
        var report=combinedFinancial.read(email,NOW.minusSeconds(1),NOW.plusSeconds(1));
        assertEquals("VERIFIED_SAVED_EXECUTIONS",report.funds().status());assertEquals(n("100.00"),report.funds().directPurchaseCash());
        assertEquals(1,report.funds().sipPurchaseCount());assertEquals(n("100.00"),report.funds().sipPurchaseCash());
        assertEquals("VERIFIED_SAVED_EXECUTIONS",report.listed().status());assertEquals(0,report.listed().etf().purchaseCount());
        assertEquals(1,report.listed().bond().purchaseCount());assertEquals(n("101.00"),report.listed().bond().purchaseCash());
        var portfolio=savedPortfolio.readCombined(email);
        assertEquals("SAVED_BALANCE_PROJECTION",portfolio.cash().status());
        assertEquals("1066.00",portfolio.cash().amounts().settledCash());
        assertEquals("1125.00",portfolio.cash().amounts().reservedCash());
        assertEquals("VERIFIED_SAVED_POSITIONS",portfolio.futures().status());assertEquals(1,portfolio.futures().positions().size());
        assertEquals("VERIFIED_SAVED_POSITIONS",portfolio.securedOptions().status());assertEquals(2,portfolio.securedOptions().positions().size());
        assertEquals("40.00",portfolio.cash().amounts().restrictedCredit());
        assertEquals(foreignOrder,mixedAmo.submit(foreign.getEmail(),foreignRequest));
        assertEquals(retained,allProductSnapshot(foreign));assertEquals(terminal,allProductSnapshot(owner));
    }
    @Test @Timeout(120) void savedFundPortfolioReconcilesFractionalUnitsAndWithholdsUnsupportedCost(){
        var owner=user("USER");initialize(owner);var foreign=user("USER");initialize(foreign);
        var purchase=funds.apply(owner.getEmail(),buy(owner,"fund-portfolio-purchase-01"));
        funds.apply(foreign.getEmail(),buy(foreign,"fund-portfolio-foreign-01"));
        var retained=snapshot(foreign);var before=snapshot(owner);
        var first=savedPortfolio.readFunds(owner.getEmail());
        assertEquals("VERIFIED_SAVED_HOLDINGS",first.status());assertFalse(first.completeAccountPortfolio());
        assertEquals(List.of(new FundPortfolioEvidence.Position("synthetic-1","8.019000","100.00")),first.positions());
        assertEquals(before,snapshot(owner));assertEquals(retained,snapshot(foreign));
        funds.apply(owner.getEmail(),sell(owner,"fund-portfolio-redemption-01"));
        var remaining=snapshot(owner);var second=savedPortfolio.readFunds(owner.getEmail());
        var report=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).funds();
        assertEquals("VERIFIED_SAVED_EXECUTIONS",report.status());assertEquals(1,report.directPurchaseCount());
        assertEquals(0,report.sipPurchaseCount());assertEquals(1,report.redemptionCount());
        assertEquals(n("100.00"),report.directPurchaseCash());assertEquals(n("0.00"),report.sipPurchaseCash());
        assertEquals(n("61.00"),report.redemptionProceeds());assertEquals(n("1.73"),report.recordedFees());
        assertEquals(0,combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW).funds().directPurchaseCount());
        assertEquals(n("100.00"),combinedFinancial.read(foreign.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).funds().directPurchaseCash());
        assertEquals(List.of(new FundPortfolioEvidence.Position("synthetic-1","3.019000",null)),second.positions());
        var combined=savedPortfolio.readCombined(owner.getEmail());
        assertFalse(combined.completeAccountPortfolio());assertEquals(second,combined.funds());
        assertEquals("VERIFIED_SAVED_HOLDINGS",combined.listed().status());assertTrue(combined.listed().positions().isEmpty());
        assertEquals(remaining,snapshot(owner));assertEquals(retained,snapshot(foreign));
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",owner.getId(),"SPEND:PAYMENT:FUND:"+purchase.id()+":FULL");
        var invalid=savedPortfolio.readFunds(owner.getEmail());
        var invalidReport=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).funds();
        assertEquals("INCOMPLETE_EVIDENCE",invalidReport.status());assertNull(invalidReport.directPurchaseCash());
        assertEquals("INCOMPLETE_EVIDENCE",invalid.status());assertTrue(invalid.positions().isEmpty());
        assertEquals(first.positions(),savedPortfolio.readFunds(foreign.getEmail()).positions());
        assertEquals(invalid,savedPortfolio.readCombined(owner.getEmail()).funds());
        assertEquals(first,savedPortfolio.readCombined(foreign.getEmail()).funds());
        assertEquals(retained,snapshot(foreign));
    }
    @Test @Timeout(300) void settledFundLifecycleConcurrencyRollbackRestoreAndAdminDeletion()throws Exception{
        assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        var owner=user("USER");initialize(owner);var other=user("USER");initialize(other);
        var competing=user("USER");initialize(competing);
        var req=buy(competing,"fund-mysql-compete-01");
        // Shared user lock also protects a competing reservation by another product.
        var results=race(()->attempt(()->funds.apply(competing.getEmail(),req)),()->attempt(()->new TransactionTemplate(transactions).executeWithoutResult(tx->{
            var u=users.findByIdForUpdate(competing.getId()).orElseThrow();
            if(settlement.summary(u.getId()).settled().compareTo(n("950.00"))<0)throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST);
            accounting.reserve(u,"PAPER_BASKET","fund-mysql-competing-cash",n("950.00"),false);
        })));
        assertEquals(List.of(200,400),results.stream().sorted().toList());
        assertTrue(settlement.summary(competing.getId()).settled().signum()>=0);
        var purchase=buy(owner,"fund-mysql-purchase-01");
        var before=snapshot(owner);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{funds.apply(owner.getEmail(),purchase);tx.setRollbackOnly();});
        assertEquals(before,snapshot(owner));
        var duplicate=race(()->funds.apply(owner.getEmail(),purchase),()->funds.apply(owner.getEmail(),purchase));
        assertEquals(duplicate.getFirst(),duplicate.getLast());assertEquals(1,count(owner));cash(owner,"900.00");units(owner,"8.019000");
        assertEquals(404,attempt(()->funds.inspect(other.getEmail(),duplicate.getFirst().id())));
        var retainedPurchase=buy(other,"fund-mysql-retained-01");funds.apply(other.getEmail(),retainedPurchase);
        var retained=snapshot(other);
        var first=sell(owner,"fund-mysql-redemption-01");var second=sell(owner,"fund-mysql-redemption-02");
        var outcomes=race(()->attempt(()->funds.apply(owner.getEmail(),first)),()->attempt(()->funds.apply(owner.getEmail(),second)));
        assertEquals(List.of(200,503),outcomes.stream().sorted().toList());
        var winner=outcomes.getFirst()==200?first:second;
        var posted=funds.apply(owner.getEmail(),winner);
        cash(owner,"961.00");units(owner,"3.019000");assertEquals(2,count(owner));
        assertEquals(retained,snapshot(other));
        var saved=snapshot(owner);byte[] dump=backup();assertTrue(dump.length>1000);
        source.reviews.clear();
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(saved,snapshot(owner));assertEquals(posted,funds.apply(owner.getEmail(),winner));
        db.update("DELETE FROM paper_fund_executions WHERE user_id=?",owner.getId());restore(dump);
        assertEquals(saved,snapshot(owner));assertEquals(retained,snapshot(other));units(owner,"3.019000");cash(owner,"961.00");
        assertEquals(posted,funds.apply(owner.getEmail(),winner));
        // All user-facing saved reads survive source loss and recovery and keep direct/SIP identity separate.
        assertEquals(posted,funds.inspect(owner.getEmail(),posted.id()));
        assertEquals(posted,funds.inspectRequest(owner.getEmail(),winner.requestId()));
        var firstPage=funds.history(owner.getEmail(),"synthetic-1",0,1);
        var secondPage=funds.history(owner.getEmail(),"synthetic-1",1,1);
        assertTrue(firstPage.hasMore());assertFalse(secondPage.hasMore());
        assertEquals(Set.of(duplicate.getFirst().id(),posted.id()),Set.of(firstPage.executions().getFirst().id(),secondPage.executions().getFirst().id()));
        assertEquals(404,attempt(()->funds.inspectRequest(other.getEmail(),winner.requestId())));
        assertEquals(saved,snapshot(owner));assertEquals(retained,snapshot(other));
        var actor=user("ADMIN");String session=UUID.randomUUID().toString();
        Instant current=Instant.now();var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var deletion=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+owner.getId());deletion.setAttribute("sessionId",session);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            assertTrue(admin.deleteUser(actor.getEmail(),owner.getId(),owner.getEmail(),"synthetic fund rollback",deletion)>0);
            assertEquals(0,count(owner));tx.setRollbackOnly();
        });
        assertTrue(users.existsById(owner.getId()));assertEquals(saved,snapshot(owner));assertEquals(retained,snapshot(other));
        assertTrue(admin.deleteUser(actor.getEmail(),owner.getId(),owner.getEmail(),"synthetic fund deletion",deletion)>0);
        assertFalse(users.existsById(owner.getId()));assertEquals(0,count(owner));assertEquals(retained,snapshot(other));
    }
    @Test @Timeout(300) void sipInsufficientCashConcurrentRetryAtomicPostingRestartRestoreAndDeletion()throws Exception{
        var owner=user("USER");initialize(owner);var other=user("USER");initialize(other);
        var id=UUID.randomUUID();var schedule=sip.create(owner.getEmail(),id,"synthetic-1",n("100.00"),SETTLED);
        sipSource.reviews.put(id,new SipSchedules.Review(owner.getId(),id,0,schedule.scheme(),schedule.amount(),SETTLED,SETTLED,SETTLED.plusDays(30),"reviewed-schedule"));
        var pending=sip.prepare(owner.getEmail(),id,0,SETTLED);
        assertEquals(404,attempt(()->sip.inspectOccurrence(other.getEmail(),id,SETTLED)));
        assertEquals(404,attempt(()->sip.occurrences(other.getEmail(),id,null,1)));
        assertEquals(List.of(pending),sip.occurrences(owner.getEmail(),id,null,1).occurrences());
        assertTrue(sip.occurrences(owner.getEmail(),id,SETTLED,1).occurrences().isEmpty());
        var request=new FundExecutions.Request(pending.requestId(),pending.scheme(),FundExecutionPolicy.Action.PURCHASE,pending.amount());
        var e=new FundExecutionPolicy.Evidence(request.action(),request.scheme(),new FundPurchasePolicy.Nav(request.scheme(),SETTLED,n("12.345678"),3),
            true,"nav","terms","execution",n("8.019"),RoundingMode.HALF_UP,n("99.00"),n("1.00"),SETTLED,NOW.minusSeconds(60),NOW,true);
        source.reviews.put(request.requestId(),new FundExecutions.Reviewed(owner.getId(),request,"posted-"+request.requestId(),SETTLED,SETTLED,e));
        assertEquals(400,attempt(()->funds.apply(owner.getEmail(),request)));
        // Use an actual reviewed ETF reservation rather than a fabricated allocation.
        var etf=etf(owner,"sip-competing-etf-01","INE000000094",2,"474.50");
        var reviewed=mixedListedSource.reviews.get(etf.requestId());
        mixedListedSource.reviews.put(etf.requestId(),new ListedExecutions.Review(reviewed.owner(),etf,reviewed.executionId(),
            reviewed.evidence(),reviewed.fees(),reviewed.termsVersion(),reviewed.executionVersion(),reviewed.calendarVersion(),
            reviewed.executedAt(),null,false));
        var reserved=mixedListed.stage(owner.getEmail(),etf);
        assertEquals(n("950.00"),reserved.cash());
        assertEquals(n("950.00"),settlement.summary(owner.getId()).reserved());
        var reservedSnapshot=mixedSnapshot(owner);
        assertEquals(400,attempt(()->sip.execute(owner.getEmail(),id,SETTLED)));
        assertEquals(400,sip.inspectOccurrence(owner.getEmail(),id,SETTLED).lastFailure());assertEquals(0,count(owner));cash(owner,"50.00");
        assertEquals(reserved,mixedListed.inspectRequest(owner.getEmail(),etf.requestId()).pending());
        assertEquals(reservedSnapshot.get("paper_listed_pending"),mixedSnapshot(owner).get("paper_listed_pending"));
        assertEquals(n("950.00"),settlement.summary(owner.getId()).reserved());
        var combinedPending=savedPortfolio.readCombined(owner.getEmail());
        assertTrue(combinedPending.funds().positions().isEmpty());
        assertEquals("950.00",combinedPending.listed().positions().getFirst().pendingPurchaseCash());
        mixedListedSource.cancellations.put(etf.requestId(),new ListedExecutions.Cancellation(owner.getId(),etf,reviewed.executionId(),"reviewed-cancel",NOW));
        assertEquals("CANCELLED",mixedListed.cancel(owner.getEmail(),etf).status());
        assertEquals(n("0.00"),settlement.summary(owner.getId()).reserved());
        mixedListedSource.reviews.remove(etf.requestId());mixedListedSource.cancellations.remove(etf.requestId());
        assertEquals("CANCELLED",mixedListed.inspectRequest(owner.getEmail(),etf.requestId()).pending().status());
        cash(owner,"1000.00");
        db.update("UPDATE paper_sip_occurrences SET request_id='corrupt-sip-request' WHERE schedule_id=?",id.toString());
        try{
            assertEquals(503,attempt(()->sip.occurrences(owner.getEmail(),id,null,1)));
            assertEquals(503,attempt(()->sip.prepare(owner.getEmail(),id,0,SETTLED)));
            assertEquals(503,attempt(()->sip.execute(owner.getEmail(),id,SETTLED)));
            cash(owner,"1000.00");assertEquals(0,count(owner));
        }finally{db.update("UPDATE paper_sip_occurrences SET request_id=? WHERE schedule_id=?",pending.requestId(),id.toString());}
        var before=snapshot(owner);
        db.execute("ALTER TABLE paper_sip_occurrences ADD CONSTRAINT synthetic_sip_post_failure CHECK(user_id<>"+owner.getId()+" OR status<>'POSTED')");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->sip.execute(owner.getEmail(),id,SETTLED));}
        finally{db.execute("ALTER TABLE paper_sip_occurrences DROP CHECK synthetic_sip_post_failure");}
        assertEquals(before,snapshot(owner));assertEquals(0,count(owner));
        var worker=new SipRecoveryWorker(sip);
        // A separate worker and direct retry can race on the same durable occurrence.
        var results=race(()->{var batch=worker.recover(owner.getEmail(),null,1);
                assertTrue(batch.outcomes().isEmpty()||"POSTED".equals(batch.outcomes().getFirst().status()));
                return sip.execute(owner.getEmail(),id,SETTLED);},
            ()->sip.execute(owner.getEmail(),id,SETTLED));
        var posted=results.getFirst();assertEquals(posted,results.getLast());assertEquals("POSTED",posted.status());assertNull(posted.lastFailure());
        var occurrenceHistory=sip.occurrences(owner.getEmail(),id,null,1);assertEquals(List.of(posted),occurrenceHistory.occurrences());assertNull(occurrenceHistory.nextCursor());
        cash(owner,"900.00");units(owner,"8.019000");assertEquals(1,count(owner));assertEquals(SETTLED.plusDays(30),sip.inspect(owner.getEmail(),id).nextDue());
        var sipReport=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).funds();
        assertEquals("VERIFIED_SAVED_EXECUTIONS",sipReport.status());assertEquals(0,sipReport.directPurchaseCount());assertEquals(1,sipReport.sipPurchaseCount());assertEquals(n("100.00"),sipReport.sipPurchaseCash());
        assertEquals(List.of(new FundPortfolioEvidence.Position("synthetic-1","8.019000","100.00")),savedPortfolio.readFunds(owner.getEmail()).positions());
        var otherId=UUID.randomUUID();sip.create(other.getEmail(),otherId,"synthetic-1",n("100.00"),SETTLED);
        var retained=snapshot(other);var saved=snapshot(owner);byte[] dump=backup();
        source.reviews.clear();sipSource.reviews.clear();
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(saved,snapshot(owner));assertEquals(posted,sip.execute(owner.getEmail(),id,SETTLED));assertEquals(occurrenceHistory,sip.occurrences(owner.getEmail(),id,null,1));
        assertTrue(worker.recover(owner.getEmail(),null,1).outcomes().isEmpty());
        db.update("DELETE FROM paper_sip_occurrences WHERE user_id=?",owner.getId());
        assertEquals(503,attempt(()->funds.holding(owner.getEmail(),"synthetic-1")));
        assertEquals(503,attempt(()->funds.inspect(owner.getEmail(),posted.fundId())));
        assertEquals("INCOMPLETE_EVIDENCE",savedPortfolio.readFunds(owner.getEmail()).status());
        db.update("DELETE FROM paper_fund_executions WHERE user_id=?",owner.getId());restore(dump);
        assertEquals(saved,snapshot(owner));assertEquals(retained,snapshot(other));assertEquals(posted,sip.execute(owner.getEmail(),id,SETTLED));assertEquals(occurrenceHistory,sip.occurrences(owner.getEmail(),id,null,1));
        var actor=user("ADMIN");String session=UUID.randomUUID().toString();Instant current=Instant.now();var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var deletion=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+owner.getId());deletion.setAttribute("sessionId",session);
        new TransactionTemplate(transactions).executeWithoutResult(t->{
            assertTrue(admin.deleteUser(actor.getEmail(),owner.getId(),owner.getEmail(),"synthetic SIP rollback",deletion)>0);
            assertEquals(0,count(owner));t.setRollbackOnly();
        });
        assertTrue(users.existsById(owner.getId()));assertEquals(saved,snapshot(owner));
        assertTrue(admin.deleteUser(actor.getEmail(),owner.getId(),owner.getEmail(),"synthetic SIP deletion",deletion)>0);
        assertFalse(users.existsById(owner.getId()));
        for(String table:List.of("paper_sip_occurrences","paper_sip_schedules","paper_fund_executions"))
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,owner.getId()));
        assertEquals(retained,snapshot(other));
    }

    long selectCount(){
        return db.query("SHOW SESSION STATUS LIKE 'Com_select'",(rs,n)->Long.parseLong(rs.getString(2))).getFirst();
    }
    long measureHolding(User u,String expected){
        return new TransactionTemplate(transactions).execute(t->{
            long start=selectCount(),began=System.nanoTime();
            units(u,expected);
            long elapsed=System.nanoTime()-began,delta=selectCount()-start;
            System.out.printf("Fund holding reconciliation: selects=%d elapsed_ms=%.3f%n",delta,elapsed/1000000.0);
            return delta;
        });
    }
    @Test @Timeout(120) void populatedFundPeriodUsesBoundedQueriesAndRetainsForeignHistory(){
        var owner=user("USER");initialize(owner);var foreign=user("USER");initialize(foreign);
        var buy=buy(owner,"fund-period-budget-buy-01");var sell=sell(owner,"fund-period-budget-sell-01");
        funds.apply(owner.getEmail(),buy);funds.apply(owner.getEmail(),sell);
        source.reviews.remove(buy.requestId());source.reviews.remove(sell.requestId());
        var from=NOW.minusSeconds(1);var to=NOW.plusSeconds(1);
        var expected=combinedFinancial.read(owner.getEmail(),from,to).funds();
        assertEquals("VERIFIED_SAVED_EXECUTIONS",expected.status());
        var before=snapshot(owner);var retained=snapshot(foreign);
        var capture=new ReportingQueryCapture(pooledSource);
        var reportDb=new JdbcTemplate(capture);
        var tx=new TransactionTemplate(new org.springframework.jdbc.datasource.DataSourceTransactionManager(capture));
        tx.setReadOnly(true);tx.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ);
        String prefix="fund-period-noise-"+UUID.randomUUID()+"-";
        try{
            for(int size:List.of(0,100,1000)){
                db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key LIKE ?",foreign.getId(),prefix+"%");
                var args=new ArrayList<Object[]>();
                for(int i=0;i<size;i++)args.add(new Object[]{foreign.getId(),prefix+i,"a".repeat(64),java.sql.Timestamp.from(NOW)});
                if(!args.isEmpty())db.batchUpdate("INSERT INTO settlement_journal(user_id,event_key,action,fingerprint,amount,reference_kind,reference_id,occurred_at) VALUES(?,?,'WITHDRAW',?,1,NULL,NULL,?)",args);
                capture.clear();long began=System.nanoTime();
                assertEquals(expected,tx.execute(status->FundExecutions.readPeriod(reportDb,owner,from,to)));
                assertEquals(6,capture.snapshot().size(),"Four history/integrity reads and two batched cash reads");
                System.out.printf("Populated fund period: foreign_rows=%d selects=%d elapsed_ms=%.3f%n",size,capture.snapshot().size(),(System.nanoTime()-began)/1000000.0);
                assertEquals(before,snapshot(owner));
            }
        }finally{db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key LIKE ?",foreign.getId(),prefix+"%");}
        assertEquals(retained,snapshot(foreign));assertEquals(before,snapshot(owner));
    }
    @Test @Timeout(120) void fundReconciliationSelectCountDoesNotGrowPerExecution(){
        var u=user("USER");initialize(u);
        funds.apply(u.getEmail(),buy(u,"fund-query-cost-0001"));
        long small=measureHolding(u,"8.019000");
        for(int i=2;i<=7;i++)funds.apply(u.getEmail(),buy(u,"fund-query-cost-000"+i));
        long larger=measureHolding(u,"56.133000");
        assertTrue(small>0&&small<=10,"Expected bounded initial select count");
        assertTrue(larger<=small+1,"Reconciliation must not issue per-execution SELECTs");
        cash(u,"300.00");
    }

}
