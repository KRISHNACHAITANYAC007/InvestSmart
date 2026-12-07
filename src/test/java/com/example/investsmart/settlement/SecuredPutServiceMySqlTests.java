package com.example.investsmart.settlement;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import com.example.investsmart.trading.*;
import java.math.BigDecimal;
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
@ActiveProfiles("test") @Import(SecuredPutServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_SECURED_PUT_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class SecuredPutServiceMySqlTests {
    static String databaseUrl;
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00Z");
    static final LocalDate DATE=LocalDate.of(2026,12,7);
    static class Source implements SecuredPutPositions.EvidenceSource{
        volatile boolean unavailable;
        volatile String calendar;
        volatile String execution="synthetic-execution";
        public Optional<SecuredPutPositions.Evidence> current(long uid,SecuredPutPositions.Request r,Instant now){
            if(unavailable)return Optional.empty();
            var contract=new SecuredOptionCoverage.Contract(r.contractKey(),"NSE_EQ|INE123",SecuredOptionCoverage.Type.CASH_SECURED_PUT,5,100,money("50.00"),DATE.plusDays(10),true);
            return Optional.of(new SecuredPutPositions.Evidence(uid,r.requestId(),contract,r.units(),DATE,money("2.00"),money("0.05"),money("600.00"),money("3.00"),
                "synthetic-contract","synthetic-session","synthetic-collateral",execution,calendar,true,NOW,NOW.minusSeconds(600),NOW.plusSeconds(600)));
        }
    }
    @TestConfiguration static class Config{
        @Bean Source putSource(){return new Source();}
        @Bean @Primary Clock putClock(){return Clock.fixed(NOW,ZoneOffset.UTC);}
        @Bean SecuredPutPositions putPositions(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementCalendar c,Clock clock,Source source){
            return new SecuredPutPositions(u,d,a,s,c,clock,source);
        }
        @Bean FuturesPositions competingFutures(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,Clock clock){
            return new FuturesPositions(u,d,a,s,clock,(r,now)->Optional.of(new FuturesPositions.Evidence(r.contractKey(),r.side(),r.units(),5,DATE,DATE.plusDays(10),money("100.00"),money("0.05"),money("600.00"),money("2.00"),"contract","session","margin",true,NOW,NOW.minusSeconds(600),NOW.plusSeconds(600))));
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
    @Autowired UserRepository users;@Autowired JdbcTemplate db;@Autowired SettlementAccounting accounting;@Autowired SettlementStatus settlement;
    @Autowired SettlementCalendar calendar;@Autowired PlatformTransactionManager transactions;@Autowired SecuredPutPositions puts;@Autowired FuturesPositions futures;
    @Autowired Source source;@Autowired javax.sql.DataSource pooledSource;
    static BigDecimal money(String value){return new BigDecimal(value);}
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(money("1000.00"));return users.saveAndFlush(u);}
    void initialize(User u){new TransactionTemplate(transactions).executeWithoutResult(s->accounting.prepare(users.findByIdForUpdate(u.getId()).orElseThrow()));}
    int count(String table,long uid){return db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,uid);}
    private <T> List<T> race(Callable<T> one,Callable<T> two)throws Exception{
        var pool=Executors.newFixedThreadPool(2);var barrier=new CyclicBarrier(2);
        try{
            var a=pool.submit(()->{barrier.await(10,TimeUnit.SECONDS);return one.call();});
            var b=pool.submit(()->{barrier.await(10,TimeUnit.SECONDS);return two.call();});
            return List.of(a.get(30,TimeUnit.SECONDS),b.get(30,TimeUnit.SECONDS));
        }finally{pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
    }
    private int attempt(Runnable action){try{action.run();return 200;}catch(ResponseStatusException rejected){return rejected.getStatusCode().value();}}
    private byte[] backup()throws Exception{return SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),null,"exec","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysqldump","--user=journal_test","--single-transaction","--skip-lock-tables","--no-tablespaces","--set-gtid-purged=OFF",SettlementJournalMySqlTests.DATABASE).getBytes(StandardCharsets.UTF_8);}
    private void restore(byte[] dump)throws Exception{SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),dump,"exec","--interactive","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysql","--user=journal_test",SettlementJournalMySqlTests.DATABASE);}
    SecuredPutPositions.Request req(String id){return new SecuredPutPositions.Request(id,"NSE_FO|12345",10);}
    void cash(long uid,String settled,String reserved,String restricted){
        var b=settlement.summary(uid);
        assertEquals(money(settled),b.settled());assertEquals(money(reserved),b.reserved());assertEquals(money(restricted),b.restricted());
        assertEquals(money(settled),db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,uid));
    }
    Map<String,Object> snapshot(long uid){
        var rows=new LinkedHashMap<String,Object>();
        for(String table:List.of("paper_secured_put_openings","settlement_accounts","settlement_journal","settlement_allocations","settlement_allocation_events","settlement_obligations"))
            rows.put(table,db.queryForList("SELECT * FROM "+table+" WHERE user_id=? ORDER BY 1,2,3",uid));
        rows.put("wallet",db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,uid));return rows;
    }
    @Test @Timeout(300) void sharedCashCompetitionReplayRollbackAndOpenRestore()throws Exception{
        assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        source.calendar=calendar.activate(new ReviewedCalendar("NSE","FNO","https://example.invalid/synthetic.csv","e".repeat(64),
            List.of(new ReviewedCalendar.Day(DATE,true,true,"synthetic"),new ReviewedCalendar.Day(DATE.plusDays(1),true,true,"synthetic"))),"TEST","Synthetic put settlement calendar");
        var competitor=user();initialize(competitor);long cid=competitor.getId();
        var results=race(()->attempt(()->puts.open(competitor.getEmail(),req("secured-put-compete-01"))),
            ()->attempt(()->futures.open(competitor.getEmail(),new FuturesPositions.Request("futures-put-compete-01","NSE_FO|54321",FuturesMarkPolicy.Side.LONG,10))));
        assertEquals(List.of(200,400),results.stream().sorted().toList());
        assertEquals(1,count("paper_secured_put_openings",cid)+count("paper_futures_positions",cid));
        if(results.getFirst()==200)cash(cid,"397.00","600.00","20.00");else cash(cid,"398.00","600.00","0.00");
        var owner=user();initialize(owner);long uid=owner.getId();String email=owner.getEmail();var request=req("secured-put-mysql-0001");
        var initial=snapshot(uid);
        db.execute("ALTER TABLE paper_secured_put_openings ADD CONSTRAINT synthetic_put_failure CHECK(user_id<>"+uid+")");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->puts.open(email,request));}
        finally{db.execute("ALTER TABLE paper_secured_put_openings DROP CHECK synthetic_put_failure");}
        assertEquals(initial,snapshot(uid));cash(uid,"1000.00","0.00","0.00");
        var opened=race(()->puts.open(email,request),()->puts.open(email,request));var p=opened.getFirst();
        assertEquals(p,opened.getLast());assertEquals(1,count("paper_secured_put_openings",uid));cash(uid,"397.00","600.00","20.00");
        assertEquals(409,attempt(()->puts.open(email,req("secured-put-duplicate-01"))));
        source.execution="different-execution";assertEquals(400,attempt(()->puts.open(email,req("secured-put-insufficient-01"))));
        assertEquals(404,attempt(()->puts.inspect(competitor.getEmail(),p.id())));
        var saved=snapshot(uid);byte[] dump=backup();assertTrue(dump.length>1000);
        source.unavailable=true;
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(saved,snapshot(uid));assertEquals(p,puts.inspect(email,p.id()));assertEquals(p,puts.open(email,request));
        // Deliberately mutate only this disposable fixture, then restore the actual dump.
        new TransactionTemplate(transactions).executeWithoutResult(s->accounting.credit(users.findByIdForUpdate(uid).orElseThrow(),"synthetic-after-backup",money("10.00")));
        cash(uid,"407.00","600.00","20.00");restore(dump);
        assertEquals(saved,snapshot(uid));assertEquals(p,puts.open(email,request));cash(uid,"397.00","600.00","20.00");
        assertEquals(saved,snapshot(uid));assertEquals(404,attempt(()->puts.inspect(competitor.getEmail(),p.id())));
    }
}
