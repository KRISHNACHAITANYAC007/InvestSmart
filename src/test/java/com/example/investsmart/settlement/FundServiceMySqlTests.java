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
@ActiveProfiles("test") @Import(FundServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_FUND_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class FundServiceMySqlTests {
    static String databaseUrl;
    static final LocalDate NAV=LocalDate.of(2026,12,7),SETTLED=NAV.plusDays(2);
    static final Instant NOW=Instant.parse("2026-12-09T05:00:00Z");
    static BigDecimal n(String value){return new BigDecimal(value);}
    static class Source implements FundExecutions.Source{
        final Map<String,FundExecutions.Reviewed> reviews=new ConcurrentHashMap<>();
        public Optional<FundExecutions.Reviewed> current(long owner,FundExecutions.Request r,Instant now){
            return Optional.ofNullable(reviews.get(r.requestId()));
        }
    }
    @TestConfiguration static class Config{
        @Bean Source fundSource(){return new Source();}
        @Bean @Primary Clock fundClock(){return Clock.fixed(NOW,ZoneOffset.UTC);}
        @Bean FundExecutions funds(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock c,Source source){
            return new FundExecutions(users,db,a,s,c,source);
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
    @Autowired FundExecutions funds;@Autowired Source source;@Autowired javax.sql.DataSource pooledSource;
    User user(String role){
        var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole(role);u.setEmailVerified(true);u.setVirtualBalance(n("1000.00"));return users.saveAndFlush(u);
    }
    void initialize(User u){new TransactionTemplate(transactions).executeWithoutResult(t->accounting.prepare(users.findByIdForUpdate(u.getId()).orElseThrow()));}
    FundExecutions.Request review(User u,String id,FundExecutionPolicy.Action action,String amount,String units,String gross,String fee){
        var req=new FundExecutions.Request(id,"synthetic-1",action,n(amount));
        var e=new FundExecutionPolicy.Evidence(action,req.scheme(),new FundPurchasePolicy.Nav(req.scheme(),NAV,n("12.345678"),3),
            true,"nav","terms","execution",n(units),RoundingMode.HALF_UP,n(gross),n(fee),SETTLED,NOW.minusSeconds(86400),NOW,true);
        source.reviews.put(id,new FundExecutions.Reviewed(u.getId(),req,"posted-"+id,NAV,SETTLED,e));return req;
    }
    FundExecutions.Request buy(User u,String id){return review(u,id,FundExecutionPolicy.Action.PURCHASE,"100.00","8.019","99.00","1.00");}
    FundExecutions.Request sell(User u,String id){return review(u,id,FundExecutionPolicy.Action.REDEMPTION,"5.000","5.000","61.73","0.73");}
    void cash(User u,String v){assertEquals(n(v),settlement.summary(u.getId()).settled());assertEquals(n(v),db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,u.getId()));}
    void units(User u,String v){assertEquals(n(v),funds.holding(u.getEmail(),"synthetic-1"));}
    int count(User u){return db.queryForObject("SELECT COUNT(*) FROM paper_fund_executions WHERE user_id=?",Integer.class,u.getId());}
    Map<String,Object> snapshot(User u){
        var rows=new LinkedHashMap<String,Object>();
        for(String t:List.of("paper_fund_executions","settlement_accounts","settlement_journal","settlement_allocations","settlement_allocation_events"))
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
    @Test @Timeout(300) void settledFundLifecycleConcurrencyRollbackRestoreAndAdminDeletion()throws Exception{
        assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        var owner=user("USER");initialize(owner);var other=user("USER");initialize(other);
        var competing=user("USER");initialize(competing);
        var req=buy(competing,"fund-mysql-compete-01");
        // Shared user lock also protects a competing reservation by another product.
        var results=race(()->attempt(()->funds.apply(competing.getEmail(),req)),()->attempt(()->new TransactionTemplate(transactions).executeWithoutResult(tx->{
            var u=users.findByIdForUpdate(competing.getId()).orElseThrow();
            if(settlement.summary(u.getId()).settled().compareTo(n("950.00"))<0)throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST);
            accounting.reserve(u,"PAPER_BASKET","fund-mysql-competing-cash",n("950.00"),false);
        })));
        assertEquals(List.of(200,400),results.stream().sorted().toList());
        assertTrue(settlement.summary(competing.getId()).settled().signum()>=0);
        var purchase=buy(owner,"fund-mysql-purchase-01");
        var before=snapshot(owner);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{funds.apply(owner.getEmail(),purchase);tx.setRollbackOnly();});
        assertEquals(before,snapshot(owner));
        var duplicate=race(()->funds.apply(owner.getEmail(),purchase),()->funds.apply(owner.getEmail(),purchase));
        assertEquals(duplicate.getFirst(),duplicate.getLast());assertEquals(1,count(owner));cash(owner,"900.00");units(owner,"8.019000");
        assertEquals(404,attempt(()->funds.inspect(other.getEmail(),duplicate.getFirst().id())));
        var retainedPurchase=buy(other,"fund-mysql-retained-01");funds.apply(other.getEmail(),retainedPurchase);
        var retained=snapshot(other);
        var first=sell(owner,"fund-mysql-redemption-01");var second=sell(owner,"fund-mysql-redemption-02");
        var outcomes=race(()->attempt(()->funds.apply(owner.getEmail(),first)),()->attempt(()->funds.apply(owner.getEmail(),second)));
        assertEquals(List.of(200,503),outcomes.stream().sorted().toList());
        var winner=outcomes.getFirst()==200?first:second;
        var posted=funds.apply(owner.getEmail(),winner);
        cash(owner,"961.00");units(owner,"3.019000");assertEquals(2,count(owner));
        assertEquals(retained,snapshot(other));
        var saved=snapshot(owner);byte[] dump=backup();assertTrue(dump.length>1000);
        source.reviews.clear();
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(saved,snapshot(owner));assertEquals(posted,funds.apply(owner.getEmail(),winner));
        db.update("DELETE FROM paper_fund_executions WHERE user_id=?",owner.getId());restore(dump);
        assertEquals(saved,snapshot(owner));assertEquals(retained,snapshot(other));units(owner,"3.019000");cash(owner,"961.00");
        assertEquals(posted,funds.apply(owner.getEmail(),winner));
        var actor=user("ADMIN");String session=UUID.randomUUID().toString();
        Instant current=Instant.now();var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var deletion=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+owner.getId());deletion.setAttribute("sessionId",session);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            assertTrue(admin.deleteUser(actor.getEmail(),owner.getId(),owner.getEmail(),"synthetic fund rollback",deletion)>0);
            assertEquals(0,count(owner));tx.setRollbackOnly();
        });
        assertTrue(users.existsById(owner.getId()));assertEquals(saved,snapshot(owner));assertEquals(retained,snapshot(other));
        assertTrue(admin.deleteUser(actor.getEmail(),owner.getId(),owner.getEmail(),"synthetic fund deletion",deletion)>0);
        assertFalse(users.existsById(owner.getId()));assertEquals(0,count(owner));assertEquals(retained,snapshot(other));
    }
}
