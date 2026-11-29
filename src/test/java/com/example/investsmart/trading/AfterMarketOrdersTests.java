package com.example.investsmart.trading;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:amo-orders;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@ActiveProfiles("test") @Import(AfterMarketOrdersTests.Config.class)
class AfterMarketOrdersTests {
    static final Instant NOW=Instant.parse("2026-11-29T05:00:00Z");
    static class Windows implements AfterMarketOrders.SessionWindows {
        volatile Optional<AfterMarketOrders.Session> value;
        public Optional<AfterMarketOrders.Session> next(String exchange){return value;}
    }
    @org.springframework.boot.test.context.TestConfiguration static class Config {
        @Bean Windows amoWindows(){return new Windows();}
        @Bean AfterMarketOrders amoOrders(UserRepository u,StockRepository s,JdbcTemplate db,com.example.investsmart.settlement.SettlementAccounting a,PaperPolicy p,Windows w){return new AfterMarketOrders(u,s,db,a,p,Clock.fixed(NOW,ZoneOffset.UTC),w);}
    }
    @Autowired AfterMarketOrders service;@Autowired Windows windows;@Autowired UserRepository users;
    @Autowired StockRepository stocks;@Autowired JdbcTemplate db;
    User user,other;Stock stock;
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setEmailVerified(true);u.setRole("USER");u.setVirtualBalance(new BigDecimal("10000"));return users.saveAndFlush(u);}
    @BeforeEach void setup(){user=user();other=user();stock=new Stock();stock.setSymbol(UUID.randomUUID().toString());stock.setInstrumentKey("NSE_EQ|"+UUID.randomUUID());stock.setExchange("NSE");stock=stocks.saveAndFlush(stock);windows.value=Optional.of(new AfterMarketOrders.Session("NSE","synthetic-v1",new AfterMarketDispatchPolicy.Window(NOW.plusSeconds(86400),NOW.plusSeconds(100000))));}
    @AfterEach void cleanup(){for(var u:List.of(user,other)){db.update("DELETE FROM paper_amo_queue WHERE user_id=?",u.getId());com.example.investsmart.settlement.SettlementTestCleanup.account(db,u.getId());users.deleteById(u.getId());}stocks.deleteById(stock.getId());}
    AfterMarketSubmission request(String key,int quantity){return new AfterMarketSubmission(key,stock.getId(),stock.getInstrumentKey(),quantity,new BigDecimal("100"));}
    BigDecimal cash(){return users.findById(user.getId()).orElseThrow().getVirtualBalance();}
    @Test void submitRetryAndCancelReserveAndReleaseExactlyOnce(){
        var input=request(UUID.randomUUID().toString(),10);var first=service.submit(user.getEmail(),input);
        assertEquals(new BigDecimal("1000.30"),first.reservedCash());assertEquals(new BigDecimal("8999.70"),cash());
        int events=db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=?",Integer.class,user.getId());
        windows.value=Optional.empty();assertEquals(first,service.submit(user.getEmail(),input));
        assertEquals(events,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=?",Integer.class,user.getId()));
        var cancelled=service.cancel(user.getEmail(),first.id());assertEquals("CANCELLED",cancelled.status());
        assertEquals(new BigDecimal("10000.00"),cash());assertEquals(cancelled,service.cancel(user.getEmail(),first.id()));
        assertEquals(cancelled,service.submit(user.getEmail(),input));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,user.getId()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id=?",Integer.class,user.getId()));
    }
    @Test void changedPayloadAndOtherOwnerCannotMutateQueue(){
        String key=UUID.randomUUID().toString();var view=service.submit(user.getEmail(),request(key,1));var before=cash();
        var conflict=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(key,2)));assertEquals(409,conflict.getStatusCode().value());
        var denied=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.cancel(other.getEmail(),view.id()));assertEquals(404,denied.getStatusCode().value());assertEquals(before,cash());
    }
    @Test void unavailableSessionAndInsufficientCashCreateNoReservation(){
        windows.value=Optional.empty();assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1)));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));
        setupWindow();assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1000)));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));assertEquals(0,cash().compareTo(new BigDecimal("10000")));
    }
    void setupWindow(){windows.value=Optional.of(new AfterMarketOrders.Session("NSE","synthetic-v1",new AfterMarketDispatchPolicy.Window(NOW.plusSeconds(86400),NOW.plusSeconds(100000))));}
    @Test void queueInsertFailureRollsBackReserveAndInitialization(){
        db.execute("ALTER TABLE paper_amo_queue ADD CONSTRAINT amo_test_failure CHECK(quantity<>77)");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),77)));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=?",Integer.class,user.getId()));assertEquals(0,cash().compareTo(new BigDecimal("10000")));
        }finally{db.execute("ALTER TABLE paper_amo_queue DROP CONSTRAINT amo_test_failure");}
    }
    @Test void competingRetriesShareOneReservation()throws Exception{
        var input=request(UUID.randomUUID().toString(),10);var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try{var gate=new java.util.concurrent.CyclicBarrier(2);java.util.concurrent.Callable<AfterMarketOrders.View> call=()->{gate.await(5,java.util.concurrent.TimeUnit.SECONDS);return service.submit(user.getEmail(),input);};
            var a=pool.submit(call);var b=pool.submit(call);assertEquals(a.get(20,java.util.concurrent.TimeUnit.SECONDS),b.get(20,java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_amo_queue WHERE user_id=?",Integer.class,user.getId()));assertEquals(new BigDecimal("8999.70"),cash());
        }finally{pool.shutdownNow();}
    }
}
