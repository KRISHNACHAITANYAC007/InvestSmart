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
@ActiveProfiles("test") @Import(FuturesServiceMySqlTests.Config.class)
@EnabledIfEnvironmentVariable(named="V3_FUTURES_MYSQL",matches="true")
@ResourceLock("investsmart-journal-synthetic-lifecycle") @DirtiesContext
class FuturesServiceMySqlTests {
    static String databaseUrl;
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00Z");
    static final LocalDate DATE=LocalDate.of(2026,12,7);
    static class Source implements FuturesPositions.EvidenceSource{
        volatile boolean unavailable,stale;
        volatile Instant now=NOW;
        volatile FuturesMarking.Evidence mark;
        volatile FuturesEarlyClosure.Evidence closure;
        // Test-only decision authority. No provider or production wiring.
        volatile FuturesTransitionReview.Action selected;
        volatile boolean reviewMissing,reviewChanges;
        final java.util.concurrent.atomic.AtomicInteger reviewReads=new java.util.concurrent.atomic.AtomicInteger();
        Optional<FuturesTransitionReview.Decision> review(FuturesTransitionReview.Proposal p,Instant checked){
            if(reviewMissing)return Optional.empty();
            boolean conflict=mark!=null&&closure!=null&&p.positionId().equals(closure.positionId())&&
                p.date().equals(mark.date())&&p.date().equals(closure.date());
            var action=conflict?selected:p.action();
            if(action==null)return Optional.empty();
            return Optional.of(new FuturesTransitionReview.Decision(p,action,
                reviewChanges?"changed-"+reviewReads.incrementAndGet():"synthetic-review",p.action()==FuturesTransitionReview.Action.MARK?p.mark().publishedAt():p.closure().publishedAt()));
        }

        Optional<FuturesMarking.Evidence> mark(String key,LocalDate date,Instant now){return Optional.ofNullable(mark);}
        public Optional<FuturesPositions.Evidence> current(FuturesPositions.Request r,Instant now){
            if(unavailable)return Optional.empty();
            return Optional.of(new FuturesPositions.Evidence(r.contractKey(),r.side(),r.units(),5,DATE,DATE.plusDays(10),money("100.00"),money("0.05"),
                money("600.00"),money("2.00"),"synthetic-contract","synthetic-session","synthetic-margin",true,stale?NOW.minusSeconds(61):NOW,NOW.minusSeconds(600),NOW.plusSeconds(600)));
        }
    }
    @TestConfiguration static class Config{
        @Bean BasketOrders competingBasket(UserRepository users,StockRepository stocks,JdbcTemplate db,SettlementAccounting accounting,SettlementStatus settlement,PaperPolicy policy,Clock clock){
            var source=new BasketServiceMySqlTests.Source();
            return new BasketOrders(users,stocks,db,accounting,settlement,policy,clock,source,source);
        }
        @Bean FuturesEarlyClosure futuresClosure(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock c,Source source){
            return new FuturesEarlyClosure(users,db,a,s,c,(id,now)->Optional.ofNullable(source.closure),source::review);
        }
        @Bean FuturesPositionReport futuresReport(UserRepository users,JdbcTemplate db){return new FuturesPositionReport(users,db);}
        @Bean Source futuresSource(){return new Source();}
        @Bean @Primary Clock futuresClock(Source s){return new Clock(){public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return Clock.fixed(s.now,zone);}public Instant instant(){return s.now;}};}
        @Bean FuturesMarking futuresMarking(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementFunds f,SettlementStatus s,Clock c,Source source){
            return new FuturesMarking(users,db,a,f,s,c,source::mark,source::review);
        }
        @Bean FuturesPositions futuresPositions(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock c,Source source){
            return new FuturesPositions(users,db,a,s,c,source);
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
    @Autowired UserRepository users;@Autowired StockRepository stocks;@Autowired JdbcTemplate db;@Autowired SettlementAccounting accounting;@Autowired SettlementStatus settlement;
    @Autowired CombinedFinancialService combinedFinancial;
    @Autowired com.example.investsmart.investment.ListedPortfolioService savedPortfolio;
    @Autowired com.example.investsmart.investment.SavedDerivativeService savedDerivatives;
    @Autowired com.example.investsmart.security.AdminService admin;
    @Autowired FuturesEarlyClosure futuresClosure;@Autowired FuturesPositionReport futuresReport;@Autowired FuturesMarking marking;@Autowired SettlementCalendar calendar;@Autowired BasketOrders baskets;
    @Autowired PlatformTransactionManager transactions;@Autowired FuturesPositions positions;@Autowired Source source;@Autowired javax.sql.DataSource pooledSource;
    static BigDecimal money(String value){return new BigDecimal(value);}
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(money("1000.00"));return users.saveAndFlush(u);}
    void initialize(User u){new TransactionTemplate(transactions).executeWithoutResult(s->accounting.prepare(users.findByIdForUpdate(u.getId()).orElseThrow()));}
    FuturesPositions.Request req(String id){return new FuturesPositions.Request(id,"NSE_FO|12345",FuturesMarkPolicy.Side.LONG,10);}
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
    String reviewed(){
        var days=new ArrayList<ReviewedCalendar.Day>();
        for(int i=0;i<=10;i++)days.add(new ReviewedCalendar.Day(DATE.plusDays(i),i==0||i==2||i==10,i==0||i==2||i==10,"synthetic"));
        return calendar.activate(new ReviewedCalendar("NSE","FNO","https://example.invalid/synthetic.csv","d".repeat(64),days),"TEST","Synthetic futures calendar");
    }
    void markEvidence(String calendarVersion,LocalDate day,String price,String margin,String fee,boolean finalSettlement){
        Instant close=day.atTime(15,30).atZone(SettlementCalendar.INDIA).toInstant();
        source.now=close.plusSeconds(120);
        source.mark=new FuturesMarking.Evidence("NSE_FO|12345","synthetic-contract",day,money(price),finalSettlement,true,money(margin),money(fee),calendarVersion,
            "synthetic-mark","synthetic-margin",close,close.plusSeconds(60));
    }

    void cash(long uid,String settled,String reserved){
        assertEquals(money(settled),settlement.summary(uid).settled());
        assertEquals(money(reserved),settlement.summary(uid).reserved());
        assertEquals(money(settled),db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,uid));
    }
    Map<String,Object> snapshot(long uid){
        var rows=new LinkedHashMap<String,Object>();
        for(String table:List.of("paper_futures_positions","paper_futures_marks","paper_futures_closures","paper_futures_decisions","settlement_accounts","settlement_journal","settlement_allocations","settlement_allocation_events"))
            rows.put(table,db.queryForList("SELECT * FROM "+table+" WHERE user_id=? ORDER BY 1,2,3",uid));
        rows.put("wallet",db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,uid));return rows;
    }
    Stock stock(String symbol,String isin){var s=new Stock();s.setSymbol(symbol);s.setInstrumentKey("NSE_EQ|"+symbol);s.setExchange("NSE");s.setIsin(isin);return stocks.saveAndFlush(s);}
    void closureEvidence(String version,String id,LocalDate date,String price,String fee,int units){
        Instant open=date.atTime(9,15).atZone(SettlementCalendar.INDIA).toInstant(),close=date.atTime(15,30).atZone(SettlementCalendar.INDIA).toInstant();
        Instant execution=open.plusSeconds(7200);source.now=execution.plusSeconds(120);
        source.closure=new FuturesEarlyClosure.Evidence(id,"NSE_FO|12345","synthetic-contract",FuturesMarkPolicy.Side.SHORT,units,
            date,money(price),money(fee),version,"synthetic-executed-close",true,open,close,execution,execution.plusSeconds(60));
    }
    @Test @Timeout(300) void competingCashDuplicateMarksDebtAndOpenSettledRestoration()throws Exception{
        assertEquals(databaseUrl,assertInstanceOf(com.zaxxer.hikari.HikariDataSource.class,pooledSource).getJdbcUrl());
        var competitor=user();initialize(competitor);
        var first=stock("FUTUREBASKETA","INE000000001");var second=stock("FUTUREBASKETB","INE000000002");
        var basket=new BasketSubmission("futures-basket-compete01",List.of(new PaperBasketPreview.Leg(first.getId(),first.getInstrumentKey(),4,money("100.00")),new PaperBasketPreview.Leg(second.getId(),second.getInstrumentKey(),1,money("200.00"))));
        var results=race(()->attempt(()->positions.open(competitor.getEmail(),req("futures-compete-0001"))),()->attempt(()->baskets.submit(competitor.getEmail(),basket)));
        assertEquals(List.of(200,400),results.stream().sorted().toList());
        assertEquals(1,count("paper_futures_positions",competitor.getId())+count("paper_baskets",competitor.getId()));
        if(results.getFirst()==200)cash(competitor.getId(),"398.00","600.00");else cash(competitor.getId(),"399.82","600.18");
        var owner=user();initialize(owner);long uid=owner.getId();String email=owner.getEmail(),version=reviewed();
        var request=req("futures-mysql-recovery01");
        var opened=race(()->positions.open(email,request),()->positions.open(email,request));assertEquals(opened.getFirst(),opened.getLast());
        var position=opened.getFirst();String id=position.id();cash(uid,"398.00","600.00");
        markEvidence(version,DATE,"110.00","600.00","0.00",false);
        var marks=race(()->marking.apply(uid,id,DATE),()->marking.apply(uid,id,DATE));
        assertEquals(marks.getFirst(),marks.getLast());assertEquals(money("100.00"),marks.getFirst().variation());
        assertEquals(1,count("paper_futures_marks",uid));cash(uid,"498.00","600.00");
        var openReport=futuresReport.read(email,id);assertEquals(money("98.00"),openReport.postedVariationLessFees());
        var savedFutures=savedPortfolio.readCombined(email).futures();
        assertEquals("VERIFIED_SAVED_POSITIONS",savedFutures.status());
        assertEquals(1,savedFutures.positions().size());
        assertEquals("600.00",savedFutures.positions().getFirst().reservedMargin());
        assertEquals("100.00",savedFutures.positions().getFirst().postedVariation());
        assertEquals("2.00",savedFutures.positions().getFirst().recordedFees());
        var openRequest=savedDerivatives.futureRequest(email,request.requestId());
        assertEquals("100.00",openRequest.entryPrice());assertEquals("600.00",openRequest.initialMargin());assertEquals("2.00",openRequest.openingFee());
        assertEquals(DATE,openRequest.openedDate());assertEquals(id,openRequest.detail().position().id());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->savedDerivatives.futureRequest(competitor.getEmail(),request.requestId())).getStatusCode().value());
        var openSnapshot=snapshot(uid);byte[] openDump=backup();assertTrue(openDump.length>1000);
        markEvidence(version,DATE.plusDays(2),"1.00","600.00","20.00",false);
        var loss=marking.apply(uid,id,DATE.plusDays(2));assertEquals(money("-1090.00"),loss.variation());assertEquals("MARGIN_DEFICIT",loss.status());
        assertEquals(money("490.00"),db.queryForObject("SELECT uncovered_loss FROM paper_futures_marks WHERE position_id=? AND mark_date=?",BigDecimal.class,id,DATE.plusDays(2)));
        cash(uid,"-12.00","0.00");assertEquals(money("0.00"),settlement.summary(uid).purchasable());
        var debt=savedPortfolio.readCombined(email).cash();
        assertEquals("SAVED_BALANCE_PROJECTION",debt.status());assertFalse(debt.completeFinancialHistory());
        assertEquals("-12.00",debt.amounts().settledCash());assertEquals("12.00",debt.amounts().cashDebt());
        assertEquals("0.00",debt.amounts().purchasableCash());assertEquals("0.00",debt.amounts().withdrawableCash());
        assertThrows(ResponseStatusException.class,()->positions.open(email,req("futures-debt-block-01")));
        markEvidence(version,DATE.plusDays(10),"50.00","0.00","2.00",true);
        var end=marking.apply(uid,id,DATE.plusDays(10));assertEquals("SETTLED",end.status());assertEquals(money("490.00"),end.variation());cash(uid,"476.00","0.00");
        assertEquals(3,count("paper_futures_decisions",uid));assertEquals(3,count("paper_futures_marks",uid));assertEquals(1,count("paper_futures_positions",uid));
        var finalReport=futuresReport.read(email,id);assertEquals(money("-500.00"),finalReport.postedVariation());
        assertEquals(money("24.00"),finalReport.recordedFees());assertEquals(money("-524.00"),finalReport.postedVariationLessFees());
        assertFalse(finalReport.completeFinancialHistory());assertEquals(money("0.00"),finalReport.reservedMargin());
        var derivative=savedDerivatives.future(email,id);
        var terminalRequest=savedDerivatives.futureRequest(email,request.requestId());assertEquals(derivative,terminalRequest.detail());assertEquals(openRequest.entryPrice(),terminalRequest.entryPrice());
        assertEquals("SETTLED",derivative.position().state());assertEquals("-524.00",derivative.position().postedVariationLessFees());
        assertEquals(3,derivative.marks().size());assertFalse(derivative.completeFinancialHistory());assertNull(derivative.closure());
        assertEquals(List.of(derivative.position()),savedDerivatives.futures(email,10,0));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->savedDerivatives.future(competitor.getEmail(),id)).getStatusCode().value());
        var terminalPortfolio=savedPortfolio.readCombined(email).futures();
        assertEquals("VERIFIED_SAVED_POSITIONS",terminalPortfolio.status());assertTrue(terminalPortfolio.positions().isEmpty());
        var combined=combinedFinancial.read(email,NOW.minusSeconds(1),NOW.plusSeconds(86400L*30));
        assertEquals(1,combined.futures().positionCount());assertEquals(3,combined.futures().markCount());
        assertEquals(money("-500.00"),combined.futures().postedVariation());assertEquals(money("24.00"),combined.futures().recordedFees());
        assertEquals(money("-524.00"),combined.futures().postedVariationLessFees());assertEquals(money("0.00"),combined.futures().reservedMargin());
        assertFalse(combined.completeAccountFinancialHistory());
        var publicReport=new com.example.investsmart.reports.CombinedFinancialReportMapper(new com.example.investsmart.reports.JournalPeriodReportMapper()).map(combined);
        assertEquals("VERIFIED_SELECTED_LIFECYCLES",publicReport.futures().status());
        assertEquals("-524.00",publicReport.futures().amounts().postedVariationLessFees());assertEquals("24.00",publicReport.futures().amounts().recordedFees());
        var finished=snapshot(uid);byte[] finalDump=backup();source.mark=null;source.unavailable=true;
        SettlementJournalMySqlTests.docker(Map.of(),null,"restart",SettlementJournalMySqlTests.NAME);
        assertEquals(databaseUrl,SettlementJournalMySqlTests.readySource(Duration.ofSeconds(120)).getUrl());
        assertEquals(finished,snapshot(uid));assertEquals(finalReport,futuresReport.read(email,id));assertEquals(derivative,savedDerivatives.future(email,id));assertEquals(terminalRequest,savedDerivatives.futureRequest(email,request.requestId()));assertEquals(end,marking.apply(uid,id,DATE.plusDays(10)));
        assertEquals(combined.futures(),combinedFinancial.read(email,NOW.minusSeconds(1),NOW.plusSeconds(86400L*30)).futures());
        assertEquals("SETTLED",positions.open(email,request).status());assertEquals(finished,snapshot(uid));
        restore(openDump);assertEquals(openSnapshot,snapshot(uid));assertEquals(openRequest,savedDerivatives.futureRequest(email,request.requestId()));assertEquals(openReport,futuresReport.read(email,id));assertEquals(marks.getFirst(),marking.apply(uid,id,DATE));cash(uid,"498.00","600.00");
        markEvidence(version,DATE.plusDays(2),"1.00","600.00","20.00",false);assertEquals(loss,marking.apply(uid,id,DATE.plusDays(2)));cash(uid,"-12.00","0.00");
        markEvidence(version,DATE.plusDays(10),"50.00","0.00","2.00",true);assertEquals(end,marking.apply(uid,id,DATE.plusDays(10)));cash(uid,"476.00","0.00");assertEquals(finalReport,futuresReport.read(email,id));
        restore(finalDump);source.mark=null;assertEquals(finished,snapshot(uid));assertEquals(terminalRequest,savedDerivatives.futureRequest(email,request.requestId()));assertEquals(end,marking.apply(uid,id,DATE.plusDays(10)));
        assertThrows(ResponseStatusException.class,()->marking.apply(competitor.getId(),id,DATE.plusDays(10)));assertEquals(finished,snapshot(uid));
        source.now=NOW;source.unavailable=false;var closing=user();initialize(closing);long cid=closing.getId();
        var cp=positions.open(closing.getEmail(),req("futures-mysql-close01"));
        closureEvidence(version,cp.id(),DATE,"110.00","3.00",10);
        var beforeClose=snapshot(cid);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            futuresClosure.close(closing.getEmail(),cp.id());
            assertEquals(1,count("paper_futures_decisions",cid));
            assertEquals(1,count("paper_futures_closures",cid));
            tx.setRollbackOnly();
        });
        assertEquals(beforeClose,snapshot(cid));
        var closes=race(()->futuresClosure.close(closing.getEmail(),cp.id()),()->futuresClosure.close(closing.getEmail(),cp.id()));
        assertEquals(closes.getFirst(),closes.getLast());assertEquals(1,count("paper_futures_closures",cid));cash(cid,"1095.00","0.00");
        assertEquals("CLOSED",positions.inspect(closing.getEmail(),cp.id()).status());
        var closedReport=futuresReport.read(closing.getEmail(),cp.id());assertEquals(money("95.00"),closedReport.postedVariationLessFees());
        assertTrue(closedReport.limitation().contains("1 reconciled, 0 unknown"));
        String closeDigest=db.queryForObject("SELECT evidence_sha256 FROM paper_futures_decisions WHERE position_id=?",String.class,cp.id());
        db.update("UPDATE paper_futures_decisions SET evidence_sha256=? WHERE position_id=?","0".repeat(64),cp.id());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(closing.getEmail(),cp.id())).getStatusCode().value());
        db.update("UPDATE paper_futures_decisions SET evidence_sha256=? WHERE position_id=?",closeDigest,cp.id());
        db.update("UPDATE paper_futures_closures SET execution_version='changed' WHERE position_id=?",cp.id());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(closing.getEmail(),cp.id())).getStatusCode().value());
        db.update("UPDATE paper_futures_closures SET execution_version='synthetic-executed-close' WHERE position_id=?",cp.id());
        assertEquals(closedReport,futuresReport.read(closing.getEmail(),cp.id()));
        byte[] closedDump=backup();var closedRows=snapshot(cid);source.closure=null;
        assertEquals(closeDigest,db.queryForObject("SELECT decision_sha256 FROM paper_futures_closures WHERE position_id=?",String.class,cp.id()));
        db.update("DELETE FROM paper_futures_decisions WHERE position_id=?",cp.id());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(closing.getEmail(),cp.id())).getStatusCode().value());
        var corrupted=snapshot(cid);
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresClosure.close(closing.getEmail(),cp.id())).getStatusCode().value());
        assertEquals(corrupted,snapshot(cid));
        restore(closedDump);assertEquals(closedRows,snapshot(cid));assertEquals(closedReport,futuresReport.read(closing.getEmail(),cp.id()));
        assertEquals(closes.getFirst(),futuresClosure.close(closing.getEmail(),cp.id()));
        // Both candidates conflict. Neither can commit without an explicit reviewed decision.
        source.now=NOW;var racing=user();initialize(racing);long rid=racing.getId();
        var rp=positions.open(racing.getEmail(),req("futures-mysql-race01"));
        closureEvidence(version,rp.id(),DATE,"120.00","3.00",10);
        markEvidence(version,DATE,"110.00","600.00","0.00",false);
        var unresolved=snapshot(rid);
        var outcomes=race(()->attempt(()->marking.apply(rid,rp.id(),DATE)),()->attempt(()->futuresClosure.close(racing.getEmail(),rp.id())));
        assertEquals(List.of(503,503),outcomes);assertEquals(unresolved,snapshot(rid));
        source.selected=FuturesTransitionReview.Action.CLOSE;
        outcomes=race(()->attempt(()->marking.apply(rid,rp.id(),DATE)),()->attempt(()->futuresClosure.close(racing.getEmail(),rp.id())));
        assertEquals(List.of(503,200),outcomes);
        assertEquals(0,count("paper_futures_marks",rid));assertEquals(1,count("paper_futures_closures",rid));
        assertEquals(1,count("paper_futures_decisions",rid));
        assertEquals("CLOSE",db.queryForObject("SELECT selected_action FROM paper_futures_decisions WHERE user_id=? AND position_id=?",String.class,rid,rp.id()));
        assertEquals("synthetic-review",db.queryForObject("SELECT review_version FROM paper_futures_decisions WHERE user_id=? AND position_id=?",String.class,rid,rp.id()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_decisions WHERE user_id=? AND position_id=?",Integer.class,cid,rp.id()));
        cash(rid,"1195.00","0.00");assertEquals(money("195.00"),futuresReport.read(racing.getEmail(),rp.id()).postedVariationLessFees());
        source.reviewMissing=true;source.closure=null;
        assertEquals(money("200.00"),futuresClosure.close(racing.getEmail(),rp.id()).variation());
        // Real admin deletion in this disposable database: both reviewed event types, rollback and isolation.
        var retained=snapshot(rid);
        var actor=user();actor.setRole("ADMIN");actor=users.saveAndFlush(actor);
        String actorEmail=actor.getEmail(),session=UUID.randomUUID().toString();
        Instant current=Instant.now();var ts=java.sql.Timestamp.from(current);
        db.update("INSERT INTO auth_sessions(id,user_id,expires_at,created_at,last_activity_at,revoked,reauth_at,factor_completed) VALUES(?,?,?,?,?,FALSE,?,TRUE)",
            session,actor.getId(),java.sql.Timestamp.from(current.plusSeconds(600)),ts,ts,ts);
        var deletionRequest=new org.springframework.mock.web.MockHttpServletRequest("DELETE","/admin/users/"+uid);
        deletionRequest.setAttribute("sessionId",session);
        var markedBefore=snapshot(uid);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            assertTrue(admin.deleteUser(actorEmail,uid,email,"synthetic futures rollback",deletionRequest)>0);
            assertEquals(0,count("paper_futures_decisions",uid));
            tx.setRollbackOnly();
        });
        assertTrue(users.existsById(uid));assertEquals(markedBefore,snapshot(uid));assertEquals(retained,snapshot(rid));
        assertTrue(admin.deleteUser(actorEmail,uid,email,"synthetic futures deletion",deletionRequest)>0);
        assertTrue(admin.deleteUser(actorEmail,cid,closing.getEmail(),"synthetic futures deletion",deletionRequest)>0);
        for(long removed:new long[]{uid,cid}){
            assertFalse(users.existsById(removed));
            for(String table:List.of("paper_futures_positions","paper_futures_marks","paper_futures_closures","paper_futures_decisions"))
                assertEquals(0,count(table,removed));
        }
        assertEquals(retained,snapshot(rid));
    }
}
