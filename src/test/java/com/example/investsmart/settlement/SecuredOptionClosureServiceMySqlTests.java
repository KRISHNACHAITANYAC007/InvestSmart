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
@ActiveProfiles("test") @Import(SecuredOptionClosureServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_SECURED_CLOSE_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class SecuredOptionClosureServiceMySqlTests {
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
    static class IntegratedFutureSource extends FuturesServiceMySqlTests.Source {
        volatile boolean closureUnavailable;
        volatile String calendar;
        Optional<FuturesEarlyClosure.Evidence> closing(String id,Instant now){
            if(closureUnavailable)return Optional.empty();
            return Optional.of(new FuturesEarlyClosure.Evidence(id,"NSE_FO|12347","synthetic-contract",
                FuturesMarkPolicy.Side.SHORT,10,DATE,money("90.00"),money("3.00"),calendar,
                "integrated-future-close",true,NOW.minusSeconds(600),NOW.plusSeconds(600),NOW,NOW));
        }
    }
    @TestConfiguration static class Config{
        @Bean IntegratedFutureSource integratedFutureSource(){return new IntegratedFutureSource();}
        @Bean FuturesPositions integratedFutures(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,Clock clock,IntegratedFutureSource source){
            return new FuturesPositions(u,d,a,s,clock,source);
        }
        @Bean FuturesEarlyClosure integratedFutureClosure(UserRepository u,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,Clock clock,IntegratedFutureSource source){
            return new FuturesEarlyClosure(u,d,a,s,clock,source::closing,source::review);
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
    @Autowired SecuredOptionEarlyClosure closures;@Autowired CloseSource closeSource;
    @Autowired FuturesPositions integratedFutures;@Autowired FuturesEarlyClosure integratedFutureClosure;
    @Autowired IntegratedFutureSource integratedFutureSource;@Autowired CombinedFinancialService combinedFinancial;
    @Autowired Source source;@Autowired javax.sql.DataSource pooledSource;@Autowired StockRepository stocks;@Autowired HoldingRepository holdings;
    @Autowired SettlementLots lots;@Autowired com.example.investsmart.service.OrderService orders;
    @Autowired com.example.investsmart.security.AdminService admin;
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
        for(String table:List.of("paper_futures_positions","paper_futures_marks","paper_futures_closures","paper_futures_decisions","paper_secured_option_closures","paper_covered_call_openings","paper_secured_put_openings","paper_share_collateral","holdings","settlement_lots","settlement_lot_events","settlement_accounts","settlement_journal","settlement_allocations","settlement_allocation_events","settlement_obligations","orders"))
            rows.put(table,db.queryForList("SELECT * FROM "+table+" WHERE user_id=? ORDER BY 1,2,3",uid));
        rows.put("wallet",db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,uid));return rows;
    }
    @Test @Timeout(300) void closureRaceRollbackShareReleaseAndTerminalRestore()throws Exception{
        assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        stock=new Stock();stock.setSymbol("COVERED");stock.setInstrumentKey(KEY);stock.setExchange("NSE");stock.setCurrentPrice(money("100.00"));stock=stocks.saveAndFlush(stock);quote("100.00");
        source.calendar=calendar.activate(new ReviewedCalendar("NSE","FNO","https://example.invalid/synthetic.csv","e".repeat(64),
            List.of(new ReviewedCalendar.Day(DATE,true,true,"synthetic"),new ReviewedCalendar.Day(DATE.plusDays(1),true,true,"synthetic"))),"TEST","Synthetic option settlement calendar");
        closeSource.calendar=source.calendar;
        calendar.activate(new ReviewedCalendar("NSE","EQUITY","https://example.invalid/equity.csv","f".repeat(64),
            List.of(new ReviewedCalendar.Day(DATE,true,true,"synthetic"),new ReviewedCalendar.Day(DATE.plusDays(1),true,true,"synthetic"))),"TEST","Synthetic equity settlement calendar");
        var owner=user();delivered(owner,15);long uid=owner.getId();String email=owner.getEmail();
        var call=calls.open(email,req("covered-call-close-01"));
        source.execution="put-open";var put=puts.open(email,putReq("secured-put-close-01"));
        var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;var pk=SecuredOptionEarlyClosure.Kind.SECURED_PUT;
        cash(uid,"469.00","525.00","40.00");assertEquals(10L,pledged(uid));
        var original=snapshot(uid);
        db.execute("ALTER TABLE paper_secured_option_closures ADD CONSTRAINT synthetic_close_failure CHECK(user_id<>"+uid+")");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->closures.close(email,k,call.id()));}
        finally{db.execute("ALTER TABLE paper_secured_option_closures DROP CHECK synthetic_close_failure");}
        assertEquals(original,snapshot(uid));assertEquals(10L,pledged(uid));
        var results=race(()->closures.close(email,k,call.id()),()->closures.close(email,k,call.id()));
        var closed=results.getFirst();assertEquals(closed,results.getLast());assertEquals(1,count("paper_secured_option_closures",uid));
        assertEquals(money("25.00"),closed.spent());assertEquals(money("17.00"),closed.additionalPaid());assertEquals(money("-25.00"),closed.netOptionPnl());
        cash(uid,"452.00","500.00","40.00");assertEquals(0L,pledged(uid));assertEquals(15,holdings.findByUserIdAndStockId(uid,stock.getId()).orElseThrow().getQuantity());
        assertEquals(409,attempt(()->closures.close(email,pk,put.id())));
        closeSource.execution="put-close";var pc=closures.close(email,pk,put.id());
        assertEquals(money("42.00"),pc.spent());assertEquals(money("458.00"),pc.released());
        cash(uid,"910.00","0.00","40.00");assertEquals(2,count("paper_secured_option_closures",uid));
        var other=user();assertEquals(404,attempt(()->closures.close(other.getEmail(),k,call.id())));
        var saved=snapshot(uid);byte[] dump=backup();assertTrue(dump.length>1000);
        closeSource.unavailable=true;
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(saved,snapshot(uid));assertEquals(closed,closures.close(email,k,call.id()));assertEquals(pc,closures.close(email,pk,put.id()));
        var sell=new com.example.investsmart.dto.OrderRequest();sell.setStockId(stock.getId());sell.setQuantity(15);orders.sellStock(email,sell);
        assertTrue(holdings.findByUserIdAndStockId(uid,stock.getId()).map(x->x.getQuantity()==0).orElse(true));
        restore(dump);assertEquals(saved,snapshot(uid));assertEquals(closed,closures.inspect(email,k,call.id()));assertEquals(pc,closures.inspect(email,pk,put.id()));
        cash(uid,"910.00","0.00","40.00");assertEquals(0L,pledged(uid));
        assertEquals(15,holdings.findByUserIdAndStockId(uid,stock.getId()).orElseThrow().getQuantity());

        // Three independently funded products share one real MySQL account.
        var retained=snapshot(uid);
        var mixed=user();mixed.setVirtualBalance(money("2000.00"));mixed=users.saveAndFlush(mixed);
        delivered(mixed,15);long mid=mixed.getId();String me=mixed.getEmail();
        integratedFutureSource.calendar=source.calendar;
        source.execution="integrated-call-open";
        var mc=calls.open(me,req("integrated-call-open-01"));
        source.execution="integrated-put-open";
        var mp=puts.open(me,putReq("integrated-put-open-01"));
        var fr=new FuturesPositions.Request("integrated-futures-open-01","NSE_FO|12347",FuturesMarkPolicy.Side.LONG,10);
        var mf=integratedFutures.open(me,fr);
        cash(mid,"867.00","1125.00","40.00");assertEquals(10L,pledged(mid));
        var retainedActive=user();delivered(retainedActive,15);long aid=retainedActive.getId();
        source.execution="retained-mixed-put-open";
        var activePut=puts.open(retainedActive.getEmail(),putReq("retained-mixed-put-01"));
        cash(aid,"497.00","500.00","20.00");var activeBefore=snapshot(aid);
        var beforeMixed=snapshot(mid);
        var blockedSale=new com.example.investsmart.dto.OrderRequest();blockedSale.setStockId(stock.getId());blockedSale.setQuantity(6);
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->orders.sellStock(me,blockedSale));
        assertEquals(beforeMixed,snapshot(mid));assertEquals(10L,pledged(mid));
        var actor=user();actor.setRole("ADMIN");actor=users.saveAndFlush(actor);
        String actorEmail=actor.getEmail(),session=UUID.randomUUID().toString();Instant current=Instant.now();var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var deletion=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+mid);deletion.setAttribute("sessionId",session);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            assertTrue(admin.deleteUser(actorEmail,mid,me,"synthetic mixed derivative rollback",deletion)>0);
            for(String table:List.of("paper_futures_positions","paper_covered_call_openings","paper_secured_put_openings","paper_share_collateral","settlement_allocations","settlement_journal"))assertEquals(0,count(table,mid));
            tx.setRollbackOnly();
        });
        assertTrue(users.existsById(mid));assertEquals(beforeMixed,snapshot(mid));assertEquals(activeBefore,snapshot(aid));
        integratedFutureSource.closureUnavailable=true;
        assertEquals(503,attempt(()->integratedFutureClosure.close(me,mf.id())));
        assertEquals(beforeMixed,snapshot(mid));
        integratedFutureSource.closureUnavailable=false;closeSource.unavailable=false;
        closeSource.execution="integrated-call-close";
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            integratedFutureClosure.close(me,mf.id());closures.close(me,k,mc.id());
            cash(mid,"1347.00","500.00","40.00");assertEquals(0L,pledged(mid));
            tx.setRollbackOnly();
        });
        assertEquals(beforeMixed,snapshot(mid));assertEquals(10L,pledged(mid));
        assertEquals(List.of(200,200),race(()->attempt(()->integratedFutureClosure.close(me,mf.id())),
            ()->attempt(()->closures.close(me,k,mc.id()))));
        cash(mid,"1347.00","500.00","40.00");assertEquals(0L,pledged(mid));
        assertEquals(1,count("paper_futures_closures",mid));assertEquals(1,count("paper_secured_option_closures",mid));
        assertEquals(15,holdings.findByUserIdAndStockId(mid,stock.getId()).orElseThrow().getQuantity());
        closeSource.execution="integrated-put-close";
        var putClosed=closures.close(me,pk,mp.id());assertEquals(money("458.00"),putClosed.released());
        cash(mid,"1805.00","0.00","40.00");assertEquals(2,count("paper_secured_option_closures",mid));
        var report=combinedFinancial.read(me,NOW.minusSeconds(1),NOW.plusSeconds(86400));
        assertEquals(1,report.futures().positionCount());assertEquals(money("-100.00"),report.futures().postedVariation());
        assertEquals(money("5.00"),report.futures().recordedFees());assertEquals(money("-105.00"),report.futures().postedVariationLessFees());
        assertEquals(money("0.00"),report.futures().reservedMargin());
        var optionReport=report.optionTerminals();
        assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.OptionTerminalStatus.VERIFIED_SELECTED_LIFECYCLES,optionReport.status());
        assertEquals(2,optionReport.buybackCount());assertEquals(0,optionReport.expiryCount());
        assertEquals(money("40.00"),optionReport.grossPremium());assertEquals(money("6.00"),optionReport.openingFees());
        assertEquals(money("4.00"),optionReport.terminalFees());assertEquals(money("80.00"),optionReport.buybackCost());
        assertEquals(money("-50.00"),optionReport.netOptionPnl());
        var mixedTerminal=snapshot(mid);
        // The saved receipt must be consistent with the opening contract's expiry date.
        var originalCloseDate=db.queryForObject("SELECT close_date FROM paper_secured_option_closures WHERE user_id=? AND position_id=?",java.sql.Date.class,mid,mp.id());
        db.update("UPDATE paper_secured_option_closures SET close_date=(SELECT expiry_date FROM paper_secured_put_openings WHERE id=? AND user_id=?) WHERE user_id=? AND position_id=?",mp.id(),mid,mid,mp.id());
        try{
            assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.OptionTerminalStatus.INCOMPLETE_EVIDENCE,
                combinedFinancial.read(me,NOW.minusSeconds(1),NOW.plusSeconds(86400)).optionTerminals().status());
        }finally{db.update("UPDATE paper_secured_option_closures SET close_date=? WHERE user_id=? AND position_id=?",originalCloseDate,mid,mp.id());}
        assertEquals(mixedTerminal,snapshot(mid));
        // Receipt loss must not turn posted option cash movements into a zero/partial report.
        var lost=db.queryForList("SELECT * FROM paper_secured_option_closures WHERE user_id=? ORDER BY position_id",mid);
        assertEquals(2,lost.size());
        assertEquals(2,db.update("DELETE FROM paper_secured_option_closures WHERE user_id=?",mid));
        try{
            var missingReport=combinedFinancial.read(me,NOW.minusSeconds(1),NOW.plusSeconds(86400));
            assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.OptionTerminalStatus.INCOMPLETE_EVIDENCE,missingReport.optionTerminals().status());
            assertNull(missingReport.optionTerminals().netOptionPnl());
            assertEquals(report.futures(),missingReport.futures());assertEquals(retained,snapshot(uid));
        }finally{
            for(var row:lost)assertEquals(1,db.update("INSERT INTO paper_secured_option_closures("+String.join(",",row.keySet())+") VALUES("+String.join(",",java.util.Collections.nCopies(row.size(),"?"))+")",row.values().toArray()));
        }
        assertEquals(mixedTerminal,snapshot(mid));assertEquals(optionReport,combinedFinancial.read(me,NOW.minusSeconds(1),NOW.plusSeconds(86400)).optionTerminals());
        integratedFutureSource.closureUnavailable=true;integratedFutureSource.unavailable=true;closeSource.unavailable=true;
        assertEquals(money("-100.00"),integratedFutureClosure.close(me,mf.id()).variation());
        assertEquals("CLOSED",integratedFutures.open(me,fr).status());
        assertEquals(putClosed,closures.close(me,pk,mp.id()));
        assertEquals(mixedTerminal,snapshot(mid));assertEquals(retained,snapshot(uid));
        assertTrue(admin.deleteUser(actorEmail,mid,me,"synthetic mixed derivative deletion",deletion)>0);
        assertFalse(users.existsById(mid));
        for(String table:mixedTerminal.keySet())if(!"wallet".equals(table))assertEquals(0,count(table,mid),table);
        assertEquals(retained,snapshot(uid));assertEquals(activeBefore,snapshot(aid));
        closeSource.unavailable=false;closeSource.execution="retained-mixed-put-close";
        var recovered=closures.close(retainedActive.getEmail(),pk,activePut.id());
        assertEquals(money("458.00"),recovered.released());cash(aid,"955.00","0.00","20.00");
        assertEquals(retained,snapshot(uid));
    }
}
