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
@ActiveProfiles("test") @Import(SecuredOptionExpiryServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_SECURED_EXPIRY_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class SecuredOptionExpiryServiceMySqlTests {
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
    static class CloseSource implements SecuredOptionEarlyClosure.Source{
        volatile boolean unavailable;
        volatile String calendar,execution="synthetic-close";
        public Optional<SecuredOptionEarlyClosure.Evidence> current(long uid,SecuredOptionEarlyClosure.Kind kind,String id,Instant now){
            if(unavailable)return Optional.empty();
            String key=kind==SecuredOptionEarlyClosure.Kind.COVERED_CALL?"NSE_FO|12345":"NSE_FO|12346";
            return Optional.of(new SecuredOptionEarlyClosure.Evidence(uid,id,kind,key,"contract",10,DATE,money("4.00"),money("2.00"),"fee",calendar,execution,true,NOW.minusSeconds(600),NOW.plusSeconds(600),NOW,NOW));
        }
    }
    static final Instant EXPIRY_NOW=Instant.parse("2026-12-17T12:00:00Z");
    static class ExpirySource implements SecuredOptionExpiry.Source{
        volatile boolean unavailable,assigned;
        volatile String calendar,execution="synthetic-expiry";
        public Optional<SecuredOptionExpiry.Evidence> current(long uid,SecuredOptionEarlyClosure.Kind kind,String id,Instant now){
            if(unavailable)return Optional.empty();
            String key=kind==SecuredOptionEarlyClosure.Kind.COVERED_CALL?"NSE_FO|12345":"NSE_FO|12346";
            return Optional.of(new SecuredOptionExpiry.Evidence(uid,kind,id,key,"contract",10,DATE.plusDays(10),!assigned,money("2.00"),"fee",calendar,execution,
                EXPIRY_NOW.minusSeconds(600),EXPIRY_NOW.minusSeconds(300),EXPIRY_NOW));
        }
    }
    @TestConfiguration static class Config{
        @Bean ExpirySource expirySource(){return new ExpirySource();}
        @Bean SecuredOptionExpiry expiries(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementLots lots,ExpirySource source){
            return new SecuredOptionExpiry(u,d,a,s,lots,Clock.fixed(EXPIRY_NOW,ZoneOffset.UTC),source);
        }
        @Bean CloseSource closeSource(){return new CloseSource();}
        @Bean SecuredOptionEarlyClosure closures(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementCalendar c,Clock clock,CloseSource source){
            return new SecuredOptionEarlyClosure(u,d,a,s,c,clock,source);
        }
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
    @Autowired SecuredOptionExpiry expiries;@Autowired ExpirySource expirySource;
    @Autowired SecuredOptionEarlyClosure closures;@Autowired CloseSource closeSource;
    @Autowired Source source;@Autowired javax.sql.DataSource pooledSource;@Autowired StockRepository stocks;@Autowired HoldingRepository holdings;
    @Autowired SettlementLots lots;@Autowired com.example.investsmart.service.OrderService orders;
    @Autowired CombinedFinancialService combinedFinancial;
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
        for(String table:List.of("paper_secured_option_expiries","paper_secured_option_closures","paper_covered_call_openings","paper_secured_put_openings","paper_share_collateral","holdings","settlement_lots","settlement_lot_events","settlement_accounts","settlement_journal","settlement_allocations","settlement_allocation_events","settlement_obligations","orders"))
            rows.put(table,db.queryForList("SELECT * FROM "+table+" WHERE user_id=? ORDER BY 1,2,3",uid));
        rows.put("wallet",db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,uid));return rows;
    }
    @Test @Timeout(300) void expiryRaceRollbackShareReleaseAndTerminalRestore()throws Exception{
        assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        stock=new Stock();stock.setSymbol("COVERED");stock.setInstrumentKey(KEY);stock.setExchange("NSE");stock.setCurrentPrice(money("100.00"));stock=stocks.saveAndFlush(stock);quote("100.00");
        var days=new ArrayList<ReviewedCalendar.Day>();
        for(int i=0;i<=11;i++)days.add(new ReviewedCalendar.Day(DATE.plusDays(i),true,true,"synthetic fixture only"));
        source.calendar=calendar.activate(new ReviewedCalendar("NSE","FNO","https://example.invalid/synthetic.csv","e".repeat(64),days),"TEST","Synthetic option settlement calendar");
        closeSource.calendar=source.calendar;expirySource.calendar=source.calendar;
        calendar.activate(new ReviewedCalendar("NSE","EQUITY","https://example.invalid/equity.csv","f".repeat(64),days),"TEST","Synthetic equity settlement calendar");
        var owner=user();delivered(owner,15);long uid=owner.getId();String email=owner.getEmail();
        var call=calls.open(email,req("covered-call-expiry-01"));
        source.execution="put-open";var put=puts.open(email,putReq("secured-put-expiry-01"));
        var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;var pk=SecuredOptionEarlyClosure.Kind.SECURED_PUT;
        cash(uid,"469.00","525.00","40.00");assertEquals(10L,pledged(uid));
        var original=snapshot(uid);
        expirySource.assigned=true;assertEquals(503,attempt(()->expiries.expire(email,k,call.id())));expirySource.assigned=false;
        db.execute("ALTER TABLE paper_secured_option_expiries ADD CONSTRAINT synthetic_expiry_failure CHECK(user_id<>"+uid+")");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->expiries.expire(email,k,call.id()));}
        finally{db.execute("ALTER TABLE paper_secured_option_expiries DROP CHECK synthetic_expiry_failure");}
        assertEquals(original,snapshot(uid));assertEquals(10L,pledged(uid));
        var results=race(()->expiries.expire(email,k,call.id()),()->expiries.expire(email,k,call.id()));
        var expired=results.getFirst();assertEquals(expired,results.getLast());assertEquals(1,count("paper_secured_option_expiries",uid));
        assertEquals(money("2.00"),expired.spent());assertEquals(money("23.00"),expired.released());assertEquals(money("15.00"),expired.netOptionPnl());
        cash(uid,"492.00","500.00","40.00");assertEquals(0L,pledged(uid));
        assertEquals(409,attempt(()->closures.close(email,k,call.id())));
        assertEquals(409,attempt(()->expiries.expire(email,pk,put.id())));
        expirySource.execution="put-expiry";var pe=expiries.expire(email,pk,put.id());
        assertEquals(money("2.00"),pe.spent());assertEquals(money("498.00"),pe.released());
        cash(uid,"990.00","0.00","40.00");assertEquals(2,count("paper_secured_option_expiries",uid));
        var summary=combinedFinancial.read(email,NOW.minusSeconds(1),NOW.plusSeconds(86400)).optionTerminals();
        assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.OptionTerminalStatus.VERIFIED_SELECTED_LIFECYCLES,summary.status());
        assertEquals(0,summary.buybackCount());assertEquals(2,summary.expiryCount());
        assertEquals(money("40.00"),summary.grossPremium());assertEquals(money("6.00"),summary.openingFees());
        assertEquals(money("4.00"),summary.terminalFees());assertEquals(money("0.00"),summary.buybackCost());
        assertEquals(money("30.00"),summary.netOptionPnl());
        var beforeReceiptLoss=snapshot(uid);
        var lost=db.queryForList("SELECT * FROM paper_secured_option_expiries WHERE user_id=? ORDER BY position_id",uid);
        assertEquals(2,lost.size());
        assertEquals(2,db.update("DELETE FROM paper_secured_option_expiries WHERE user_id=?",uid));
        try{
            var missingSummary=combinedFinancial.read(email,NOW.minusSeconds(1),NOW.plusSeconds(86400)).optionTerminals();
            assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.OptionTerminalStatus.INCOMPLETE_EVIDENCE,missingSummary.status());
            assertNull(missingSummary.expiryCount());assertNull(missingSummary.netOptionPnl());
        }finally{
            for(var row:lost)assertEquals(1,db.update("INSERT INTO paper_secured_option_expiries("+String.join(",",row.keySet())+") VALUES("+String.join(",",java.util.Collections.nCopies(row.size(),"?"))+")",row.values().toArray()));
        }
        assertEquals(beforeReceiptLoss,snapshot(uid));
        assertEquals(summary,combinedFinancial.read(email,NOW.minusSeconds(1),NOW.plusSeconds(86400)).optionTerminals());
        var other=user();assertEquals(404,attempt(()->expiries.expire(other.getEmail(),k,call.id())));
        // Separate account: competing reviewed terminal outcomes may never both apply.
        var competing=user();delivered(competing,15);var position=calls.open(competing.getEmail(),req("competing-terminal-01"));
        var outcomes=race(()->attempt(()->expiries.expire(competing.getEmail(),k,position.id())),
            ()->attempt(()->closures.close(competing.getEmail(),k,position.id())));
        assertEquals(List.of(200,409),outcomes.stream().sorted().toList());
        assertEquals(1,count("paper_secured_option_expiries",competing.getId())+count("paper_secured_option_closures",competing.getId()));
        assertEquals(0L,pledged(competing.getId()));
        var saved=snapshot(uid);byte[] dump=backup();assertTrue(dump.length>1000);
        expirySource.unavailable=true;
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(saved,snapshot(uid));assertEquals(expired,expiries.expire(email,k,call.id()));assertEquals(pe,expiries.expire(email,pk,put.id()));
        var sell=new com.example.investsmart.dto.OrderRequest();sell.setStockId(stock.getId());sell.setQuantity(15);orders.sellStock(email,sell);
        assertTrue(holdings.findByUserIdAndStockId(uid,stock.getId()).map(x->x.getQuantity()==0).orElse(true));
        restore(dump);assertEquals(saved,snapshot(uid));assertEquals(expired,expiries.inspect(email,k,call.id()));assertEquals(pe,expiries.inspect(email,pk,put.id()));
        cash(uid,"990.00","0.00","40.00");assertEquals(0L,pledged(uid));
        assertEquals(15,holdings.findByUserIdAndStockId(uid,stock.getId()).orElseThrow().getQuantity());
    }
}
