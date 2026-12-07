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

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:futures-positions;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@ActiveProfiles("test") @Import(FuturesPositionsTests.Config.class)
class FuturesPositionsTests {
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00Z");
    static final LocalDate DATE=LocalDate.of(2026,12,7);
    static class Source implements FuturesPositions.EvidenceSource{
        volatile boolean unavailable,stale;
        public Optional<FuturesPositions.Evidence> current(FuturesPositions.Request r,Instant now){
            if(unavailable)return Optional.empty();
            return Optional.of(new FuturesPositions.Evidence(r.contractKey(),r.side(),r.units(),5,DATE,DATE.plusDays(10),money("100.00"),money("0.05"),
                money("600.00"),money("2.00"),"synthetic-contract","synthetic-session","synthetic-margin",stale?NOW.minusSeconds(61):NOW,NOW.minusSeconds(600),NOW.plusSeconds(600)));
        }
    }
    @TestConfiguration static class Config{
        @Bean Source futuresSource(){return new Source();}
        @Bean @Primary Clock futuresClock(){return Clock.fixed(NOW,ZoneOffset.UTC);}
        @Bean FuturesPositions futuresPositions(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock c,Source source){
            return new FuturesPositions(users,db,a,s,c,source);
        }
    }
    @Autowired UserRepository users;@Autowired JdbcTemplate db;@Autowired SettlementAccounting accounting;@Autowired SettlementStatus settlement;
    @Autowired PlatformTransactionManager transactions;@Autowired FuturesPositions positions;@Autowired Source source;
    User owner,other;
    static BigDecimal money(String value){return new BigDecimal(value);}
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(money("1000.00"));return users.saveAndFlush(u);}
    void initialize(User u){new TransactionTemplate(transactions).executeWithoutResult(s->accounting.prepare(users.findByIdForUpdate(u.getId()).orElseThrow()));}
    @BeforeEach void setup(){source.unavailable=false;source.stale=false;owner=user();other=user();initialize(owner);}
    @AfterEach void cleanup(){for(var u:List.of(owner,other)){db.update("DELETE FROM paper_futures_positions WHERE user_id=?",u.getId());SettlementTestCleanup.account(db,u.getId());users.deleteById(u.getId());}}
    FuturesPositions.Request req(String id,int units){return new FuturesPositions.Request(id,"NSE_FO|12345",FuturesMarkPolicy.Side.LONG,units);}
    int count(long uid){return db.queryForObject("SELECT COUNT(*) FROM paper_futures_positions WHERE user_id=?",Integer.class,uid);}
    @Test void ownedDurableMarginAndFeeReplayWithoutSource(){
        var request=req("futures-request-0001",10);var p=positions.open(owner.getEmail(),request);
        assertEquals(money("600.00"),p.reservedMargin());assertEquals(money("398.00"),settlement.summary(owner.getId()).settled());
        assertEquals(money("600.00"),settlement.summary(owner.getId()).reserved());assertEquals(money("398.00"),users.findById(owner.getId()).orElseThrow().getVirtualBalance());
        assertEquals(money("600.00"),db.queryForObject("SELECT SUM(remaining_amount) FROM settlement_allocations WHERE user_id=? AND reference_kind=? AND reference_id=?",BigDecimal.class,owner.getId(),FuturesPositions.KIND,p.id()));
        source.unavailable=true;assertEquals(p,positions.open(owner.getEmail(),request));assertEquals(1,count(owner.getId()));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->positions.open(owner.getEmail(),req(request.requestId(),15))).getStatusCode().value());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->positions.inspect(other.getEmail(),p.id())).getStatusCode().value());
        assertEquals(p,positions.inspect(owner.getEmail(),p.id()));assertEquals(money("398.00"),settlement.summary(owner.getId()).settled());
    }
    @Test void missingStaleOddLotAndUninitializedFailWithoutWrites(){
        var request=req("futures-request-0002",10);
        source.unavailable=true;assertThrows(ResponseStatusException.class,()->positions.open(owner.getEmail(),request));source.unavailable=false;
        source.stale=true;assertThrows(ResponseStatusException.class,()->positions.open(owner.getEmail(),request));source.stale=false;
        assertThrows(ResponseStatusException.class,()->positions.open(owner.getEmail(),req("futures-request-0003",11)));
        assertThrows(ResponseStatusException.class,()->positions.open(other.getEmail(),request));
        assertEquals(0,count(owner.getId()));assertEquals(0,count(other.getId()));
        assertEquals(money("1000.00"),settlement.summary(owner.getId()).settled());assertEquals(money("0.00"),settlement.summary(owner.getId()).reserved());
        assertFalse(settlement.summary(other.getId()).initialized());
    }
    @Test void duplicateOpeningAndCompetingCashSerialize()throws Exception{
        var request=req("futures-request-0004",10);var start=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);
        try{
            Callable<FuturesPositions.Position> open=()->{assertTrue(start.await(10,TimeUnit.SECONDS));return positions.open(owner.getEmail(),request);};
            var a=pool.submit(open);var b=pool.submit(open);start.countDown();
            assertEquals(a.get(30,TimeUnit.SECONDS),b.get(30,TimeUnit.SECONDS));assertEquals(1,count(owner.getId()));
            assertThrows(ResponseStatusException.class,()->positions.open(owner.getEmail(),req("futures-request-0005",10)));
            assertThrows(RuntimeException.class,()->new TransactionTemplate(transactions).executeWithoutResult(s->{
                var u=users.findByIdForUpdate(owner.getId()).orElseThrow();accounting.reserve(u,"PAPER_BASKET","synthetic-other-product",money("400.00"),false);
            }));
            assertEquals(money("398.00"),settlement.summary(owner.getId()).settled());assertEquals(money("600.00"),settlement.summary(owner.getId()).reserved());
        }finally{start.countDown();pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
    }
    @Test void insertFailureRollsBackMarginAndFee(){
        db.execute("ALTER TABLE paper_futures_positions ADD CONSTRAINT synthetic_futures_failure CHECK(units<>10)");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->positions.open(owner.getEmail(),req("futures-request-0006",10)));}
        finally{db.execute("ALTER TABLE paper_futures_positions DROP CONSTRAINT synthetic_futures_failure");}
        assertEquals(0,count(owner.getId()));assertEquals(money("1000.00"),settlement.summary(owner.getId()).settled());assertEquals(money("0.00"),settlement.summary(owner.getId()).reserved());
        assertEquals(money("600.00"),positions.open(owner.getEmail(),req("futures-request-0006",10)).reservedMargin());
    }
}
