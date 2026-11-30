package com.example.investsmart.settlement;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import com.example.investsmart.trading.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.sql.init.mode=always","spring.sql.init.schema-locations=file:deploy/mysql-init/001-app-schema.sql,file:deploy/mysql-init/002-security-schema.sql","spring.jpa.hibernate.ddl-auto=validate","investsmart.security.initialize-schema=false"})
@ActiveProfiles("test") @Import(AfterMarketServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_AMO_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class AfterMarketServiceMySqlTests {
    static final Instant NOW=Instant.parse("2026-11-29T05:00:00Z");
    static volatile org.springframework.jdbc.datasource.DriverManagerDataSource currentSource;
    static class Time extends Clock {
        volatile Instant at=NOW;
        public ZoneId getZone(){return ZoneOffset.UTC;}
        public Clock withZone(ZoneId zone){return Clock.fixed(at,zone);}
        public Instant instant(){return at;}
    }
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry)throws Exception{
        SettlementJournalMySqlTests.start();var source=SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120));currentSource=source;
        registry.add("spring.datasource.url",source::getUrl);registry.add("spring.datasource.username",source::getUsername);
        registry.add("spring.datasource.password",source::getPassword);registry.add("spring.datasource.driver-class-name",()->"com.mysql.cj.jdbc.Driver");
        registry.add("spring.jpa.database-platform",()->"org.hibernate.dialect.MySQLDialect");
    }
    @AfterAll static void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    @org.springframework.boot.test.context.TestConfiguration static class Config {
        @Bean @Primary Time amoTime(){return new Time();}
        @Bean javax.sql.DataSource dataSource(){return new org.springframework.jdbc.datasource.AbstractDataSource(){
            public java.sql.Connection getConnection()throws java.sql.SQLException{return currentSource.getConnection();}
            public java.sql.Connection getConnection(String user,String password)throws java.sql.SQLException{return currentSource.getConnection(user,password);}
        };}
        @Bean AfterMarketOrders orders(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting accounting,PaperPolicy policy,Time time){
            return new AfterMarketOrders(users,stocks,db,accounting,policy,time,exchange->Optional.of(new AfterMarketOrders.Session(exchange,"synthetic-v1",new AfterMarketDispatchPolicy.Window(NOW.plusSeconds(86400),NOW.plusSeconds(100000)))));
        }
    }
    @MockitoBean com.example.investsmart.market.MarketDataService market;
    @MockitoBean com.example.investsmart.service.NseMarketSessionService sessions;
    @MockitoBean com.example.investsmart.options.OptionMarket options;
    @Autowired AfterMarketOrders service;@Autowired UserRepository users;@Autowired StockRepository stocks;@Autowired JdbcTemplate db;
    @Autowired Time time;
    BigDecimal cash(long id){return db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,id);}
    @Test @Timeout(240) void retriesAndCancellationRemainIdempotentAfterRestartAndRestore()throws Exception{
        var user=new User();user.setEmail(UUID.randomUUID()+"@example.invalid");user.setRole("USER");user.setEmailVerified(true);user.setVirtualBalance(new BigDecimal("10000"));user=users.saveAndFlush(user);
        var stock=new Stock();stock.setSymbol(UUID.randomUUID().toString());stock.setInstrumentKey("NSE_EQ|"+UUID.randomUUID());stock.setExchange("NSE");stock=stocks.saveAndFlush(stock);
        String email=user.getEmail();long id=user.getId();
        var input=new AfterMarketSubmission(UUID.randomUUID().toString(),stock.getId(),stock.getInstrumentKey(),10,new BigDecimal("100"));
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        AfterMarketOrders.View original;
        try{
            var gate=new java.util.concurrent.CyclicBarrier(2);java.util.concurrent.Callable<AfterMarketOrders.View> call=()->{gate.await(10,java.util.concurrent.TimeUnit.SECONDS);return service.submit(email,input);};
            var a=pool.submit(call);var b=pool.submit(call);original=a.get(30,java.util.concurrent.TimeUnit.SECONDS);assertEquals(original,b.get(30,java.util.concurrent.TimeUnit.SECONDS));
        }finally{pool.shutdownNow();}
        assertEquals(new BigDecimal("8999.70"),cash(id));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_amo_queue WHERE user_id=?",Integer.class,id));
        byte[] dump=SettlementJournalMySqlTests.docker(Map.of(),null,"exec",SettlementJournalMySqlTests.NAME,"sh","-c","MYSQL_PWD=\"$MYSQL_PASSWORD\" exec mysqldump --user=journal_test --single-transaction --skip-comments --no-tablespaces "+SettlementJournalMySqlTests.DATABASE).getBytes(StandardCharsets.UTF_8);
        assertTrue(dump.length>1000);
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);currentSource=SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120));
        assertEquals(original,service.submit(email,input));
        var cancelled=service.cancel(email,original.id());assertEquals("CANCELLED",cancelled.status());assertEquals(new BigDecimal("10000.00"),cash(id));
        assertEquals(cancelled,service.cancel(email,original.id()));
        SettlementJournalMySqlTests.docker(Map.of(),dump,"exec","--interactive",SettlementJournalMySqlTests.NAME,"sh","-c","MYSQL_PWD=\"$MYSQL_PASSWORD\" exec mysql --user=journal_test "+SettlementJournalMySqlTests.DATABASE);
        assertEquals(new BigDecimal("8999.70"),cash(id));assertEquals(original,service.submit(email,input));
        assertEquals(cancelled,service.cancel(email,original.id()));assertEquals(cancelled,service.cancel(email,original.id()));
        assertEquals(new BigDecimal("10000.00"),cash(id));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RESERVE'",Integer.class,id));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,id));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id=?",Integer.class,id));
        var expiryInput=new AfterMarketSubmission(UUID.randomUUID().toString(),stock.getId(),stock.getInstrumentKey(),1,new BigDecimal("100"));
        var expiring=service.submit(email,expiryInput);time.at=NOW.plusSeconds(100000).minusNanos(1);
        assertEquals(expiring,service.expire(id,expiring.id()));time.at=NOW.plusSeconds(100000);
        var racers=java.util.concurrent.Executors.newFixedThreadPool(2);var gate=new java.util.concurrent.CyclicBarrier(2);
        try{
            var cancel=racers.submit(()->{gate.await(10,java.util.concurrent.TimeUnit.SECONDS);return service.cancel(email,expiring.id());});
            var expire=racers.submit(()->{gate.await(10,java.util.concurrent.TimeUnit.SECONDS);return service.expire(id,expiring.id());});
            var terminal=cancel.get(30,java.util.concurrent.TimeUnit.SECONDS);assertEquals(terminal,expire.get(30,java.util.concurrent.TimeUnit.SECONDS));
            assertTrue(List.of("CANCELLED","EXPIRED").contains(terminal.status()));assertEquals(terminal,service.expire(id,expiring.id()));
        }finally{racers.shutdownNow();}
        assertEquals(new BigDecimal("10000.00"),cash(id));
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RESERVE'",Integer.class,id));
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,id));
    }
}
