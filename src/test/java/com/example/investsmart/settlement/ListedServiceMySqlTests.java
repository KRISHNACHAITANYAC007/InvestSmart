package com.example.investsmart.settlement;

import com.example.investsmart.entity.User;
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
@ActiveProfiles("test") @Import(ListedServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_LISTED_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class ListedServiceMySqlTests {
    static String databaseUrl;
    static final LocalDate TRADE=LocalDate.of(2026,12,7),SETTLED=TRADE.plusDays(2);
    static final Instant NOW=Instant.parse("2026-12-09T05:00:00Z");
    static BigDecimal n(String value){return new BigDecimal(value);}
    static class Source implements ListedExecutions.Source{
        final Map<String,ListedExecutions.Review> reviews=new ConcurrentHashMap<>();
        final Map<String,ListedExecutions.Cancellation> cancellations=new ConcurrentHashMap<>();
        public Optional<ListedExecutions.Cancellation> cancellation(long owner,ListedExecutions.Request request,Instant now){return Optional.ofNullable(cancellations.get(request.requestId()));}
        public Optional<ListedExecutions.Review> current(long owner,ListedExecutions.Request request,Instant now){
            return Optional.ofNullable(reviews.get(request.requestId()));
        }
    }
    static class PutSource implements com.example.investsmart.trading.SecuredPutPositions.EvidenceSource{
        final Map<String,String> deliverables=new ConcurrentHashMap<>();
        String calendar;
        public Optional<com.example.investsmart.trading.SecuredPutPositions.Evidence> current(long owner,com.example.investsmart.trading.SecuredPutPositions.Request req,Instant now){
            String deliverable=deliverables.get(req.requestId());if(deliverable==null)return Optional.empty();
            var contract=new com.example.investsmart.trading.SecuredOptionCoverage.Contract(req.contractKey(),deliverable,
                com.example.investsmart.trading.SecuredOptionCoverage.Type.CASH_SECURED_PUT,2,100,n("50.00"),SETTLED.plusDays(10),true);
            return Optional.of(new com.example.investsmart.trading.SecuredPutPositions.Evidence(owner,req.requestId(),contract,req.units(),SETTLED,
                n("2.00"),n("0.05"),n("100.00"),n("1.00"),"contract","session","collateral",req.requestId(),calendar,true,NOW,NOW.minusSeconds(600),NOW.plusSeconds(600)));
        }
    }
    static class CouponSource implements BondCoupons.Source{
        final Map<String,BondCoupons.EntitlementReview> entitlements=new ConcurrentHashMap<>();
        final Map<String,BondCoupons.PaymentReview> payments=new ConcurrentHashMap<>();
        public Optional<BondCoupons.EntitlementReview> entitlement(long owner,BondCoupons.Request r,Instant now){return Optional.ofNullable(entitlements.get(owner+":"+r.eventId()));}
        public Optional<BondCoupons.PaymentReview> payment(long owner,BondCoupons.Request r,Instant now){return Optional.ofNullable(payments.get(owner+":"+r.eventId()));}
    }
    static class RedemptionSource implements BondRedemptions.Source{
        final Map<String,BondRedemptions.Review> reviews=new ConcurrentHashMap<>();
        public Optional<BondRedemptions.Review> current(long owner,BondRedemptions.Request r,Instant now){return Optional.ofNullable(reviews.get(owner+":"+r.eventId()));}
    }
    @TestConfiguration static class Config{
        @Bean RedemptionSource redemptionSource(){return new RedemptionSource();}
        @Bean BondRedemptions redemptions(UserRepository u,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock clock,RedemptionSource source){
            return new BondRedemptions(u,db,a,s,clock,source);
        }
        @Bean CouponSource couponSource(){return new CouponSource();}
        @Bean BondCoupons coupons(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,ListedExecutions listed,Clock c,CouponSource source){
            return new BondCoupons(u,d,a,s,listed,c,source);
        }
        @Bean PutSource putSource(){return new PutSource();}
        @Bean com.example.investsmart.trading.SecuredPutPositions listedCompetingPut(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementCalendar cal,Clock c,PutSource source){
            return new com.example.investsmart.trading.SecuredPutPositions(u,d,a,s,cal,c,source);
        }
        @Bean Source listedSource(){return new Source();}
        @Bean @Primary Clock listedClock(){return Clock.fixed(NOW,ZoneOffset.UTC);}
        @Bean ListedExecutions listed(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock c,Source source){
            return new ListedExecutions(users,db,a,s,c,source);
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
    @Autowired com.example.investsmart.settlement.CombinedFinancialService combinedFinancial;
    @Autowired BondRedemptions redemptions;@Autowired RedemptionSource redemptionSource;
    @Autowired BondCoupons coupons;@Autowired CouponSource couponSource;
    @Autowired ListedExecutions listed;@Autowired Source source;@Autowired javax.sql.DataSource pooledSource;
    User user(String role){
        var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole(role);u.setEmailVerified(true);u.setVirtualBalance(n("1000.00"));return users.saveAndFlush(u);
    }
    void initialize(User u){new TransactionTemplate(transactions).executeWithoutResult(t->accounting.prepare(users.findByIdForUpdate(u.getId()).orElseThrow()));}
    static final String ETF="INE000000001",BOND="INE000000002";
    ListedExecutions.Request review(User u,String id,boolean bond,ListedExecutions.Side side,int units,String price,String fee){
        var product=bond?ListedInvestmentPreview.Product.BOND:ListedInvestmentPreview.Product.ETF;
        var req=new ListedExecutions.Request(id,product,"NSE_EQ|"+(bond?BOND:ETF),side,units);
        var e=new ListedInvestmentPreview.Evidence(product,req.key(),req.key().substring(7),true,bond?2:1,100,
            bond?ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT:ListedInvestmentPreview.Basis.INR_PER_UNIT,n(price),
            TRADE,SETTLED,bond?TRADE.plusYears(2):null);
        source.reviews.put(id,new ListedExecutions.Review(u.getId(),req,"posted-"+id,e,n(fee),"terms","execution","calendar",NOW.minusSeconds(172800),NOW,true));
        return req;
    }
    void cash(User u,String v){assertEquals(n(v),settlement.summary(u.getId()).settled());assertEquals(n(v),db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,u.getId()));}
    void units(User u,long v){assertEquals(v,listed.holding(u.getEmail(),ListedInvestmentPreview.Product.ETF,ETF));}
    int count(User u){return db.queryForObject("SELECT COUNT(*) FROM paper_listed_executions WHERE user_id=?",Integer.class,u.getId());}
    Map<String,Object> snapshot(User u){
        var rows=new LinkedHashMap<String,Object>();
        for(String t:List.of("paper_bond_redemptions","paper_bond_coupons","paper_listed_sale_reservations","paper_listed_pending","paper_listed_executions","settlement_accounts","settlement_journal","settlement_allocations","settlement_allocation_events"))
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
    @Test @Timeout(300) void settledListedLifecycleConcurrencyRollbackRestoreAndAdminDeletion()throws Exception{
        assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        var owner=user("USER");initialize(owner);var other=user("USER");initialize(other);
        var competing=user("USER");initialize(competing);
        var comp=review(competing,"listed-mysql-compete-01",false,ListedExecutions.Side.BUY,4,"100.00","2.00");
        var results=race(()->attempt(()->listed.apply(competing.getEmail(),comp)),()->attempt(()->new TransactionTemplate(transactions).executeWithoutResult(tx->{
            var u=users.findByIdForUpdate(competing.getId()).orElseThrow();
            if(settlement.summary(u.getId()).settled().compareTo(n("950.00"))<0)throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST);
            accounting.reserve(u,"PAPER_BASKET","listed-mysql-competing-cash",n("950.00"),false);
        })));
        assertEquals(List.of(200,400),results.stream().sorted().toList());
        assertTrue(settlement.summary(competing.getId()).settled().signum()>=0);
        var purchase=review(owner,"listed-mysql-purchase-01",false,ListedExecutions.Side.BUY,4,"100.00","2.00");
        var before=snapshot(owner);
        var from=NOW.minusSeconds(1);var to=NOW.plusSeconds(1);
        var emptyReport=combinedFinancial.read(owner.getEmail(),from,to).listed();
        assertEquals("VERIFIED_SAVED_EXECUTIONS",emptyReport.status());assertEquals(0,emptyReport.etf().purchaseCount());
        new TransactionTemplate(transactions).executeWithoutResult(tx->{listed.apply(owner.getEmail(),purchase);tx.setRollbackOnly();});
        assertEquals(before,snapshot(owner));
        db.execute("ALTER TABLE paper_listed_executions ADD CONSTRAINT synthetic_listed_post_failure CHECK(request_id<>'listed-mysql-purchase-01')");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->listed.apply(owner.getEmail(),purchase));}
        finally{db.execute("ALTER TABLE paper_listed_executions DROP CHECK synthetic_listed_post_failure");}
        assertEquals(before,snapshot(owner));
        assertEquals(emptyReport,combinedFinancial.read(owner.getEmail(),from,to).listed());
        var duplicate=race(()->listed.apply(owner.getEmail(),purchase),()->listed.apply(owner.getEmail(),purchase));
        assertEquals(duplicate.getFirst(),duplicate.getLast());assertEquals(1,count(owner));cash(owner,"598.00");units(owner,4);
        assertEquals(404,attempt(()->listed.inspect(other.getEmail(),duplicate.getFirst().id())));
        var retainedPurchase=review(other,"listed-mysql-retained-01",true,ListedExecutions.Side.BUY,2,"200.00","1.00");
        listed.apply(other.getEmail(),retainedPurchase);cash(other,"599.00");assertEquals(2,listed.holding(other.getEmail(),ListedInvestmentPreview.Product.BOND,BOND));
        var retained=snapshot(other);
        var expensive=review(owner,"listed-mysql-expensive-01",true,ListedExecutions.Side.BUY,4,"200.00","1.00");
        assertEquals(400,attempt(()->listed.apply(owner.getEmail(),expensive)));cash(owner,"598.00");assertEquals(1,count(owner));
        var first=review(owner,"listed-mysql-sale-01",false,ListedExecutions.Side.SELL,3,"110.00","1.00");
        var second=review(owner,"listed-mysql-sale-02",false,ListedExecutions.Side.SELL,3,"110.00","1.00");
        var outcomes=race(()->attempt(()->listed.apply(owner.getEmail(),first)),()->attempt(()->listed.apply(owner.getEmail(),second)));
        assertEquals(List.of(200,503),outcomes.stream().sorted().toList());
        var winner=outcomes.getFirst()==200?first:second;
        var posted=listed.apply(owner.getEmail(),winner);
        cash(owner,"927.00");units(owner,1);assertEquals(2,count(owner));assertEquals(retained,snapshot(other));
        var saved=snapshot(owner);
        var completedReport=combinedFinancial.read(owner.getEmail(),from,to).listed();
        var retainedReport=combinedFinancial.read(other.getEmail(),from,to).listed();
        assertEquals("VERIFIED_SAVED_EXECUTIONS",completedReport.status());assertEquals(n("402.00"),completedReport.etf().purchaseCash());
        assertEquals(n("329.00"),completedReport.etf().saleProceeds());assertEquals(n("3.00"),completedReport.etf().recordedFees());
        assertEquals(1,completedReport.etf().purchaseCount());assertEquals(1,completedReport.etf().saleCount());
        assertEquals("VERIFIED_SAVED_EXECUTIONS",retainedReport.status());assertEquals(n("401.00"),retainedReport.bond().purchaseCash());
        byte[] dump=backup();assertTrue(dump.length>1000);
        source.reviews.clear();
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(saved,snapshot(owner));assertEquals(posted,listed.apply(owner.getEmail(),winner));
        assertEquals(completedReport,combinedFinancial.read(owner.getEmail(),from,to).listed());
        assertEquals(retainedReport,combinedFinancial.read(other.getEmail(),from,to).listed());
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",owner.getId(),"CREDIT:LISTED:"+posted.id());
        assertEquals(503,attempt(()->listed.inspect(owner.getEmail(),posted.id())));
        assertEquals(503,attempt(()->listed.apply(owner.getEmail(),winner)));
        assertEquals(503,attempt(()->listed.holding(owner.getEmail(),ListedInvestmentPreview.Product.ETF,ETF)));
        var missingCash=combinedFinancial.read(owner.getEmail(),from,to).listed();
        assertEquals("INCOMPLETE_EVIDENCE",missingCash.status());assertNull(missingCash.etf());
        assertEquals(retainedReport,combinedFinancial.read(other.getEmail(),from,to).listed());
        db.update("DELETE FROM paper_listed_executions WHERE user_id=?",owner.getId());
        assertEquals(503,attempt(()->listed.holding(owner.getEmail(),ListedInvestmentPreview.Product.ETF,ETF)));
        assertEquals("INCOMPLETE_EVIDENCE",combinedFinancial.read(owner.getEmail(),from,to).listed().status());
        restore(dump);assertEquals(saved,snapshot(owner));assertEquals(retained,snapshot(other));units(owner,1);cash(owner,"927.00");
        assertEquals(completedReport,combinedFinancial.read(owner.getEmail(),from,to).listed());
        assertEquals(retainedReport,combinedFinancial.read(other.getEmail(),from,to).listed());
        assertEquals(posted,listed.apply(owner.getEmail(),winner));
        var actor=user("ADMIN");String session=UUID.randomUUID().toString();
        Instant current=Instant.now();var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var deletion=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+owner.getId());deletion.setAttribute("sessionId",session);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            assertTrue(admin.deleteUser(actor.getEmail(),owner.getId(),owner.getEmail(),"synthetic listed rollback",deletion)>0);
            assertEquals(0,count(owner));tx.setRollbackOnly();
        });
        assertTrue(users.existsById(owner.getId()));assertEquals(saved,snapshot(owner));assertEquals(retained,snapshot(other));
        assertEquals(completedReport,combinedFinancial.read(owner.getEmail(),from,to).listed());
        assertEquals(retainedReport,combinedFinancial.read(other.getEmail(),from,to).listed());
        assertTrue(admin.deleteUser(actor.getEmail(),owner.getId(),owner.getEmail(),"synthetic listed deletion",deletion)>0);
        assertFalse(users.existsById(owner.getId()));assertEquals(0,count(owner));assertEquals(retained,snapshot(other));
        assertThrows(com.example.investsmart.exception.ResourceNotFoundException.class,()->combinedFinancial.read(owner.getEmail(),from,to));
        assertEquals(retainedReport,combinedFinancial.read(other.getEmail(),from,to).listed());
        assertEquals(retained,snapshot(other));
    }
    @Autowired com.example.investsmart.service.StockService stockService;
    @Autowired com.example.investsmart.repository.StockRepository stocks;
    @Test @Timeout(120) void reciprocalIdentityRaceAcrossCatalogAndListedTrade()throws Exception{
        var owner=user("USER");initialize(owner);var other=user("USER");initialize(other);
        String key="NSE_EQ|INE000000097";
        var request=new ListedExecutions.Request("listed-mysql-catalog-race",ListedInvestmentPreview.Product.ETF,key,ListedExecutions.Side.BUY,2);
        var evidence=new ListedInvestmentPreview.Evidence(request.product(),key,key.substring(7),true,1,100,
            ListedInvestmentPreview.Basis.INR_PER_UNIT,n("100.00"),TRADE,SETTLED,null);
        source.reviews.put(request.requestId(),new ListedExecutions.Review(owner.getId(),request,"catalog-race",evidence,n("1.00"),
            "terms","execution","calendar",NOW.minusSeconds(172800),NOW,true));
        var stock=new com.example.investsmart.entity.Stock();stock.setSymbol("SYNTHETIC97");stock.setInstrumentKey("BSE_EQ|"+key.substring(7));
        var outcomes=race(()->attempt(()->listed.apply(owner.getEmail(),request)),()->{
            try{stockService.createStock(stock);return 200;}
            catch(com.example.investsmart.exception.BadRequestException rejected){return 400;}
        });
        assertEquals(1,outcomes.stream().filter(x->x==200).count());
        if(outcomes.getFirst()==200){
            assertEquals(400,outcomes.getLast());assertTrue(stocks.findByInstrumentKey(stock.getInstrumentKey()).isEmpty());
            assertEquals(1,count(owner));cash(owner,"799.00");
            var bond=new ListedExecutions.Request("listed-mysql-other-bond",ListedInvestmentPreview.Product.BOND,key,ListedExecutions.Side.BUY,2);
            var bondEvidence=new ListedInvestmentPreview.Evidence(bond.product(),key,key.substring(7),true,2,100,
                ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE,SETTLED,TRADE.plusYears(2));
            source.reviews.put(bond.requestId(),new ListedExecutions.Review(other.getId(),bond,"catalog-bond",bondEvidence,n("1.00"),
                "terms","execution","calendar",NOW.minusSeconds(172800),NOW,true));
            assertEquals(503,attempt(()->listed.apply(other.getEmail(),bond)));
        }else{
            assertEquals(503,outcomes.getFirst());assertEquals(200,outcomes.getLast());
            assertTrue(stocks.findByInstrumentKey(stock.getInstrumentKey()).isPresent());assertEquals(0,count(owner));cash(owner,"1000.00");
        }
        cash(other,"1000.00");assertEquals(0,count(other));
    }
    @Test @Timeout(180) void pendingPurchaseConcurrentSettlementAndCancellation(){
        var u=user("USER");initialize(u);
        var req=review(u,"listed-mysql-pending-001",false,ListedExecutions.Side.BUY,4,"100.00","2.00");
        var postedReview=source.reviews.get(req.requestId());
        var pendingReview=new ListedExecutions.Review(postedReview.owner(),req,postedReview.executionId(),postedReview.evidence(),postedReview.fees(),postedReview.termsVersion(),postedReview.executionVersion(),postedReview.calendarVersion(),postedReview.executedAt(),null,false);
        source.reviews.put(req.requestId(),pendingReview);
        var p=listed.stage(u.getEmail(),req);cash(u,"598.00");units(u,0);
        assertEquals(p,listed.stage(u.getEmail(),req));assertEquals(503,attempt(()->listed.apply(u.getEmail(),req)));
        assertEquals(0,count(u));
        source.reviews.put(req.requestId(),postedReview);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{listed.apply(u.getEmail(),req);tx.setRollbackOnly();});
        assertEquals(p,listed.stage(u.getEmail(),req));cash(u,"598.00");units(u,0);
        source.cancellations.put(req.requestId(),new ListedExecutions.Cancellation(u.getId(),req,postedReview.executionId(),"cancel-review",NOW));
        try{
            var outcomes=race(()->attempt(()->listed.apply(u.getEmail(),req)),()->attempt(()->listed.cancel(u.getEmail(),req)));
            assertEquals(List.of(200,409),outcomes.stream().sorted().toList());
        }catch(Exception e){throw new AssertionError(e);}
        var terminal=listed.stage(u.getEmail(),req);
        assertTrue(Set.of("POSTED","CANCELLED").contains(terminal.status()));
        if("POSTED".equals(terminal.status())){cash(u,"598.00");units(u,4);assertEquals(1,count(u));}
        else{cash(u,"1000.00");units(u,0);assertEquals(0,count(u));}
        assertEquals(0,settlement.summary(u.getId()).reserved().signum());
        assertFalse(listed.due(100).stream().anyMatch(d->d.owner()==u.getId()));
    }
    ListedExecutions.Review stageForRecovery(User u,ListedExecutions.Request request){
        var finalReview=source.reviews.get(request.requestId());
        source.reviews.put(request.requestId(),new ListedExecutions.Review(finalReview.owner(),request,finalReview.executionId(),
            finalReview.evidence(),finalReview.fees(),finalReview.termsVersion(),finalReview.executionVersion(),
            finalReview.calendarVersion(),finalReview.executedAt(),null,false));
        return finalReview;
    }
    @Test @Timeout(300) void pendingWorkerRestartRestoreAndOwnerDeletion()throws Exception{
        var u=user("USER");initialize(u);var other=user("USER");initialize(other);
        var buy=review(u,"listed-mysql-recovery-001",false,ListedExecutions.Side.BUY,2,"100.00","1.00");
        var delivery=stageForRecovery(u,buy);var p=listed.stage(u.getEmail(),buy);
        var later=review(u,"listed-mysql-recovery-002",false,ListedExecutions.Side.BUY,1,"100.00","1.00");
        stageForRecovery(u,later);var open=listed.stage(u.getEmail(),later);
        var foreign=review(other,"listed-mysql-recovery-003",true,ListedExecutions.Side.BUY,2,"200.00","1.00");
        stageForRecovery(other,foreign);listed.stage(other.getEmail(),foreign);
        cash(u,"698.00");units(u,0);cash(other,"599.00");
        var pendingSnapshot=snapshot(u);var retained=snapshot(other);
        source.reviews.remove(buy.requestId());
        source.reviews.remove(later.requestId());
        var candidate=new ListedExecutions.RecoveryCandidate(p.id(),u.getId(),buy);
        var product=ListedInvestmentPreview.Product.ETF;
        var before=listed.savedHistory(u.getEmail(),product,ETF,null,1);
        assertEquals(buy.requestId(),before.next());assertEquals(p.id(),before.rows().getFirst().pending().id());assertNull(before.rows().getFirst().posted());
        var second=listed.savedHistory(u.getEmail(),product,ETF,before.next(),1);
        assertNull(second.next());assertEquals(open.id(),second.rows().getFirst().pending().id());
        assertTrue(listed.savedHistory(other.getEmail(),product,ETF,null,25).rows().isEmpty());
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(pendingSnapshot,snapshot(u));assertEquals(retained,snapshot(other));
        assertEquals(before,listed.savedHistory(u.getEmail(),product,ETF,null,1));assertEquals(second,listed.savedHistory(u.getEmail(),product,ETF,before.next(),1));
        assertEquals(503,attempt(()->listed.recover(candidate)));
        source.reviews.put(buy.requestId(),delivery);
        var worker=new ListedRecoveryWorker(listed);
        String cursor=null;boolean found=false;int pages=0;
        do{
            var batch=worker.recover(cursor,1);assertTrue(batch.outcomes().size()<=1);
            found|=batch.outcomes().stream().anyMatch(o->o.id().equals(p.id())&&"POSTED".equals(o.status()));
            cursor=batch.nextCursor();assertTrue(++pages<=100);
        }while(cursor!=null);
        assertTrue(found);assertEquals("POSTED",listed.recover(candidate));
        assertEquals("PENDING",listed.stage(u.getEmail(),later).status());
        cash(u,"698.00");units(u,2);assertEquals(n("101.00"),settlement.summary(u.getId()).reserved());
        assertEquals(p.id(),db.queryForObject("SELECT pending_id FROM paper_listed_executions WHERE id=?",String.class,p.id()));
        assertEquals(retained,snapshot(other));
        var saved=snapshot(u);var history=listed.savedHistory(u.getEmail(),product,ETF,null,25);
        assertEquals(2,history.rows().size());assertNull(history.next());
        assertEquals(p.id(),history.rows().getFirst().posted().id());assertEquals("POSTED",history.rows().getFirst().pending().status());
        assertNull(history.rows().getLast().posted());assertEquals(open.id(),history.rows().getLast().pending().id());
        assertEquals(saved,snapshot(u));byte[] dump=backup();assertTrue(dump.length>1000);
        db.update("DELETE FROM paper_listed_pending WHERE id=?",p.id());
        assertEquals(503,attempt(()->listed.inspect(u.getEmail(),p.id())));
        assertEquals(503,attempt(()->listed.savedHistory(u.getEmail(),product,ETF,null,25)));
        assertEquals(503,attempt(()->listed.apply(u.getEmail(),buy)));
        restore(dump);assertEquals(saved,snapshot(u));assertEquals(retained,snapshot(other));
        source.reviews.remove(buy.requestId());assertEquals("POSTED",listed.recover(candidate));
        assertEquals(history,listed.savedHistory(u.getEmail(),product,ETF,null,25));assertEquals(saved,snapshot(u));
        var actor=user("ADMIN");String session=UUID.randomUUID().toString();
        Instant current=Instant.now();var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var deletion=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+u.getId());deletion.setAttribute("sessionId",session);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            assertTrue(admin.deleteUser(actor.getEmail(),u.getId(),u.getEmail(),"synthetic pending rollback",deletion)>0);
            assertEquals(0,count(u));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_listed_pending WHERE user_id=?",Integer.class,u.getId()));
            tx.setRollbackOnly();
        });
        assertEquals(saved,snapshot(u));assertEquals(retained,snapshot(other));
        assertTrue(admin.deleteUser(actor.getEmail(),u.getId(),u.getEmail(),"synthetic pending deletion",deletion)>0);
        assertFalse(users.existsById(u.getId()));
        for(String table:List.of("paper_listed_pending","paper_listed_executions","settlement_accounts","settlement_journal","settlement_allocations"))
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,u.getId()));
        assertEquals(404,attempt(()->listed.recover(new ListedExecutions.RecoveryCandidate(open.id(),u.getId(),later))));
        assertEquals(retained,snapshot(other));cash(other,"599.00");
        assertTrue(listed.savedHistory(other.getEmail(),product,ETF,null,25).rows().isEmpty());
    }
    long pendingHoldingSelects(User u,int count){
        return new TransactionTemplate(transactions).execute(tx->{
            long start=db.query("SHOW SESSION STATUS LIKE 'Com_select'",(rs,n)->Long.parseLong(rs.getString(2))).getFirst();
            long began=System.nanoTime();units(u,0);long elapsed=System.nanoTime()-began;
            long end=db.query("SHOW SESSION STATUS LIKE 'Com_select'",(rs,n)->Long.parseLong(rs.getString(2))).getFirst();
            System.out.printf("Listed pending reconciliation: rows=%d selects=%d elapsed_ms=%.3f%n",count,end-start,elapsed/1000000.0);
            return end-start;
        });
    }
    @Test @Timeout(120) void pendingReconciliationSelectCountIsBoundedPerBatch(){
        var u=user("USER");initialize(u);
        var first=review(u,"listed-mysql-cost-0001",false,ListedExecutions.Side.BUY,1,"100.00","1.00");
        stageForRecovery(u,first);listed.stage(u.getEmail(),first);
        long small=pendingHoldingSelects(u,1);
        for(int i=2;i<=7;i++){
            var next=review(u,"listed-mysql-cost-000"+i,false,ListedExecutions.Side.BUY,1,"100.00","1.00");
            stageForRecovery(u,next);listed.stage(u.getEmail(),next);
        }
        long larger=pendingHoldingSelects(u,7);
        assertTrue(small>0&&small<=15,"Expected bounded initial SELECT count");
        assertTrue(larger<=small+1,"Pending verification must not issue per-reservation SELECTs");
        cash(u,"293.00");assertEquals(n("707.00"),settlement.summary(u.getId()).reserved());
    }
    @Test @Timeout(120) void populatedListedPeriodUsesBatchedQueriesAndRetainsForeignHistory()throws Exception{
        var owner=user("USER");initialize(owner);var foreign=user("USER");initialize(foreign);
        var from=NOW.minusSeconds(1);var to=NOW.plusSeconds(1);
        var capture=new ReportingQueryCapture(pooledSource);var reportDb=new JdbcTemplate(capture);
        var tx=new TransactionTemplate(new org.springframework.jdbc.datasource.DataSourceTransactionManager(capture));
        tx.setReadOnly(true);tx.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ);
        var retained=snapshot(foreign);
        String prefix="listed-period-noise-"+UUID.randomUUID()+"-";
        int seeded=0;
        try{
            for(int total:List.of(1,7)){
                for(int i=seeded+1;i<=total;i++){
                    var req=review(owner,"listed-period-cost-000"+i,false,ListedExecutions.Side.BUY,1,"100.00","1.00");
                    listed.apply(owner.getEmail(),req);source.reviews.remove(req.requestId());
                }
                seeded=total;
                var expected=combinedFinancial.read(owner.getEmail(),from,to).listed();
                assertEquals("VERIFIED_SAVED_EXECUTIONS",expected.status());assertEquals(total,expected.etf().purchaseCount());
                assertEquals(n("101.00").multiply(BigDecimal.valueOf(total)),expected.etf().purchaseCash());
                assertEquals(n("1.00").multiply(BigDecimal.valueOf(total)),expected.etf().recordedFees());
                assertEquals(0,expected.etf().saleCount());assertEquals(0,expected.bond().purchaseCount());
                var before=snapshot(owner);
                for(int size:List.of(0,100,1000)){
                    db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key LIKE ?",foreign.getId(),prefix+"%");
                    var args=new ArrayList<Object[]>();
                    for(int i=0;i<size;i++)args.add(new Object[]{foreign.getId(),prefix+i,"a".repeat(64),java.sql.Timestamp.from(NOW)});
                    if(!args.isEmpty())db.batchUpdate("INSERT INTO settlement_journal(user_id,event_key,action,fingerprint,amount,reference_kind,reference_id,occurred_at) VALUES(?,?,'WITHDRAW',?,1,NULL,NULL,?)",args);
                    capture.clear();long began=System.nanoTime();
                    assertEquals(expected,tx.execute(t->ListedExecutions.readPeriod(reportDb,owner,from,to,NOW)));
                    assertEquals(13,capture.snapshot().size(),"Eight owner reads, three instrument reads, two batched cash reads");
                    System.out.printf("Populated listed period: executions=%d foreign_rows=%d selects=%d elapsed_ms=%.3f%n",total,size,capture.snapshot().size(),(System.nanoTime()-began)/1000000.0);
                    assertEquals(before,snapshot(owner));
                    if(total==7&&size==1000){
                        var observations=new ArrayList<Map<String,Object>>();
                        ReportingQueryCostProbe.measure(pooledSource,capture,observations,"listed-period",size,
                            ()->tx.execute(t->ListedExecutions.readPeriod(reportDb,owner,from,to,NOW)));
                        assertEquals(13,observations.size());
                        for(var observation:observations){
                            assertNotNull(observation.get("estimatedPlan"));assertNotNull(observation.get("actualIteratorPlan"));
                            System.out.println("Listed period query plan and handler observations: "+observation);
                        }
                    }
                }
            }
        }finally{db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key LIKE ?",foreign.getId(),prefix+"%");}
        assertEquals(retained,snapshot(foreign));cash(owner,"293.00");
    }
    @Test @Timeout(180) void pendingSaleCompetingReservationsCancellationAndRecovery()throws Exception{
        var u=user("USER");initialize(u);var other=user("USER");initialize(other);
        var buy=review(u,"listed-mysql-sale-seed",false,ListedExecutions.Side.BUY,4,"100.00","2.00");
        var e=new ListedInvestmentPreview.Evidence(buy.product(),buy.key(),ETF,true,1,100,
            ListedInvestmentPreview.Basis.INR_PER_UNIT,n("100.00"),TRADE.minusDays(5),TRADE.minusDays(3),null);
        source.reviews.put(buy.requestId(),new ListedExecutions.Review(u.getId(),buy,"mysql-sale-seed",e,n("2.00"),
            "terms","execution","calendar",NOW.minusSeconds(7*86400),NOW.minusSeconds(5*86400),true));
        listed.apply(u.getEmail(),buy);cash(u,"598.00");units(u,4);
        var first=review(u,"listed-mysql-sale-race-01",false,ListedExecutions.Side.SELL,3,"110.00","1.00");
        var firstFinal=stageForRecovery(u,first);
        var second=review(u,"listed-mysql-sale-race-02",false,ListedExecutions.Side.SELL,3,"110.00","1.00");
        var secondFinal=stageForRecovery(u,second);
        var results=race(()->attempt(()->listed.stage(u.getEmail(),first)),()->attempt(()->listed.stage(u.getEmail(),second)));
        assertEquals(List.of(200,503),results.stream().sorted().toList());
        var winner=results.getFirst()==200?first:second;
        var loser=results.getFirst()==200?second:first;
        var winnerFinal=results.getFirst()==200?firstFinal:secondFinal;
        var loserFinal=results.getFirst()==200?secondFinal:firstFinal;
        var p=listed.stage(u.getEmail(),winner);
        cash(u,"598.00");units(u,4);assertEquals(1,listed.availableUnits(u.getEmail(),winner.product(),ETF));
        var pendingReport=combinedFinancial.read(u.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).listed();
        assertEquals("VERIFIED_SAVED_EXECUTIONS",pendingReport.status());assertEquals(1,pendingReport.etf().purchaseCount());
        assertEquals(n("402.00"),pendingReport.etf().purchaseCash());assertEquals(0,pendingReport.etf().saleCount());
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_listed_sale_reservations WHERE user_id=? AND status='PENDING'",Integer.class,u.getId()));
        assertEquals(0,settlement.summary(u.getId()).reserved().signum());
        var direct=review(u,"listed-mysql-sale-direct",false,ListedExecutions.Side.SELL,2,"110.00","1.00");
        assertEquals(503,attempt(()->listed.apply(u.getEmail(),direct)));
        var retained=snapshot(other);
        var cancellation=new ListedExecutions.Cancellation(u.getId(),winner,winnerFinal.executionId(),"reviewed-cancel",NOW);
        source.cancellations.put(winner.requestId(),cancellation);
        assertEquals("CANCELLED",listed.cancel(u.getEmail(),winner).status());
        assertEquals("CANCELLED",listed.cancel(u.getEmail(),winner).status());
        cash(u,"598.00");assertEquals(4,listed.availableUnits(u.getEmail(),winner.product(),ETF));
        var staged=listed.stage(u.getEmail(),loser);assertEquals(1,listed.availableUnits(u.getEmail(),loser.product(),ETF));
        source.reviews.put(loser.requestId(),loserFinal);
        var candidate=new ListedExecutions.RecoveryCandidate(staged.id(),u.getId(),loser);
        var before=snapshot(u);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{listed.recover(candidate);tx.setRollbackOnly();});
        assertEquals(before,snapshot(u));
        assertEquals(List.of("POSTED","POSTED"),race(()->listed.recover(candidate),()->listed.recover(candidate)));
        cash(u,"927.00");units(u,1);assertEquals(1,listed.availableUnits(u.getEmail(),loser.product(),ETF));
        assertEquals(staged.id(),db.queryForObject("SELECT pending_id FROM paper_listed_executions WHERE id=?",String.class,staged.id()));
        assertEquals("POSTED",db.queryForObject("SELECT status FROM paper_listed_sale_reservations WHERE id=?",String.class,staged.id()));
        db.update("UPDATE paper_listed_sale_reservations SET units=2 WHERE id=?",staged.id());
        assertEquals(503,attempt(()->listed.inspect(u.getEmail(),staged.id())));
        db.update("UPDATE paper_listed_sale_reservations SET units=3 WHERE id=?",staged.id());
        assertEquals(n("329.00"),listed.inspect(u.getEmail(),staged.id()).cash());
        var period=combinedFinancial.read(u.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).listed();
        assertEquals("VERIFIED_SAVED_EXECUTIONS",period.status());assertEquals(1,period.etf().purchaseCount());assertEquals(1,period.etf().saleCount());
        assertEquals(n("402.00"),period.etf().purchaseCash());assertEquals(n("329.00"),period.etf().saleProceeds());assertEquals(n("3.00"),period.etf().recordedFees());
        assertEquals(0,period.bond().purchaseCount());assertEquals(0,combinedFinancial.read(other.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).listed().etf().purchaseCount());
        assertEquals(0,combinedFinancial.read(u.getEmail(),NOW.minusSeconds(2),NOW).listed().etf().purchaseCount());
        var allocation=db.queryForObject("SELECT id FROM settlement_allocations WHERE user_id=? AND reference_kind='PAYMENT' AND reference_id LIKE 'LISTED:%' AND amount=402.00",String.class,u.getId());
        var unmodified=snapshot(u);
        assertEquals(1,db.update("UPDATE settlement_allocations SET amount=403.00 WHERE id=? AND user_id=?",allocation,u.getId()));
        var invalidAllocation=combinedFinancial.read(u.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).listed();
        assertEquals("INCOMPLETE_EVIDENCE",invalidAllocation.status());assertNull(invalidAllocation.etf());
        assertEquals(1,db.update("UPDATE settlement_allocations SET amount=402.00 WHERE id=? AND user_id=?",allocation,u.getId()));
        assertEquals(unmodified,snapshot(u));assertEquals(period,combinedFinancial.read(u.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).listed());
        db.update("DELETE FROM paper_listed_pending WHERE id=?",p.id());
        assertEquals(503,attempt(()->listed.holding(u.getEmail(),loser.product(),ETF)));
        var invalidReport=combinedFinancial.read(u.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).listed();
        assertEquals("INCOMPLETE_EVIDENCE",invalidReport.status());assertNull(invalidReport.etf());
        assertEquals(retained,snapshot(other));cash(other,"1000.00");
    }

    @Test @Timeout(300) void pendingBondSaleAndPurchaseRestartRestoreAndDeletion()throws Exception{
        var u=user("USER");initialize(u);var other=user("USER");initialize(other);
        var seed=review(u,"listed-mysql-bond-seed-01",true,ListedExecutions.Side.BUY,4,"100.00","2.00");
        var e=new ListedInvestmentPreview.Evidence(seed.product(),seed.key(),BOND,true,2,100,
            ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE.minusDays(5),TRADE.minusDays(3),TRADE.plusYears(2));
        source.reviews.put(seed.requestId(),new ListedExecutions.Review(u.getId(),seed,"bond-seed-01",e,n("2.00"),
            "terms","execution","calendar",NOW.minusSeconds(7*86400),NOW.minusSeconds(5*86400),true));
        var original=listed.apply(u.getEmail(),seed);cash(u,"598.00");
        var odd=review(u,"listed-mysql-bond-odd-001",true,ListedExecutions.Side.SELL,1,"110.00","1.00");
        stageForRecovery(u,odd);var unchanged=snapshot(u);
        assertEquals(503,attempt(()->listed.stage(u.getEmail(),odd)));assertEquals(unchanged,snapshot(u));
        var sell=review(u,"listed-mysql-bond-sale-01",true,ListedExecutions.Side.SELL,2,"110.00","1.00");
        var delivery=stageForRecovery(u,sell);var sale=listed.stage(u.getEmail(),sell);
        var buy=review(u,"listed-mysql-bond-buy-001",true,ListedExecutions.Side.BUY,2,"100.00","1.00");
        stageForRecovery(u,buy);var purchase=listed.stage(u.getEmail(),buy);
        var foreign=review(other,"listed-mysql-bond-foreign",true,ListedExecutions.Side.BUY,2,"100.00","1.00");
        stageForRecovery(other,foreign);listed.stage(other.getEmail(),foreign);
        var product=ListedInvestmentPreview.Product.BOND;
        cash(u,"397.00");assertEquals(4,listed.holding(u.getEmail(),product,BOND));
        assertEquals(2,listed.availableUnits(u.getEmail(),product,BOND));assertEquals(n("201.00"),settlement.summary(u.getId()).reserved());
        var open=snapshot(u);var retained=snapshot(other);
        var pendingHistory=listed.savedHistory(u.getEmail(),product,BOND,null,25);
        assertEquals(3,pendingHistory.rows().size());assertEquals(2,pendingHistory.rows().stream().filter(row->row.posted()==null&&"PENDING".equals(row.pending().status())).count());
        source.reviews.remove(sell.requestId());source.reviews.remove(buy.requestId());
        var candidate=new ListedExecutions.RecoveryCandidate(sale.id(),u.getId(),sell);
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(open,snapshot(u));assertEquals(retained,snapshot(other));
        assertEquals(pendingHistory,listed.savedHistory(u.getEmail(),product,BOND,null,25));
        assertEquals(503,attempt(()->listed.recover(candidate)));assertEquals(open,snapshot(u));
        byte[] openDump=backup();
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",u.getId(),"SPEND:PAYMENT:LISTED:"+original.id()+":FULL");
        assertEquals(503,attempt(()->listed.stage(u.getEmail(),sell)));
        assertEquals(503,attempt(()->listed.savedHistory(u.getEmail(),product,BOND,null,25)));
        source.cancellations.put(sell.requestId(),new ListedExecutions.Cancellation(u.getId(),sell,delivery.executionId(),"reviewed-cancel",NOW));
        assertEquals(503,attempt(()->listed.cancel(u.getEmail(),sell)));
        source.cancellations.remove(sell.requestId());
        restore(openDump);assertEquals(open,snapshot(u));assertEquals(retained,snapshot(other));
        source.reviews.put(sell.requestId(),delivery);
        assertEquals("POSTED",listed.recover(candidate));
        cash(u,"616.00");assertEquals(2,listed.holding(u.getEmail(),product,BOND));
        var bondReport=combinedFinancial.read(u.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).listed();
        assertEquals("VERIFIED_SAVED_EXECUTIONS",bondReport.status());assertEquals(1,bondReport.bond().purchaseCount());assertEquals(1,bondReport.bond().saleCount());
        assertEquals(n("402.00"),bondReport.bond().purchaseCash());assertEquals(n("219.00"),bondReport.bond().saleProceeds());assertEquals(n("3.00"),bondReport.bond().recordedFees());
        assertEquals(2,listed.availableUnits(u.getEmail(),product,BOND));assertEquals(n("201.00"),settlement.summary(u.getId()).reserved());
        assertEquals("PENDING",listed.stage(u.getEmail(),buy).status());
        assertEquals("POSTED",listed.stage(u.getEmail(),sell).status());
        var saved=snapshot(u);var deliveredHistory=listed.savedHistory(u.getEmail(),product,BOND,null,25);
        assertEquals(3,deliveredHistory.rows().size());assertEquals(2,deliveredHistory.rows().stream().filter(row->row.posted()!=null).count());
        byte[] dump=backup();source.reviews.remove(sell.requestId());
        assertEquals("POSTED",listed.recover(candidate));assertEquals(saved,snapshot(u));
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",u.getId(),"SPEND:PAYMENT:LISTED:"+original.id()+":FULL");
        assertEquals(503,attempt(()->listed.recover(candidate)));
        restore(dump);assertEquals(saved,snapshot(u));assertEquals(retained,snapshot(other));
        assertEquals(deliveredHistory,listed.savedHistory(u.getEmail(),product,BOND,null,25));
        var actor=user("ADMIN");String session=UUID.randomUUID().toString();
        Instant current=Instant.now();var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var deletion=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+u.getId());deletion.setAttribute("sessionId",session);
        var tables=List.of("paper_listed_sale_reservations","paper_listed_pending","paper_listed_executions","settlement_accounts","settlement_journal","settlement_allocations");
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            assertTrue(admin.deleteUser(actor.getEmail(),u.getId(),u.getEmail(),"synthetic bond rollback",deletion)>0);
            for(String table:tables)assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,u.getId()));
            tx.setRollbackOnly();
        });
        assertEquals(saved,snapshot(u));assertEquals(retained,snapshot(other));
        assertTrue(admin.deleteUser(actor.getEmail(),u.getId(),u.getEmail(),"synthetic bond deletion",deletion)>0);
        assertFalse(users.existsById(u.getId()));
        for(String table:tables)assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,u.getId()));
        assertEquals(404,attempt(()->listed.recover(candidate)));
        assertEquals(404,attempt(()->listed.recover(new ListedExecutions.RecoveryCandidate(purchase.id(),u.getId(),buy))));
        assertEquals(retained,snapshot(other));cash(other,"799.00");
    }

    @Autowired com.example.investsmart.market.StockQuoteRefreshService quoteRefresh;
    @Test @Timeout(120) void quoteRefreshCannotAttachPendingOrPostedListedAlias(){
        var owner=user("USER");initialize(owner);
        String isin="INE000000096",key="NSE_EQ|"+isin,symbol="SYNTHETIC96";
        var req=new ListedExecutions.Request("listed-mysql-quote-alias",ListedInvestmentPreview.Product.ETF,key,ListedExecutions.Side.BUY,2);
        var evidence=new ListedInvestmentPreview.Evidence(req.product(),key,isin,true,1,100,
            ListedInvestmentPreview.Basis.INR_PER_UNIT,n("100.00"),TRADE,SETTLED,null);
        source.reviews.put(req.requestId(),new ListedExecutions.Review(owner.getId(),req,"quote-alias",evidence,n("1.00"),
            "terms","execution","calendar",NOW.minusSeconds(172800),NOW,true));
        var delivery=stageForRecovery(owner,req);listed.stage(owner.getEmail(),req);
        var legacy=new com.example.investsmart.entity.Stock();legacy.setSymbol(symbol);legacy.setCurrentPrice(n("100.00"));
        long sid=stocks.saveAndFlush(legacy).getId();
        org.mockito.Mockito.when(market.searchInstruments(symbol,1)).thenReturn(new com.example.investsmart.market.MarketInstrumentSearchResult(
            List.of(new com.example.investsmart.market.MarketInstrument(key,symbol,symbol,"NSE",isin)),1,1));
        var before=snapshot(owner);
        assertTrue(quoteRefresh.refreshAll(true).getStaleSymbols().contains(symbol));
        assertNull(stocks.findById(sid).orElseThrow().getInstrumentKey());
        assertEquals(before,snapshot(owner));
        source.reviews.put(req.requestId(),delivery);var posted=listed.apply(owner.getEmail(),req);
        var after=snapshot(owner);
        assertTrue(quoteRefresh.refreshAll(true).getStaleSymbols().contains(symbol));
        assertNull(stocks.findById(sid).orElseThrow().getInstrumentKey());
        assertEquals(after,snapshot(owner));assertEquals(posted,listed.inspect(owner.getEmail(),posted.id()));
        cash(owner,"799.00");
    }

    @Autowired com.example.investsmart.trading.SecuredPutPositions puts;
    @Autowired PutSource putSource;@Autowired SettlementCalendar calendar;
    ListedExecutions.Request explicitEtf(User u,String id,String isin){
        var request=new ListedExecutions.Request(id,ListedInvestmentPreview.Product.ETF,"NSE_EQ|"+isin,ListedExecutions.Side.BUY,2);
        var evidence=new ListedInvestmentPreview.Evidence(request.product(),request.key(),isin,true,1,100,
            ListedInvestmentPreview.Basis.INR_PER_UNIT,n("100.00"),TRADE,SETTLED,null);
        source.reviews.put(id,new ListedExecutions.Review(u.getId(),request,"posted-"+id,evidence,n("1.00"),"terms","execution","calendar",NOW.minusSeconds(172800),NOW,true));
        return request;
    }
    com.example.investsmart.trading.SecuredPutPositions.Request putRequest(String id,String key){
        var req=new com.example.investsmart.trading.SecuredPutPositions.Request(id,"NSE_FO|123456",2);
        putSource.deliverables.put(id,key);return req;
    }
    @Test @Timeout(180) void physicalPutAndListedIdentityReciprocalRace()throws Exception{
        putSource.calendar=calendar.activate(new ReviewedCalendar("NSE","FNO","https://example.invalid/synthetic.csv","e".repeat(64),
            List.of(new ReviewedCalendar.Day(SETTLED,true,true,"synthetic"),new ReviewedCalendar.Day(SETTLED.plusDays(1),true,true,"synthetic"))),"TEST","Synthetic physical deliverable calendar");
        var owner=user("USER");initialize(owner);var foreign=user("USER");initialize(foreign);
        String isin="INE000000095";
        var etf=explicitEtf(owner,"listed-derivative-race-01",isin);
        var put=putRequest("secured-put-listed-race-01",etf.key());
        var outcomes=race(()->attempt(()->listed.apply(owner.getEmail(),etf)),()->attempt(()->puts.open(foreign.getEmail(),put)));
        assertEquals(List.of(200,503),outcomes.stream().sorted().toList());
        if(outcomes.getFirst()==200){
            cash(owner,"799.00");cash(foreign,"1000.00");
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_secured_put_openings WHERE user_id=?",Integer.class,foreign.getId()));
        }else{
            cash(owner,"1000.00");cash(foreign,"899.00");
            assertEquals(0,count(owner));
            var prior=puts.open(foreign.getEmail(),put);assertEquals(prior,puts.open(foreign.getEmail(),put));
        }
        var pending=explicitEtf(owner,"listed-derivative-pending-01","INE000000094");
        var finalReview=stageForRecovery(owner,pending);listed.stage(owner.getEmail(),pending);
        var rejected=putRequest("secured-put-listed-pending-01",pending.key());
        var before=snapshot(foreign);
        assertEquals(503,attempt(()->puts.open(foreign.getEmail(),rejected)));
        assertEquals(before,snapshot(foreign));
        source.reviews.put(pending.requestId(),finalReview);listed.apply(owner.getEmail(),pending);
        assertEquals(503,attempt(()->puts.open(foreign.getEmail(),rejected)));assertEquals(before,snapshot(foreign));
        var legacy=new com.example.investsmart.entity.Stock();legacy.setSymbol("SYNTHETIC94");
        legacy.setInstrumentKey("NSE_EQ|123456");legacy.setIsin(pending.key().substring(7));
        stocks.saveAndFlush(legacy);
        var alias=putRequest("secured-put-listed-alias-001",legacy.getInstrumentKey());
        assertEquals(503,attempt(()->puts.open(foreign.getEmail(),alias)));assertEquals(before,snapshot(foreign));
    }

    @Test @Timeout(120) void slowQuoteDoesNotHoldIdentityMutexAndAttachmentRechecks(){
        var owner=user("USER");initialize(owner);
        String isin="INE000000093",key="NSE_EQ|"+isin,symbol="SYNTHETIC93";
        var req=explicitEtf(owner,"listed-mysql-slow-quote-01",isin);
        var legacy=new com.example.investsmart.entity.Stock();legacy.setSymbol(symbol);legacy.setCurrentPrice(n("100.00"));
        long sid=stocks.saveAndFlush(legacy).getId();
        org.mockito.Mockito.when(market.searchInstruments(symbol,1)).thenReturn(new com.example.investsmart.market.MarketInstrumentSearchResult(
            List.of(new com.example.investsmart.market.MarketInstrument(key,symbol,symbol,"NSE",isin)),1,1));
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
        org.mockito.Mockito.when(market.getQuotes(org.mockito.ArgumentMatchers.anyList())).thenAnswer(invocation->{
            entered.countDown();
            if(!release.await(30,TimeUnit.SECONDS))throw new AssertionError("Quote release timed out");
            return List.of();
        });
        var pool=Executors.newFixedThreadPool(2);
        try{
            var refresh=pool.submit(()->quoteRefresh.refreshAll(true));
            assertTrue(entered.await(10,TimeUnit.SECONDS));
            long began=System.nanoTime();
            var trade=pool.submit(()->listed.apply(owner.getEmail(),req));
            var posted=trade.get(10,TimeUnit.SECONDS);
            System.out.printf("Listed trade during blocked quote provider: elapsed_ms=%.3f%n",(System.nanoTime()-began)/1e6);
            assertFalse(refresh.isDone());release.countDown();
            assertTrue(refresh.get(20,TimeUnit.SECONDS).getStaleSymbols().contains(symbol));
            assertNull(stocks.findById(sid).orElseThrow().getInstrumentKey());
            assertEquals(posted,listed.inspect(owner.getEmail(),posted.id()));cash(owner,"799.00");
        }catch(Exception failure){throw new AssertionError(failure);}
        finally{
            release.countDown();pool.shutdownNow();
            try{assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
            catch(InterruptedException interrupted){Thread.currentThread().interrupt();throw new AssertionError(interrupted);}
        }
    }

    @Autowired com.example.investsmart.service.StockMetadataBackfill metadataBackfill;
    @Test @Timeout(120) void concurrentCatalogEditAndBackfillPreserveExplicitMetadata()throws Exception{
        String isin="INE000000092",key="NSE_EQ|"+isin,symbol="SYNTHETIC92";
        var stock=new com.example.investsmart.entity.Stock();stock.setSymbol(symbol);stock.setInstrumentKey(key);stock.setIsin(isin);
        stock.setCurrentPrice(n("100.00"));long sid=stocks.saveAndFlush(stock).getId();
        var forged=new com.example.investsmart.entity.Stock();forged.setId(sid);forged.setInstrumentKey("NSE_EQ|INE000000091");
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->stockService.createStock(forged));
        assertEquals(key,stocks.findById(sid).orElseThrow().getInstrumentKey());
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
        org.mockito.Mockito.when(market.getQuotes(org.mockito.ArgumentMatchers.anyList())).thenAnswer(invocation->{
            entered.countDown();
            if(!release.await(30,TimeUnit.SECONDS))throw new AssertionError("Quote release timed out");
            return List.of(new com.example.investsmart.market.MarketQuote(symbol,n("101.00"),null,NOW.atZone(SettlementCalendar.INDIA).toLocalDateTime())
                .withInstrument(new com.example.investsmart.market.MarketInstrument(key,symbol,symbol,"NSE",isin)));
        });
        var pool=Executors.newSingleThreadExecutor();
        try{
            var refresh=pool.submit(()->quoteRefresh.refreshAll(true));
            assertTrue(entered.await(10,TimeUnit.SECONDS));
            var edit=new com.example.investsmart.entity.Stock();edit.setSymbol(symbol);edit.setCompanyName("Concurrent admin edit");
            edit.setCurrentPrice(n("150.00"));stockService.updateStock(sid,edit);
            release.countDown();assertTrue(refresh.get(30,TimeUnit.SECONDS).getStaleSymbols().contains(symbol));
            var saved=stocks.findById(sid).orElseThrow();
            assertEquals("Concurrent admin edit",saved.getCompanyName());assertEquals(0,n("150.00").compareTo(saved.getCurrentPrice()));
            assertEquals(key,saved.getInstrumentKey());
        }finally{release.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
        assertEquals(1,db.update("UPDATE stocks SET isin=? WHERE id=?","INE000000091",sid));
        metadataBackfill.backfill();
        assertEquals("INE000000091",stocks.findById(sid).orElseThrow().getIsin());
        assertEquals(key,stocks.findById(sid).orElseThrow().getInstrumentKey());
    }

    @MockitoBean com.example.investsmart.market.EquityCatalogService equityCatalog;
    @Test @Timeout(120) void importPreservesContradictoryLegacyAndKeyedIdentity(){
        String isin="INE000000089",key="NSE_EQ|"+isin,symbol="SYNTHETIC89",conflict="INE000000088";
        var instrument=new com.example.investsmart.market.MarketInstrument(key,symbol,symbol,"NSE",isin);
        org.mockito.Mockito.when(equityCatalog.resolve(key)).thenReturn(instrument);
        var legacy=new com.example.investsmart.entity.Stock();
        legacy.setSymbol(symbol);legacy.setIsin(conflict);legacy.setCurrentPrice(n("99.00"));
        long sid=stocks.saveAndFlush(legacy).getId();
        var before=db.queryForMap("SELECT * FROM stocks WHERE id=?",sid);
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->stockService.importNseStock(key,symbol));
        assertEquals(before,db.queryForMap("SELECT * FROM stocks WHERE id=?",sid));
        db.update("UPDATE stocks SET instrument_key=?,exchange=? WHERE id=?",key,"NSE",sid);
        var keyed=db.queryForMap("SELECT * FROM stocks WHERE id=?",sid);
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->stockService.importNseStock(key,symbol));
        assertEquals(keyed,db.queryForMap("SELECT * FROM stocks WHERE id=?",sid));
        db.update("UPDATE stocks SET isin=? WHERE id=?",isin,sid);
        assertEquals(sid,stockService.importNseStock(key,symbol).getId());
        assertEquals(isin,stocks.findById(sid).orElseThrow().getIsin());
    }

    @Test @Timeout(120) void foreignListedHistoryBlocksLegacyPurchaseAndDeliveryThroughRawCatalog(){
        var owner=user("USER");initialize(owner);var other=user("USER");initialize(other);
        String isin="INE000000087",key="NSE_EQ|"+isin;
        var request=explicitEtf(owner,"listed-cross-owner-legacy-01",isin);
        var delivery=stageForRecovery(owner,request);listed.stage(owner.getEmail(),request);
        var tx=new TransactionTemplate(transactions);
        var before=snapshot(other);
        var stock=new com.example.investsmart.entity.Stock();
        stock.setSymbol("RAW-LEGACY87");stock.setInstrumentKey("BSE_EQ|"+isin);stock.setIsin(isin);
        long sid=stocks.saveAndFlush(stock).getId();
        java.util.function.LongConsumer reject=id->{
            assertThrows(com.example.investsmart.exception.BadRequestException.class,()->tx.executeWithoutResult(status->{
                var locked=users.findByIdForUpdate(other.getId()).orElseThrow();
                accounting.purchase(locked,"cross-owner-legacy-buy",id,1,n("10.00"),"BSE");
            }));
            assertThrows(com.example.investsmart.exception.BadRequestException.class,()->tx.executeWithoutResult(status->{
                var locked=users.findByIdForUpdate(other.getId()).orElseThrow();
                accounting.deliver(locked,"cross-owner-legacy-delivery",id,1,n("10.00"));
            }));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_lots WHERE user_id=? AND stock_id=?",Integer.class,other.getId(),id));
            assertEquals(before,snapshot(other));cash(other,"1000.00");
        };
        reject.accept(sid);
        stocks.deleteById(sid);stocks.flush();
        source.reviews.put(request.requestId(),delivery);var posted=listed.apply(owner.getEmail(),request);
        var ownerAfter=snapshot(owner);
        var raw=new com.example.investsmart.entity.Stock();
        raw.setSymbol("RAW-LEGACY87");raw.setInstrumentKey("BSE_EQ|"+isin);raw.setIsin(isin);
        long postedSid=stocks.saveAndFlush(raw).getId();reject.accept(postedSid);
        assertEquals(ownerAfter,snapshot(owner));assertEquals(posted,listed.inspect(owner.getEmail(),posted.id()));
        cash(owner,"799.00");
    }

    @Test @Timeout(120) void ipoDeliveryUsesCurrentPersistedIdentity(){
        String isin="INE000000085",key="NSE_EQ|"+isin;
        var stock=new com.example.investsmart.entity.Stock();stock.setSymbol("IPO-IDENTITY85");
        stock.setInstrumentKey(key);stock.setIsin(isin);stock.setExchange("NSE");
        long sid=stocks.saveAndFlush(stock).getId();
        var tx=new TransactionTemplate(transactions);
        tx.executeWithoutResult(status->identityBoundary.requireIpoDelivery(sid,isin));
        db.update("UPDATE stocks SET isin=? WHERE id=?","INE000000084",sid);
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->tx.executeWithoutResult(status->identityBoundary.requireIpoDelivery(sid,isin)));
        db.update("UPDATE stocks SET isin=?,exchange=? WHERE id=?",isin,"BSE",sid);
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->tx.executeWithoutResult(status->identityBoundary.requireIpoDelivery(sid,isin)));
        db.update("UPDATE stocks SET exchange=? WHERE id=?","NSE",sid);
        tx.executeWithoutResult(status->identityBoundary.requireIpoDelivery(sid,isin));
    }

    @Test @Timeout(120) void historicalBondCutoffReconcilesSettledUnitsAndPendingUncertainty(){
        var u=user("USER");initialize(u);var other=user("USER");initialize(other);
        var buy=review(u,"mysql-bond-record-buy-01",true,ListedExecutions.Side.BUY,4,"100.00","2.00");
        var earlier=new ListedInvestmentPreview.Evidence(buy.product(),buy.key(),BOND,true,2,100,
            ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE.minusDays(3),SETTLED.minusDays(3),TRADE.plusYears(2));
        source.reviews.put(buy.requestId(),new ListedExecutions.Review(u.getId(),buy,"bond-record-buy",earlier,n("2.00"),
            "terms","execution","calendar",NOW.minusSeconds(5*86400),NOW.minusSeconds(3*86400),true));
        var posted=listed.apply(u.getEmail(),buy);
        var sale=review(u,"mysql-bond-record-sale-01",true,ListedExecutions.Side.SELL,2,"110.00","1.00");
        listed.apply(u.getEmail(),sale);
        Instant cutoff=NOW.minusSeconds(86400);
        assertEquals(4,listed.bondRecordPosition(u.getEmail(),BOND,cutoff).settledUnits());
        assertEquals(2,listed.bondRecordPosition(u.getEmail(),BOND,NOW).settledUnits());
        assertEquals(0,listed.bondRecordPosition(other.getEmail(),BOND,cutoff).settledUnits());
        var pending=review(u,"mysql-bond-record-pending",true,ListedExecutions.Side.BUY,2,"100.00","1.00");
        var delivered=stageForRecovery(u,pending);listed.stage(u.getEmail(),pending);
        var before=snapshot(u);
        assertEquals(4,listed.bondRecordPosition(u.getEmail(),BOND,cutoff).settledUnits());
        assertEquals(503,attempt(()->listed.bondRecordPosition(u.getEmail(),BOND,NOW)));
        assertEquals(before,snapshot(u));
        source.cancellations.put(pending.requestId(),new ListedExecutions.Cancellation(u.getId(),pending,delivered.executionId(),"record-cancel",NOW));
        listed.cancel(u.getEmail(),pending);
        assertEquals(2,listed.bondRecordPosition(u.getEmail(),BOND,NOW).settledUnits());
        cash(u,"817.00");cash(other,"1000.00");
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",u.getId(),"SPEND:PAYMENT:LISTED:"+posted.id()+":FULL");
        assertEquals(503,attempt(()->listed.bondRecordPosition(u.getEmail(),BOND,cutoff)));
    }

    @Test @Timeout(300) void reviewedCouponPaymentConcurrentRollbackRestartRestoreAndDeletion()throws Exception{
        var owner=user("USER");initialize(owner);var other=user("USER");initialize(other);
        var purchase=review(owner,"mysql-coupon-buy-0001",true,ListedExecutions.Side.BUY,2,"100.00","1.00");
        listed.apply(owner.getEmail(),purchase);cash(owner,"799.00");
        var request=new BondCoupons.Request(BOND,"mysql-coupon-event-01");
        String sourceKey=owner.getId()+":"+request.eventId();
        var review=new BondCoupons.EntitlementReview(owner.getId(),request,NOW,SETTLED,2,n("5.25"),"terms","record",true);
        couponSource.entitlements.put(sourceKey,review);
        var records=race(()->coupons.record(owner.getEmail(),request),()->coupons.record(owner.getEmail(),request));
        assertEquals(records.getFirst(),records.getLast());var entitled=records.getFirst();
        assertEquals("ENTITLED",entitled.status());cash(owner,"799.00");
        assertEquals(List.of(entitled),listedPortfolio.readCoupons(owner.getEmail(),BOND));
        assertEquals(entitled,listedPortfolio.readCoupon(owner.getEmail(),BOND,request.eventId()));
        assertEquals(404,attempt(()->listedPortfolio.readCoupon(other.getEmail(),BOND,request.eventId())));
        assertTrue(listedPortfolio.readCoupons(other.getEmail(),BOND).isEmpty());
        assertEquals(503,attempt(()->coupons.pay(owner.getEmail(),request)));
        assertEquals(404,attempt(()->coupons.inspect(other.getEmail(),request)));
        var late=review(owner,"mysql-coupon-backdated",true,ListedExecutions.Side.BUY,2,"100.00","1.00");
        assertEquals(503,attempt(()->listed.apply(owner.getEmail(),late)));
        var before=snapshot(owner);
        couponSource.payments.put(sourceKey,new BondCoupons.PaymentReview(owner.getId(),request,"mysql-coupon-payment","payment",NOW,n("10.50"),true));
        new TransactionTemplate(transactions).executeWithoutResult(tx->{coupons.pay(owner.getEmail(),request);tx.setRollbackOnly();});
        assertEquals(before,snapshot(owner));assertEquals(entitled,coupons.inspect(owner.getEmail(),request));
        var payments=race(()->coupons.pay(owner.getEmail(),request),()->coupons.pay(owner.getEmail(),request));
        assertEquals(payments.getFirst(),payments.getLast());var paid=payments.getFirst();
        cash(owner,"809.50");cash(other,"1000.00");
        var report=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).coupons();
        assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.CouponStatus.VERIFIED_SAVED_PAYMENTS,report.status());
        assertEquals(1,report.paymentCount());assertEquals(n("10.50"),report.postedIncome());
        assertEquals(n("0.00"),combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(2),NOW).coupons().postedIncome());
        assertEquals(n("0.00"),combinedFinancial.read(other.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).coupons().postedIncome());
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND event_key=?",Integer.class,owner.getId(),"CREDIT:BOND_COUPON:"+paid.id()));
        var saved=snapshot(owner);var retained=snapshot(other);byte[] dump=backup();
        couponSource.payments.remove(sourceKey);couponSource.entitlements.remove(sourceKey);
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(paid,coupons.pay(owner.getEmail(),request));assertEquals(List.of(paid),listedPortfolio.readCoupons(owner.getEmail(),BOND));assertEquals(saved,snapshot(owner));
        assertEquals(paid,listedPortfolio.readCoupon(owner.getEmail(),BOND,request.eventId()));
        db.update("UPDATE paper_bond_coupons SET record_version=? WHERE id=?","corrupt",paid.id());
        assertEquals(503,attempt(()->listedPortfolio.readCoupon(owner.getEmail(),BOND,request.eventId())));
        assertEquals(503,attempt(()->listedPortfolio.readCoupons(owner.getEmail(),BOND)));
        assertEquals(503,attempt(()->coupons.inspect(owner.getEmail(),request)));
        assertNull(combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).coupons().postedIncome());
        restore(dump);assertEquals(saved,snapshot(owner));assertEquals(retained,snapshot(other));
        assertEquals(paid,coupons.inspect(owner.getEmail(),request));
        assertEquals(List.of(paid),listedPortfolio.readCoupons(owner.getEmail(),BOND));
        assertEquals(paid,listedPortfolio.readCoupon(owner.getEmail(),BOND,request.eventId()));
        String couponKey="CREDIT:BOND_COUPON:"+paid.id(),couponAlias="credit:BOND_COUPON:"+paid.id();
        assertEquals(1,db.update("UPDATE settlement_journal SET event_key=? WHERE user_id=? AND event_key=?",couponAlias,owner.getId(),couponKey));
        assertEquals(503,attempt(()->coupons.inspect(owner.getEmail(),request)));
        assertEquals(503,attempt(()->coupons.pay(owner.getEmail(),request)));
        var aliasReport=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).coupons();
        assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.CouponStatus.INCOMPLETE_EVIDENCE,aliasReport.status());
        assertNull(aliasReport.postedIncome());cash(owner,"809.50");
        assertEquals(1,db.update("UPDATE settlement_journal SET event_key=? WHERE user_id=? AND event_key=?",couponKey,owner.getId(),couponAlias));
        assertEquals(saved,snapshot(owner));assertEquals(paid,coupons.inspect(owner.getEmail(),request));
        var actor=user("ADMIN");String session=UUID.randomUUID().toString();Instant current=Instant.now();var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var deletion=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+owner.getId());deletion.setAttribute("sessionId",session);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            assertTrue(admin.deleteUser(actor.getEmail(),owner.getId(),owner.getEmail(),"synthetic coupon rollback",deletion)>0);
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_bond_coupons WHERE user_id=?",Integer.class,owner.getId()));tx.setRollbackOnly();
        });
        assertEquals(saved,snapshot(owner));
        assertTrue(admin.deleteUser(actor.getEmail(),owner.getId(),owner.getEmail(),"synthetic coupon deletion",deletion)>0);
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_bond_coupons WHERE user_id=?",Integer.class,owner.getId()));
        assertEquals(retained,snapshot(other));
    }

    @Test @Timeout(120) void couponCommonTermsAndPaymentIdentityAcrossOwners(){
        var first=user("USER");initialize(first);var second=user("USER");initialize(second);
        String isin="INE000000081",key="NSE_EQ|"+isin;
        for(var u:List.of(first,second)){
            var purchase=new ListedExecutions.Request("coupon-common-purchase-"+u.getId(),ListedInvestmentPreview.Product.BOND,key,ListedExecutions.Side.BUY,2);
            var evidence=new ListedInvestmentPreview.Evidence(purchase.product(),key,isin,true,2,100,
                ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE.minusDays(3),SETTLED.minusDays(3),TRADE.plusYears(2));
            var reviewed=new ListedExecutions.Review(u.getId(),purchase,"common-buy-"+u.getId(),evidence,n("1.00"),
                "terms","execution","calendar",NOW.minusSeconds(5*86400),NOW.minusSeconds(3*86400),true);
            source.reviews.put(purchase.requestId(),reviewed);
            listed.apply(u.getEmail(),purchase);
        }
        Instant cutoff=NOW.minusSeconds(2*86400),later=NOW.minusSeconds(86400);
        var request=new BondCoupons.Request(isin,"common-coupon");
        var alias=new BondCoupons.Request(isin,"common-coupon-alias");
        couponSource.entitlements.put(first.getId()+":"+request.eventId(),new BondCoupons.EntitlementReview(first.getId(),request,cutoff,SETTLED,2,n("5.25"),"terms","record",true));
        var a=coupons.record(first.getEmail(),request);
        couponSource.entitlements.put(second.getId()+":"+request.eventId(),new BondCoupons.EntitlementReview(second.getId(),request,cutoff,SETTLED,2,n("6.25"),"terms","record",true));
        assertEquals(409,attempt(()->coupons.record(second.getEmail(),request)));
        couponSource.entitlements.put(second.getId()+":"+alias.eventId(),new BondCoupons.EntitlementReview(second.getId(),alias,cutoff,SETTLED,2,n("5.25"),"terms","record",true));
        assertEquals(409,attempt(()->coupons.record(second.getEmail(),alias)));
        couponSource.entitlements.put(second.getId()+":"+request.eventId(),new BondCoupons.EntitlementReview(second.getId(),request,cutoff,SETTLED,2,n("5.25"),"terms","record",true));
        db.update("UPDATE paper_bond_coupons SET record_version='corrupt' WHERE id=?",a.id());
        assertEquals(503,attempt(()->coupons.record(second.getEmail(),request)));
        db.update("UPDATE paper_bond_coupons SET record_version='record' WHERE id=?",a.id());
        var b=coupons.record(second.getEmail(),request);
        assertNotEquals(a.id(),b.id());assertEquals(a.amount(),b.amount());
        cash(first,"799.00");cash(second,"799.00");
        couponSource.payments.put(first.getId()+":"+request.eventId(),new BondCoupons.PaymentReview(first.getId(),request,"coupon-reused-payment","payment",NOW,n("10.50"),true));
        var paid=coupons.pay(first.getEmail(),request);cash(first,"809.50");cash(second,"799.00");
        var next=new BondCoupons.Request(isin,"common-next-coupon");
        couponSource.entitlements.put(first.getId()+":"+next.eventId(),new BondCoupons.EntitlementReview(first.getId(),next,later,SETTLED,2,n("5.25"),"terms","record",true));
        var pending=coupons.record(first.getEmail(),next);
        couponSource.payments.put(first.getId()+":"+next.eventId(),new BondCoupons.PaymentReview(first.getId(),next,"coupon-reused-payment","payment",NOW,n("10.50"),true));
        assertEquals(409,attempt(()->coupons.pay(first.getEmail(),next)));
        assertEquals(pending,coupons.inspect(first.getEmail(),next));assertEquals(paid,coupons.inspect(first.getEmail(),request));
        couponSource.payments.put(second.getId()+":"+request.eventId(),new BondCoupons.PaymentReview(second.getId(),request,"coupon-reused-payment","payment",NOW,n("10.50"),true));
        assertEquals("PAID",coupons.pay(second.getEmail(),request).status());
        cash(first,"809.50");cash(second,"809.50");
    }

    @Autowired ListedPortfolioService listedPortfolio;
    @Test @Timeout(120) void savedListedPortfolioReconcilesUnitsReservationsAndOwnerEvidence(){
        var owner=user("USER");initialize(owner);var foreign=user("USER");initialize(foreign);
        var buy=review(owner,"portfolio-owned-purchase-01",false,ListedExecutions.Side.BUY,4,"100.00","1.00");
        // The settled acquisition must predate the reviewed pending sale execution.
        Instant acquiredAt=NOW.minusSeconds(7*86400),deliveredAt=NOW.minusSeconds(5*86400);
        var acquisition=new ListedInvestmentPreview.Evidence(buy.product(),buy.key(),ETF,true,1,100,
            ListedInvestmentPreview.Basis.INR_PER_UNIT,n("100.00"),acquiredAt.atZone(SettlementCalendar.INDIA).toLocalDate(),
            deliveredAt.atZone(SettlementCalendar.INDIA).toLocalDate(),null);
        assertTrue(deliveredAt.isBefore(NOW.minusSeconds(172800)));
        source.reviews.put(buy.requestId(),new ListedExecutions.Review(owner.getId(),buy,"posted-"+buy.requestId(),
            acquisition,n("1.00"),"terms","execution","calendar",acquiredAt,deliveredAt,true));
        listed.apply(owner.getEmail(),buy);
        var sale=review(owner,"portfolio-pending-sale-01",false,ListedExecutions.Side.SELL,1,"100.00","1.00");
        stageForRecovery(owner,sale);listed.stage(owner.getEmail(),sale);
        var pending=review(owner,"portfolio-pending-buy-01",false,ListedExecutions.Side.BUY,2,"100.00","1.00");
        stageForRecovery(owner,pending);var reserved=listed.stage(owner.getEmail(),pending);
        var other=review(foreign,"portfolio-foreign-purchase-01",true,ListedExecutions.Side.BUY,2,"100.00","1.00");
        listed.apply(foreign.getEmail(),other);
        var saved=snapshot(owner);var retained=snapshot(foreign);
        var response=listedPortfolio.read(owner.getEmail());
        assertEquals("VERIFIED_SAVED_HOLDINGS",response.status());assertFalse(response.completeAccountPortfolio());
        assertEquals(List.of(new ListedPortfolioEvidence.Position("ETF",ETF,4,1,3,2,"201.00","401.00")),response.positions());
        assertEquals("BOND",listedPortfolio.read(foreign.getEmail()).positions().getFirst().product());
        var combined=listedPortfolio.readCombined(owner.getEmail());
        assertFalse(combined.completeAccountPortfolio());assertEquals(response,combined.listed());
        assertEquals("VERIFIED_SAVED_HOLDINGS",combined.funds().status());assertTrue(combined.funds().positions().isEmpty());
        assertEquals(listedPortfolio.read(foreign.getEmail()),listedPortfolio.readCombined(foreign.getEmail()).listed());
        assertEquals(saved,snapshot(owner));assertEquals(retained,snapshot(foreign));
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",owner.getId(),"RESERVE:PAYMENT:LISTED:"+reserved.id());
        var invalid=listedPortfolio.read(owner.getEmail());
        assertEquals("INCOMPLETE_EVIDENCE",invalid.status());assertTrue(invalid.positions().isEmpty());
        var incompleteCombined=listedPortfolio.readCombined(owner.getEmail());
        assertEquals(invalid,incompleteCombined.listed());assertFalse(incompleteCombined.completeAccountPortfolio());
        assertEquals(retained,snapshot(foreign));
    }

    @Test @Timeout(120) void couponReportReusesVerifiedHistoryAcrossSameInstrumentCutoffs(){
        var owner=user("USER");initialize(owner);
        String isin="INE000000078",key="NSE_EQ|"+isin;
        var purchase=new ListedExecutions.Request("coupon-scaling-purchase-"+owner.getId(),ListedInvestmentPreview.Product.BOND,key,ListedExecutions.Side.BUY,2);
        var evidence=new ListedInvestmentPreview.Evidence(purchase.product(),key,isin,true,2,100,
            ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE.minusDays(3),SETTLED.minusDays(3),TRADE.plusYears(2));
        source.reviews.put(purchase.requestId(),new ListedExecutions.Review(owner.getId(),purchase,"scaling-buy-"+owner.getId(),
            evidence,n("1.00"),"terms","execution","calendar",NOW.minusSeconds(5*86400),NOW.minusSeconds(3*86400),true));
        listed.apply(owner.getEmail(),purchase);
        var capture=new ReportingQueryCapture(pooledSource);var reportDb=new JdbcTemplate(capture);
        var readTx=new TransactionTemplate(new org.springframework.jdbc.datasource.DataSourceTransactionManager(capture));
        readTx.setReadOnly(true);readTx.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ);
        int firstSelects=0;String lastId=null;
        for(int i=1;i<=7;i++){
            var request=new BondCoupons.Request(isin,"scaling-coupon-"+i);
            String sourceKey=owner.getId()+":"+request.eventId();
            couponSource.entitlements.put(sourceKey,new BondCoupons.EntitlementReview(owner.getId(),request,
                NOW.minusSeconds(2*86400).plusSeconds(i*3600L),SETTLED,2,n("5.25"),"terms","record",true));
            coupons.record(owner.getEmail(),request);
            couponSource.payments.put(sourceKey,new BondCoupons.PaymentReview(owner.getId(),request,"scaling-payment-"+i,"payment",NOW,n("10.50"),true));
            lastId=coupons.pay(owner.getEmail(),request).id();
            if(i==1||i==7){
                capture.clear();long began=System.nanoTime();
                var report=readTx.execute(tx->BondCoupons.readOwnedSnapshot(reportDb,owner,NOW.minusSeconds(1),NOW.plusSeconds(1),NOW));
                assertNotNull(report);
                assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.CouponStatus.VERIFIED_SAVED_PAYMENTS,report.status());
                assertEquals(i,report.paymentCount());
                assertEquals(n("10.50").multiply(BigDecimal.valueOf(i)),report.postedIncome());
                int selects=capture.snapshot().size();
                if(i==1)firstSelects=selects;
                else assertEquals(firstSelects+6,selects,"Only one additional cash-evidence SELECT per coupon; history is shared");
                System.out.printf("Same-bond coupon report: receipts=%d selects=%d elapsed_ms=%.3f%n",i,selects,(System.nanoTime()-began)/1000000.0);
            }
        }
        cash(owner,"872.50");
        db.update("UPDATE paper_bond_coupons SET record_version='corrupt' WHERE id=?",lastId);
        // Even a receipt outside the posting window must fail the owner snapshot closed.
        var invalid=readTx.execute(tx->BondCoupons.readOwnedSnapshot(reportDb,owner,NOW.minusSeconds(2),NOW,NOW));
        assertNotNull(invalid);
        assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.CouponStatus.INCOMPLETE_EVIDENCE,invalid.status());
        assertNull(invalid.postedIncome());
        db.update("UPDATE paper_bond_coupons SET record_version='record' WHERE id=?",lastId);
        cash(owner,"872.50");
    }

    @Test @Timeout(300) void reviewedBondMaturityConsumesUnitsOnlyAfterAllReviewedEvidenceAndRecovers()throws Exception{
        var owner=user("USER");initialize(owner);var foreign=user("USER");initialize(foreign);
        String isin="INE000000079",key="NSE_EQ|"+isin;
        var purchase=new ListedExecutions.Request("maturity-seed-purchase-01",ListedInvestmentPreview.Product.BOND,key,ListedExecutions.Side.BUY,2);
        var seedEvidence=new ListedInvestmentPreview.Evidence(purchase.product(),key,isin,true,2,100,
            ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE.minusDays(3),SETTLED.minusDays(3),SETTLED);
        var seed=new ListedExecutions.Review(owner.getId(),purchase,"maturity-seed",seedEvidence,n("1.00"),
            "terms","execution","calendar",NOW.minusSeconds(5*86400),NOW.minusSeconds(3*86400),true);
        source.reviews.put(purchase.requestId(),seed);
        var bought=listed.apply(owner.getEmail(),purchase);cash(owner,"799.00");
        var request=new BondRedemptions.Request(isin,"maturity-event");
        var emptyCoverage=new BondRedemptions.Review(owner.getId(),request,SETTLED,2,n("100"),n("200.00"),"terms","review","maturity-payment",NOW,true,true,List.of());
        redemptionSource.reviews.remove(owner.getId()+":"+request.eventId());
        assertEquals(503,attempt(()->redemptions.apply(owner.getEmail(),request)));
        redemptionSource.reviews.put(owner.getId()+":"+request.eventId(),emptyCoverage);
        var pending=new ListedExecutions.Request("maturity-pending-buy-01",purchase.product(),key,ListedExecutions.Side.BUY,2);
        var pendingEvidence=new ListedInvestmentPreview.Evidence(pending.product(),key,isin,true,2,100,
            ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE.minusDays(1),SETTLED.minusDays(1),SETTLED);
        var pendingReview=new ListedExecutions.Review(owner.getId(),pending,"maturity-pending",pendingEvidence,n("1.00"),
            "terms","execution","calendar",NOW.minusSeconds(3*86400),null,false);
        source.reviews.put(pending.requestId(),pendingReview);
        listed.stage(owner.getEmail(),pending);cash(owner,"598.00");
        assertEquals(503,attempt(()->redemptions.apply(owner.getEmail(),request)));
        var cancellation=new ListedExecutions.Cancellation(owner.getId(),pending,pendingReview.executionId(),"reviewed-cancel",NOW);
        source.cancellations.put(pending.requestId(),cancellation);
        listed.cancel(owner.getEmail(),pending);cash(owner,"799.00");
        var pendingSale=new ListedExecutions.Request("maturity-pending-sale-01",purchase.product(),key,ListedExecutions.Side.SELL,2);
        var saleReview=new ListedExecutions.Review(owner.getId(),pendingSale,"maturity-pending-sale",pendingEvidence,n("1.00"),
            "terms","execution","calendar",NOW.minusSeconds(3*86400),null,false);
        source.reviews.put(pendingSale.requestId(),saleReview);
        listed.stage(owner.getEmail(),pendingSale);
        assertEquals(503,attempt(()->redemptions.apply(owner.getEmail(),request)));
        var saleCancellation=new ListedExecutions.Cancellation(owner.getId(),pendingSale,saleReview.executionId(),"reviewed-cancel",NOW);
        source.cancellations.put(pendingSale.requestId(),saleCancellation);
        listed.cancel(owner.getEmail(),pendingSale);
        var coupon=new BondCoupons.Request(isin,"last-coupon");
        Instant cutoff=NOW.minusSeconds(86400);
        var entitlement=new BondCoupons.EntitlementReview(owner.getId(),coupon,cutoff,SETTLED,2,n("5.25"),"terms","record",true);
        couponSource.entitlements.put(owner.getId()+":"+coupon.eventId(),entitlement);
        var owed=coupons.record(owner.getEmail(),coupon);
        assertEquals(503,attempt(()->redemptions.apply(owner.getEmail(),request)));cash(owner,"799.00");
        var payment=new BondCoupons.PaymentReview(owner.getId(),coupon,"last-coupon-payment","payment",NOW.minusSeconds(60),n("10.50"),true);
        couponSource.payments.put(owner.getId()+":"+coupon.eventId(),payment);
        var paid=coupons.pay(owner.getEmail(),coupon);assertEquals(owed.id(),paid.id());cash(owner,"809.50");
        assertEquals(503,attempt(()->redemptions.apply(owner.getEmail(),request)));
        var reused=new BondRedemptions.Review(owner.getId(),request,SETTLED,2,n("100"),n("200.00"),"terms","review","last-coupon-payment",NOW,true,true,List.of(coupon.eventId()));
        redemptionSource.reviews.put(owner.getId()+":"+request.eventId(),reused);
        assertEquals(409,attempt(()->redemptions.apply(owner.getEmail(),request)));
        var finalReview=new BondRedemptions.Review(owner.getId(),request,SETTLED,2,n("100"),n("200.00"),"terms","review","maturity-payment",NOW,true,true,List.of(coupon.eventId()));
        redemptionSource.reviews.put(owner.getId()+":"+request.eventId(),finalReview);
        var before=snapshot(owner);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{redemptions.apply(owner.getEmail(),request);tx.setRollbackOnly();});
        assertEquals(before,snapshot(owner));
        cash(owner,"809.50");assertEquals(2,listed.holding(owner.getEmail(),purchase.product(),isin));
        var receipts=race(()->redemptions.apply(owner.getEmail(),request),()->redemptions.apply(owner.getEmail(),request));assertEquals(receipts.getFirst(),receipts.getLast());var receipt=receipts.getFirst();
        assertEquals(n("200.00"),receipt.amount());assertEquals(1,receipt.couponCount());
        assertEquals(Optional.of(receipt),listedPortfolio.readRedemption(owner.getEmail(),isin));
        assertTrue(listedPortfolio.readRedemption(foreign.getEmail(),isin).isEmpty());
        assertEquals(List.of(paid),listedPortfolio.readCoupons(owner.getEmail(),isin));
        cash(owner,"1009.50");cash(foreign,"1000.00");
        var report=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1));
        assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionStatus.VERIFIED_SAVED_REDEMPTIONS,report.redemptions().status());
        assertEquals(1,report.redemptions().receiptCount());assertEquals(2L,report.redemptions().redeemedUnits());
        assertEquals(n("200.00"),report.redemptions().proceeds());assertEquals(n("201.00"),report.redemptions().acquisitionCash());
        assertEquals(n("10.50"),report.coupons().postedIncome());
        // Measure populated receipt reports through one captured repeatable-read transaction.
        var capture=new ReportingQueryCapture(pooledSource);
        var reportDb=new JdbcTemplate(capture);
        var readTx=new TransactionTemplate(new org.springframework.jdbc.datasource.DataSourceTransactionManager(capture));
        readTx.setReadOnly(true);
        readTx.setIsolationLevel(org.springframework.transaction.TransactionDefinition.ISOLATION_REPEATABLE_READ);
        int previous=-1;
        String noisePrefix="bond-report-noise-"+UUID.randomUUID()+"-";
        try{
            for(int size:List.of(0,100,1000)){
                db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key LIKE ?",foreign.getId(),noisePrefix+"%");
                var noise=new ArrayList<Object[]>();
                for(int i=0;i<size;i++)noise.add(new Object[]{foreign.getId(),noisePrefix+i,"a".repeat(64),java.sql.Timestamp.from(NOW)});
                if(!noise.isEmpty())db.batchUpdate("INSERT INTO settlement_journal(user_id,event_key,action,fingerprint,amount,reference_kind,reference_id,occurred_at) VALUES(?,?,'WITHDRAW',?,1,NULL,NULL,?)",noise);
                capture.clear();long began=System.nanoTime();
                readTx.executeWithoutResult(tx->{
                    assertEquals(report.coupons(),BondCoupons.readOwnedSnapshot(reportDb,owner,NOW.minusSeconds(1),NOW.plusSeconds(1),NOW));
                    assertEquals(report.redemptions(),BondRedemptions.readOwnedSnapshot(reportDb,owner,NOW.minusSeconds(1),NOW.plusSeconds(1),NOW));
                });
                int count=capture.snapshot().size();
                assertTrue(count>0);
                if(previous>=0)assertEquals(previous,count,"Foreign history must not increase populated bond report SELECTs");
                previous=count;
                System.out.printf("Populated bond report: foreign_rows=%d selects=%d elapsed_ms=%.3f%n",size,count,(System.nanoTime()-began)/1000000.0);
            }
        }finally{
            db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key LIKE ?",foreign.getId(),noisePrefix+"%");
        }

        assertEquals(n("0.00"),combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(2),NOW).redemptions().proceeds());
        assertEquals(n("0.00"),combinedFinancial.read(foreign.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).redemptions().proceeds());
        assertEquals(0,listed.holding(owner.getEmail(),purchase.product(),isin));
        assertEquals(2,listed.bondRecordPosition(owner.getEmail(),isin,cutoff).settledUnits());
        assertEquals(0,listed.bondRecordPosition(owner.getEmail(),isin,NOW).settledUnits());
        assertEquals(bought,listed.inspect(owner.getEmail(),bought.id()));
        assertEquals(paid,coupons.inspect(owner.getEmail(),coupon));
        assertEquals(404,attempt(()->redemptions.inspect(foreign.getEmail(),request)));
        assertEquals(409,attempt(()->redemptions.apply(owner.getEmail(),new BondRedemptions.Request(isin,"other-maturity-event"))));
        assertEquals(503,attempt(()->coupons.record(owner.getEmail(),new BondCoupons.Request(isin,"late-coupon"))));
        var late=new ListedExecutions.Request("maturity-late-purchase-01",purchase.product(),key,ListedExecutions.Side.BUY,2);
        var lateReview=new ListedExecutions.Review(owner.getId(),late,"maturity-late",seedEvidence,n("1.00"),
            "terms","execution","calendar",seed.executedAt(),seed.settledAt(),true);
        source.reviews.put(late.requestId(),lateReview);
        assertEquals(503,attempt(()->listed.apply(owner.getEmail(),late)));
        redemptionSource.reviews.remove(owner.getId()+":"+request.eventId());
        assertEquals(receipt,redemptions.apply(owner.getEmail(),request));cash(owner,"1009.50");
        var saved=snapshot(owner);var retained=snapshot(foreign);byte[] dump=backup();
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(receipt,redemptions.inspect(owner.getEmail(),request));assertEquals(Optional.of(receipt),listedPortfolio.readRedemption(owner.getEmail(),isin));assertEquals(saved,snapshot(owner));
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",owner.getId(),"CREDIT:BOND_REDEMPTION:"+receipt.id());
        assertEquals(503,attempt(()->listedPortfolio.readRedemption(owner.getEmail(),isin)));
        assertEquals(503,attempt(()->redemptions.inspect(owner.getEmail(),request)));
        assertEquals(503,attempt(()->listed.holding(owner.getEmail(),purchase.product(),isin)));
        var invalid=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).redemptions();
        assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionStatus.INCOMPLETE_EVIDENCE,invalid.status());
        assertNull(invalid.proceeds());
        restore(dump);assertEquals(saved,snapshot(owner));assertEquals(retained,snapshot(foreign));
        assertEquals(receipt,redemptions.inspect(owner.getEmail(),request));
        String redemptionKey="CREDIT:BOND_REDEMPTION:"+receipt.id(),redemptionAlias="credit:BOND_REDEMPTION:"+receipt.id();
        assertEquals(1,db.update("UPDATE settlement_journal SET event_key=? WHERE user_id=? AND event_key=?",redemptionAlias,owner.getId(),redemptionKey));
        assertEquals(503,attempt(()->redemptions.inspect(owner.getEmail(),request)));
        assertEquals(503,attempt(()->redemptions.apply(owner.getEmail(),request)));
        assertEquals(503,attempt(()->listed.holding(owner.getEmail(),purchase.product(),isin)));
        var aliasReport=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).redemptions();
        assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionStatus.INCOMPLETE_EVIDENCE,aliasReport.status());
        assertNull(aliasReport.proceeds());cash(owner,"1009.50");
        assertEquals(1,db.update("UPDATE settlement_journal SET event_key=? WHERE user_id=? AND event_key=?",redemptionKey,owner.getId(),redemptionAlias));
        assertEquals(saved,snapshot(owner));assertEquals(receipt,redemptions.inspect(owner.getEmail(),request));
        var actor=user("ADMIN");String session=UUID.randomUUID().toString();Instant current=Instant.now();var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var deletion=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+owner.getId());deletion.setAttribute("sessionId",session);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            assertTrue(admin.deleteUser(actor.getEmail(),owner.getId(),owner.getEmail(),"synthetic redemption rollback",deletion)>0);
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_bond_redemptions WHERE user_id=?",Integer.class,owner.getId()));tx.setRollbackOnly();
        });
        assertEquals(saved,snapshot(owner));
        assertTrue(admin.deleteUser(actor.getEmail(),owner.getId(),owner.getEmail(),"synthetic redemption deletion",deletion)>0);
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_bond_redemptions WHERE user_id=?",Integer.class,owner.getId()));
        assertEquals(retained,snapshot(foreign));
    }

    @Test @Timeout(120) void orphanBondJournalCreditsFailClosedOnlyForTheirOwner(){
        var owner=user("USER");var foreign=user("USER");
        initialize(owner);initialize(foreign);
        var from=NOW.minusSeconds(1);var to=NOW.plusSeconds(1);
        var baseline=combinedFinancial.read(foreign.getEmail(),from,to);
        for(String kind:List.of("COUPON","REDEMPTION")){
            String key="CREDIT:BOND_"+kind+":"+UUID.randomUUID();
            db.update("INSERT INTO settlement_journal(user_id,event_key,action,fingerprint,amount,reference_kind,reference_id,occurred_at) VALUES(?,?,'CREDIT',?,1,NULL,NULL,?)",
                owner.getId(),key,"a".repeat(64),java.sql.Timestamp.from(NOW));
            try{
                var invalid=combinedFinancial.read(owner.getEmail(),from,to);
                if(kind.equals("COUPON")){
                    assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.CouponStatus.INCOMPLETE_EVIDENCE,invalid.coupons().status());
                    assertNull(invalid.coupons().postedIncome());
                }else{
                    assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionStatus.INCOMPLETE_EVIDENCE,invalid.redemptions().status());
                    assertNull(invalid.redemptions().proceeds());
                }
                assertEquals(baseline,combinedFinancial.read(foreign.getEmail(),from,to));
            }finally{
                db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",owner.getId(),key);
            }
            var recovered=combinedFinancial.read(owner.getEmail(),from,to);
            assertEquals(n("0.00"),recovered.coupons().postedIncome());
            assertEquals(n("0.00"),recovered.redemptions().proceeds());
        }
    }

    @Test @Timeout(120) void delayedRedemptionAndCommonTermsPreserveOwnerHistory(){
        var first=user("USER");initialize(first);var second=user("USER");initialize(second);
        String isin="INE000000077",key="NSE_EQ|"+isin;
        LocalDate maturity=SETTLED.minusDays(2);
        for(var u:List.of(first,second)){
            var buy=new ListedExecutions.Request("delayed-bond-buy-"+u.getId(),ListedInvestmentPreview.Product.BOND,key,ListedExecutions.Side.BUY,u.equals(first)?4:2);
            var evidence=new ListedInvestmentPreview.Evidence(buy.product(),key,isin,true,2,100,
                ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE.minusDays(5),SETTLED.minusDays(5),maturity);
            var reviewed=new ListedExecutions.Review(u.getId(),buy,"delayed-buy-"+u.getId(),evidence,n("1.00"),
                "terms","execution","calendar",NOW.minusSeconds(7*86400),NOW.minusSeconds(5*86400),true);
            source.reviews.put(buy.requestId(),reviewed);
            listed.apply(u.getEmail(),buy);
        }
        var sale=new ListedExecutions.Request("delayed-bond-sale-01",ListedInvestmentPreview.Product.BOND,key,ListedExecutions.Side.SELL,2);
        var evidence=new ListedInvestmentPreview.Evidence(sale.product(),key,isin,true,2,100,
            ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("110.00"),TRADE.minusDays(3),SETTLED.minusDays(3),maturity);
        var reviewedSale=new ListedExecutions.Review(first.getId(),sale,"delayed-sale",evidence,n("1.00"),
            "terms","execution","calendar",NOW.minusSeconds(5*86400),NOW.minusSeconds(3*86400),true);
        source.reviews.put(sale.requestId(),reviewedSale);
        listed.apply(first.getEmail(),sale);
        cash(first,"818.00");cash(second,"799.00");
        var request=new BondRedemptions.Request(isin,"delayed-maturity");
        var alias=new BondRedemptions.Request(isin,"alternate-maturity");
        var premature=new BondRedemptions.Review(first.getId(),request,maturity,2,n("100"),n("200.00"),"terms","review","delayed-payment",
            NOW.minusSeconds(3*86400),true,true,List.of());
        redemptionSource.reviews.put(first.getId()+":"+request.eventId(),premature);
        assertEquals(503,attempt(()->redemptions.apply(first.getEmail(),request)));
        Instant between=NOW.minusSeconds(86400);
        assertEquals(503,attempt(()->listed.bondRecordPosition(first.getEmail(),isin,between)));
        var approved=new BondRedemptions.Review(first.getId(),request,maturity,2,n("100"),n("200.00"),"terms","review","delayed-payment",NOW,true,true,List.of());
        redemptionSource.reviews.put(first.getId()+":"+request.eventId(),approved);
        var a=redemptions.apply(first.getEmail(),request);
        cash(first,"1018.00");cash(second,"799.00");
        assertEquals(2,listed.bondRecordPosition(first.getEmail(),isin,between).settledUnits());
        assertEquals(0,listed.bondRecordPosition(first.getEmail(),isin,NOW).settledUnits());
        var different=new BondRedemptions.Review(second.getId(),request,maturity,2,n("101"),n("202.00"),"terms","review","delayed-payment",NOW,true,true,List.of());
        redemptionSource.reviews.put(second.getId()+":"+request.eventId(),different);
        assertEquals(409,attempt(()->redemptions.apply(second.getEmail(),request)));
        var wrongAlias=new BondRedemptions.Review(second.getId(),alias,maturity,2,n("100"),n("200.00"),"terms","review","delayed-payment",NOW,true,true,List.of());
        redemptionSource.reviews.put(second.getId()+":"+alias.eventId(),wrongAlias);
        assertEquals(409,attempt(()->redemptions.apply(second.getEmail(),alias)));
        var valid=new BondRedemptions.Review(second.getId(),request,maturity,2,n("100"),n("200.00"),"terms","review","delayed-payment",NOW,true,true,List.of());
        redemptionSource.reviews.put(second.getId()+":"+request.eventId(),valid);
        db.update("UPDATE paper_bond_redemptions SET review_version='corrupt' WHERE id=?",a.id());
        assertEquals(503,attempt(()->redemptions.apply(second.getEmail(),request)));
        db.update("UPDATE paper_bond_redemptions SET review_version='review' WHERE id=?",a.id());
        var b=redemptions.apply(second.getEmail(),request);
        assertNotEquals(a.id(),b.id());cash(second,"999.00");
        assertEquals(0,listed.holding(second.getEmail(),ListedInvestmentPreview.Product.BOND,isin));
        var one=combinedFinancial.read(first.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).redemptions();
        var two=combinedFinancial.read(second.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).redemptions();
        assertEquals(n("200.00"),one.proceeds());assertNull(one.acquisitionCash());
        assertEquals(n("200.00"),two.proceeds());assertEquals(n("201.00"),two.acquisitionCash());
    }

    @Autowired ListedIdentityBoundary identityBoundary;
    @Test @Timeout(120) void catalogQuoteSnapshotReadsScaleByBatch(){
        var rows=new ArrayList<com.example.investsmart.entity.Stock>();
        for(int i=0;i<7;i++){
            var stock=new com.example.investsmart.entity.Stock();stock.setSymbol("QUOTE-COST-"+i);
            stock.setInstrumentKey("NSE_EQ|INE"+String.format(java.util.Locale.ROOT,"%09d",1000+i));stock.setCurrentPrice(n("100.00"));
            rows.add(stocks.saveAndFlush(stock));
        }
        var tx=new TransactionTemplate(transactions);
        java.util.function.Function<List<com.example.investsmart.entity.Stock>,Long> observe=selected->tx.execute(status->{
            identityBoundary.lockCatalog();
            long start=db.query("SHOW SESSION STATUS LIKE 'Com_select'",(rs,n)->Long.parseLong(rs.getString(2))).getFirst();
            long began=System.nanoTime();
            assertTrue(identityBoundary.changedQuoteSnapshots(selected).isEmpty());
            long end=db.query("SHOW SESSION STATUS LIKE 'Com_select'",(rs,n)->Long.parseLong(rs.getString(2))).getFirst();
            System.out.printf("Catalog quote snapshot reconciliation: rows=%d selects=%d elapsed_ms=%.3f%n",selected.size(),end-start,(System.nanoTime()-began)/1e6);
            return end-start;
        });
        long small=observe.apply(rows.subList(0,1)),large=observe.apply(rows);
        assertEquals(1L,small);assertEquals(small,large);
        db.update("UPDATE stocks SET current_price=? WHERE id=?",n("101.00"),rows.get(3).getId());
        tx.executeWithoutResult(status->{
            identityBoundary.lockCatalog();
            assertEquals(Set.of(rows.get(3).getId()),identityBoundary.changedQuoteSnapshots(rows));
        });
    }
}
