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
import com.example.investsmart.security.SecurityAccounts;
import jakarta.servlet.http.Cookie;
import org.springframework.boot.webmvc.test.autoconfigure.*;
import org.springframework.mock.web.*;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:basket-orders;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE","investsmart.paper.baskets.api-enabled=true","investsmart.paper.amo.api-enabled=true"})
@AutoConfigureMockMvc(print=MockMvcPrint.NONE)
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
        @Bean AfterMarketOrders basketCompetingAmo(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting accounting,PaperPolicy policy,Clock clock,Source source){
            return new AfterMarketOrders(users,stocks,db,accounting,policy,clock,exchange->Optional.of(new AfterMarketOrders.Session(exchange,"synthetic-next-session",new AfterMarketDispatchPolicy.Window(NOW.plusSeconds(86400),NOW.plusSeconds(87000)))),source);
        }
        @Bean BasketExecution basketExecution(UserRepository users,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,SettlementCalendar calendar,Clock clock,Source source,BasketOrders orders){
            return new BasketExecution(users,db,accounting,settlement,calendar,source,source,clock,orders);
        }
    }
    @Autowired MockMvc mvc;@Autowired SecurityAccounts security;
    @Autowired BasketOrders orders;
    @Autowired AfterMarketOrders amo;
    @Autowired BasketExecution execution;
    @Autowired SettlementCalendar calendar;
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
        var s=new Stock();s.setSymbol(key);s.setInstrumentKey("NSE_EQ|"+key);s.setExchange("NSE");s.setIsin("BASKETA".equals(key)?"INE000000001":"INE000000002");return stocks.saveAndFlush(s);
    }
    private void initialize(User user){
        new TransactionTemplate(transactions).executeWithoutResult(status->accounting.prepare(users.findByIdForUpdate(user.getId()).orElseThrow()));
    }
    @BeforeEach void setup(){
        source.unavailable=false;source.now=NOW;owner=user();other=user();first=stock("BASKETA");second=stock("BASKETB");initialize(owner);
    }
    @AfterEach void cleanup(){
        for(var u:List.of(owner,other)){
            for(String table:List.of("paper_fills","paper_tickets","orders","holdings"))db.update("DELETE FROM "+table+" WHERE user_id=?",u.getId());
            db.update("DELETE FROM paper_amo_queue WHERE user_id=?",u.getId());
            db.update("DELETE FROM paper_basket_legs WHERE user_id=?",u.getId());
            db.update("DELETE FROM paper_baskets WHERE user_id=?",u.getId());
            db.update("DELETE FROM trusted_device_locks WHERE session_id IN (SELECT id FROM auth_sessions WHERE user_id=?)",u.getId());
            db.update("DELETE FROM auth_sessions WHERE user_id=?",u.getId());db.update("DELETE FROM security_events WHERE user_id=?",u.getId());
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
    private Cookie cookie(User user){return new Cookie(SecurityAccounts.COOKIE,security.issue(user,new MockHttpServletRequest(),new MockHttpServletResponse()));}
    private String body(String key,int quantity){
        return """
            {"requestId":"%s","legs":[{"stockId":%d,"instrumentKey":"%s","quantity":%d,"limitPrice":100.00},
            {"stockId":%d,"instrumentKey":"%s","quantity":1,"limitPrice":200.00}]}
            """.formatted(key,first.getId(),first.getInstrumentKey(),quantity,second.getId(),second.getInstrumentKey());
    }
    @Test void httpBasketManagementReplayAndUnavailableSource()throws Exception{
        String route="/orders/baskets",key="basket-http-existing-01";var session=cookie(owner);var foreign=cookie(other);
        mvc.perform(get(route)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(route).cookie(session).contentType("application/json").content(body(key,1))).andExpect(status().isForbidden());
        mvc.perform(post(route).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body(key,1))).andExpect(status().isServiceUnavailable());
        assertEquals(0,count("paper_baskets",owner.getId()));
        var stored=orders.submit(owner.getEmail(),request(key,1));source.unavailable=true;
        mvc.perform(post(route).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body(key,1)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(stored.id())).andExpect(jsonPath("$.legs[0].limitPrice").value("100.00"));
        mvc.perform(post(route).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body(key,2))).andExpect(status().isConflict());
        mvc.perform(get(route).cookie(session)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$[0].id").value(stored.id())).andExpect(jsonPath("$[0].userId").doesNotExist());
        mvc.perform(get(route).cookie(foreign)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(route+"/"+stored.id()).cookie(foreign)).andExpect(status().isNotFound());
        mvc.perform(delete(route+"/"+stored.id()).cookie(foreign).with(csrf().asHeader())).andExpect(status().isNotFound());
        mvc.perform(delete(route+"/"+stored.id()).cookie(session)).andExpect(status().isForbidden());
        mvc.perform(delete(route+"/"+stored.id()).cookie(session).with(csrf().asHeader())).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED")).andExpect(jsonPath("$.legs[0].reservedCash").value("0.00"));
        int journal=count("settlement_journal",owner.getId());
        mvc.perform(delete(route+"/"+stored.id()).cookie(session).with(csrf().asHeader())).andExpect(status().isOk());
        assertEquals(journal,count("settlement_journal",owner.getId()));assertEquals(new BigDecimal("1000.00"),settlement.summary(owner.getId()).purchasable());
        assertEquals(0,count("settlement_accounts",other.getId()));
    }
    @Test void exactBasketRequestRecoveryIsOwnedReadOnlyAndSourceIndependent()throws Exception{
        String route="/orders/baskets/requests/",key="basket-http-recovery-01";
        var session=cookie(owner);var foreign=cookie(other);
        mvc.perform(get(route+key)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(get(route+key).cookie(session)).andExpect(status().isNotFound());
        var stored=orders.submit(owner.getEmail(),request(key,1));source.unavailable=true;
        int journal=count("settlement_journal",owner.getId());
        mvc.perform(get(route+key).cookie(session)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.id").value(stored.id())).andExpect(jsonPath("$.requestId").value(key)).andExpect(jsonPath("$.status").value("RESERVED"));
        mvc.perform(get(route+key).cookie(foreign)).andExpect(status().isNotFound());
        mvc.perform(get(route+"short").cookie(session)).andExpect(status().isBadRequest());
        mvc.perform(get(route+key+"?owner=1").cookie(session)).andExpect(status().isBadRequest());
        assertEquals(journal,count("settlement_journal",owner.getId()));
        orders.cancel(owner.getEmail(),stored.id());journal=count("settlement_journal",owner.getId());
        mvc.perform(get(route+key).cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals(journal,count("settlement_journal",owner.getId()));
        assertEquals(new BigDecimal("1000.00"),settlement.summary(owner.getId()).purchasable());
    }
    @Test void basketHttpRejectsUnknownDuplicateAndUnboundedFields()throws Exception{
        var session=cookie(owner);String route="/orders/baskets",valid=body("basket-http-invalid-01",1);
        for(String bad:List.of(valid.replace("\"quantity\":1","\"quantity\":1,\"ownerId\":1"),valid.replace("\"quantity\":1","\"quantity\":1,\"quantity\":2"),valid+" {}",valid.replace("100.00","100.001")))
            mvc.perform(post(route).cookie(session).with(csrf().asHeader()).contentType("application/json").content(bad)).andExpect(status().isBadRequest());
        for(String query:List.of("ownerId=1","limit=0","limit=26","offset=10001","limit=1&limit=2"))
            mvc.perform(get(route+"?"+query).cookie(session)).andExpect(status().isBadRequest());
        assertEquals(0,count("paper_baskets",owner.getId()));
    }
    @Test void savedDefinitionRejectsChangedPriceAndRequestFingerprint(){
        var submitted=orders.submit(owner.getEmail(),request("basket-definition-0001",1));
        var original=orders.inspect(owner.getEmail(),submitted.id());
        var leg=original.legs().getFirst();
        db.update("UPDATE paper_basket_legs SET limit_price=limit_price+1,initial_cash=initial_cash+1,reserved_cash=reserved_cash+1 WHERE id=?",leg.id());
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->orders.inspect(owner.getEmail(),submitted.id())).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->orders.list(owner.getEmail(),25,0)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->orders.replay(owner.getEmail(),request("basket-definition-0001",1))).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->orders.submit(owner.getEmail(),request("basket-definition-0001",1))).getStatusCode().value());
        }finally{db.update("UPDATE paper_basket_legs SET limit_price=limit_price-1,initial_cash=initial_cash-1,reserved_cash=reserved_cash-1 WHERE id=?",leg.id());}
        String fingerprint=db.queryForObject("SELECT payload_sha256 FROM paper_baskets WHERE id=?",String.class,submitted.id());
        db.update("UPDATE paper_baskets SET payload_sha256=? WHERE id=?","0".repeat(64),submitted.id());
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->orders.inspect(owner.getEmail(),submitted.id())).getStatusCode().value());}
        finally{db.update("UPDATE paper_baskets SET payload_sha256=? WHERE id=?",fingerprint,submitted.id());}
        assertEquals(original,orders.inspect(owner.getEmail(),submitted.id()));
    }
    @Test void basketHttpRejectsNonJsonMediaType()throws Exception{
        mvc.perform(post("/orders/baskets").cookie(cookie(owner)).with(csrf().asHeader()).contentType("text/plain")
            .content(body("basket-media-type-0001",1))).andExpect(status().isUnsupportedMediaType());
        assertEquals(0,count("paper_baskets",owner.getId()));
    }
    @Test void savedBasketPageIsOwnerScopedAndCancellationRejectsCorruptReservation(){
        var firstBasket=orders.submit(owner.getEmail(),request("basket-page-first-01",1));
        var secondBasket=orders.submit(owner.getEmail(),request("basket-page-second-01",1));
        var page=orders.list(owner.getEmail(),1,0);
        assertEquals(1,page.size());assertEquals(1,orders.list(owner.getEmail(),1,1).size());
        assertNotEquals(page.getFirst().id(),orders.list(owner.getEmail(),1,1).getFirst().id());
        assertTrue(orders.list(other.getEmail(),25,0).isEmpty());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->orders.inspect(other.getEmail(),firstBasket.id())).getStatusCode().value());
        var detail=orders.inspect(owner.getEmail(),firstBasket.id());
        assertEquals("RESERVED",detail.status());assertEquals("100.00",detail.legs().getFirst().limitPrice());
        assertEquals(first.getInstrumentKey(),detail.legs().getFirst().instrumentKey());
        var balance=settlement.summary(owner.getId());var leg=secondBasket.legs().getFirst();
        db.update("UPDATE settlement_allocations SET remaining_amount=remaining_amount-1 WHERE user_id=? AND reference_kind='PAPER_BASKET' AND reference_id=?",owner.getId(),leg.id());
        var corrupted=settlement.summary(owner.getId());
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->orders.cancel(owner.getEmail(),secondBasket.id())).getStatusCode().value());
            assertEquals(corrupted,settlement.summary(owner.getId()));}
        finally{db.update("UPDATE settlement_allocations SET remaining_amount=remaining_amount+1 WHERE user_id=? AND reference_kind='PAPER_BASKET' AND reference_id=?",owner.getId(),leg.id());}
        assertEquals(balance,settlement.summary(owner.getId()));
        source.unavailable=true;orders.cancel(owner.getEmail(),secondBasket.id());
        assertEquals("CANCELLED",orders.inspect(owner.getEmail(),secondBasket.id()).status());
        assertEquals(detail,orders.inspect(owner.getEmail(),firstBasket.id()));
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

    private void reviewedCalendar(){
        calendar.activate(new ReviewedCalendar("NSE","EQUITY","https://example.invalid/synthetic-basket.csv","d".repeat(64),
                List.of(new ReviewedCalendar.Day(LocalDate.of(2026,12,7),true,true,"synthetic"),
                        new ReviewedCalendar.Day(LocalDate.of(2026,12,8),true,true,"synthetic"))),
                "SYNTHETIC_TEST","Explicit synthetic basket dates");
    }
    private AfterMarketExecution.Evidence quote(Stock stock,String price){
        return new AfterMarketExecution.Evidence("NSE",stock.getInstrumentKey(),AfterMarketDispatchPolicy.LiveSession.OPEN,source.now,new BigDecimal(price),source.now);
    }
    @Test void fullLegFillThenCancellationRecordsPartialSuccessAndExactCash(){
        reviewedCalendar();
        var request=request("basket-fill-cancel-0001",2);
        var basket=orders.submit(owner.getEmail(),request);String leg=basket.legs().getFirst().id();long uid=owner.getId();
        assertEquals("RESERVED",basket.status());
        assertEquals("FILLED",execution.execute(uid,basket.id(),leg,quote(first,"90.00")).status());
        var partial=orders.submit(owner.getEmail(),request);
        assertEquals("PART_FILLED",partial.status());
        var receipt=orders.inspect(owner.getEmail(),basket.id()).legs().getFirst();
        assertEquals("90.00",receipt.fillPrice());assertEquals("180.00",receipt.fillValue());assertEquals("0.05",receipt.fillFee());
        assertNull(orders.inspect(owner.getEmail(),basket.id()).legs().getLast().fillPrice());
        db.update("UPDATE paper_fills SET fee=fee+0.01 WHERE ticket_id=?",leg);
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->orders.inspect(owner.getEmail(),basket.id())).getStatusCode().value());}
        finally{db.update("UPDATE paper_fills SET fee=fee-0.01 WHERE ticket_id=?",leg);}
        assertEquals(receipt,orders.inspectRequest(owner.getEmail(),request.requestId()).legs().getFirst());
        assertEquals(new BigDecimal("200.06"),settlement.summary(uid).reserved());
        assertEquals(new BigDecimal("619.89"),settlement.summary(uid).purchasable());
        assertEquals(1,count("orders",uid));assertEquals(1,count("paper_fills",uid));assertEquals(1,count("settlement_lots",uid));
        assertEquals(2,db.queryForObject("SELECT quantity FROM holdings WHERE user_id=? AND stock_id=?",Integer.class,uid,first.getId()));
        assertEquals(new BigDecimal("0.05"),db.queryForObject("SELECT fee FROM paper_fills WHERE ticket_id=?",BigDecimal.class,leg));
        assertEquals("PAPER_BASKET",db.queryForObject("SELECT source FROM orders WHERE user_id=?",String.class,uid));
        assertEquals(leg,db.queryForObject("SELECT execution_ticket_id FROM paper_basket_legs WHERE id=?",String.class,leg));
        var cancelled=orders.cancel(owner.getEmail(),basket.id());
        assertEquals("PARTIAL_SUCCESS",cancelled.status());
        assertEquals("FILLED",cancelled.legs().getFirst().status());assertEquals("CANCELLED",cancelled.legs().getLast().status());
        assertEquals(new BigDecimal("819.95"),settlement.summary(uid).purchasable());
        assertEquals(0,settlement.summary(uid).reserved().signum());
        int journal=count("settlement_journal",uid);
        assertEquals("FILLED",execution.execute(uid,basket.id(),leg,null).status());
        assertEquals(cancelled,orders.cancel(owner.getEmail(),basket.id()));
        assertEquals(journal,count("settlement_journal",uid));
    }
    @Test void savedBasketRejectsWrongTicketSideAndResidualReservation(){
        reviewedCalendar();var input=request("basket-saved-receipt-0001",2);
        var basket=orders.submit(owner.getEmail(),input);String leg=basket.legs().getFirst().id();long uid=owner.getId();
        assertEquals("FILLED",execution.execute(uid,basket.id(),leg,quote(first,"90.00")).status());
        var before=settlement.summary(uid);int journal=count("settlement_journal",uid);
        db.update("UPDATE paper_tickets SET side='SELL' WHERE id=?",leg);
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->orders.inspect(owner.getEmail(),basket.id())).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->orders.submit(owner.getEmail(),input)).getStatusCode().value());
            assertEquals(before,settlement.summary(uid));assertEquals(journal,count("settlement_journal",uid));
        }finally{db.update("UPDATE paper_tickets SET side='BUY' WHERE id=?",leg);}
        var pending=basket.legs().getLast();
        assertEquals(1,db.update("UPDATE settlement_allocations SET remaining_amount=remaining_amount-1 WHERE user_id=? AND reference_kind='PAPER_BASKET' AND reference_id=?",uid,pending.id()));
        var inconsistentBalance=settlement.summary(uid);
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->orders.inspect(owner.getEmail(),basket.id())).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->orders.submit(owner.getEmail(),input)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->orders.cancel(owner.getEmail(),basket.id())).getStatusCode().value());
            assertEquals(inconsistentBalance,settlement.summary(uid));assertEquals(journal,count("settlement_journal",uid));
        }finally{db.update("UPDATE settlement_allocations SET remaining_amount=remaining_amount+1 WHERE user_id=? AND reference_kind='PAPER_BASKET' AND reference_id=?",uid,pending.id());}
        assertEquals(before,settlement.summary(uid));
        source.unavailable=true;assertEquals("PARTIAL_SUCCESS",orders.cancel(owner.getEmail(),basket.id()).status());
        assertEquals(new BigDecimal("819.95"),settlement.summary(uid).purchasable());assertEquals(0,settlement.summary(uid).reserved().signum());
    }
    @Test void changedBasketFingerprintCannotFillButExpiryStillRefunds(){
        var basket=orders.submit(owner.getEmail(),request("basket-worker-fingerprint-01",2));
        long uid=owner.getId();String leg=basket.legs().getFirst().id();
        db.update("UPDATE paper_baskets SET payload_sha256=? WHERE id=?","0".repeat(64),basket.id());
        var failure=assertThrows(ResponseStatusException.class,()->execution.execute(uid,basket.id(),leg,quote(first,"90.00")));
        assertEquals(503,failure.getStatusCode().value());assertEquals(0,count("orders",uid));assertEquals(0,count("paper_fills",uid));
        assertEquals(new BigDecimal("599.88"),settlement.summary(uid).purchasable());
        source.now=NOW.plusSeconds(600);assertEquals("EXPIRED",execution.execute(uid,basket.id(),leg,null).status());
        assertEquals(new BigDecimal("1000.00"),settlement.summary(uid).purchasable());assertEquals(0,settlement.summary(uid).reserved().signum());
    }
    @Test void missingOrInvalidFillEvidenceCannotSpendReservedCash(){
        reviewedCalendar();
        var basket=orders.submit(owner.getEmail(),request("basket-fill-guard-0001",2));String leg=basket.legs().getFirst().id();long uid=owner.getId();
        assertEquals(404,assertThrows(ResponseStatusException.class,()->execution.execute(other.getId(),basket.id(),leg,quote(first,"90.00"))).getStatusCode().value());
        assertEquals("LIVE_SESSION",execution.execute(uid,basket.id(),leg,quote(second,"90.00")).reason());
        var stale=new AfterMarketExecution.Evidence("NSE",first.getInstrumentKey(),AfterMarketDispatchPolicy.LiveSession.OPEN,source.now,new BigDecimal("90.00"),source.now.minusSeconds(61));
        assertEquals("FRESH_QUOTE",execution.execute(uid,basket.id(),leg,stale).reason());
        assertEquals("LIMIT_PRICE",execution.execute(uid,basket.id(),leg,quote(first,"100.05")).reason());
        assertEquals("QUOTE_TICK",execution.execute(uid,basket.id(),leg,quote(first,"90.01")).reason());
        source.unavailable=true;
        assertEquals("REVIEWED_SESSION",execution.execute(uid,basket.id(),leg,quote(first,"90.00")).reason());source.unavailable=false;
        db.update("DELETE FROM settlement_calendar_active WHERE exchange_code='NSE' AND segment_code='EQUITY'");
        assertEquals("SETTLEMENT_CALENDAR",execution.execute(uid,basket.id(),leg,quote(first,"90.00")).reason());
        assertEquals(0,count("orders",uid));assertEquals(0,count("paper_fills",uid));assertEquals(0,count("settlement_lots",uid));
        assertEquals(new BigDecimal("400.12"),settlement.summary(uid).reserved());
        assertEquals(new BigDecimal("599.88"),settlement.summary(uid).purchasable());
    }
    @Test void receiptFailureRollsBackAndRetryCanFinishBothLegs(){
        reviewedCalendar();
        var request=request("basket-fill-rollback-001",2);
        var basket=orders.submit(owner.getEmail(),request);String leg=basket.legs().getFirst().id();long uid=owner.getId();
        int journal=count("settlement_journal",uid);
        db.execute("ALTER TABLE paper_fills ADD CONSTRAINT basket_receipt_failure CHECK(quantity<>2)");
        try{
            assertThrows(org.springframework.dao.DataAccessException.class,()->execution.execute(uid,basket.id(),leg,quote(first,"90.00")));
            assertEquals(0,count("orders",uid));assertEquals(0,count("holdings",uid));assertEquals(0,count("settlement_lots",uid));
            assertEquals(0,count("paper_tickets",uid));assertEquals(0,count("paper_fills",uid));
            assertEquals(journal,count("settlement_journal",uid));
            assertEquals(basket,orders.submit(owner.getEmail(),request));
            assertEquals(new BigDecimal("400.12"),settlement.summary(uid).reserved());
            assertEquals(new BigDecimal("599.88"),settlement.summary(uid).purchasable());
        }finally{db.execute("ALTER TABLE paper_fills DROP CONSTRAINT basket_receipt_failure");}
        assertEquals("FILLED",execution.execute(uid,basket.id(),leg,quote(first,"90.00")).status());
        assertEquals("FILLED",execution.execute(uid,basket.id(),basket.legs().getLast().id(),quote(second,"190.00")).status());
        assertEquals("FILLED",orders.submit(owner.getEmail(),request).status());
        assertEquals(2,count("orders",uid));assertEquals(2,count("paper_fills",uid));assertEquals(2,count("settlement_lots",uid));
        assertEquals(0,settlement.summary(uid).reserved().signum());
        assertEquals(new BigDecimal("629.89"),settlement.summary(uid).purchasable());
    }
    @Test void concurrentFillAndCancelHaveOnlyOneFinancialOutcome() throws Exception {
        reviewedCalendar();String email=owner.getEmail();long uid=owner.getId();
        var basket=orders.submit(email,request("basket-fill-race-0001",2));String leg=basket.legs().getFirst().id();
        var results=race(()->execution.execute(uid,basket.id(),leg,quote(first,"90.00")).status(),()->orders.cancel(email,basket.id()).status());
        if("FILLED".equals(results.getFirst())){
            assertEquals("PARTIAL_SUCCESS",results.getLast());assertEquals(1,count("orders",uid));assertEquals(1,count("paper_fills",uid));
            assertEquals(new BigDecimal("819.95"),settlement.summary(uid).purchasable());
        }else{
            assertEquals(List.of("CANCELLED","CANCELLED"),results);assertEquals(0,count("orders",uid));assertEquals(0,count("paper_fills",uid));
            assertEquals(new BigDecimal("1000.00"),settlement.summary(uid).purchasable());
        }
        assertEquals(0,settlement.summary(uid).reserved().signum());
    }

    @Test void concurrentSameLegFillCreatesExactlyOneReceiptAndFinancialOutcome() throws Exception {
        reviewedCalendar();
        var request=request("basket-duplicate-fill-01",2);
        long uid=owner.getId();var basket=orders.submit(owner.getEmail(),request);String leg=basket.legs().getFirst().id();
        var results=race(()->execution.execute(uid,basket.id(),leg,quote(first,"90.00")),()->execution.execute(uid,basket.id(),leg,quote(first,"90.00")));
        assertTrue(results.stream().allMatch(result->"FILLED".equals(result.status())));
        assertEquals(List.of("EXECUTED","TERMINAL"),results.stream().map(BasketExecution.Outcome::reason).sorted().toList());
        assertEquals(1,count("orders",uid));assertEquals(1,count("paper_tickets",uid));assertEquals(1,count("paper_fills",uid));assertEquals(1,count("settlement_lots",uid));
        assertEquals(2,db.queryForObject("SELECT quantity FROM holdings WHERE user_id=? AND stock_id=?",Integer.class,uid,first.getId()));
        assertEquals(new BigDecimal("619.89"),settlement.summary(uid).purchasable());
        assertEquals(new BigDecimal("200.06"),settlement.summary(uid).reserved());
        int journal=count("settlement_journal",uid);
        assertEquals("TERMINAL",execution.execute(uid,basket.id(),leg,null).reason());
        assertEquals(journal,count("settlement_journal",uid));
        assertEquals("PARTIAL_SUCCESS",orders.cancel(owner.getEmail(),basket.id()).status());
        assertEquals(new BigDecimal("819.95"),settlement.summary(uid).purchasable());
        assertEquals(0,settlement.summary(uid).reserved().signum());
    }
    @Test void basketAndAmoCompeteForSameCashAndRefundExactlyOnce() throws Exception {
        String email=owner.getEmail();long uid=owner.getId();
        var basket=request("basket-cross-product-01",4);
        var queued=new AfterMarketSubmission("amo-cross-product-0001",first.getId(),first.getInstrumentKey(),6,new BigDecimal("100.00"));
        var results=race(()->attempt(email,basket),()->{
            try{amo.submit(email,queued);return 200;}catch(ResponseStatusException ex){return ex.getStatusCode().value();}
        });
        assertEquals(List.of(200,400),results.stream().sorted().toList());
        assertEquals(1,count("paper_baskets",uid)+count("paper_amo_queue",uid));
        assertEquals(new BigDecimal("600.18"),settlement.summary(uid).reserved());
        assertEquals(new BigDecimal("399.82"),settlement.summary(uid).purchasable());
        if(results.getFirst()==200){
            var saved=orders.submit(email,basket);assertEquals(2,count("settlement_allocations",uid));
            assertEquals("CANCELLED",orders.cancel(email,saved.id()).status());
            int journal=count("settlement_journal",uid);orders.cancel(email,saved.id());assertEquals(journal,count("settlement_journal",uid));
        }else{
            var saved=amo.submit(email,queued);assertEquals(1,count("settlement_allocations",uid));
            assertEquals("CANCELLED",amo.cancel(email,saved.id()).status());
            int journal=count("settlement_journal",uid);amo.cancel(email,saved.id());assertEquals(journal,count("settlement_journal",uid));
        }
        assertEquals(new BigDecimal("1000.00"),settlement.summary(uid).purchasable());
        assertEquals(0,settlement.summary(uid).reserved().signum());
        assertEquals(new BigDecimal("1000.00"),users.findById(uid).orElseThrow().getVirtualBalance());
        assertEquals(0,count("orders",uid));assertEquals(0,count("paper_fills",uid));
    }

    @Test void lockedCookieCannotReadOrMutateEitherSharedReservationProduct()throws Exception{
        var basket=orders.submit(owner.getEmail(),request("basket-http-locked-0001",1));
        var queued=amo.submit(owner.getEmail(),new AfterMarketSubmission("amo-http-locked-0001",first.getId(),first.getInstrumentKey(),2,new BigDecimal("100.00")));
        long uid=owner.getId();var session=cookie(owner);var foreign=cookie(other);
        source.unavailable=true;
        var paths=List.of("/orders/baskets","/orders/baskets/"+basket.id(),"/orders/baskets/requests/"+basket.requestId(),
            "/orders/after-market","/orders/after-market/"+queued.id(),"/orders/after-market/requests/"+queued.requestId());
        mvc.perform(get(paths.get(0)).cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(basket.id()));
        mvc.perform(get(paths.get(3)).cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(queued.id()));
        for(String path:List.of(paths.get(1),paths.get(2),paths.get(4),paths.get(5)))
            mvc.perform(get(path).cookie(foreign)).andExpect(status().isNotFound()).andExpect(header().string("Cache-Control","no-store"));
        var before=settlement.summary(uid);int journal=count("settlement_journal",uid),allocations=count("settlement_allocations",uid);
        String sid=db.queryForObject("SELECT id FROM auth_sessions WHERE user_id=?",String.class,uid);
        db.update("INSERT INTO trusted_device_locks(session_id,locked_at) VALUES(?,?)",sid,java.sql.Timestamp.from(Instant.now()));
        for(String path:paths)mvc.perform(get(path).cookie(session)).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        for(String path:List.of("/portfolio/saved-combined","/reports/combined-financial?from=2026-12-07T05:00:00Z&to=2026-12-07T05:00:01Z"))
            mvc.perform(get(path).cookie(session)).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        for(String path:List.of(paths.get(1),paths.get(4)))
            mvc.perform(delete(path).cookie(session).with(csrf().asHeader())).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        assertEquals(journal,count("settlement_journal",uid));assertEquals(allocations,count("settlement_allocations",uid));
        assertEquals(before.reserved(),settlement.summary(uid).reserved());assertEquals(before.purchasable(),settlement.summary(uid).purchasable());
        assertEquals(0,count("settlement_accounts",other.getId()));
        // Use a new authenticated test session rather than bypassing the locked session.
        var fresh=cookie(owner);
        mvc.perform(delete(paths.get(1)).cookie(fresh).with(csrf().asHeader())).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(delete(paths.get(4)).cookie(fresh).with(csrf().asHeader())).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals(new BigDecimal("1000.00"),settlement.summary(uid).purchasable());
        assertEquals(0,settlement.summary(uid).reserved().signum());assertEquals(0,count("paper_fills",uid));
        assertEquals(0,count("settlement_accounts",other.getId()));
    }

    @Test void gatewayPreparesAllOwnedListingsOutsideMoneyTransactionAndReplaysWithoutSources(){
        var seen=new ArrayList<String>();var gateway=new BasketSubmissionGateway(orders,stocks,instrument->{
            assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());
            seen.add(instrument.getInstrumentKey());
        });
        var request=request("basket-gateway-replay-01",2);
        var result=gateway.submit(owner.getEmail(),request);
        assertEquals(List.of(first.getInstrumentKey(),second.getInstrumentKey()),seen);
        source.unavailable=true;seen.clear();
        assertEquals(result,gateway.submit(owner.getEmail(),request));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->gateway.submit(owner.getEmail(),request(request.requestId(),3))).getStatusCode().value());
        assertTrue(seen.isEmpty());
        assertEquals(1,count("paper_baskets",owner.getId()));
        assertEquals(new BigDecimal("400.12"),settlement.summary(owner.getId()).reserved());
    }
    @Test void gatewaySecondSourceFailureOrInvalidIdentityMakesNoReservation(){
        var seen=new ArrayList<String>();var gateway=new BasketSubmissionGateway(orders,stocks,instrument->{
            assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());
            seen.add(instrument.getInstrumentKey());
            if(seen.size()==2)throw new IllegalStateException("synthetic provider failure");
        });
        long uid=owner.getId();int journal=count("settlement_journal",uid);
        assertEquals(503,assertThrows(ResponseStatusException.class,()->gateway.submit(owner.getEmail(),request("basket-gateway-fail-001",2))).getStatusCode().value());
        assertEquals(2,seen.size());seen.clear();
        var wrong=new BasketSubmission("basket-gateway-bad-0001",List.of(new PaperBasketPreview.Leg(first.getId(),first.getInstrumentKey(),1,new BigDecimal("100.00")),
                new PaperBasketPreview.Leg(second.getId(),"NSE_EQ|WRONG",1,new BigDecimal("200.00"))));
        assertEquals(400,assertThrows(ResponseStatusException.class,()->gateway.submit(owner.getEmail(),wrong)).getStatusCode().value());
        assertTrue(seen.isEmpty());assertEquals(0,count("paper_baskets",uid));assertEquals(0,count("settlement_allocations",uid));
        assertEquals(journal,count("settlement_journal",uid));assertEquals(new BigDecimal("1000.00"),settlement.summary(uid).purchasable());
    }
    @Test void workerRecoversAfterSourceOutageAndResumesBoundedCursorWithoutDuplicateFills(){
        reviewedCalendar();var request=request("basket-worker-recover-01",2);orders.submit(owner.getEmail(),request);
        var failed=new BasketWorker(db,execution,(stock,key)->{
            assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());
            throw new IllegalStateException("synthetic source outage");
        },Clock.fixed(source.now,ZoneOffset.UTC));
        assertEquals(2,failed.run(10,null).failed());
        long uid=owner.getId();assertEquals(0,count("orders",uid));assertEquals(new BigDecimal("400.12"),settlement.summary(uid).reserved());
        AfterMarketWorker.Sources valid=(stock,key)->{
            assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());
            if(stock==first.getId()){assertEquals(first.getInstrumentKey(),key);return quote(first,"90.00");}
            assertEquals(second.getId().longValue(),stock);assertEquals(second.getInstrumentKey(),key);return quote(second,"190.00");
        };
        var firstBatch=new BasketWorker(db,execution,valid,Clock.fixed(source.now,ZoneOffset.UTC)).run(1,null);
        assertEquals(1,firstBatch.selected());assertEquals(1,firstBatch.filled());assertNotNull(firstBatch.next());
        var restarted=new BasketWorker(db,execution,valid,Clock.fixed(source.now,ZoneOffset.UTC));
        var secondBatch=restarted.run(1,firstBatch.next());assertEquals(1,secondBatch.selected());assertEquals(1,secondBatch.filled());assertNull(secondBatch.next());
        assertEquals(0,restarted.run(1,null).selected());
        assertThrows(IllegalArgumentException.class,()->restarted.run(0,null));
        assertThrows(IllegalArgumentException.class,()->restarted.run(101,null));
        assertEquals("FILLED",orders.submit(owner.getEmail(),request).status());assertEquals(2,count("orders",uid));assertEquals(2,count("paper_fills",uid));
        assertEquals(new BigDecimal("629.89"),settlement.summary(uid).purchasable());
        assertEquals(0,settlement.summary(uid).reserved().signum());
    }
    @Test void workerSharesListingEvidenceAcrossTwoBasketsWithinEachBatch(){
        reviewedCalendar();orders.submit(owner.getEmail(),request("basket-shared-source-01",2));orders.submit(owner.getEmail(),request("basket-shared-source-02",2));
        var reads=new java.util.concurrent.atomic.AtomicInteger();
        var unavailable=new BasketWorker(db,execution,(stock,key)->{reads.incrementAndGet();throw new IllegalStateException("synthetic outage");},Clock.fixed(source.now,ZoneOffset.UTC));
        var failed=unavailable.run(10,null);assertEquals(4,failed.failed());assertEquals(2,reads.get());
        assertEquals(new BigDecimal("800.24"),settlement.summary(owner.getId()).reserved());
        var recovered=new BasketWorker(db,execution,(stock,key)->{
            reads.incrementAndGet();return stock==first.getId()?quote(first,"90.00"):quote(second,"190.00");
        },Clock.fixed(source.now,ZoneOffset.UTC)).run(10,null);
        assertEquals(4,recovered.filled());assertEquals(4,reads.get());assertEquals(4,count("orders",owner.getId()));
        assertEquals(new BigDecimal("259.78"),settlement.summary(owner.getId()).purchasable());
        assertEquals(0,settlement.summary(owner.getId()).reserved().signum());
    }
    @Test void workerExpiryReturnsCashWithoutProviderAndCannotSelectTerminalRows(){
        var request=request("basket-worker-expire-01",2);orders.submit(owner.getEmail(),request);
        source.now=NOW.plusSeconds(600);
        var worker=new BasketWorker(db,execution,(stock,key)->{fail("Expired legs must not request source data");return null;},Clock.fixed(source.now,ZoneOffset.UTC));
        assertEquals(1,worker.run(1,null).expired());assertEquals(0,worker.run(1,null).selected());
        assertEquals("EXPIRED",orders.submit(owner.getEmail(),request).status());
        assertEquals(new BigDecimal("1000.00"),settlement.summary(owner.getId()).purchasable());
        assertEquals(0,settlement.summary(owner.getId()).reserved().signum());
    }

    @Test void savedBasketFeeIsEmbeddedInExactSpendAndFrozenTerms(){
        reviewedCalendar();var basket=orders.submit(owner.getEmail(),request("basket-fee-cash-0001",2));
        String leg=basket.legs().getFirst().id();long uid=owner.getId();
        assertEquals("FILLED",execution.execute(uid,basket.id(),leg,quote(first,"90.00")).status());
        assertTrue(com.example.investsmart.investment.SavedPaperFeeCashEvidence.reconciles(db,uid));
        String key="SPEND:PAPER_BASKET:"+leg+":FILL";
        db.update("UPDATE settlement_journal SET amount=amount-0.05 WHERE user_id=? AND event_key=?",uid,key);
        try{assertFalse(com.example.investsmart.investment.SavedPaperFeeCashEvidence.reconciles(db,uid));}
        finally{db.update("UPDATE settlement_journal SET amount=amount+0.05 WHERE user_id=? AND event_key=?",uid,key);}
        assertTrue(com.example.investsmart.investment.SavedPaperFeeCashEvidence.reconciles(db,uid));
        assertEquals(new BigDecimal("619.89"),settlement.summary(uid).purchasable());
    }

}
