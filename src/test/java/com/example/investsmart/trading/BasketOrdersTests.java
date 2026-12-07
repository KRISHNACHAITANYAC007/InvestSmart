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
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:basket-orders;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@ActiveProfiles("test") @Import(BasketOrdersTests.Config.class)
class BasketOrdersTests {
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00Z");
    static class Source implements AfterMarketListingEligibility,AfterMarketExecution.Sessions {
        boolean unavailable;
        volatile Instant now=NOW;
        public Optional<Evidence> current(String exchange,String key){
            return unavailable?Optional.empty():Optional.of(new Evidence(exchange,key,exchange+"_EQ","EQ","amo-listing-v1:"+"a".repeat(64),NOW,NOW.plusSeconds(600),true));
        }
        public BrokerOrderRules.Terms requireOrder(String exchange,AfterMarketSubmission request,Instant now){
            var result=new BrokerOrderRules.Terms(requireVersion(exchange,request.instrumentKey(),now),BrokerOrderRules.TickUnit.RUPEES,new BigDecimal("0.05"),1,10000);
            result.validate(request);return result;
        }
        public Optional<AfterMarketOrders.Session> current(String exchange,Instant now){
            return unavailable?Optional.empty():Optional.of(new AfterMarketOrders.Session(exchange,"synthetic-session",new AfterMarketDispatchPolicy.Window(NOW.minusSeconds(600),NOW.plusSeconds(600))));
        }
    }
    @TestConfiguration static class Config {
        @Bean Source basketSource(){return new Source();}
        @Bean @Primary Clock basketClock(Source source){return new Clock(){public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return Clock.fixed(source.now,zone);}public Instant instant(){return source.now;}};}
        @Bean BasketOrders basketOrders(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,PaperPolicy policy,Clock clock,Source source){
            return new BasketOrders(users,stocks,db,accounting,settlement,policy,clock,source,source);
        }
    }
    @Autowired BasketOrders orders;
    @Autowired Source source;
    @Autowired UserRepository users;
    @Autowired StockRepository stocks;
    @Autowired SettlementAccounting accounting;
    @Autowired SettlementStatus settlement;
    @Autowired PlatformTransactionManager transactions;
    @Autowired JdbcTemplate db;
    User owner,other;Stock first,second;
    private User user(){
        var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(new BigDecimal("1000.00"));
        return users.saveAndFlush(u);
    }
    private Stock stock(String key){
        var s=new Stock();s.setSymbol(key);s.setInstrumentKey("NSE_EQ|"+key);s.setExchange("NSE");return stocks.saveAndFlush(s);
    }
    private void initialize(User user){
        new TransactionTemplate(transactions).executeWithoutResult(status->accounting.prepare(users.findByIdForUpdate(user.getId()).orElseThrow()));
    }
    @BeforeEach void setup(){
        source.unavailable=false;source.now=NOW;owner=user();other=user();first=stock("BASKETA");second=stock("BASKETB");initialize(owner);
    }
    @AfterEach void cleanup(){
        for(var u:List.of(owner,other)){
            db.update("DELETE FROM paper_basket_legs WHERE user_id=?",u.getId());
            db.update("DELETE FROM paper_baskets WHERE user_id=?",u.getId());
            SettlementTestCleanup.account(db,u.getId());users.deleteById(u.getId());
        }
        stocks.deleteById(first.getId());stocks.deleteById(second.getId());
    }
    private BasketSubmission request(String key,int quantity){
        return new BasketSubmission(key,List.of(new PaperBasketPreview.Leg(first.getId(),first.getInstrumentKey(),quantity,new BigDecimal("100.00")),
                new PaperBasketPreview.Leg(second.getId(),second.getInstrumentKey(),1,new BigDecimal("200.00"))));
    }
    private int count(String table,long uid){return db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,uid);}
    @Test void atomicReserveReplayAndCancelWithoutSource(){
        var request=request("basket-request-0001",2);
        var result=orders.submit(owner.getEmail(),request);
        assertEquals(2,result.legs().size());
        var amount=result.legs().stream().map(BasketOrders.LegView::reservedCash).reduce(BigDecimal.ZERO,BigDecimal::add);
        assertEquals(new BigDecimal("400.12"),amount);
        assertEquals(new BigDecimal("599.88"),settlement.summary(owner.getId()).purchasable());
        assertEquals(amount,settlement.summary(owner.getId()).reserved());
        assertEquals(2,count("settlement_allocations",owner.getId()));
        source.unavailable=true;
        assertEquals(result,orders.submit(owner.getEmail(),request));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->orders.submit(owner.getEmail(),request(request.requestId(),3))).getStatusCode().value());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->orders.cancel(other.getEmail(),result.id())).getStatusCode().value());
        var cancelled=orders.cancel(owner.getEmail(),result.id());
        assertTrue(cancelled.legs().stream().allMatch(l->l.status().equals("CANCELLED")&&l.reservedCash().signum()==0));
        assertEquals(new BigDecimal("1000.00"),settlement.summary(owner.getId()).purchasable());
        assertEquals(0,settlement.summary(owner.getId()).reserved().signum());
        int journal=count("settlement_journal",owner.getId());
        assertEquals(cancelled,orders.cancel(owner.getEmail(),result.id()));
        assertEquals(cancelled,orders.submit(owner.getEmail(),request));
        assertEquals(journal,count("settlement_journal",owner.getId()));
    }
    @Test void insufficientCashAndUnavailableSourceDoNotCreateOrdersOrJournal(){
        int before=count("settlement_journal",owner.getId());
        assertThrows(ResponseStatusException.class,()->orders.submit(owner.getEmail(),request("basket-request-0002",10)));
        source.unavailable=true;
        assertThrows(ResponseStatusException.class,()->orders.submit(owner.getEmail(),request("basket-request-0003",1)));
        assertEquals(0,count("paper_baskets",owner.getId()));assertEquals(0,count("paper_basket_legs",owner.getId()));
        assertEquals(before,count("settlement_journal",owner.getId()));
        assertEquals(new BigDecimal("1000.00"),settlement.summary(owner.getId()).purchasable());
    }
    @Test void uninitializedAccountAndOffTickRequestsFailClosed(){
        assertThrows(ResponseStatusException.class,()->orders.submit(other.getEmail(),request("basket-request-0004",1)));
        assertEquals(0,count("settlement_accounts",other.getId()));
        var bad=new BasketSubmission("basket-request-0005",List.of(new PaperBasketPreview.Leg(first.getId(),first.getInstrumentKey(),1,new BigDecimal("100.03"))));
        assertThrows(ResponseStatusException.class,()->orders.submit(owner.getEmail(),bad));
        assertEquals(0,count("paper_baskets",owner.getId()));assertEquals(0,count("paper_baskets",other.getId()));
    }

    @Test void expiryRecoveryIsBoundedIdempotentAndIndependentOfSource(){
        var result=orders.submit(owner.getEmail(),request("basket-request-0006",2));
        assertTrue(orders.due(100).isEmpty());
        assertEquals(result,orders.expire(owner.getId(),result.id()));
        assertThrows(ResponseStatusException.class,()->orders.due(0));
        assertThrows(ResponseStatusException.class,()->orders.due(101));
        assertThrows(ResponseStatusException.class,()->orders.expire(other.getId(),result.id()));
        source.unavailable=true;source.now=NOW.plusSeconds(600);
        owner.setAccountStatus("SUSPENDED");users.saveAndFlush(owner);
        assertEquals(List.of(new BasketOrders.Due(owner.getId(),result.id())),orders.due(1));
        var expired=orders.expire(owner.getId(),result.id());
        assertTrue(expired.legs().stream().allMatch(l->l.status().equals("EXPIRED")&&l.reservedCash().signum()==0));
        assertEquals(new BigDecimal("1000.00"),settlement.summary(owner.getId()).purchasable());
        assertEquals(0,settlement.summary(owner.getId()).reserved().signum());
        int journal=count("settlement_journal",owner.getId());
        assertEquals(expired,orders.expire(owner.getId(),result.id()));
        assertEquals(journal,count("settlement_journal",owner.getId()));
        assertTrue(orders.due(100).isEmpty());
    }
    @Test void failureInSecondLegRollsBackFirstLegAndSharedLedger(){
        int journal=count("settlement_journal",owner.getId());
        db.execute("ALTER TABLE paper_basket_legs ADD CONSTRAINT synthetic_reject_second CHECK(leg_number<>1)");
        try{
            assertThrows(org.springframework.dao.DataAccessException.class,()->orders.submit(owner.getEmail(),request("basket-request-0007",2)));
            assertEquals(0,count("paper_baskets",owner.getId()));
            assertEquals(0,count("paper_basket_legs",owner.getId()));
            assertEquals(0,count("settlement_allocations",owner.getId()));
            assertEquals(journal,count("settlement_journal",owner.getId()));
            assertEquals(new BigDecimal("1000.00"),settlement.summary(owner.getId()).purchasable());
            assertEquals(new BigDecimal("1000.00"),users.findById(owner.getId()).orElseThrow().getVirtualBalance());
        }finally{db.execute("ALTER TABLE paper_basket_legs DROP CONSTRAINT synthetic_reject_second");}
    }

    private <T> List<T> race(Callable<T> first,Callable<T> second) throws Exception {
        var pool=Executors.newFixedThreadPool(2);
        var ready=new CountDownLatch(2);
        var start=new CountDownLatch(1);
        try{
            Callable<T> a=()->{ready.countDown();if(!start.await(10,TimeUnit.SECONDS))throw new IllegalStateException("Race start timed out");return first.call();};
            Callable<T> b=()->{ready.countDown();if(!start.await(10,TimeUnit.SECONDS))throw new IllegalStateException("Race start timed out");return second.call();};
            var one=pool.submit(a);var two=pool.submit(b);
            assertTrue(ready.await(10,TimeUnit.SECONDS));
            start.countDown();
            return List.of(one.get(30,TimeUnit.SECONDS),two.get(30,TimeUnit.SECONDS));
        }finally{
            start.countDown();pool.shutdownNow();
            assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS),"Race workers must finish before cleanup");
        }
    }
    @Test void concurrentSameRequestCreatesOnlyOneBasketAndTwoAllocations() throws Exception {
        var submission=request("basket-race-replay-0001",2);
        String email=owner.getEmail();long uid=owner.getId();
        var results=race(()->orders.submit(email,submission),()->orders.submit(email,submission));
        assertEquals(results.get(0),results.get(1));
        assertEquals(1,count("paper_baskets",uid));assertEquals(2,count("paper_basket_legs",uid));
        assertEquals(2,count("settlement_allocations",uid));
        assertEquals(new BigDecimal("400.12"),settlement.summary(uid).reserved());
        assertEquals(new BigDecimal("599.88"),settlement.summary(uid).purchasable());
    }
    private int attempt(String email,BasketSubmission submission){
        try{orders.submit(email,submission);return 200;}
        catch(ResponseStatusException ex){return ex.getStatusCode().value();}
    }
    @Test void concurrentDifferentRequestsCannotOverspendSharedCash() throws Exception {
        var one=request("basket-race-funds-0001",4);var two=request("basket-race-funds-0002",4);
        String email=owner.getEmail();long uid=owner.getId();
        var results=race(()->attempt(email,one),()->attempt(email,two));
        assertEquals(List.of(200,400),results.stream().sorted().toList());
        assertEquals(1,count("paper_baskets",uid));assertEquals(2,count("paper_basket_legs",uid));
        assertEquals(2,count("settlement_allocations",uid));
        assertEquals(new BigDecimal("600.18"),settlement.summary(uid).reserved());
        assertEquals(new BigDecimal("399.82"),settlement.summary(uid).purchasable());
    }
    @Test void concurrentCancellationAndExpiryReleaseEachLegExactlyOnce() throws Exception {
        String email=owner.getEmail();long uid=owner.getId();
        var submitted=orders.submit(email,request("basket-race-refund-0001",2));
        source.now=NOW.plusSeconds(600);
        var results=race(()->orders.cancel(email,submitted.id()),()->orders.expire(uid,submitted.id()));
        assertEquals(results.get(0),results.get(1));
        var terminal=results.getFirst();
        String state=terminal.legs().getFirst().status();
        assertTrue(Set.of("CANCELLED","EXPIRED").contains(state));
        assertTrue(terminal.legs().stream().allMatch(l->l.status().equals(state)&&l.reservedCash().signum()==0));
        assertEquals(new BigDecimal("1000.00"),settlement.summary(uid).purchasable());
        assertEquals(0,settlement.summary(uid).reserved().signum());
        assertEquals(new BigDecimal("1000.00"),users.findById(uid).orElseThrow().getVirtualBalance());
        int journal=count("settlement_journal",uid);
        assertEquals(terminal,orders.cancel(email,submitted.id()));
        assertEquals(terminal,orders.expire(uid,submitted.id()));
        assertEquals(journal,count("settlement_journal",uid));
    }
}
