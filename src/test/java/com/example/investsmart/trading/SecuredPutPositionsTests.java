package com.example.investsmart.trading;

import com.example.investsmart.entity.User;
import com.example.investsmart.repository.UserRepository;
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

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:secured-put;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@ActiveProfiles("test") @Import(SecuredPutPositionsTests.Config.class)
class SecuredPutPositionsTests {
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00Z");
    static final LocalDate DAY=LocalDate.of(2026,12,7);
    static BigDecimal money(String s){return new BigDecimal(s);}
    static class Source implements SecuredPutPositions.EvidenceSource{
        volatile boolean missing,shortCash,wrongType,stale,wrongOwner;
        volatile String calendar;
        public Optional<SecuredPutPositions.Evidence> current(long uid,SecuredPutPositions.Request r,Instant now){
            if(missing)return Optional.empty();
            var c=new SecuredOptionCoverage.Contract(r.contractKey(),"NSE_EQ|INE123",wrongType?SecuredOptionCoverage.Type.COVERED_CALL:SecuredOptionCoverage.Type.CASH_SECURED_PUT,
                5,100,money("50.00"),DAY.plusDays(10),true);
            return Optional.of(new SecuredPutPositions.Evidence(wrongOwner?uid+1:uid,r.requestId(),c,r.units(),DAY,money("2.00"),money("0.05"),
                money(shortCash?"499.00":"600.00"),money("3.00"),"contract","session","cash-policy","execution",calendar,true,
                stale?NOW.minusSeconds(61):NOW,NOW.minusSeconds(600),NOW.plusSeconds(600)));
        }
    }
    @TestConfiguration static class Config{
        @Bean Source putSource(){return new Source();}
        @Bean @Primary Clock putClock(){return Clock.fixed(NOW,ZoneOffset.UTC);}
        @Bean SecuredPutPositions putPositions(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementCalendar c,Clock clock,Source source){
            return new SecuredPutPositions(u,d,a,s,c,clock,source);
        }
    }
    @Autowired UserRepository users;@Autowired JdbcTemplate db;@Autowired SettlementAccounting accounting;@Autowired SettlementStatus settlement;
    @Autowired SettlementCalendar calendar;@Autowired PlatformTransactionManager transactions;@Autowired SecuredPutPositions puts;@Autowired Source source;
    User owner,other;
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(money("1000.00"));return users.saveAndFlush(u);}
    @BeforeEach void setup(){
        source.missing=false;source.shortCash=false;source.wrongType=false;source.stale=false;source.wrongOwner=false;
        owner=user();other=user();
        new TransactionTemplate(transactions).executeWithoutResult(s->accounting.prepare(users.findByIdForUpdate(owner.getId()).orElseThrow()));
        source.calendar=calendar.activate(new ReviewedCalendar("NSE","FNO","https://example.invalid/synthetic.csv","e".repeat(64),
            List.of(new ReviewedCalendar.Day(DAY,true,true,"synthetic"),new ReviewedCalendar.Day(DAY.plusDays(1),true,true,"synthetic"))),"TEST","Synthetic put settlement calendar");
    }
    @AfterEach void cleanup(){for(var u:List.of(owner,other)){db.update("DELETE FROM paper_secured_put_openings WHERE user_id=?",u.getId());SettlementTestCleanup.account(db,u.getId());users.deleteById(u.getId());}}
    SecuredPutPositions.Request req(String id,int units){return new SecuredPutPositions.Request(id,"NSE_FO|12345",units);}
    int count(){return db.queryForObject("SELECT COUNT(*) FROM paper_secured_put_openings WHERE user_id=?",Integer.class,owner.getId());}
    @Test void openingReservesSettledCashAndRestrictsPremiumWithOwnerReplay(){
        var r=req("secured-put-request-01",10);var p=puts.open(owner.getEmail(),r);
        var b=settlement.summary(owner.getId());
        assertEquals(money("397.00"),b.settled());assertEquals(money("600.00"),b.reserved());assertEquals(money("20.00"),b.restricted());
        assertEquals(money("397.00"),b.purchasable());assertEquals(money("600.00"),p.collateral());
        assertEquals(money("397.00"),users.findById(owner.getId()).orElseThrow().getVirtualBalance());
        source.missing=true;assertEquals(p,puts.open(owner.getEmail(),r));assertEquals(1,count());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->puts.open(owner.getEmail(),req(r.requestId(),15))).getStatusCode().value());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->puts.inspect(other.getEmail(),p.id())).getStatusCode().value());
        assertEquals(p,puts.inspect(owner.getEmail(),p.id()));
    }
    @Test void invalidMissingOrUninitializedEvidenceDoesNotMoveMoney(){
        var r=req("secured-put-request-02",10);
        source.missing=true;assertThrows(ResponseStatusException.class,()->puts.open(owner.getEmail(),r));source.missing=false;
        source.shortCash=true;assertThrows(ResponseStatusException.class,()->puts.open(owner.getEmail(),r));source.shortCash=false;
        source.wrongType=true;assertThrows(ResponseStatusException.class,()->puts.open(owner.getEmail(),r));source.wrongType=false;
        source.stale=true;assertThrows(ResponseStatusException.class,()->puts.open(owner.getEmail(),r));source.stale=false;
        source.wrongOwner=true;assertThrows(ResponseStatusException.class,()->puts.open(owner.getEmail(),r));source.wrongOwner=false;
        assertThrows(ResponseStatusException.class,()->puts.open(owner.getEmail(),req("secured-put-request-03",11)));
        assertThrows(ResponseStatusException.class,()->puts.open(other.getEmail(),r));
        source.calendar="unreviewed";assertThrows(ResponseStatusException.class,()->puts.open(owner.getEmail(),r));
        assertEquals(0,count());assertEquals(money("1000.00"),settlement.summary(owner.getId()).settled());
        assertEquals(money("0.00"),settlement.summary(owner.getId()).reserved());assertEquals(money("0.00"),settlement.summary(owner.getId()).restricted());
    }
    @Test void duplicateOpeningAndCompetingProductUseTheSameCash()throws Exception{
        var r=req("secured-put-request-04",10);var start=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);
        try{
            Callable<SecuredPutPositions.Opening> open=()->{assertTrue(start.await(10,TimeUnit.SECONDS));return puts.open(owner.getEmail(),r);};
            var a=pool.submit(open);var b=pool.submit(open);start.countDown();
            assertEquals(a.get(30,TimeUnit.SECONDS),b.get(30,TimeUnit.SECONDS));assertEquals(1,count());
            assertEquals(409,assertThrows(ResponseStatusException.class,()->puts.open(owner.getEmail(),req("secured-put-request-05",10))).getStatusCode().value());
            assertThrows(RuntimeException.class,()->new TransactionTemplate(transactions).executeWithoutResult(s->{
                accounting.reserve(users.findByIdForUpdate(owner.getId()).orElseThrow(),"PAPER_BASKET","competing-basket",money("400.00"),false);
            }));
            assertEquals(money("397.00"),settlement.summary(owner.getId()).settled());
        }finally{start.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
    }
    @Test void failedOpeningInsertRollsBackCollateralFeeAndPremium(){
        var r=req("secured-put-request-06",10);
        db.execute("ALTER TABLE paper_secured_put_openings ADD CONSTRAINT synthetic_put_failure CHECK(premium_price<>2)");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->puts.open(owner.getEmail(),r));}
        finally{db.execute("ALTER TABLE paper_secured_put_openings DROP CONSTRAINT synthetic_put_failure");}
        assertEquals(0,count());var balance=settlement.summary(owner.getId());
        assertEquals(money("1000.00"),balance.settled());assertEquals(money("0.00"),balance.reserved());assertEquals(money("0.00"),balance.restricted());
        assertEquals(money("600.00"),puts.open(owner.getEmail(),r).collateral());
    }
}
