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
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={"spring.sql.init.mode=always","spring.sql.init.schema-locations=file:deploy/mysql-init/001-app-schema.sql,file:deploy/mysql-init/002-security-schema.sql","spring.jpa.hibernate.ddl-auto=validate","investsmart.security.initialize-schema=false","investsmart.paper.alerts.runtime-enabled=true"})
@ActiveProfiles("test") @Import(PriceAlertServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_ALERT_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class PriceAlertServiceMySqlTests {
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00.123456Z");static String databaseUrl;
    static class Time{volatile Instant value=NOW;}
    @org.springframework.boot.test.context.TestConfiguration static class Config{
        @Bean Time syntheticAlertTime(){return new Time();}
        @Bean @Primary Clock syntheticAlertClock(Time time){return new Clock(){public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return Clock.fixed(time.value,zone);}public Instant instant(){return time.value;}};}
    }
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry)throws Exception{
        SettlementJournalMySqlTests.startStable();var source=SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120));databaseUrl=source.getUrl();
        registry.add("spring.datasource.url",source::getUrl);registry.add("spring.datasource.username",source::getUsername);registry.add("spring.datasource.password",source::getPassword);
        registry.add("spring.datasource.driver-class-name",()->"com.mysql.cj.jdbc.Driver");registry.add("spring.jpa.database-platform",()->"org.hibernate.dialect.MySQLDialect");
    }
    @AfterAll static void stop()throws Exception{SettlementJournalMySqlTests.cleanup();}
    @MockitoBean com.example.investsmart.market.MarketDataService market;
    @MockitoBean com.example.investsmart.service.NseMarketSessionService sessions;
    @MockitoBean com.example.investsmart.options.OptionMarket options;
    @Autowired PriceAlerts alerts;@Autowired UserRepository users;@Autowired StockRepository stocks;@Autowired JdbcTemplate db;@Autowired Time time;@Autowired Clock clock;@Autowired javax.sql.DataSource pooledSource;
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(new BigDecimal("1000.00"));return users.saveAndFlush(u);}
    int count(String table,long id){return db.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,id);}
    byte[] backup()throws Exception{return SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),null,"exec","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysqldump","--user=journal_test","--single-transaction","--skip-lock-tables","--no-tablespaces","--set-gtid-purged=OFF",SettlementJournalMySqlTests.DATABASE).getBytes(StandardCharsets.UTF_8);}
    void restore(byte[] dump)throws Exception{SettlementJournalMySqlTests.docker(Map.of("MYSQL_PWD",SettlementJournalMySqlTests.PASSWORD),dump,"exec","--interactive","--env","MYSQL_PWD",SettlementJournalMySqlTests.NAME,"mysql","--user=journal_test",SettlementJournalMySqlTests.DATABASE);}
    @Test @Timeout(300) void concurrentClaimUniqueNotificationAndActiveTriggeredRestores()throws Exception{
        assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        var owner=user();var other=user();long uid=owner.getId();
        var stock=new Stock();stock.setSymbol("ALERTMYSQL");stock.setExchange("NSE");stock.setInstrumentKey("NSE_EQ|INE000000001");stock.setIsin("INE000000001");stock=stocks.saveAndFlush(stock);
        String key=stock.getInstrumentKey(),request="alert-mysql-request-0001";
        var initial=alerts.create(owner.getEmail(),request,stock.getId(),PriceAlertPolicy.Condition.AT_OR_ABOVE,new BigDecimal("100.05"),NOW.plusSeconds(600));
        var foreign=alerts.create(other.getEmail(),request,stock.getId(),PriceAlertPolicy.Condition.AT_OR_ABOVE,new BigDecimal("200.00"),NOW.plusSeconds(600));
        UUID id=initial.snapshot().definition().id();assertEquals(NOW,initial.snapshot().definition().createdAt());
        assertEquals(initial,alerts.inspectRequest(owner.getEmail(),request));assertEquals(foreign,alerts.inspectRequest(other.getEmail(),request));
        byte[] active=backup();time.value=NOW.plusSeconds(1);
        var quote=new PriceAlertPolicy.Observation(key,new BigDecimal("101.00"),time.value);
        var pool=Executors.newFixedThreadPool(2);var barrier=new CyclicBarrier(2);
        PriceAlerts.View triggered;
        try{
            Callable<PriceAlerts.Evaluation> claim=()->{barrier.await(10,TimeUnit.SECONDS);return alerts.evaluateOutcome(uid,id,quote);};
            var a=pool.submit(claim);var b=pool.submit(claim);
            var first=a.get(30,TimeUnit.SECONDS);var second=b.get(30,TimeUnit.SECONDS);
            triggered=first.view();assertEquals(triggered,second.view());
            assertNotEquals(first.alreadyTerminal(),second.alreadyTerminal());
        }finally{pool.shutdownNow();assertTrue(pool.awaitTermination(30,TimeUnit.SECONDS));}
        assertEquals(PriceAlertTransition.State.TRIGGERED,triggered.snapshot().state());assertEquals(1,triggered.snapshot().revision());
        var notices=alerts.notifications(owner.getEmail(),25,0);assertEquals(1,notices.size());assertEquals(new BigDecimal("101.00"),notices.getFirst().price());
        assertTrue(alerts.notifications(other.getEmail(),25,0).isEmpty());assertEquals(foreign,alerts.inspect(other.getEmail(),foreign.snapshot().definition().id()));byte[] finished=backup();
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(triggered,alerts.inspect(owner.getEmail(),id));assertEquals(triggered,alerts.evaluate(uid,id,quote));assertEquals(notices,alerts.notifications(owner.getEmail(),25,0));
        assertEquals(triggered,alerts.inspectRequest(owner.getEmail(),request));
        restore(active);assertEquals(initial,alerts.inspectRequest(owner.getEmail(),request));assertEquals(initial,alerts.inspect(owner.getEmail(),id));assertTrue(alerts.notifications(owner.getEmail(),25,0).isEmpty());
        var worker=new PriceAlertWorker(db,alerts,(stockId,instrument)->quote,clock);var batch=worker.run(10,null);assertEquals(1,batch.triggered());assertEquals(1,batch.waiting());assertEquals(notices,alerts.notifications(owner.getEmail(),25,0));
        restore(finished);assertEquals(triggered,alerts.inspectRequest(owner.getEmail(),request));assertEquals(triggered,alerts.inspect(owner.getEmail(),id));assertEquals(foreign,alerts.inspect(other.getEmail(),foreign.snapshot().definition().id()));
        assertEquals(notices,alerts.notifications(owner.getEmail(),25,0));assertEquals(1,count("paper_price_alert_history",uid));
        db.update("UPDATE paper_price_alerts SET updated_at=? WHERE id=?",java.sql.Timestamp.from(NOW.plusSeconds(2)),id.toString());
        try{
            assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->alerts.notifications(owner.getEmail(),25,0)).getStatusCode().value());
            assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->alerts.inspectRequest(owner.getEmail(),request)).getStatusCode().value());
            assertEquals(foreign,alerts.inspect(other.getEmail(),foreign.snapshot().definition().id()));
        }finally{db.update("UPDATE paper_price_alerts SET updated_at=? WHERE id=?",java.sql.Timestamp.from(NOW.plusSeconds(1)),id.toString());}
        assertEquals(notices,alerts.notifications(owner.getEmail(),25,0));
        time.value=NOW.plusSeconds(600);var expiryWorker=new PriceAlertWorker(db,alerts,(stockId,instrument)->{fail("Expired alert must not request provider data");return null;},clock);
        assertEquals(1,expiryWorker.run(10,null).expired());assertEquals(0,count("paper_price_alert_history",other.getId()));
        for(var u:List.of(owner,other)){assertEquals(0,count("settlement_accounts",u.getId()));assertEquals(0,count("settlement_journal",u.getId()));assertEquals(new BigDecimal("1000.00"),users.findById(u.getId()).orElseThrow().getVirtualBalance());}
    }
}
