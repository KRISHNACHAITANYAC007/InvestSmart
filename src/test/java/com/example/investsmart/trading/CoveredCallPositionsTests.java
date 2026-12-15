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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import com.example.investsmart.security.SecurityAccounts;
import jakarta.servlet.http.Cookie;
import org.springframework.boot.webmvc.test.autoconfigure.*;
import org.springframework.mock.web.*;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:covered-call;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE","investsmart.paper.derivatives.saved-api-enabled=true","investsmart.paper.derivatives.option-opening-api-enabled=true","investsmart.paper.derivatives.closure-api-enabled=true"})
@AutoConfigureMockMvc(print=MockMvcPrint.NONE)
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
    static class CloseSource implements SecuredOptionEarlyClosure.Source{
        volatile boolean missing,partial,wrongOwner;
        volatile String calendar,execution="close-execution";
        volatile BigDecimal price=money("4.00");
        public Optional<SecuredOptionEarlyClosure.Evidence> current(long owner,SecuredOptionEarlyClosure.Kind kind,String id,Instant now){
            if(missing)return Optional.empty();
            return Optional.of(new SecuredOptionEarlyClosure.Evidence(wrongOwner?owner+1:owner,id,kind,"NSE_FO|12345","contract",partial?5:10,DAY,price,money("2.00"),"fee",calendar,execution,true,NOW.minusSeconds(600),NOW.plusSeconds(600),NOW,NOW));
        }
    }
    static final Instant EXPIRY_NOW=Instant.parse("2026-12-17T12:00:00Z");
    static class ExpirySource implements SecuredOptionExpiry.Source{
        volatile boolean missing,assigned,wrongOwner,future;
        volatile String calendar,execution="expiry-execution";
        volatile BigDecimal fee=money("2.00");
        public Optional<SecuredOptionExpiry.Evidence> current(long owner,SecuredOptionEarlyClosure.Kind kind,String id,Instant now){
            if(missing)return Optional.empty();
            return Optional.of(new SecuredOptionExpiry.Evidence(wrongOwner?owner+1:owner,kind,id,"NSE_FO|12345","contract",10,DAY.plusDays(10),!assigned,fee,"fee",calendar,execution,
                EXPIRY_NOW.minusSeconds(600),EXPIRY_NOW.minusSeconds(300),future?EXPIRY_NOW.plusSeconds(1):EXPIRY_NOW));
        }
    }
    static class AssignmentSource implements SecuredOptionAssignment.Source{
        volatile boolean missing,partial,unposted,wrongOwner;
        volatile String calendar,execution="assignment-execution",transfer="assignment-transfer";
        public Optional<SecuredOptionAssignment.Evidence> current(long owner,SecuredOptionEarlyClosure.Kind kind,String id,Instant now){
            if(missing)return Optional.empty();
            boolean call=kind==SecuredOptionEarlyClosure.Kind.COVERED_CALL;
            return Optional.of(new SecuredOptionAssignment.Evidence(wrongOwner?owner+1:owner,kind,id,"NSE_FO|12345","contract","NSE_EQ|INE123456789",10,DAY.plusDays(10),DAY.plusDays(10),
                money("50.00"),money(call?"0.00":"500.00"),money(call?"500.00":"0.00"),call?(partial?5:10):0,call?0:(partial?5:10),
                true,!unposted,money("2.00"),"fee",calendar,execution,transfer,EXPIRY_NOW.minusSeconds(900),EXPIRY_NOW.minusSeconds(600),EXPIRY_NOW.minusSeconds(300),EXPIRY_NOW));
        }
    }
    @TestConfiguration static class Config{
        @Bean SecuredOptionStatus positionStatus(UserRepository u,JdbcTemplate d){return new SecuredOptionStatus(u,d);}
        @Bean AssignmentSource assignmentSource(){return new AssignmentSource();}
        @Bean SecuredOptionAssignment assignments(UserRepository u,StockRepository stocks,HoldingRepository h,OrderRepository o,JdbcTemplate d,SettlementAccounting a,SettlementStatus s,SettlementLots lots,AssignmentSource source){
            return new SecuredOptionAssignment(u,stocks,h,o,d,a,s,lots,Clock.fixed(EXPIRY_NOW,ZoneOffset.UTC),source);
        }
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
        @Bean SecuredPutPositions.EvidenceSource reviewedPutOpening(Source source){
            return (uid,r,now)->source.missing?Optional.empty():Optional.of(new SecuredPutPositions.Evidence(uid,r.requestId(),
                new SecuredOptionCoverage.Contract(r.contractKey(),source.key,SecuredOptionCoverage.Type.CASH_SECURED_PUT,5,100,money("50.00"),DAY.plusDays(10),true),r.units(),DAY,
                money("2.00"),money("0.05"),money("500.00"),money("3.00"),"contract","session","cash-policy",source.execution,source.calendar,true,NOW,NOW.minusSeconds(600),NOW.plusSeconds(600)));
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
    @Autowired CloseSource closeSource;@Autowired SecuredOptionEarlyClosure closures;
    @Autowired ExpirySource expirySource;@Autowired SecuredOptionExpiry expiries;
    @Autowired SecuredOptionStatus positionStatus;
    @Autowired CombinedTradeService combinedTrades;
    @Autowired AssignmentSource assignmentSource;@Autowired SecuredOptionAssignment assignments;
    @Autowired MockMvc mvc;@Autowired SecurityAccounts security;
    private Cookie cookie(User user){return new Cookie(SecurityAccounts.COOKIE,security.issue(user,new MockHttpServletRequest(),new MockHttpServletResponse()));}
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
    @BeforeEach void resetClosure(){
        closeSource.missing=false;closeSource.partial=false;closeSource.wrongOwner=false;closeSource.execution="close-execution";closeSource.price=money("4.00");
    }
    @AfterEach void cleanup(){for(var u:List.of(owner,other)){
        db.update("DELETE FROM paper_covered_call_openings WHERE user_id=?",u.getId());db.update("DELETE FROM paper_secured_put_openings WHERE user_id=?",u.getId());
        db.update("DELETE FROM trusted_device_locks WHERE session_id IN (SELECT id FROM auth_sessions WHERE user_id=?)",u.getId());
        db.update("DELETE FROM auth_sessions WHERE user_id=?",u.getId());db.update("DELETE FROM security_events WHERE user_id=?",u.getId());
        SettlementTestCleanup.account(db,u.getId());db.update("DELETE FROM orders WHERE user_id=?",u.getId());db.update("DELETE FROM holdings WHERE user_id=?",u.getId());users.deleteById(u.getId());
    }stocks.deleteById(stock.getId());}
    CoveredCallPositions.Request req(String id,int units){return new CoveredCallPositions.Request(id,"NSE_FO|12345",units);}
    int count(){return db.queryForObject("SELECT COUNT(*) FROM paper_covered_call_openings WHERE user_id=?",Integer.class,owner.getId());}
    long pledged(){return new TransactionTemplate(transactions).execute(s->lots.protectedUnits(owner.getId(),stock.getId()));}
    @Test void missingCoveredOpeningLeavesDetectableOwnedCollateralAndPremiumEvidence(){
        var p=calls.open(owner.getEmail(),req("orphan-covered-opening-01",10));
        assertFalse(SecuredOptionOrphanEvidence.exists(db,owner.getId()));
        db.update("DELETE FROM paper_covered_call_openings WHERE user_id=? AND id=?",owner.getId(),p.id());
        var balance=settlement.summary(owner.getId());
        assertTrue(SecuredOptionOrphanEvidence.exists(db,owner.getId()));
        assertFalse(SecuredOptionOrphanEvidence.exists(db,other.getId()));
        assertEquals(balance,settlement.summary(owner.getId()));
    }
    @Test void reviewedOptionOpeningsHttpPreservesCashSharesAndSourceFreeRecovery()throws Exception{
        String path="/portfolio/saved-derivatives/options/openings",callKey="covered-http-open-01",putKey="secured-http-open-01";
        String callBody="{\"requestId\":\""+callKey+"\",\"contractKey\":\"NSE_FO|12345\",\"kind\":\"COVERED_CALL\",\"units\":\"10\"}";
        String putBody=callBody.replace(callKey,putKey).replace("COVERED_CALL","SECURED_PUT");
        var session=cookie(owner);var foreign=cookie(other);
        mvc.perform(get(path+"/COVERED_CALL/"+callKey)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(path).cookie(session).contentType("application/json").content(callBody)).andExpect(status().isForbidden());
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).param("ownerId","1").contentType("application/json").content(callBody)).andExpect(status().isBadRequest());
        source.missing=true;
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).contentType("application/json").content(callBody)).andExpect(status().isServiceUnavailable());
        assertEquals(0,count());assertEquals(0L,pledged());
        source.missing=false;
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).contentType("application/json").content(callBody))
            .andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
            .andExpect(jsonPath("$.requestId").value(callKey)).andExpect(jsonPath("$.position.kind").value("COVERED_CALL"))
            .andExpect(jsonPath("$.position.originalCashCollateral").value("25.00")).andExpect(jsonPath("$.position.outstandingShareCollateral").value(10));
        source.execution="new-put-http-execution";
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).contentType("application/json").content(putBody))
            .andExpect(status().isOk()).andExpect(jsonPath("$.position.kind").value("SECURED_PUT"))
            .andExpect(jsonPath("$.position.originalCashCollateral").value("500.00")).andExpect(jsonPath("$.position.outstandingShareCollateral").value(0));
        var balance=settlement.summary(owner.getId());assertEquals(money("469.00"),balance.settled());assertEquals(money("525.00"),balance.reserved());
        assertEquals(money("40.00"),balance.restricted());assertEquals(10L,pledged());
        source.missing=true;
        mvc.perform(get(path+"/COVERED_CALL/"+callKey).cookie(foreign)).andExpect(status().isNotFound());
        mvc.perform(get(path+"/SECURED_PUT/"+putKey).cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$.position.grossPremium").value("20.00"));
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).contentType("application/json").content(callBody)).andExpect(status().isOk());
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).contentType("application/json").content(putBody)).andExpect(status().isOk());
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).contentType("application/json").content(callBody.replace("COVERED_CALL","SECURED_PUT"))).andExpect(status().isConflict());
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).contentType("application/json").content(putBody.replace("\"10\"","\"15\""))).andExpect(status().isConflict());
        assertEquals(balance,settlement.summary(owner.getId()));assertEquals(10L,pledged());assertEquals(1,count());
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_secured_put_openings WHERE user_id=?",Integer.class,owner.getId()));
        assertFalse(settlement.summary(other.getId()).initialized());
    }
    @Test void lockedOptionHistoryAndClosurePreserveCashAndSharesUntilSeparateSessionRecovery()throws Exception{
        var call=calls.open(owner.getEmail(),req("covered-lock-http-01",10));
        source.execution="put-lock-execution";
        var put=puts.open(owner.getEmail(),new SecuredPutPositions.Request("secured-lock-http-01","NSE_FO|12345",10));
        var balance=settlement.summary(owner.getId());
        var locked=cookie(owner);var foreign=cookie(other);
        String base="/portfolio/saved-derivatives/options",callPath=base+"/COVERED_CALL/"+call.id(),putPath=base+"/SECURED_PUT/"+put.id();
        String sid=db.queryForObject("SELECT id FROM auth_sessions WHERE user_id=?",String.class,owner.getId());
        db.update("INSERT INTO trusted_device_locks(session_id,locked_at) VALUES(?,?)",sid,java.sql.Timestamp.from(NOW));
        for(String path:List.of(base,callPath,putPath,base+"/openings/COVERED_CALL/covered-lock-http-01",base+"/openings/SECURED_PUT/secured-lock-http-01"))
            mvc.perform(get(path).cookie(locked)).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
        closeSource.calendar=source.calendar;
        for(String path:List.of(callPath,putPath)){
            mvc.perform(post(path+"/close").cookie(locked).with(csrf().asHeader())).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
            mvc.perform(get(path).cookie(foreign)).andExpect(status().isNotFound()).andExpect(header().string("Cache-Control","no-store"));
            mvc.perform(post(path+"/close").cookie(foreign).with(csrf().asHeader())).andExpect(status().isNotFound());
        }
        assertEquals(balance,settlement.summary(owner.getId()));assertEquals(10L,pledged());
        assertFalse(settlement.summary(other.getId()).initialized());
        var fresh=cookie(owner);
        mvc.perform(get(base).cookie(fresh)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get(callPath).cookie(fresh)).andExpect(status().isOk()).andExpect(jsonPath("$.outstandingShareCollateral").value(10));
        mvc.perform(get(putPath).cookie(fresh)).andExpect(status().isOk()).andExpect(jsonPath("$.outstandingCashCollateral").value("500.00"));
        mvc.perform(post(callPath+"/close").cookie(fresh).with(csrf().asHeader()).contentType("application/json").content("{\"price\":1}")).andExpect(status().isBadRequest());
        assertEquals(balance,settlement.summary(owner.getId()));assertEquals(10L,pledged());
        mvc.perform(post(callPath+"/close").cookie(fresh).with(csrf().asHeader())).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("BOUGHT_BACK"));
        var after=settlement.summary(owner.getId());assertEquals(0L,pledged());assertEquals(money("500.00"),after.reserved());
        closeSource.missing=true;
        mvc.perform(post(callPath+"/close").cookie(fresh).with(csrf().asHeader())).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("BOUGHT_BACK"));
        assertEquals(after,settlement.summary(owner.getId()));
    }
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

    @Test void callBuybackReleasesOnlyItsSharesAndPreservesOpeningAndRestrictedPremium(){
        var p=calls.open(owner.getEmail(),req("covered-close-call-01",10));
        closeSource.calendar=source.calendar;
        var before=db.queryForMap("SELECT * FROM paper_covered_call_openings WHERE id=?",p.id());
        var reserved=db.queryForMap("SELECT * FROM paper_share_collateral WHERE id=?",p.shareCollateralId());
        var closed=closures.close(owner.getEmail(),SecuredOptionEarlyClosure.Kind.COVERED_CALL,p.id());
        assertEquals(money("40.00"),closed.buybackCost());assertEquals(money("25.00"),closed.spent());
        assertEquals(money("17.00"),closed.additionalPaid());assertEquals(money("0.00"),closed.released());assertEquals(money("-25.00"),closed.netOptionPnl());
        assertEquals(10,closed.sharesReleased());assertEquals(0L,pledged());assertEquals(15,holdings.findByUserIdAndStockId(owner.getId(),stock.getId()).orElseThrow().getQuantity());
        var balance=settlement.summary(owner.getId());assertEquals(money("955.00"),balance.settled());assertEquals(money("0.00"),balance.reserved());assertEquals(money("20.00"),balance.restricted());
        assertEquals(before,db.queryForMap("SELECT * FROM paper_covered_call_openings WHERE id=?",p.id()));assertEquals(reserved,db.queryForMap("SELECT * FROM paper_share_collateral WHERE id=?",p.shareCollateralId()));
        closeSource.missing=true;assertEquals(closed,closures.close(owner.getEmail(),SecuredOptionEarlyClosure.Kind.COVERED_CALL,p.id()));
        assertEquals(closed,closures.inspect(owner.getEmail(),SecuredOptionEarlyClosure.Kind.COVERED_CALL,p.id()));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->closures.inspect(other.getEmail(),SecuredOptionEarlyClosure.Kind.COVERED_CALL,p.id())).getStatusCode().value());
        assertEquals(balance,settlement.summary(owner.getId()));
    }
    @Test void putBuybackSpendsAndReturnsExactCollateralWithConcurrentReplay()throws Exception{
        var p=puts.open(owner.getEmail(),new SecuredPutPositions.Request("secured-put-close-01","NSE_FO|12345",10));
        closeSource.calendar=source.calendar;var pool=Executors.newFixedThreadPool(2);
        try{
            var latch=new CountDownLatch(1);
            Callable<SecuredOptionEarlyClosure.Closed> task=()->{latch.await();return closures.close(owner.getEmail(),SecuredOptionEarlyClosure.Kind.SECURED_PUT,p.id());};
            var a=pool.submit(task);var b=pool.submit(task);latch.countDown();var c=a.get(30,TimeUnit.SECONDS);assertEquals(c,b.get(30,TimeUnit.SECONDS));
            assertEquals(money("42.00"),c.spent());assertEquals(money("458.00"),c.released());assertEquals(money("0.00"),c.additionalPaid());assertEquals(0,c.sharesReleased());
            var balance=settlement.summary(owner.getId());assertEquals(money("955.00"),balance.settled());assertEquals(money("0.00"),balance.reserved());assertEquals(money("20.00"),balance.restricted());
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_secured_option_closures WHERE user_id=?",Integer.class,owner.getId()));
            source.execution=closeSource.execution;assertEquals(409,assertThrows(ResponseStatusException.class,()->calls.open(owner.getEmail(),req("covered-close-conflict",10))).getStatusCode().value());
        }finally{pool.shutdownNow();}
    }
    @Test void invalidBuybackAndFailedTerminalInsertLeaveCollateralIntact(){
        var p=calls.open(owner.getEmail(),req("covered-close-fail-01",10));closeSource.calendar=source.calendar;
        var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;var before=settlement.summary(owner.getId());
        closeSource.partial=true;assertThrows(ResponseStatusException.class,()->closures.close(owner.getEmail(),k,p.id()));closeSource.partial=false;
        closeSource.wrongOwner=true;assertThrows(ResponseStatusException.class,()->closures.close(owner.getEmail(),k,p.id()));closeSource.wrongOwner=false;
        closeSource.execution=source.execution;assertEquals(409,assertThrows(ResponseStatusException.class,()->closures.close(owner.getEmail(),k,p.id())).getStatusCode().value());closeSource.execution="close-execution";
        closeSource.price=money("1000.00");assertEquals(400,assertThrows(ResponseStatusException.class,()->closures.close(owner.getEmail(),k,p.id())).getStatusCode().value());closeSource.price=money("4.00");
        db.execute("ALTER TABLE paper_secured_option_closures ADD CONSTRAINT synthetic_close_failure CHECK(close_price<>4)");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->closures.close(owner.getEmail(),k,p.id()));}
        finally{db.execute("ALTER TABLE paper_secured_option_closures DROP CONSTRAINT synthetic_close_failure");}
        assertEquals(10L,pledged());assertEquals(before,settlement.summary(owner.getId()));assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_secured_option_closures WHERE user_id=?",Integer.class,owner.getId()));
        assertEquals(10,closures.close(owner.getEmail(),k,p.id()).sharesReleased());assertEquals(0L,pledged());
    }

    private void expiryCalendar(){
        var days=new ArrayList<ReviewedCalendar.Day>();
        for(int i=0;i<=11;i++)days.add(new ReviewedCalendar.Day(DAY.plusDays(i),true,true,"synthetic fixture only"));
        expirySource.calendar=calendar.activate(new ReviewedCalendar("NSE","FNO","https://example.invalid/expiry.csv","f".repeat(64),days),"TEST","Synthetic expiry calendar");
        expirySource.missing=false;expirySource.assigned=false;expirySource.wrongOwner=false;expirySource.future=false;expirySource.execution="expiry-execution";expirySource.fee=money("2.00");
    }
    @Test void reviewedCallExpiryReleasesSharesAndCashExactlyOnce(){
        var p=calls.open(owner.getEmail(),req("covered-expiry-call-01",10));expiryCalendar();
        var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;
        var original=db.queryForMap("SELECT * FROM paper_covered_call_openings WHERE id=?",p.id());
        var e=expiries.expire(owner.getEmail(),k,p.id());
        assertEquals(money("2.00"),e.spent());assertEquals(money("23.00"),e.released());assertEquals(money("15.00"),e.netOptionPnl());
        assertEquals(10,e.sharesReleased());assertEquals(0L,pledged());assertEquals(15,holdings.findByUserIdAndStockId(owner.getId(),stock.getId()).orElseThrow().getQuantity());
        var b=settlement.summary(owner.getId());assertEquals(money("995.00"),b.settled());assertEquals(money("0.00"),b.reserved());assertEquals(money("20.00"),b.restricted());
        assertEquals(original,db.queryForMap("SELECT * FROM paper_covered_call_openings WHERE id=?",p.id()));
        expirySource.missing=true;assertEquals(e,expiries.expire(owner.getEmail(),k,p.id()));assertEquals(e,expiries.inspect(owner.getEmail(),k,p.id()));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->closures.close(owner.getEmail(),k,p.id())).getStatusCode().value());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->expiries.inspect(other.getEmail(),k,p.id())).getStatusCode().value());
    }
    @Test void putExpiryConcurrentReplayAndInvalidEvidence(){
        var p=puts.open(owner.getEmail(),new SecuredPutPositions.Request("secured-put-expiry-01","NSE_FO|12345",10));expiryCalendar();
        var k=SecuredOptionEarlyClosure.Kind.SECURED_PUT;var before=settlement.summary(owner.getId());
        expirySource.missing=true;assertThrows(ResponseStatusException.class,()->expiries.expire(owner.getEmail(),k,p.id()));expirySource.missing=false;
        expirySource.assigned=true;assertThrows(ResponseStatusException.class,()->expiries.expire(owner.getEmail(),k,p.id()));expirySource.assigned=false;
        expirySource.future=true;assertThrows(ResponseStatusException.class,()->expiries.expire(owner.getEmail(),k,p.id()));expirySource.future=false;
        expirySource.wrongOwner=true;assertThrows(ResponseStatusException.class,()->expiries.expire(owner.getEmail(),k,p.id()));expirySource.wrongOwner=false;
        assertEquals(before,settlement.summary(owner.getId()));
        var pool=Executors.newFixedThreadPool(2);
        try{
            var latch=new CountDownLatch(1);
            Callable<SecuredOptionExpiry.Expired> task=()->{latch.await();return expiries.expire(owner.getEmail(),k,p.id());};
            var a=pool.submit(task);var b=pool.submit(task);latch.countDown();var e=a.get(30,TimeUnit.SECONDS);assertEquals(e,b.get(30,TimeUnit.SECONDS));
            assertEquals(money("498.00"),e.released());assertEquals(money("2.00"),e.spent());assertEquals(0,e.sharesReleased());
            assertEquals(money("995.00"),settlement.summary(owner.getId()).settled());
        }catch(Exception e){throw new AssertionError(e);}finally{pool.shutdownNow();}
    }
    @Test void expiryRejectsEarlyClosedPositionAndRollsBackFailedTerminalInsert(){
        var p=calls.open(owner.getEmail(),req("covered-expiry-fail-01",10));
        expiryCalendar();var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;var before=settlement.summary(owner.getId());
        db.execute("ALTER TABLE paper_secured_option_expiries ADD CONSTRAINT synthetic_expiry_failure CHECK(expiry_fee<>2)");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->expiries.expire(owner.getEmail(),k,p.id()));}
        finally{db.execute("ALTER TABLE paper_secured_option_expiries DROP CONSTRAINT synthetic_expiry_failure");}
        assertEquals(before,settlement.summary(owner.getId()));assertEquals(10L,pledged());
        closeSource.calendar=expirySource.calendar;closures.close(owner.getEmail(),k,p.id());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->expiries.expire(owner.getEmail(),k,p.id())).getStatusCode().value());
    }

    private void assignmentCalendar(){
        expiryCalendar();assignmentSource.calendar=expirySource.calendar;
        assignmentSource.missing=false;assignmentSource.partial=false;assignmentSource.unposted=false;assignmentSource.wrongOwner=false;
        assignmentSource.execution="assignment-execution";assignmentSource.transfer="assignment-transfer";
    }
    @Test void assignedCoveredCallConsumesOnlyItsDeliveredSharesAndPostsExactReceipt(){
        var p=calls.open(owner.getEmail(),req("covered-assignment-01",10));assignmentCalendar();
        new TransactionTemplate(transactions).executeWithoutResult(t->lots.reserveDeliveredCollateral(owner.getId(),stock.getId(),"independent-share-reservation",5));
        var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;
        var before=db.queryForMap("SELECT * FROM paper_covered_call_openings WHERE id=?",p.id());
        var a=assignments.assign(owner.getEmail(),k,p.id());
        assertEquals(money("500.00"),a.notional());assertEquals(money("500.00"),a.received());assertEquals(money("2.00"),a.spent());assertEquals(money("23.00"),a.released());
        assertEquals(money("15.00"),a.netPremium());assertEquals(5L,pledged());assertEquals(5,holdings.findByUserIdAndStockId(owner.getId(),stock.getId()).orElseThrow().getQuantity());
        var bal=settlement.summary(owner.getId());assertEquals(money("1495.00"),bal.settled());assertEquals(money("0.00"),bal.reserved());assertEquals(money("20.00"),bal.restricted());
        assertEquals("SELL",db.queryForObject("SELECT order_type FROM orders WHERE id=?",String.class,a.equityOrderId()));
        assertEquals("OPTION_ASSIGNMENT",db.queryForObject("SELECT source FROM orders WHERE id=?",String.class,a.equityOrderId()));
        assertEquals(before,db.queryForMap("SELECT * FROM paper_covered_call_openings WHERE id=?",p.id()));
        assignmentSource.missing=true;assertEquals(a,assignments.assign(owner.getEmail(),k,p.id()));assertEquals(a,assignments.inspect(owner.getEmail(),k,p.id()));
        assertEquals(409,assertThrows(ResponseStatusException.class,()->closures.close(owner.getEmail(),k,p.id())).getStatusCode().value());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->expiries.expire(owner.getEmail(),k,p.id())).getStatusCode().value());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->assignments.inspect(other.getEmail(),k,p.id())).getStatusCode().value());
        assertEquals(bal,settlement.summary(owner.getId()));
    }
    @Test void assignedPutDebitsStrikeAndAddsDeliveredSharesExactlyOnce()throws Exception{
        var p=puts.open(owner.getEmail(),new SecuredPutPositions.Request("secured-put-assignment","NSE_FO|12345",10));assignmentCalendar();
        var k=SecuredOptionEarlyClosure.Kind.SECURED_PUT;var pool=Executors.newFixedThreadPool(2);
        try{
            var latch=new CountDownLatch(1);
            Callable<SecuredOptionAssignment.Assigned> task=()->{latch.await();return assignments.assign(owner.getEmail(),k,p.id());};
            var first=pool.submit(task);var second=pool.submit(task);latch.countDown();
            var a=first.get(30,TimeUnit.SECONDS);assertEquals(a,second.get(30,TimeUnit.SECONDS));
            assertEquals(money("500.00"),a.spent());assertEquals(money("2.00"),a.additionalPaid());assertEquals(money("0.00"),a.released());
            assertEquals(25,holdings.findByUserIdAndStockId(owner.getId(),stock.getId()).orElseThrow().getQuantity());
            var balance=settlement.summary(owner.getId());assertEquals(money("495.00"),balance.settled());assertEquals(money("0.00"),balance.reserved());assertEquals(money("20.00"),balance.restricted());
            assertEquals("BUY",db.queryForObject("SELECT order_type FROM orders WHERE id=?",String.class,a.equityOrderId()));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_secured_option_assignments WHERE user_id=?",Integer.class,owner.getId()));
        }finally{pool.shutdownNow();}
    }
    @Test void missingPartialAndUnpostedAssignmentAndFailedInsertPreserveOpenPosition(){
        var p=calls.open(owner.getEmail(),req("covered-assignment-fail",10));assignmentCalendar();var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;
        var before=settlement.summary(owner.getId());
        assignmentSource.missing=true;assertThrows(ResponseStatusException.class,()->assignments.assign(owner.getEmail(),k,p.id()));assignmentSource.missing=false;
        assignmentSource.partial=true;assertThrows(ResponseStatusException.class,()->assignments.assign(owner.getEmail(),k,p.id()));assignmentSource.partial=false;
        assignmentSource.unposted=true;assertThrows(ResponseStatusException.class,()->assignments.assign(owner.getEmail(),k,p.id()));assignmentSource.unposted=false;
        assignmentSource.wrongOwner=true;assertThrows(ResponseStatusException.class,()->assignments.assign(owner.getEmail(),k,p.id()));assignmentSource.wrongOwner=false;
        assignmentSource.execution=source.execution;assertEquals(409,assertThrows(ResponseStatusException.class,()->assignments.assign(owner.getEmail(),k,p.id())).getStatusCode().value());assignmentSource.execution="assignment-execution";
        db.execute("ALTER TABLE paper_secured_option_assignments ADD CONSTRAINT synthetic_assignment_failure CHECK(assignment_fee<>2)");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->assignments.assign(owner.getEmail(),k,p.id()));}
        finally{db.execute("ALTER TABLE paper_secured_option_assignments DROP CONSTRAINT synthetic_assignment_failure");}
        assertEquals(before,settlement.summary(owner.getId()));assertEquals(10L,pledged());assertEquals(15,holdings.findByUserIdAndStockId(owner.getId(),stock.getId()).orElseThrow().getQuantity());
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id=?",Integer.class,owner.getId()));
        var expired=expiries.expire(owner.getEmail(),k,p.id());assertEquals(10,expired.sharesReleased());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->assignments.assign(owner.getEmail(),k,p.id())).getStatusCode().value());
    }
    @Test void savedBuybackRejectsInconsistentPriceAndJournalOnInspectAndReplay(){
        var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;
        var p=calls.open(owner.getEmail(),req("saved-buyback-guard",10));closeSource.calendar=source.calendar;
        var saved=closures.close(owner.getEmail(),k,p.id());closeSource.missing=true;
        var balance=settlement.summary(owner.getId());
        var originalTick=db.queryForObject("SELECT price_tick FROM paper_secured_option_closures WHERE user_id=? AND position_id=?",BigDecimal.class,owner.getId(),p.id());
        assertNotEquals(0,originalTick.compareTo(saved.price()));
        assertEquals(1,db.update("UPDATE paper_secured_option_closures SET price_tick=close_price WHERE user_id=? AND position_id=?",owner.getId(),p.id()));
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->closures.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->closures.close(owner.getEmail(),k,p.id())).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());
        }finally{db.update("UPDATE paper_secured_option_closures SET price_tick=? WHERE user_id=? AND position_id=?",originalTick,owner.getId(),p.id());}
        String key="SPEND:PAYMENT:SECURED_CLOSE:"+p.id()+":FULL";
        assertEquals(1,db.update("UPDATE settlement_journal SET amount=16 WHERE user_id=? AND event_key=?",owner.getId(),key));
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->closures.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->closures.close(owner.getEmail(),k,p.id())).getStatusCode().value());
            assertEquals(404,assertThrows(ResponseStatusException.class,()->closures.inspect(other.getEmail(),k,p.id())).getStatusCode().value());
        }finally{db.update("UPDATE settlement_journal SET amount=17 WHERE user_id=? AND event_key=?",owner.getId(),key);}
        assertEquals(saved,closures.inspect(owner.getEmail(),k,p.id()));
        assertEquals(saved,closures.close(owner.getEmail(),k,p.id()));assertEquals(balance,settlement.summary(owner.getId()));
    }
    @Test void savedExpiryRejectsCorruptReleaseOnInspectAndReplay(){
        var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;
        var p=calls.open(owner.getEmail(),req("saved-expiry-guard",10));expiryCalendar();
        var saved=expiries.expire(owner.getEmail(),k,p.id());expirySource.missing=true;
        var balance=settlement.summary(owner.getId());
        String key="RELEASE:COVERED_CALL:"+p.id()+":EXPIRY:FINAL";
        assertEquals(1,db.update("UPDATE settlement_journal SET amount=22 WHERE user_id=? AND event_key=?",owner.getId(),key));
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->expiries.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->expiries.expire(owner.getEmail(),k,p.id())).getStatusCode().value());
            assertEquals(404,assertThrows(ResponseStatusException.class,()->expiries.inspect(other.getEmail(),k,p.id())).getStatusCode().value());
        }finally{db.update("UPDATE settlement_journal SET amount=23 WHERE user_id=? AND event_key=?",owner.getId(),key);}
        assertEquals(saved,expiries.inspect(owner.getEmail(),k,p.id()));
        assertEquals(saved,expiries.expire(owner.getEmail(),k,p.id()));assertEquals(balance,settlement.summary(owner.getId()));
    }
    @Test void savedAssignmentRejectsCorruptEquityOrderOnInspectAndReplay(){
        var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;
        var p=calls.open(owner.getEmail(),req("saved-assignment-guard",10));assignmentCalendar();
        var saved=assignments.assign(owner.getEmail(),k,p.id());assignmentSource.missing=true;
        var balance=settlement.summary(owner.getId());
        assertEquals(1,db.update("UPDATE orders SET source='MARKET' WHERE user_id=? AND id=?",owner.getId(),saved.equityOrderId()));
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->assignments.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->assignments.assign(owner.getEmail(),k,p.id())).getStatusCode().value());
            assertEquals(404,assertThrows(ResponseStatusException.class,()->assignments.inspect(other.getEmail(),k,p.id())).getStatusCode().value());
        }finally{db.update("UPDATE orders SET source='OPTION_ASSIGNMENT' WHERE user_id=? AND id=?",owner.getId(),saved.equityOrderId());}
        assertEquals(saved,assignments.inspect(owner.getEmail(),k,p.id()));
        assertEquals(saved,assignments.assign(owner.getEmail(),k,p.id()));assertEquals(balance,settlement.summary(owner.getId()));
    }
    @Test void statusProjectionPreservesOpeningAndSeparatesAssignedPremiumFromOptionPnl(){
        var p=calls.open(owner.getEmail(),req("status-assignment-call",10));assignmentCalendar();
        var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;
        var opened=positionStatus.inspect(owner.getEmail(),k,p.id());
        assertEquals(SecuredOptionStatus.State.OPEN,opened.state());
        assertEquals(money("25.00"),opened.outstandingCashCollateral());assertEquals(10,opened.outstandingShareCollateral());
        assertEquals(money("20.00"),opened.grossPremium());assertNull(opened.terminalDate());assertNull(opened.netOptionPnl());
        String premiumKey="PENDING:COVERED_CALL_PREMIUM:"+p.id();
        String originalFingerprint=db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,owner.getId(),premiumKey);
        assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?","0".repeat(64),owner.getId(),premiumKey));
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());}
        finally{assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",originalFingerprint,owner.getId(),premiumKey));}
        assertEquals(opened,positionStatus.inspect(owner.getEmail(),k,p.id()));
        assertEquals(1,db.update("UPDATE settlement_journal SET amount=19 WHERE user_id=? AND event_key=?",owner.getId(),premiumKey));
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());}
        finally{assertEquals(1,db.update("UPDATE settlement_journal SET amount=20 WHERE user_id=? AND event_key=?",owner.getId(),premiumKey));}
        assertEquals(opened,positionStatus.inspect(owner.getEmail(),k,p.id()));
        assertEquals(1,db.update("UPDATE settlement_allocations SET source_key='WRONG_SOURCE' WHERE user_id=? AND reference_kind='COVERED_CALL' AND reference_id=?",owner.getId(),p.id()));
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());}
        finally{assertEquals(1,db.update("UPDATE settlement_allocations SET source_key='SETTLED' WHERE user_id=? AND reference_kind='COVERED_CALL' AND reference_id=?",owner.getId(),p.id()));}
        assertEquals(opened,positionStatus.inspect(owner.getEmail(),k,p.id()));
        assertEquals(404,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(other.getEmail(),k,p.id())).getStatusCode().value());
        var assigned=assignments.assign(owner.getEmail(),k,p.id());
        var terminal=positionStatus.inspect(owner.getEmail(),k,p.id());
        assertEquals(SecuredOptionStatus.State.ASSIGNED,terminal.state());assertEquals(money("0.00"),terminal.outstandingCashCollateral());assertEquals(0,terminal.outstandingShareCollateral());
        assertEquals(money("25.00"),terminal.originalCashCollateral());assertEquals(money("15.00"),terminal.assignmentNetPremium());assertNull(terminal.netOptionPnl());
        assertEquals(money("500.00"),terminal.assignmentCashReceived());assertEquals(10,terminal.sharesDelivered());assertEquals(assigned.equityOrderId(),terminal.equityOrderId().longValue());
        assertEquals(1,db.update("UPDATE orders SET source='MARKET' WHERE id=? AND user_id=?",assigned.equityOrderId(),owner.getId()));
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());}
        finally{assertEquals(1,db.update("UPDATE orders SET source='OPTION_ASSIGNMENT' WHERE id=? AND user_id=?",assigned.equityOrderId(),owner.getId()));}
        assertEquals(terminal,positionStatus.inspect(owner.getEmail(),k,p.id()));
        var grouped=combinedTrades.read(owner.getEmail());
        assertEquals(com.example.investsmart.dto.CombinedTradeEvidence.Status.COMBINED_SUPPLIED_RECORDS,grouped.status());
        assertEquals(1,grouped.groups().size());assertEquals(2,grouped.groups().getFirst().records().size());
        assertEquals(com.example.investsmart.dto.CombinedTradeEvidence.Source.SECURED_OPTION_ASSIGNMENT,grouped.groups().getFirst().representative().source());
        var summary=grouped.assignmentSummary();assertNotNull(summary);assertEquals(1,summary.assignments());
        assertEquals(money("20.00"),summary.grossPremium());assertEquals(money("3.00"),summary.openingFees());
        assertEquals(money("2.00"),summary.assignmentFees());assertEquals(money("15.00"),summary.netPremium());
        assertEquals(money("0.00"),summary.equityPurchaseNotional());assertEquals(money("500.00"),summary.equitySaleNotional());
        assertEquals(money("25.00"),summary.originalCashCollateral());assertEquals(money("2.00"),summary.collateralSpent());
        assertEquals(money("23.00"),summary.collateralReleased());assertEquals(money("0.00"),summary.additionalCashPaid());
        assertEquals(money("500.00"),summary.assignmentCashReceived());
        var foreign=combinedTrades.read(other.getEmail());assertTrue(foreign.groups().isEmpty());assertEquals(0,foreign.assignmentSummary().assignments());
        String disposalKey="ASSIGNED_LOTS:"+p.id();
        assertEquals("1234567890123456789",db.queryForObject("SELECT CONCAT('',CAST(1234567890123456789 AS BIGINT))",String.class));
        String stockReference=Long.toString(stock.getId());
        assertEquals(stockReference,db.queryForObject("SELECT reference_id FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,owner.getId(),disposalKey));
        assertEquals(1,db.update("UPDATE settlement_journal SET reference_id=? WHERE user_id=? AND event_key=?","0"+stockReference,owner.getId(),disposalKey));
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());}
        finally{assertEquals(1,db.update("UPDATE settlement_journal SET reference_id=? WHERE user_id=? AND event_key=?",stockReference,owner.getId(),disposalKey));}
        assertEquals(terminal,positionStatus.inspect(owner.getEmail(),k,p.id()));
        assertEquals(1,db.update("UPDATE settlement_lot_events SET settled_at_event=FALSE WHERE user_id=? AND event_key=?",owner.getId(),disposalKey));
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());}
        finally{assertEquals(1,db.update("UPDATE settlement_lot_events SET settled_at_event=TRUE WHERE user_id=? AND event_key=?",owner.getId(),disposalKey));}
        assertEquals(terminal,positionStatus.inspect(owner.getEmail(),k,p.id()));
        db.update("UPDATE paper_secured_option_assignments SET contract_version='contradiction' WHERE position_id=?",p.id());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());
    }
    @Test void statusProjectionRejectsMismatchedDurableShareCollateralInOpenAndTerminalStates(){
        var p=calls.open(owner.getEmail(),req("status-share-link-call",10));assignmentCalendar();
        var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;
        assertEquals(10,positionStatus.inspect(owner.getEmail(),k,p.id()).outstandingShareCollateral());
        assertEquals(1,db.update("UPDATE paper_share_collateral SET units=9 WHERE user_id=? AND reference_id=?",owner.getId(),p.id()));
        assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());
        assertEquals(1,db.update("UPDATE paper_share_collateral SET units=10 WHERE user_id=? AND reference_id=?",owner.getId(),p.id()));
        assignments.assign(owner.getEmail(),k,p.id());
        assertEquals(SecuredOptionStatus.State.ASSIGNED,positionStatus.inspect(owner.getEmail(),k,p.id()).state());
        assertEquals(1,db.update("UPDATE paper_share_collateral SET reference_id='synthetic-wrong-reference' WHERE user_id=? AND reference_id=?",owner.getId(),p.id()));
        assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),k,p.id())).getStatusCode().value());
        assertEquals(1,db.update("UPDATE paper_share_collateral SET reference_id=? WHERE user_id=? AND reference_id='synthetic-wrong-reference'",p.id(),owner.getId()));
        assertEquals(0,positionStatus.inspect(owner.getEmail(),k,p.id()).outstandingShareCollateral());
    }
    @Test void statusProjectionDistinguishesBuybackAndUnassignedExpiry(){
        var call=calls.open(owner.getEmail(),req("status-buyback-call",10));closeSource.calendar=source.calendar;
        var k=SecuredOptionEarlyClosure.Kind.COVERED_CALL;var pk=SecuredOptionEarlyClosure.Kind.SECURED_PUT;
        closures.close(owner.getEmail(),k,call.id());
        var bought=positionStatus.inspect(owner.getEmail(),k,call.id());
        assertEquals(SecuredOptionStatus.State.BOUGHT_BACK,bought.state());assertEquals(money("-25.00"),bought.netOptionPnl());
        assertEquals(money("40.00"),bought.buybackCost());assertEquals(10,bought.sharesReleased());assertNull(bought.assignmentNetPremium());
        String closeKey="SPEND:PAYMENT:SECURED_CLOSE:"+call.id()+":FULL";
        assertEquals(1,db.update("UPDATE settlement_journal SET amount=16 WHERE user_id=? AND event_key=?",owner.getId(),closeKey));
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),k,call.id())).getStatusCode().value());}
        finally{assertEquals(1,db.update("UPDATE settlement_journal SET amount=17 WHERE user_id=? AND event_key=?",owner.getId(),closeKey));}
        assertEquals(bought,positionStatus.inspect(owner.getEmail(),k,call.id()));
        source.execution="status-expiry-put-open";
        var put=puts.open(owner.getEmail(),new SecuredPutPositions.Request("status-expiry-put","NSE_FO|12345",10));expiryCalendar();
        expiries.expire(owner.getEmail(),pk,put.id());
        var expired=positionStatus.inspect(owner.getEmail(),pk,put.id());
        assertEquals(SecuredOptionStatus.State.EXPIRED_UNASSIGNED,expired.state());assertEquals(money("15.00"),expired.netOptionPnl());
        assertEquals(money("498.00"),expired.collateralReleased());assertNull(expired.buybackCost());assertNull(expired.assignmentNetPremium());
        String expiryKey="RELEASE:SECURED_PUT:"+put.id()+":EXPIRY:FINAL";
        assertEquals(1,db.update("UPDATE settlement_journal SET amount=497 WHERE user_id=? AND event_key=?",owner.getId(),expiryKey));
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),pk,put.id())).getStatusCode().value());}
        finally{assertEquals(1,db.update("UPDATE settlement_journal SET amount=498 WHERE user_id=? AND event_key=?",owner.getId(),expiryKey));}
        assertEquals(expired,positionStatus.inspect(owner.getEmail(),pk,put.id()));
        assertEquals(1,db.update("UPDATE settlement_allocation_events SET amount=497 WHERE user_id=? AND event_key=?",owner.getId(),expiryKey));
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),pk,put.id())).getStatusCode().value());}
        finally{assertEquals(1,db.update("UPDATE settlement_allocation_events SET amount=498 WHERE user_id=? AND event_key=?",owner.getId(),expiryKey));}
        String allocationId=db.queryForObject("SELECT id FROM settlement_allocations WHERE user_id=? AND reference_kind='SECURED_PUT' AND reference_id=?",String.class,owner.getId(),put.id());
        db.update("INSERT INTO settlement_allocation_events(user_id,event_key,allocation_id,action,amount) VALUES(?,?,?,?,?)",owner.getId(),"unexpected-option-event",allocationId,"RELEASE",money("1.00"));
        try{assertEquals(503,assertThrows(ResponseStatusException.class,()->positionStatus.inspect(owner.getEmail(),pk,put.id())).getStatusCode().value());}
        finally{db.update("DELETE FROM settlement_allocation_events WHERE user_id=? AND event_key=?",owner.getId(),"unexpected-option-event");}
        assertEquals(expired,positionStatus.inspect(owner.getEmail(),pk,put.id()));
    }

}
