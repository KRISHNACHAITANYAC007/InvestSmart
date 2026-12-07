package com.example.investsmart.investment;

import com.example.investsmart.entity.User;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.*;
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

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:fund-executions;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@ActiveProfiles("test") @Import(FundExecutionsTests.Config.class)
class FundExecutionsTests {
    static final LocalDate NAV=LocalDate.of(2026,12,7),SETTLED=NAV.plusDays(2);
    static final Instant POSTED=Instant.parse("2026-12-09T05:00:00Z");
    static BigDecimal n(String v){return new BigDecimal(v);}
    static class ReviewSource implements FundExecutions.Source {
        volatile FundExecutions.Reviewed value;
        public Optional<FundExecutions.Reviewed> current(long owner,FundExecutions.Request request,Instant now){return Optional.ofNullable(value);}
    }
    @TestConfiguration static class Config {
        @Bean ReviewSource fundReviewSource(){return new ReviewSource();}
        @Bean @Primary Clock fundClock(){return Clock.fixed(POSTED,ZoneOffset.UTC);}
        @Bean FundExecutions fundExecutions(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock c,ReviewSource source){
            return new FundExecutions(users,db,a,s,c,source);
        }
    }
    @Autowired UserRepository users;@Autowired JdbcTemplate db;@Autowired SettlementAccounting accounting;
    @Autowired SettlementStatus settlement;@Autowired PlatformTransactionManager transactions;
    @Autowired FundExecutions funds;@Autowired ReviewSource source;
    User owner,other;
    User user(){
        var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(n("1000.00"));
        u=users.saveAndFlush(u);long uid=u.getId();
        new TransactionTemplate(transactions).executeWithoutResult(t->accounting.prepare(users.findByIdForUpdate(uid).orElseThrow()));
        return u;
    }
    @BeforeEach void setup(){source.value=null;owner=user();other=user();}
    @AfterEach void cleanup(){
        source.value=null;for(var u:List.of(owner,other)){
            db.update("DELETE FROM paper_fund_executions WHERE user_id=?",u.getId());SettlementTestCleanup.account(db,u.getId());users.deleteById(u.getId());
        }
    }
    FundExecutions.Request buy(String id,String amount){return new FundExecutions.Request(id,"synthetic-1",FundExecutionPolicy.Action.PURCHASE,n(amount));}
    FundExecutions.Request sell(String id,String amount){return new FundExecutions.Request(id,"synthetic-1",FundExecutionPolicy.Action.REDEMPTION,n(amount));}
    void review(User u,FundExecutions.Request request,String execution,String units,String gross,String fee){
        var e=new FundExecutionPolicy.Evidence(request.action(),request.scheme(),new FundPurchasePolicy.Nav(request.scheme(),NAV,n("12.345678"),3),
            true,"nav","terms","execution",n(units),RoundingMode.HALF_UP,n(gross),n(fee),SETTLED,POSTED.minusSeconds(86400),POSTED,true);
        source.value=new FundExecutions.Reviewed(u.getId(),request,execution,NAV,SETTLED,e);
    }
    long count(User u){return db.queryForObject("SELECT COUNT(*) FROM paper_fund_executions WHERE user_id=?",Long.class,u.getId());}
    void cash(User u,String value){assertEquals(n(value),settlement.summary(u.getId()).settled());}
    @Test void purchaseRedemptionOwnerReplayAndDuplicateExecution(){
        var buy=buy("fund-purchase-0001","100.00");review(owner,buy,"posted-buy","8.019","99.00","1.00");
        var p=funds.apply(owner.getEmail(),buy);cash(owner,"900.00");assertEquals(n("8.019000"),funds.holding(owner.getEmail(),buy.scheme()));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->funds.inspect(other.getEmail(),p.id())).getStatusCode().value());
        assertEquals(n("0.000000"),funds.holding(other.getEmail(),buy.scheme()));cash(other,"1000.00");
        source.value=null;assertEquals(p,funds.apply(owner.getEmail(),buy));assertEquals(1,count(owner));cash(owner,"900.00");
        assertEquals(409,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),buy(buy.requestId(),"101.00"))).getStatusCode().value());
        var duplicate=buy("fund-purchase-0002","100.00");review(owner,duplicate,"posted-buy","8.019","99.00","1.00");
        assertEquals(409,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),duplicate)).getStatusCode().value());
        var sell=sell("fund-redemption-001","1.001");review(owner,sell,"posted-sell","1.001","12.36","0.36");
        var r=funds.apply(owner.getEmail(),sell);assertEquals(n("12.00"),r.cash());cash(owner,"912.00");
        assertEquals(n("7.018000"),funds.holding(owner.getEmail(),buy.scheme()));
        source.value=null;assertEquals(r,funds.apply(owner.getEmail(),sell));assertEquals(2,count(owner));cash(owner,"912.00");
    }
    @Test void missingForeignEvidenceAndExcessRedemptionCannotMutate(){
        var buy=buy("fund-purchase-0003","100.00");
        assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),buy)).getStatusCode().value());
        review(other,buy,"foreign-buy","8.019","99.00","1.00");
        assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),buy)).getStatusCode().value());
        var sell=sell("fund-redemption-002","1.001");review(owner,sell,"unowned-sell","1.001","12.36","0.36");
        assertEquals(503,assertThrows(ResponseStatusException.class,()->funds.apply(owner.getEmail(),sell)).getStatusCode().value());
        assertEquals(0,count(owner));assertEquals(0,count(other));cash(owner,"1000.00");cash(other,"1000.00");
    }
    @Test void rollbackAndConcurrentDuplicateAreAtomic()throws Exception{
        var buy=buy("fund-purchase-0004","100.00");review(owner,buy,"atomic-buy","8.019","99.00","1.00");
        db.execute("ALTER TABLE paper_fund_executions ADD CONSTRAINT synthetic_fund_failure CHECK(execution_id<>'atomic-buy')");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->funds.apply(owner.getEmail(),buy));}
        finally{db.execute("ALTER TABLE paper_fund_executions DROP CONSTRAINT synthetic_fund_failure");}
        assertEquals(0,count(owner));cash(owner,"1000.00");assertEquals(n("0.000000"),funds.holding(owner.getEmail(),buy.scheme()));
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{
            Callable<FundExecutions.Posted> call=()->{assertTrue(start.await(10,TimeUnit.SECONDS));return funds.apply(owner.getEmail(),buy);};
            var a=pool.submit(call);var b=pool.submit(call);start.countDown();
            assertEquals(a.get(30,TimeUnit.SECONDS),b.get(30,TimeUnit.SECONDS));
            assertEquals(1,count(owner));cash(owner,"900.00");
            assertEquals(n("8.019000"),funds.holding(owner.getEmail(),buy.scheme()));
        }finally{start.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
        var sell=sell("fund-redemption-003","1.001");review(owner,sell,"atomic-sell","1.001","12.36","0.36");
        new TransactionTemplate(transactions).executeWithoutResult(tx->{funds.apply(owner.getEmail(),sell);tx.setRollbackOnly();});
        assertEquals(1,count(owner));cash(owner,"900.00");assertEquals(n("8.019000"),funds.holding(owner.getEmail(),buy.scheme()));
    }
}
