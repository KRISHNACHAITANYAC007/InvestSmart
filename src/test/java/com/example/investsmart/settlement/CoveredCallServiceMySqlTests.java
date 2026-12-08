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
@ActiveProfiles("test") @Import(CoveredCallServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_COVERED_CALL_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class CoveredCallServiceMySqlTests {
    static String databaseUrl;
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00Z");
    static final LocalDate DATE=LocalDate.of(2026,12,7);
    static final String KEY="NSE_EQ|INE123456789";
    static class Source implements CoveredCallPositions.EvidenceSource{
        volatile boolean unavailable;
        volatile String calendar;
        volatile String execution="synthetic-execution";
        public Optional<CoveredCallPositions.Evidence> current(long uid,CoveredCallPositions.Request r,Instant now){
            if(unavailable)return Optional.empty();
            return Optional.of(new CoveredCallPositions.Evidence(uid,r.requestId(),new SecuredOptionCoverage.Contract(r.contractKey(),KEY,SecuredOptionCoverage.Type.COVERED_CALL,5,100,money("50.00"),DATE.plusDays(10),true),
                r.units(),DATE,money("2.00"),money("0.05"),r.units(),money("25.00"),money("3.00"),"contract","session","collateral",execution,calendar,true,NOW,NOW.minusSeconds(600),NOW.plusSeconds(600)));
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
                new SecuredOptionCoverage.Contract(r.contractKey(),KEY,SecuredOptionCoverage.Type.CASH_SECURED_PUT,5,100,money("50.00"),DATE.plusDays(10),true),
                r.units(),DATE,money("2.00"),money("0.05"),money("500.00"),money("3.00"),"contract","session","collateral",source.execution,source.calendar,true,NOW,NOW.minusSeconds(600),NOW.plusSeconds(600))));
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
    @Autowired SettlementCalendar calendar;@Autowired PlatformTransactionManager transactions;@Autowired CoveredCallPositions calls;@Autowired SecuredPutPositions puts;
    @Autowired Source source;@Autowired javax.sql.DataSource pooledSource;@Autowired StockRepository stocks;@Autowired HoldingRepository holdings;
    @Autowired SettlementLots lots;@Autowired com.example.investsmart.service.OrderService orders;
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
    Stock stock;
    void quote(String price){
        org.mockito.Mockito.when(market.getQuote(org.mockito.ArgumentMatchers.any(com.example.investsmart.market.MarketInstrument.class)))
            .thenAnswer(c->new com.example.investsmart.market.MarketQuote(stock.getSymbol(),money(price),null,NOW.atZone(SettlementCalendar.INDIA).toLocalDateTime())
                .withInstrument(new com.example.investsmart.market.MarketInstrument(stock.getInstrumentKey(),stock.getSymbol(),"Synthetic","NSE")));
    }
    void delivered(User u,int count){
        // Synthetic paper acquisition, recorded in the normal delivered-lot ledger, with an exact aggregate projection.
        new TransactionTemplate(transactions).executeWithoutResult(s->{
            var locked=users.findByIdForUpdate(u.getId()).orElseThrow();accounting.prepare(locked);
            accounting.deliver(locked,"synthetic-delivery-"+u.getId(),stock.getId(),count,money("100.00").multiply(BigDecimal.valueOf(count)));
            var h=new Holding();h.setUser(locked);h.setStock(stock);h.setQuantity(count);holdings.saveAndFlush(h);
        });
    }
    long pledged(long uid){return new TransactionTemplate(transactions).execute(s->lots.protectedUnits(uid,stock.getId()));}
    CoveredCallPositions.Request req(String id){return new CoveredCallPositions.Request(id,"NSE_FO|12345",10);}
    SecuredPutPositions.Request putReq(String id){return new SecuredPutPositions.Request(id,"NSE_FO|12346",10);}
    void cash(long uid,String settled,String reserved,String restricted){
        var b=settlement.summary(uid);
        assertEquals(money(settled),b.settled());assertEquals(money(reserved),b.reserved());assertEquals(money(restricted),b.restricted());
        assertEquals(money(settled),db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,uid));
    }
    Map<String,Object> snapshot(long uid){
        var rows=new LinkedHashMap<String,Object>();
        for(String table:List.of("paper_covered_call_openings","paper_secured_put_openings","paper_share_collateral","holdings","settlement_lots","settlement_lot_events","settlement_accounts","settlement_journal","settlement_allocations","settlement_allocation_events","settlement_obligations","orders"))
            rows.put(table,db.queryForList("SELECT * FROM "+table+" WHERE user_id=? ORDER BY 1,2,3",uid));
        rows.put("wallet",db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,uid));return rows;
    }
    @Test @Timeout(300) void crossOptionIdentityRaceSaleProtectionRollbackAndRestore()throws Exception{
        assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        stock=new Stock();stock.setSymbol("COVERED");stock.setInstrumentKey(KEY);stock.setExchange("NSE");stock.setCurrentPrice(money("100.00"));stock=stocks.saveAndFlush(stock);quote("100.00");
        source.calendar=calendar.activate(new ReviewedCalendar("NSE","FNO","https://example.invalid/synthetic.csv","e".repeat(64),
            List.of(new ReviewedCalendar.Day(DATE,true,true,"synthetic"),new ReviewedCalendar.Day(DATE.plusDays(1),true,true,"synthetic"))),"TEST","Synthetic option settlement calendar");
        calendar.activate(new ReviewedCalendar("NSE","EQUITY","https://example.invalid/equity.csv","f".repeat(64),
            List.of(new ReviewedCalendar.Day(DATE,true,true,"synthetic"),new ReviewedCalendar.Day(DATE.plusDays(1),true,true,"synthetic"))),"TEST","Synthetic equity settlement calendar");
        var competitor=user();delivered(competitor,15);long cid=competitor.getId();
        var results=race(()->attempt(()->calls.open(competitor.getEmail(),req("covered-call-race-01"))),
            ()->attempt(()->puts.open(competitor.getEmail(),putReq("secured-put-race-01"))));
        assertEquals(List.of(200,409),results.stream().sorted().toList());
        assertEquals(1,count("paper_covered_call_openings",cid)+count("paper_secured_put_openings",cid));
        if(results.getFirst()==200){cash(cid,"972.00","25.00","20.00");assertEquals(10L,pledged(cid));}
        else{cash(cid,"497.00","500.00","20.00");assertEquals(0L,pledged(cid));}
        var owner=user();delivered(owner,15);long uid=owner.getId();String email=owner.getEmail();var request=req("covered-call-mysql-01");
        var initial=snapshot(uid);
        // The raw catalog row must agree with the reviewed physical contract before pledging shares.
        assertEquals(1,db.update("UPDATE stocks SET isin=? WHERE id=?","INE000000090",stock.getId()));
        try{assertEquals(503,attempt(()->calls.open(email,request)));assertEquals(initial,snapshot(uid));}
        finally{assertEquals(1,db.update("UPDATE stocks SET isin=? WHERE id=?",KEY.substring(7),stock.getId()));}
        db.execute("ALTER TABLE paper_covered_call_openings ADD CONSTRAINT synthetic_call_failure CHECK(user_id<>"+uid+")");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->calls.open(email,request));}
        finally{db.execute("ALTER TABLE paper_covered_call_openings DROP CHECK synthetic_call_failure");}
        assertEquals(initial,snapshot(uid));cash(uid,"1000.00","0.00","0.00");assertEquals(0L,pledged(uid));
        var opened=race(()->calls.open(email,request),()->calls.open(email,request));var p=opened.getFirst();
        assertEquals(p,opened.getLast());assertEquals(1,count("paper_covered_call_openings",uid));cash(uid,"972.00","25.00","20.00");assertEquals(10L,pledged(uid));
        assertEquals(409,attempt(()->puts.open(email,putReq("secured-put-conflict"))));
        source.execution="different-execution";assertEquals(400,attempt(()->calls.open(email,req("covered-call-excess-01"))));
        assertEquals(404,attempt(()->calls.inspect(competitor.getEmail(),p.id())));
        var sell=new com.example.investsmart.dto.OrderRequest();sell.setStockId(stock.getId());sell.setQuantity(6);
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->orders.sellStock(email,sell));
        var saved=snapshot(uid);byte[] dump=backup();assertTrue(dump.length>1000);
        source.unavailable=true;
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(saved,snapshot(uid));assertEquals(p,calls.inspect(email,p.id()));assertEquals(p,calls.open(email,request));
        sell.setQuantity(5);orders.sellStock(email,sell);
        assertEquals(10,holdings.findByUserIdAndStockId(uid,stock.getId()).orElseThrow().getQuantity());
        assertEquals(10L,pledged(uid));restore(dump);
        assertEquals(saved,snapshot(uid));assertEquals(p,calls.open(email,request));cash(uid,"972.00","25.00","20.00");assertEquals(10L,pledged(uid));
        assertEquals(15,holdings.findByUserIdAndStockId(uid,stock.getId()).orElseThrow().getQuantity());
    }
}
