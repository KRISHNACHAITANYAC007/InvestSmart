package com.example.investsmart.trading;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import com.example.investsmart.security.SecurityAccounts;
import jakarta.servlet.http.Cookie;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.*;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Real HTTP/security/accounting integration; only source/session fixtures are synthetic. */
@SpringBootTest(properties="investsmart.paper.amo.api-enabled=true") @ActiveProfiles("test")
@AutoConfigureMockMvc(print=MockMvcPrint.NONE) @Import({AfterMarketOrdersTests.Config.class,AfterMarketFinancialApiTests.GatewayConfig.class})
class AfterMarketFinancialApiTests {
    static final String ROUTE="/orders/after-market";
    @Autowired MockMvc mvc;@Autowired UserRepository users;@Autowired StockRepository stocks;
    @Autowired SecurityAccounts security;@Autowired JdbcTemplate db;
    @Autowired AfterMarketOrdersTests.Windows windows;@Autowired AfterMarketOrdersTests.Listings listings;
    static class Preparation {
        final java.util.concurrent.atomic.AtomicInteger calls=new java.util.concurrent.atomic.AtomicInteger();volatile boolean fail;
        void prepare(com.example.investsmart.market.MarketInstrument instrument){assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());calls.incrementAndGet();if(fail)throw new IllegalStateException("synthetic source failure");}
    }
    @org.springframework.boot.test.context.TestConfiguration static class GatewayConfig {
        @org.springframework.context.annotation.Bean Preparation sourcePreparation(){return new Preparation();}
        @org.springframework.context.annotation.Bean AfterMarketSubmissionGateway submissionGateway(AfterMarketOrders orders,StockRepository stocks,Preparation preparation){return new AfterMarketSubmissionGateway(orders,stocks,preparation::prepare);}
    }
    @Autowired Preparation preparation;
    User owner,other;Stock stock;Cookie session,foreign;
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(new BigDecimal("10000"));return users.saveAndFlush(u);}
    Cookie cookie(User user){return new Cookie(SecurityAccounts.COOKIE,security.issue(user,new MockHttpServletRequest(),new MockHttpServletResponse()));}
    @BeforeEach void setup(){
        owner=user();other=user();session=cookie(owner);foreign=cookie(other);preparation.calls.set(0);preparation.fail=false;
        stock=new Stock();stock.setSymbol(UUID.randomUUID().toString());stock.setInstrumentKey("NSE_EQ|INE000000001");stock.setIsin("INE000000001");stock.setExchange("NSE");stock=stocks.saveAndFlush(stock);
        windows.now=AfterMarketOrdersTests.NOW;windows.reviewed=null;
        windows.value=Optional.of(new AfterMarketOrders.Session("NSE","synthetic-api-v1",new AfterMarketDispatchPolicy.Window(windows.now.plusSeconds(86400),windows.now.plusSeconds(100000))));
        listings.missing=false;listings.source=null;listings.override=null;
    }
    @AfterEach void cleanup(){for(var u:List.of(owner,other)){
        db.update("DELETE FROM paper_amo_queue WHERE user_id=?",u.getId());
        com.example.investsmart.settlement.SettlementTestCleanup.account(db,u.getId());
        db.update("DELETE FROM trusted_device_locks WHERE session_id IN (SELECT id FROM auth_sessions WHERE user_id=?)",u.getId());
        db.update("DELETE FROM auth_sessions WHERE user_id=?",u.getId());db.update("DELETE FROM security_events WHERE user_id=?",u.getId());users.deleteById(u.getId());
    }stocks.deleteById(stock.getId());}
    org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder submit(String key,int quantity){
        String body="{\"requestId\":\""+key+"\",\"stockId\":"+stock.getId()+",\"instrumentKey\":\""+stock.getInstrumentKey()+"\",\"quantity\":"+quantity+",\"limitPrice\":100.00}";
        return post(ROUTE).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body);
    }
    String id(MvcResult result)throws java.io.UnsupportedEncodingException{return JsonMapper.builder().build().readTree(result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).path("id").asText();}
    BigDecimal cash(User user){return users.findById(user.getId()).orElseThrow().getVirtualBalance();}
    int journal(String action){return db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action=?",Integer.class,owner.getId(),action);}
    int rows(String table){return db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,owner.getId());}
    @Test void httpRetryConflictAndCancelPreserveOneMoneyMovement()throws Exception{
        String key=UUID.randomUUID().toString();String order=id(mvc.perform(submit(key,1)).andExpect(status().isOk()).andExpect(jsonPath("$.reservedCash").value(100.03)).andReturn());
        assertEquals(new BigDecimal("9899.97"),cash(owner));assertEquals(1,journal("RESERVE"));
        listings.missing=true;windows.value=Optional.empty();
        mvc.perform(submit(key,1)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(order));
        mvc.perform(submit(key,2)).andExpect(status().isConflict());assertEquals(1,journal("RESERVE"));
        for(int i=0;i<2;i++)mvc.perform(delete(ROUTE+"/"+order).cookie(session).with(csrf().asHeader())).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(submit(key,1)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals(new BigDecimal("10000.00"),cash(owner));assertEquals(1,journal("RELEASE"));assertEquals(1,rows("paper_amo_queue"));
    }
    @Test void exactOwnedRequestRecoveryRefusesChangedFingerprintAndDoesNotMoveCash()throws Exception{
        String key=UUID.randomUUID().toString(),path=ROUTE+"/requests/"+key;
        mvc.perform(get(path)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(get(path).cookie(session)).andExpect(status().isNotFound());
        String order=id(mvc.perform(submit(key,1)).andExpect(status().isOk()).andReturn());
        preparation.fail=true;listings.missing=true;windows.value=Optional.empty();
        mvc.perform(get(path).cookie(session)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.id").value(order)).andExpect(jsonPath("$.requestId").value(key)).andExpect(jsonPath("$.quantity").value(1));
        mvc.perform(get(path).cookie(foreign)).andExpect(status().isNotFound());
        mvc.perform(get(ROUTE+"/requests/short").cookie(session)).andExpect(status().isBadRequest());
        mvc.perform(get(path+"?owner=1").cookie(session)).andExpect(status().isBadRequest());
        String fingerprint=db.queryForObject("SELECT payload_sha256 FROM paper_amo_queue WHERE id=?",String.class,order);
        db.update("UPDATE paper_amo_queue SET payload_sha256=? WHERE id=?","0".repeat(64),order);
        try{
            mvc.perform(get(path).cookie(session)).andExpect(status().isServiceUnavailable());
            mvc.perform(get(ROUTE).cookie(session)).andExpect(status().isServiceUnavailable());
            mvc.perform(get(ROUTE+"/"+order).cookie(session)).andExpect(status().isServiceUnavailable());
            mvc.perform(submit(key,1)).andExpect(status().isServiceUnavailable());
        }
        finally{db.update("UPDATE paper_amo_queue SET payload_sha256=? WHERE id=?",fingerprint,order);}
        assertEquals(1,preparation.calls.get());assertEquals(1,journal("RESERVE"));assertEquals(0,journal("RELEASE"));
        mvc.perform(delete(ROUTE+"/"+order).cookie(session).with(csrf().asHeader())).andExpect(status().isOk());
        mvc.perform(get(path).cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals(1,journal("RELEASE"));assertEquals(new BigDecimal("10000.00"),cash(owner));
    }
    @Test void gatewayPreparesOutsideTransactionAndPriorRetrySurvivesSourceOutage()throws Exception{
        String key=UUID.randomUUID().toString();String order=id(mvc.perform(submit(key,1)).andExpect(status().isOk()).andReturn());assertEquals(1,preparation.calls.get());
        preparation.fail=true;mvc.perform(submit(key,1)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(order));
        mvc.perform(submit(key,2)).andExpect(status().isConflict());assertEquals(1,preparation.calls.get());
        mvc.perform(submit(UUID.randomUUID().toString(),1)).andExpect(status().isServiceUnavailable());assertEquals(2,preparation.calls.get());
        assertEquals(new BigDecimal("9899.97"),cash(owner));assertEquals(1,journal("RESERVE"));assertEquals(1,rows("paper_amo_queue"));
    }
    @Test void foreignSessionCannotInspectListOrCancelOwnedReservation()throws Exception{
        String order=id(mvc.perform(submit(UUID.randomUUID().toString(),1)).andExpect(status().isOk()).andReturn());
        mvc.perform(get(ROUTE).cookie(foreign)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        for(String candidate:List.of(order,UUID.randomUUID().toString())){
            mvc.perform(get(ROUTE+"/"+candidate).cookie(foreign)).andExpect(status().isNotFound()).andExpect(header().string("Cache-Control","no-store"));
            mvc.perform(delete(ROUTE+"/"+candidate).cookie(foreign).with(csrf().asHeader())).andExpect(status().isNotFound());
        }
        mvc.perform(get(ROUTE+"/"+order).cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$.quantity").value(1)).andExpect(jsonPath("$.reservedCash").value(100.03));
        assertEquals(new BigDecimal("9899.97"),cash(owner));assertEquals(new BigDecimal("10000.00"),cash(other));assertEquals(0,journal("RELEASE"));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,other.getId()));
    }
    @Test void unavailableSourceOrSessionCannotInitializeOrReserveThroughHttp()throws Exception{
        listings.missing=true;mvc.perform(submit(UUID.randomUUID().toString(),1)).andExpect(status().isServiceUnavailable());
        listings.missing=false;windows.value=Optional.empty();mvc.perform(submit(UUID.randomUUID().toString(),1)).andExpect(status().isServiceUnavailable());
        assertEquals(0,rows("paper_amo_queue"));assertEquals(0,rows("settlement_accounts"));assertEquals(0,rows("settlement_journal"));assertEquals(0,cash(owner).compareTo(new BigDecimal("10000")));
    }
    @Test void failedQueueInsertRollsBackHttpReservationAndRetryRecovers()throws Exception{
        String key=UUID.randomUUID().toString();db.execute("ALTER TABLE paper_amo_queue ADD CONSTRAINT amo_http_failure CHECK(quantity<>77)");
        try{mvc.perform(submit(key,77)).andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("This change conflicts with existing records. Refresh and retry; referenced investment records cannot be removed."));
            assertEquals(0,rows("paper_amo_queue"));assertEquals(0,rows("settlement_accounts"));assertEquals(0,rows("settlement_journal"));assertEquals(0,cash(owner).compareTo(new BigDecimal("10000")));
        }finally{db.execute("ALTER TABLE paper_amo_queue DROP CONSTRAINT amo_http_failure");}
        mvc.perform(submit(key,77)).andExpect(status().isOk());assertEquals(1,journal("RESERVE"));assertEquals(new BigDecimal("2297.69"),cash(owner));
    }
    @Test void concurrentHttpRetriesAndCancellationsReserveAndReleaseOnce()throws Exception{
        String key=UUID.randomUUID().toString();var pool=Executors.newFixedThreadPool(2);
        try{
            var start=new CountDownLatch(1);Callable<String> call=()->{assertTrue(start.await(10,TimeUnit.SECONDS));return id(mvc.perform(submit(key,1)).andExpect(status().isOk()).andReturn());};
            var first=pool.submit(call);var second=pool.submit(call);start.countDown();String order=first.get(30,TimeUnit.SECONDS);assertEquals(order,second.get(30,TimeUnit.SECONDS));
            assertEquals(1,journal("RESERVE"));assertEquals(new BigDecimal("9899.97"),cash(owner));
            var cancelStart=new CountDownLatch(1);Callable<Integer> cancel=()->{assertTrue(cancelStart.await(10,TimeUnit.SECONDS));return mvc.perform(delete(ROUTE+"/"+order).cookie(session).with(csrf().asHeader())).andReturn().getResponse().getStatus();};
            var c1=pool.submit(cancel);var c2=pool.submit(cancel);cancelStart.countDown();assertEquals(200,c1.get(30,TimeUnit.SECONDS));assertEquals(200,c2.get(30,TimeUnit.SECONDS));
            assertEquals(1,journal("RELEASE"));assertEquals(new BigDecimal("10000.00"),cash(owner));assertEquals(1,rows("paper_amo_queue"));
        }finally{pool.shutdownNow();assertTrue(pool.awaitTermination(10,TimeUnit.SECONDS));}
    }
}
