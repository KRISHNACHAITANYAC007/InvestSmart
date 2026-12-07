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

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:covered-call;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@ActiveProfiles("test") @Import(CoveredCallPositionsTests.Config.class)
class CoveredCallPositionsTests {
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00Z");
    static final LocalDate DAY=LocalDate.of(2026,12,7);
    static BigDecimal money(String s){return new BigDecimal(s);}
    static class Source implements CoveredCallPositions.EvidenceSource{
        volatile boolean missing,wrongType,stale,wrongOwner,wrongShares;
        volatile String calendar,key="NSE_EQ|INE123456789",execution="execution";
        volatile BigDecimal cash=money("25.00");
        public Optional<CoveredCallPositions.Evidence> current(long uid,CoveredCallPositions.Request r,Instant now){
            if(missing)return Optional.empty();
            var c=new SecuredOptionCoverage.Contract(r.contractKey(),key,wrongType?SecuredOptionCoverage.Type.CASH_SECURED_PUT:SecuredOptionCoverage.Type.COVERED_CALL,
                5,100,money("50.00"),DAY.plusDays(10),true);
            return Optional.of(new CoveredCallPositions.Evidence(wrongOwner?uid+1:uid,r.requestId(),c,r.units(),DAY,money("2.00"),money("0.05"),
                wrongShares?r.units()-1:r.units(),cash,money("3.00"),"contract","session","share-policy",execution,calendar,true,
                stale?NOW.minusSeconds(61):NOW,NOW.minusSeconds(600),NOW.plusSeconds(600)));
        }
    }
    @TestConfiguration static class Config{
        @Bean Source callSource(){return new Source();}
        @Bean @Primary Clock callClock(){return Clock.fixed(NOW,ZoneOffset.UTC);}
        @Bean CoveredCallPositions callPositions(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementCalendar c,Clock clock,Source source,StockRepository stocks,SettlementLots lots){
            return new CoveredCallPositions(u,d,a,s,c,clock,source,stocks,lots);
        }
        @Bean SecuredPutPositions putPositions(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementCalendar c,Clock clock,Source source){
            return new SecuredPutPositions(u,d,a,s,c,clock,(uid,r,now)->Optional.of(new SecuredPutPositions.Evidence(uid,r.requestId(),
                new SecuredOptionCoverage.Contract(r.contractKey(),source.key,SecuredOptionCoverage.Type.CASH_SECURED_PUT,5,100,money("50.00"),DAY.plusDays(10),true),r.units(),DAY,
                money("2.00"),money("0.05"),money("500.00"),money("3.00"),"contract","session","cash-policy",source.execution,source.calendar,true,NOW,NOW.minusSeconds(600),NOW.plusSeconds(600))));
        }
    }
    @Autowired UserRepository users;@Autowired StockRepository stocks;@Autowired HoldingRepository holdings;@Autowired JdbcTemplate db;
    @Autowired SettlementAccounting accounting;@Autowired SettlementStatus settlement;@Autowired SettlementLots lots;
    @Autowired SettlementCalendar calendar;@Autowired PlatformTransactionManager transactions;@Autowired CoveredCallPositions calls;@Autowired SecuredPutPositions puts;@Autowired Source source;
    User owner,other;Stock stock;
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(money("1000.00"));return users.saveAndFlush(u);}
    @BeforeEach void setup(){
        source.missing=false;source.wrongType=false;source.stale=false;source.wrongOwner=false;source.wrongShares=false;source.cash=money("25.00");source.key="NSE_EQ|INE123456789";source.execution="execution";
        owner=user();other=user();
        var listing=new Stock();listing.setSymbol("COVERED");listing.setInstrumentKey(source.key);listing.setExchange("NSE");stock=stocks.saveAndFlush(listing);
        new TransactionTemplate(transactions).executeWithoutResult(s->{
            var u=users.findByIdForUpdate(owner.getId()).orElseThrow();accounting.prepare(u);accounting.deliver(u,"synthetic-delivery",stock.getId(),15,money("750.00"));
            var h=new Holding();h.setUser(u);h.setStock(stock);h.setQuantity(15);holdings.saveAndFlush(h);
        });
        source.calendar=calendar.activate(new ReviewedCalendar("NSE","FNO","https://example.invalid/synthetic.csv","e".repeat(64),
            List.of(new ReviewedCalendar.Day(DAY,true,true,"synthetic"),new ReviewedCalendar.Day(DAY.plusDays(1),true,true,"synthetic"))),"TEST","Synthetic call settlement calendar");
    }
    @AfterEach void cleanup(){for(var u:List.of(owner,other)){
        db.update("DELETE FROM paper_covered_call_openings WHERE user_id=?",u.getId());db.update("DELETE FROM paper_secured_put_openings WHERE user_id=?",u.getId());
        SettlementTestCleanup.account(db,u.getId());db.update("DELETE FROM holdings WHERE user_id=?",u.getId());users.deleteById(u.getId());
    }stocks.deleteById(stock.getId());}
    CoveredCallPositions.Request req(String id,int units){return new CoveredCallPositions.Request(id,"NSE_FO|12345",units);}
    int count(){return db.queryForObject("SELECT COUNT(*) FROM paper_covered_call_openings WHERE user_id=?",Integer.class,owner.getId());}
    long pledged(){return new TransactionTemplate(transactions).execute(s->lots.protectedUnits(owner.getId(),stock.getId()));}
    @Test void openingReservesSharesAndReviewedCashAndRestrictsPremium(){
        var r=req("covered-call-request-01",10);var p=calls.open(owner.getEmail(),r);var b=settlement.summary(owner.getId());
        assertEquals(10L,pledged());assertEquals(stock.getId(),p.stockId());assertEquals(10,p.collateralUnits());
        assertEquals(money("972.00"),b.settled());assertEquals(money("25.00"),b.reserved());assertEquals(money("20.00"),b.restricted());
        assertEquals(15,holdings.findByUserIdAndStockId(owner.getId(),stock.getId()).orElseThrow().getQuantity());
        assertEquals(p.shareCollateralId(),db.queryForObject("SELECT id FROM paper_share_collateral WHERE user_id=? AND reference_id=?",String.class,owner.getId(),p.id()));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->puts.open(owner.getEmail(),new SecuredPutPositions.Request("put-execution-conflict",r.contractKey(),10))).getStatusCode().value());
        source.missing=true;assertEquals(p,calls.open(owner.getEmail(),r));assertEquals(p,calls.inspect(owner.getEmail(),p.id()));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->calls.inspect(other.getEmail(),p.id())).getStatusCode().value());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),req(r.requestId(),5))).getStatusCode().value());assertEquals(1,count());
    }
    @Test void invalidEvidenceOrMissingDeliveryNeverMovesSharesOrCash(){
        var r=req("covered-call-request-02",10);
        source.missing=true;assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),r));source.missing=false;
        source.wrongType=true;assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),r));source.wrongType=false;
        source.wrongShares=true;assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),r));source.wrongShares=false;
        source.stale=true;assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),r));source.stale=false;
        source.wrongOwner=true;assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),r));source.wrongOwner=false;
        source.cash=money("1000.00");assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),r));source.cash=money("25.00");
        source.key="NSE_EQ|MISSING";assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),r));source.key=stock.getInstrumentKey();
        assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),req("covered-call-excess-01",20)));
        source.calendar="unreviewed";assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),r));
        assertEquals(0,count());assertEquals(0L,pledged());assertEquals(money("1000.00"),settlement.summary(owner.getId()).settled());
    }
    @Test void concurrentReplayAndCompetingShareClaims(){
        var r=req("covered-call-request-03",10);var pool=Executors.newFixedThreadPool(2);
        try{
            var start=new CountDownLatch(1);
            Callable<CoveredCallPositions.Opening> task=()->{start.await();return calls.open(owner.getEmail(),r);};
            var a=pool.submit(task);var b=pool.submit(task);start.countDown();assertEquals(a.get(30,TimeUnit.SECONDS),b.get(30,TimeUnit.SECONDS));
            assertEquals(1,count());assertEquals(10L,pledged());
            assertEquals(409,assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),req("covered-call-request-04",5))).getStatusCode().value());
            source.execution="another-execution";assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),req("covered-call-request-05",10)));
            source.cash=money("0.00");var second=calls.open(owner.getEmail(),req("covered-call-request-06",5));assertEquals(money("0.00"),second.cashCollateral());assertEquals(15L,pledged());
        }catch(Exception e){throw new AssertionError(e);}finally{pool.shutdownNow();}
    }
    @Test void putExecutionCannotBeReusedAndFailedInsertRollsBackEverything(){
        puts.open(owner.getEmail(),new SecuredPutPositions.Request("put-first-execution", "NSE_FO|12345",10));
        var r=req("covered-call-request-07",10);
        assertEquals(409,assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),r)).getStatusCode().value());
        source.execution="new-call-execution";
        var before=settlement.summary(owner.getId());
        db.execute("ALTER TABLE paper_covered_call_openings ADD CONSTRAINT synthetic_call_failure CHECK(premium_price<>2)");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->calls.open(owner.getEmail(),r));}
        finally{db.execute("ALTER TABLE paper_covered_call_openings DROP CONSTRAINT synthetic_call_failure");}
        assertEquals(0,count());assertEquals(0L,pledged());assertEquals(before,settlement.summary(owner.getId()));
        assertEquals(10,calls.open(owner.getEmail(),r).collateralUnits());
    }
}
