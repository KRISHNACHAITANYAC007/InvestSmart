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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import com.example.investsmart.security.SecurityAccounts;
import jakarta.servlet.http.Cookie;
import org.springframework.boot.webmvc.test.autoconfigure.*;
import org.springframework.mock.web.*;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:futures-positions;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE","investsmart.paper.derivatives.saved-api-enabled=true","investsmart.paper.derivatives.closure-api-enabled=true","investsmart.paper.derivatives.opening-api-enabled=true"})
@AutoConfigureMockMvc(print=MockMvcPrint.NONE)
@ActiveProfiles("test") @Import(FuturesPositionsTests.Config.class)
class FuturesPositionsTests {
    static final Instant NOW=Instant.parse("2026-12-07T05:00:00Z");
    static final LocalDate DATE=LocalDate.of(2026,12,7);
    static class Source implements FuturesPositions.EvidenceSource{
        volatile boolean unavailable,stale;
        volatile long openingOwner;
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
        @Bean FuturesEarlyClosure futuresClosure(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock c,Source source){
            return new FuturesEarlyClosure(users,db,a,s,c,(id,now)->Optional.ofNullable(source.closure),source::review);
        }
        @Bean FuturesPositionReport futuresReport(UserRepository users,JdbcTemplate db){return new FuturesPositionReport(users,db);}
        @Bean com.example.investsmart.investment.ReviewedFuturesOpening.Source reviewedOpening(Source source){
            return (owner,request,now)->{
                source.openingOwner=owner;
                return source.current(request,now);
            };
        }
        @Bean Source futuresSource(){return new Source();}
        @Bean @Primary Clock futuresClock(Source s){return new Clock(){public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return Clock.fixed(s.now,zone);}public Instant instant(){return s.now;}};}
        @Bean FuturesMarking futuresMarking(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementFunds f,SettlementStatus s,Clock c,Source source){
            return new FuturesMarking(users,db,a,f,s,c,source::mark,source::review);
        }
        @Bean FuturesPositions futuresPositions(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock c,Source source){
            return new FuturesPositions(users,db,a,s,c,source);
        }
    }
    @Autowired UserRepository users;@Autowired JdbcTemplate db;@Autowired SettlementAccounting accounting;@Autowired SettlementStatus settlement;
    @Autowired CombinedFinancialService combinedFinancial;
    @Autowired FuturesEarlyClosure futuresClosure;@Autowired FuturesPositionReport futuresReport;@Autowired FuturesMarking marking;@Autowired SettlementCalendar calendar;
    @Autowired PlatformTransactionManager transactions;@Autowired FuturesPositions positions;@Autowired Source source;
    @Autowired MockMvc mvc;@Autowired SecurityAccounts security;
    User owner,other;
    static BigDecimal money(String value){return new BigDecimal(value);}
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(money("1000.00"));return users.saveAndFlush(u);}
    void initialize(User u){new TransactionTemplate(transactions).executeWithoutResult(s->accounting.prepare(users.findByIdForUpdate(u.getId()).orElseThrow()));}
    @BeforeEach void setup(){source.unavailable=false;source.stale=false;source.now=NOW;source.mark=null;source.closure=null;source.selected=null;source.reviewMissing=false;source.reviewChanges=false;owner=user();other=user();initialize(owner);}
    @AfterEach void cleanup(){for(var u:List.of(owner,other)){db.update("DELETE FROM paper_futures_marks WHERE user_id=?",u.getId());db.update("DELETE FROM paper_futures_positions WHERE user_id=?",u.getId());db.update("DELETE FROM trusted_device_locks WHERE session_id IN (SELECT id FROM auth_sessions WHERE user_id=?)",u.getId());db.update("DELETE FROM auth_sessions WHERE user_id=?",u.getId());db.update("DELETE FROM security_events WHERE user_id=?",u.getId());SettlementTestCleanup.account(db,u.getId());users.deleteById(u.getId());}}
    FuturesPositions.Request req(String id,int units){return new FuturesPositions.Request(id,"NSE_FO|12345",FuturesMarkPolicy.Side.LONG,units);}
    int count(long uid){return db.queryForObject("SELECT COUNT(*) FROM paper_futures_positions WHERE user_id=?",Integer.class,uid);}
    private Cookie cookie(User user){return new Cookie(SecurityAccounts.COOKIE,security.issue(user,new MockHttpServletRequest(),new MockHttpServletResponse()));}
    @Test void savedDerivativeHttpEnforcesOwnershipBoundsAndExactReadOnlyEvidence()throws Exception{
        var p=positions.open(owner.getEmail(),req("futures-http-read-01",10));
        var session=cookie(owner);var foreign=cookie(other);
        String base="/portfolio/saved-derivatives",path=base+"/futures/"+p.id();
        source.unavailable=true;
        var before=settlement.summary(owner.getId());
        mvc.perform(get(path)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(get(path).cookie(foreign)).andExpect(status().isNotFound()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(get(base+"/futures").cookie(foreign)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(base+"/options").cookie(foreign)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(base+"/futures").cookie(session).param("limit","11")).andExpect(status().isBadRequest());
        mvc.perform(get(base+"/futures").cookie(session).param("offset","0","1")).andExpect(status().isBadRequest());
        mvc.perform(get(path).cookie(session).param("ownerId","1")).andExpect(status().isBadRequest());
        mvc.perform(get(base+"/futures/not-a-uuid").cookie(session)).andExpect(status().isBadRequest());
        mvc.perform(get(base+"/futures").cookie(session).param("limit","1")).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(p.id())).andExpect(jsonPath("$[0].reservedMargin").value("600.00"));
        mvc.perform(get(path).cookie(session)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
            .andExpect(jsonPath("$.position.id").value(p.id())).andExpect(jsonPath("$.position.recordedFees").value("2.00"))
            .andExpect(jsonPath("$.marks.length()").value(0)).andExpect(jsonPath("$.completeFinancialHistory").value(false));
        db.update("UPDATE paper_futures_positions SET reserved_margin=reserved_margin+1 WHERE id=?",p.id());
        try{mvc.perform(get(path).cookie(session)).andExpect(status().isServiceUnavailable());}
        finally{db.update("UPDATE paper_futures_positions SET reserved_margin=reserved_margin-1 WHERE id=?",p.id());}
        assertEquals(before,settlement.summary(owner.getId()));assertFalse(settlement.summary(other.getId()).initialized());
    }
    @Test void reviewedOpeningHttpAndSourceFreeRecovery()throws Exception{
        String path="/portfolio/saved-derivatives/futures/openings",key="futures-http-open-01";
        String body="{\"requestId\":\""+key+"\",\"contractKey\":\"NSE_FO|12345\",\"side\":\"LONG\",\"units\":\"10\"}";
        var session=cookie(owner);var foreign=cookie(other);
        mvc.perform(get(path+"/"+key)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(path).cookie(session).contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).param("ownerId","1").contentType("application/json").content(body)).andExpect(status().isBadRequest());
        source.unavailable=true;
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isServiceUnavailable());
        assertEquals(0,count(owner.getId()));
        source.unavailable=false;
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body))
            .andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
            .andExpect(jsonPath("$.requestId").value(key)).andExpect(jsonPath("$.entryPrice").value("100.00"))
            .andExpect(jsonPath("$.initialMargin").value("600.00")).andExpect(jsonPath("$.openingFee").value("2.00"))
            .andExpect(jsonPath("$.detail.position.state").value("OPEN"));
        assertEquals(owner.getId().longValue(),source.openingOwner);
        var before=settlement.summary(owner.getId());source.unavailable=true;source.openingOwner=-1;
        mvc.perform(get(path+"/"+key).cookie(foreign)).andExpect(status().isNotFound());
        mvc.perform(get(path+"/"+key).cookie(session)).andExpect(status().isOk()).andExpect(jsonPath("$.detail.position.units").value(10));
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body))
            .andExpect(status().isOk());
        mvc.perform(post(path).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body.replace("LONG","SHORT")))
            .andExpect(status().isConflict());
        assertEquals(-1,source.openingOwner);assertEquals(1,count(owner.getId()));assertEquals(before,settlement.summary(owner.getId()));
        assertEquals(money("398.00"),before.settled());assertEquals(money("600.00"),before.reserved());
        db.update("UPDATE paper_futures_positions SET reserved_margin=reserved_margin+1 WHERE user_id=?",owner.getId());
        try{mvc.perform(get(path+"/"+key).cookie(session)).andExpect(status().isServiceUnavailable());
            mvc.perform(post(path).cookie(session).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isServiceUnavailable());}
        finally{db.update("UPDATE paper_futures_positions SET reserved_margin=reserved_margin-1 WHERE user_id=?",owner.getId());}
        assertEquals(before,settlement.summary(owner.getId()));assertFalse(settlement.summary(other.getId()).initialized());
    }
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
    @Test void openingDayMarkNextReviewedSessionDeficitAndFinalReleaseReconcile(){
        String version=reviewed();var request=req("futures-mark-path-01",10);var p=positions.open(owner.getEmail(),request);
        markEvidence(version,DATE,"110.00","600.00","0.00",false);
        var first=marking.apply(owner.getId(),p.id(),DATE);assertEquals(money("100.00"),first.variation());assertEquals(money("498.00"),settlement.summary(owner.getId()).settled());
        source.mark=null;assertEquals(first,marking.apply(owner.getId(),p.id(),DATE));
        markEvidence(version,DATE.plusDays(1),"40.00","600.00","0.00",false);
        assertThrows(ResponseStatusException.class,()->marking.apply(owner.getId(),p.id(),DATE.plusDays(1)));
        markEvidence(version,DATE.plusDays(2),"40.00","600.00","0.00",false);
        var loss=marking.apply(owner.getId(),p.id(),DATE.plusDays(2));
        assertEquals(money("-700.00"),loss.variation());assertEquals("MARGIN_DEFICIT",loss.status());
        assertEquals(money("398.00"),loss.marginAfter());assertEquals(money("0.00"),settlement.summary(owner.getId()).settled());
        assertThrows(ResponseStatusException.class,()->positions.open(owner.getEmail(),req("futures-deficit-new1",10)));
        markEvidence(version,DATE.plusDays(10),"50.00","0.00","2.00",true);
        var end=marking.apply(owner.getId(),p.id(),DATE.plusDays(10));
        assertEquals(money("100.00"),end.variation());assertEquals("SETTLED",end.status());assertEquals(money("0.00"),end.marginAfter());
        assertEquals(money("496.00"),settlement.summary(owner.getId()).settled());assertEquals(money("0.00"),settlement.summary(owner.getId()).reserved());
        source.mark=null;assertEquals(end,marking.apply(owner.getId(),p.id(),DATE.plusDays(10)));
        assertThrows(ResponseStatusException.class,()->marking.apply(other.getId(),p.id(),DATE.plusDays(10)));
        assertEquals(3,db.queryForObject("SELECT COUNT(*) FROM paper_futures_marks WHERE user_id=?",Integer.class,owner.getId()));
    }
    @Test void futuresMarginRequiresExactSettledAllocationForMarkCloseAndReport(){
        String version=reviewed();var p=positions.open(owner.getEmail(),req("futures-margin-source-01",10));
        String update="UPDATE settlement_allocations SET source_key=? WHERE user_id=? AND reference_kind=? AND reference_id=?";
        assertEquals(1,db.update(update,"OPENING_SETTLED",owner.getId(),FuturesPositions.KIND,p.id()));
        try{
            markEvidence(version,DATE,"110.00","600.00","0.00",false);
            assertEquals(503,assertThrows(ResponseStatusException.class,()->marking.apply(owner.getId(),p.id(),DATE)).getStatusCode().value());
            source.mark=null;
            closureEvidence(version,p.id(),DATE,"110.00","3.00",10);
            assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresClosure.close(owner.getEmail(),p.id())).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(owner.getEmail(),p.id())).getStatusCode().value());
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_marks WHERE user_id=? AND position_id=?",Integer.class,owner.getId(),p.id()));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_closures WHERE user_id=? AND position_id=?",Integer.class,owner.getId(),p.id()));
            assertEquals(money("398.00"),settlement.summary(owner.getId()).settled());
            assertEquals(money("600.00"),settlement.summary(owner.getId()).reserved());
        }finally{
            db.update(update,"SETTLED",owner.getId(),FuturesPositions.KIND,p.id());
        }
        source.closure=null;
        assertEquals(money("600.00"),futuresReport.read(owner.getEmail(),p.id()).reservedMargin());
        markEvidence(version,DATE,"110.00","600.00","0.00",false);
        assertEquals(money("100.00"),marking.apply(owner.getId(),p.id(),DATE).variation());
        assertEquals(money("498.00"),settlement.summary(owner.getId()).settled());
    }
    @Test void futuresReplayAndNextTransitionRejectCorruptedCashJournal(){
        String version=reviewed();var p=positions.open(owner.getEmail(),req("futures-saved-journal-01",10));
        markEvidence(version,DATE,"110.00","600.00","0.00",false);
        var saved=marking.apply(owner.getId(),p.id(),DATE);
        var balance=settlement.summary(owner.getId());
        String key="CREDIT:FUTURES:"+p.id()+":"+DATE+":GAIN";
        String fingerprint=db.queryForObject("SELECT fingerprint FROM settlement_journal WHERE user_id=? AND event_key=?",String.class,owner.getId(),key);
        assertEquals(1,db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?","0".repeat(64),owner.getId(),key));
        try{
            source.mark=null;
            assertEquals(503,assertThrows(ResponseStatusException.class,()->marking.apply(owner.getId(),p.id(),DATE)).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(owner.getEmail(),p.id())).getStatusCode().value());
            markEvidence(version,DATE.plusDays(2),"120.00","600.00","0.00",false);
            assertEquals(503,assertThrows(ResponseStatusException.class,()->marking.apply(owner.getId(),p.id(),DATE.plusDays(2))).getStatusCode().value());
            source.mark=null;closureEvidence(version,p.id(),DATE.plusDays(2),"120.00","3.00",10);
            assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresClosure.close(owner.getEmail(),p.id())).getStatusCode().value());
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_futures_marks WHERE user_id=? AND position_id=?",Integer.class,owner.getId(),p.id()));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_closures WHERE user_id=? AND position_id=?",Integer.class,owner.getId(),p.id()));
            assertEquals(balance,settlement.summary(owner.getId()));
        }finally{db.update("UPDATE settlement_journal SET fingerprint=? WHERE user_id=? AND event_key=?",fingerprint,owner.getId(),key);}
        source.closure=null;source.mark=null;
        assertEquals(saved,marking.apply(owner.getId(),p.id(),DATE));
        assertEquals(balance,settlement.summary(owner.getId()));
    }
    @Test void futuresSavedClosureRejectsCorruptedVariation(){
        String version=reviewed();var p=positions.open(owner.getEmail(),req("futures-saved-close-01",10));
        closureEvidence(version,p.id(),DATE,"110.00","3.00",10);
        var saved=futuresClosure.close(owner.getEmail(),p.id());source.closure=null;
        var balance=settlement.summary(owner.getId());
        assertEquals(1,db.update("UPDATE paper_futures_closures SET variation=101 WHERE user_id=? AND position_id=?",owner.getId(),p.id()));
        try{
            assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresClosure.close(owner.getEmail(),p.id())).getStatusCode().value());
            assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(owner.getEmail(),p.id())).getStatusCode().value());
            assertEquals(balance,settlement.summary(owner.getId()));
        }finally{db.update("UPDATE paper_futures_closures SET variation=? WHERE user_id=? AND position_id=?",saved.variation(),owner.getId(),p.id());}
        assertEquals(saved,futuresClosure.close(owner.getEmail(),p.id()));assertEquals(balance,settlement.summary(owner.getId()));
    }
    @Test void markHistoryFailureRollsBackAndRetries(){
        String version=reviewed();var p=positions.open(owner.getEmail(),req("futures-mark-retry1",10));
        markEvidence(version,DATE,"110.00","600.00","0.00",false);
        db.execute("ALTER TABLE paper_futures_marks ADD CONSTRAINT synthetic_mark_failure CHECK(mark_price<>110)");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->marking.apply(owner.getId(),p.id(),DATE));}
        finally{db.execute("ALTER TABLE paper_futures_marks DROP CONSTRAINT synthetic_mark_failure");}
        assertEquals(p,positions.inspect(owner.getEmail(),p.id()));assertEquals(money("398.00"),settlement.summary(owner.getId()).settled());
        assertEquals(money("100.00"),marking.apply(owner.getId(),p.id(),DATE).variation());
    }
    @Test void orphanFuturesOpeningAndJournalCannotCertifyEmptyCombinedTotals(){
        var p=positions.open(owner.getEmail(),req("futures-orphan-0001",10));
        var from=NOW.minusSeconds(1);var to=NOW.plusSeconds(60);
        assertEquals(1,combinedFinancial.read(owner.getEmail(),from,to).futures().positionCount());
        // No foreign key connects the cash ledger to the position. Simulate a missing saved position.
        db.update("DELETE FROM paper_futures_positions WHERE user_id=? AND id=?",owner.getId(),p.id());
        var before=settlement.summary(owner.getId());
        assertTrue(FuturesPositionReport.hasOrphanFinancialEvidence(db,owner.getId()));
        var invalid=combinedFinancial.read(owner.getEmail(),from,to).futures();
        assertEquals("INCOMPLETE_EVIDENCE",invalid.status().name());
        assertNull(invalid.postedVariation());assertNull(invalid.recordedFees());assertNull(invalid.reservedMargin());
        assertEquals(0,combinedFinancial.read(other.getEmail(),from,to).futures().positionCount());
        assertEquals(before,settlement.summary(owner.getId()));
    }

    @Test void orphanFuturesVariationEventCannotCertifyEmptyCombinedTotals(){
        String key="CREDIT:FUTURES:"+UUID.randomUUID()+":"+DATE+":GAIN";
        new TransactionTemplate(transactions).executeWithoutResult(tx->{
            var u=users.findByIdForUpdate(owner.getId()).orElseThrow();
            accounting.credit(u,key.substring("CREDIT:".length()),money("1.00"));
        });
        var invalid=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(60)).futures();
        assertEquals("INCOMPLETE_EVIDENCE",invalid.status().name());assertNull(invalid.postedVariation());
        assertEquals(0,combinedFinancial.read(other.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(60)).futures().positionCount());
    }

    @Test void selectedPositionReportReconcilesRecordedVariationFeesAndRejectsMissingEvidence(){
        String version=reviewed();var p=positions.open(owner.getEmail(),req("futures-report-0001",10));
        var opening=futuresReport.read(owner.getEmail(),p.id());assertEquals(money("-2.00"),opening.postedVariationLessFees());assertEquals(money("600.00"),opening.reservedMargin());assertTrue(opening.marks().isEmpty());
        markEvidence(version,DATE,"110.00","600.00","0.00",false);marking.apply(owner.getId(),p.id(),DATE);
        markEvidence(version,DATE.plusDays(2),"40.00","600.00","0.00",false);marking.apply(owner.getId(),p.id(),DATE.plusDays(2));
        markEvidence(version,DATE.plusDays(10),"50.00","0.00","2.00",true);marking.apply(owner.getId(),p.id(),DATE.plusDays(10));
        var report=futuresReport.read(owner.getEmail(),p.id());
        assertEquals(money("-500.00"),report.postedVariation());assertEquals(money("4.00"),report.recordedFees());
        assertEquals(money("-504.00"),report.postedVariationLessFees());assertEquals(money("0.00"),report.reservedMargin());
        assertEquals(3,report.marks().size());assertFalse(report.completeFinancialHistory());assertEquals("SETTLED",report.status());
        var combined=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(86400L*30));
        assertEquals(1,combined.futures().positionCount());assertEquals(3,combined.futures().markCount());
        assertEquals(report.postedVariation(),combined.futures().postedVariation());
        assertEquals(report.recordedFees(),combined.futures().recordedFees());
        assertEquals(report.postedVariationLessFees(),combined.futures().postedVariationLessFees());
        assertEquals(report.reservedMargin(),combined.futures().reservedMargin());
        assertEquals(0,combinedFinancial.read(other.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(60)).futures().positionCount());
        assertEquals(404,assertThrows(ResponseStatusException.class,()->futuresReport.read(other.getEmail(),p.id())).getStatusCode().value());
        db.update("UPDATE paper_futures_marks SET mark_fee=3 WHERE position_id=? AND final_settlement=TRUE",p.id());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(owner.getEmail(),p.id())).getStatusCode().value());
        var invalid=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(86400L*30)).futures();
        assertEquals("INCOMPLETE_EVIDENCE",invalid.status().name());assertNull(invalid.postedVariation());assertNull(invalid.recordedFees());
        db.update("UPDATE paper_futures_marks SET mark_fee=2 WHERE position_id=? AND final_settlement=TRUE",p.id());
        assertEquals(report,futuresReport.read(owner.getEmail(),p.id()));
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",owner.getId(),"CREDIT:FUTURES:"+p.id()+":"+DATE+":GAIN");
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(owner.getEmail(),p.id())).getStatusCode().value());
    }
    void closureEvidence(String version,String id,LocalDate date,String price,String fee,int units){
        Instant open=date.atTime(9,15).atZone(SettlementCalendar.INDIA).toInstant(),close=date.atTime(15,30).atZone(SettlementCalendar.INDIA).toInstant();
        Instant execution=open.plusSeconds(7200);source.now=execution.plusSeconds(120);
        source.closure=new FuturesEarlyClosure.Evidence(id,"NSE_FO|12345","synthetic-contract",FuturesMarkPolicy.Side.SHORT,units,
            date,money(price),money(fee),version,"synthetic-executed-close",true,open,close,execution,execution.plusSeconds(60));
    }
    @Test void earlyClosureRequiresReviewedFullExecutionAndCannotMarkAgain(){
        String version=reviewed();var request=req("futures-close-0001",10);var p=positions.open(owner.getEmail(),request);
        assertThrows(ResponseStatusException.class,()->futuresClosure.close(owner.getEmail(),p.id()));
        closureEvidence(version,p.id(),DATE,"110.00","3.00",5);
        assertThrows(ResponseStatusException.class,()->futuresClosure.close(owner.getEmail(),p.id()));
        closureEvidence(version,p.id(),DATE.plusDays(2),"110.00","3.00",10);
        assertThrows(ResponseStatusException.class,()->futuresClosure.close(owner.getEmail(),p.id()));
        closureEvidence(version,p.id(),DATE,"110.00","3.00",10);
        assertEquals(404,assertThrows(ResponseStatusException.class,()->futuresClosure.close(other.getEmail(),p.id())).getStatusCode().value());
        var closed=futuresClosure.close(owner.getEmail(),p.id());assertEquals(money("100.00"),closed.variation());assertEquals(money("600.00"),closed.releasedMargin());
        source.closure=null;assertEquals(closed,futuresClosure.close(owner.getEmail(),p.id()));
        assertEquals("CLOSED",positions.inspect(owner.getEmail(),p.id()).status());assertEquals(money("0.00"),positions.open(owner.getEmail(),request).reservedMargin());
        assertEquals(money("1095.00"),settlement.summary(owner.getId()).settled());assertEquals(money("0.00"),settlement.summary(owner.getId()).reserved());
        var report=futuresReport.read(owner.getEmail(),p.id());assertEquals("CLOSED",report.status());assertEquals(money("95.00"),report.postedVariationLessFees());assertNotNull(report.closure());
        markEvidence(version,DATE,"110.00","600.00","0.00",false);
        assertThrows(ResponseStatusException.class,()->marking.apply(owner.getId(),p.id(),DATE));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_marks WHERE position_id=?",Integer.class,p.id()));
    }
    @Test void guardedFutureClosureHttpRejectsClientEvidenceAndReplaysTerminalWithoutSource()throws Exception{
        String version=reviewed();var p=positions.open(owner.getEmail(),req("futures-http-close-01",10));
        String route="/portfolio/saved-derivatives/futures/"+p.id()+"/close";
        var session=cookie(owner);var foreign=cookie(other);
        var cash=settlement.summary(owner.getId());
        mvc.perform(post(route).with(csrf().asHeader())).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(route).cookie(session)).andExpect(status().isForbidden());
        mvc.perform(post(route).cookie(foreign).with(csrf().asHeader())).andExpect(status().isNotFound());
        mvc.perform(post(route).cookie(session).with(csrf().asHeader()).contentType("application/json").content("{\"price\":100}")).andExpect(status().isBadRequest());
        mvc.perform(post(route).cookie(session).with(csrf().asHeader()).param("units","10")).andExpect(status().isBadRequest());
        mvc.perform(post(route).cookie(session).with(csrf().asHeader())).andExpect(status().isServiceUnavailable());
        assertEquals(cash,settlement.summary(owner.getId()));
        closureEvidence(version,p.id(),DATE,"110.00","3.00",10);
        mvc.perform(post(route).cookie(session).with(csrf().asHeader())).andExpect(status().isOk())
            .andExpect(jsonPath("$.position.state").value("CLOSED")).andExpect(jsonPath("$.position.postedVariationLessFees").value("95.00"))
            .andExpect(jsonPath("$.position.reservedMargin").value("0.00"));
        int journal=db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=?",Integer.class,owner.getId());
        source.closure=null;
        mvc.perform(post(route).cookie(session).with(csrf().asHeader())).andExpect(status().isOk()).andExpect(jsonPath("$.position.state").value("CLOSED"));
        assertEquals(journal,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=?",Integer.class,owner.getId()));
        assertEquals(money("1095.00"),settlement.summary(owner.getId()).settled());
    }
    @Test void earlyClosureAfterDeficitRetainsExistingMarksAndReleasesOnlyRemainingMargin(){
        String version=reviewed();var p=positions.open(owner.getEmail(),req("futures-close-0002",10));
        markEvidence(version,DATE,"40.00","600.00","0.00",false);var mark=marking.apply(owner.getId(),p.id(),DATE);
        assertEquals("MARGIN_DEFICIT",mark.status());assertEquals(money("398.00"),mark.marginAfter());
        closureEvidence(version,p.id(),DATE.plusDays(2),"30.00","2.00",10);
        var closed=futuresClosure.close(owner.getEmail(),p.id());assertEquals(money("-100.00"),closed.variation());assertEquals(money("298.00"),closed.releasedMargin());
        assertEquals(money("296.00"),settlement.summary(owner.getId()).settled());
        assertEquals(money("-704.00"),futuresReport.read(owner.getEmail(),p.id()).postedVariationLessFees());
        source.mark=null;assertEquals(mark,marking.apply(owner.getId(),p.id(),DATE));
        assertEquals("CLOSED",positions.inspect(owner.getEmail(),p.id()).status());
    }
    @Test void shortClosureDebtAndInsertFailureAreAtomic(){
        String version=reviewed();var request=new FuturesPositions.Request("futures-short-close1","NSE_FO|12345",FuturesMarkPolicy.Side.SHORT,10);
        var p=positions.open(owner.getEmail(),request);var before=futuresReport.read(owner.getEmail(),p.id());
        closureEvidence(version,p.id(),DATE,"220.00","3.00",10);
        var e=source.closure;
        source.closure=new FuturesEarlyClosure.Evidence(e.positionId(),e.contractKey(),e.contractVersion(),FuturesMarkPolicy.Side.LONG,e.units(),e.date(),e.price(),e.fee(),e.calendarVersion(),e.executionVersion(),e.cashSettlementPosted(),e.sessionOpen(),e.sessionClose(),e.executedAt(),e.publishedAt());
        db.execute("ALTER TABLE paper_futures_closures ADD CONSTRAINT synthetic_close_failure CHECK(close_price<>220)");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->futuresClosure.close(owner.getEmail(),p.id()));}
        finally{db.execute("ALTER TABLE paper_futures_closures DROP CONSTRAINT synthetic_close_failure");}
        assertEquals(before,futuresReport.read(owner.getEmail(),p.id()));assertEquals(p,positions.inspect(owner.getEmail(),p.id()));
        assertEquals(money("398.00"),settlement.summary(owner.getId()).settled());assertEquals(money("600.00"),settlement.summary(owner.getId()).reserved());
        var result=futuresClosure.close(owner.getEmail(),p.id());assertEquals(money("-1200.00"),result.variation());assertEquals(money("0.00"),result.releasedMargin());
        var report=futuresReport.read(owner.getEmail(),p.id());assertEquals(money("600.00"),report.closure().uncoveredLoss());
        assertEquals(money("-1205.00"),report.postedVariationLessFees());assertEquals(money("-205.00"),settlement.summary(owner.getId()).settled());
        assertEquals(money("0.00"),settlement.summary(owner.getId()).purchasable());
        source.now=NOW;assertThrows(ResponseStatusException.class,()->positions.open(owner.getEmail(),req("futures-debt-new01",10)));
    }
    @Test void boundedRecoveryWaitsForEvidenceAndReplenishesDeficitOnNextReviewedMark(){
        String version=reviewed();var p=positions.open(owner.getEmail(),req("futures-worker-0001",10));
        var worker=new FuturesMarkWorker(db,marking,new Clock(){public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId z){return Clock.fixed(source.now,z);}public Instant instant(){return source.now;}});
        assertThrows(IllegalArgumentException.class,()->worker.run(0,null));
        assertEquals(1,worker.run(100,null).waiting());
        markEvidence(version,DATE,"40.00","600.00","0.00",false);
        assertEquals(1,worker.run(100,null).marked());assertEquals("MARGIN_DEFICIT",positions.inspect(owner.getEmail(),p.id()).status());
        assertEquals(1,worker.run(100,null).waiting());
        markEvidence(version,DATE.plusDays(2),"70.00","600.00","0.00",false);
        assertEquals(1,worker.run(100,null).marked());assertEquals("OPEN",positions.inspect(owner.getEmail(),p.id()).status());
        assertEquals(money("600.00"),settlement.summary(owner.getId()).reserved());assertEquals(money("98.00"),settlement.summary(owner.getId()).settled());
        markEvidence(version,DATE.plusDays(10),"70.00","0.00","0.00",true);
        assertEquals(1,worker.run(100,null).marked());assertEquals("SETTLED",positions.inspect(owner.getEmail(),p.id()).status());
        assertEquals(0,worker.run(100,null).selected());assertEquals(money("698.00"),settlement.summary(owner.getId()).settled());
    }
    @Test void insertFailureRollsBackMarginAndFee(){
        db.execute("ALTER TABLE paper_futures_positions ADD CONSTRAINT synthetic_futures_failure CHECK(units<>10)");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->positions.open(owner.getEmail(),req("futures-request-0006",10)));}
        finally{db.execute("ALTER TABLE paper_futures_positions DROP CONSTRAINT synthetic_futures_failure");}
        assertEquals(0,count(owner.getId()));assertEquals(money("1000.00"),settlement.summary(owner.getId()).settled());assertEquals(money("0.00"),settlement.summary(owner.getId()).reserved());
        assertEquals(money("600.00"),positions.open(owner.getEmail(),req("futures-request-0006",10)).reservedMargin());
    }
    @Test void storedDecisionReconciliationDetectsCorruptionAndReportsUnknownWithoutInventingReviews(){
        String version=reviewed();var p=positions.open(owner.getEmail(),req("futures-proof-0001",10));
        markEvidence(version,DATE,"110.00","600.00","0.00",false);marking.apply(owner.getId(),p.id(),DATE);
        var report=futuresReport.read(owner.getEmail(),p.id());
        assertTrue(report.limitation().contains("1 reconciled, 0 unknown"));
        String digest=db.queryForObject("SELECT evidence_sha256 FROM paper_futures_decisions WHERE position_id=?",String.class,p.id());
        db.update("UPDATE paper_futures_decisions SET evidence_sha256=? WHERE position_id=?","0".repeat(64),p.id());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(owner.getEmail(),p.id())).getStatusCode().value());
        db.update("UPDATE paper_futures_decisions SET evidence_sha256=? WHERE position_id=?",digest,p.id());
        db.update("UPDATE paper_futures_marks SET mark_version='changed' WHERE position_id=?",p.id());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(owner.getEmail(),p.id())).getStatusCode().value());
        db.update("UPDATE paper_futures_marks SET mark_version='synthetic-mark' WHERE position_id=?",p.id());
        assertEquals(report,futuresReport.read(owner.getEmail(),p.id()));
        db.update("UPDATE paper_futures_decisions SET review_version='changed' WHERE position_id=?",p.id());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(owner.getEmail(),p.id())).getStatusCode().value());
        db.update("UPDATE paper_futures_decisions SET review_version='synthetic-review' WHERE position_id=?",p.id());
        assertEquals(report,futuresReport.read(owner.getEmail(),p.id()));
        assertEquals(digest,db.queryForObject("SELECT decision_sha256 FROM paper_futures_marks WHERE position_id=?",String.class,p.id()));
        db.update("UPDATE paper_futures_marks SET decision_sha256=NULL WHERE position_id=?",p.id());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(owner.getEmail(),p.id())).getStatusCode().value());
        db.update("UPDATE paper_futures_marks SET decision_sha256=? WHERE position_id=?",digest,p.id());
        db.update("DELETE FROM paper_futures_decisions WHERE position_id=?",p.id());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresReport.read(owner.getEmail(),p.id())).getStatusCode().value());
        var before=settlement.summary(owner.getId());
        source.mark=null;source.reviewMissing=true;
        assertEquals(503,assertThrows(ResponseStatusException.class,()->marking.apply(owner.getId(),p.id(),DATE)).getStatusCode().value());
        source.reviewMissing=false;
        markEvidence(version,DATE.plusDays(2),"120.00","600.00","0.00",false);
        assertEquals(503,assertThrows(ResponseStatusException.class,()->marking.apply(owner.getId(),p.id(),DATE.plusDays(2))).getStatusCode().value());
        closureEvidence(version,p.id(),DATE.plusDays(2),"120.00","3.00",10);
        source.mark=null;
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresClosure.close(owner.getEmail(),p.id())).getStatusCode().value());
        assertEquals(before,settlement.summary(owner.getId()));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_futures_marks WHERE position_id=?",Integer.class,p.id()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_closures WHERE position_id=?",Integer.class,p.id()));
        // Explicitly model unmarked pre-upgrade history, not an inferred or fabricated review.
        db.update("UPDATE paper_futures_marks SET decision_sha256=NULL WHERE position_id=?",p.id());
        var unknown=futuresReport.read(owner.getEmail(),p.id());
        assertTrue(unknown.limitation().contains("0 reconciled, 1 unknown"));
        assertEquals(report.postedVariation(),unknown.postedVariation());
        source.reviewMissing=true;source.closure=null;
        assertEquals(money("100.00"),marking.apply(owner.getId(),p.id(),DATE).variation());
        assertEquals(before,settlement.summary(owner.getId()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_decisions WHERE position_id=?",Integer.class,p.id()));
    }
    @Test void unresolvedOrChangedTransitionReviewCannotMutatePaperFunds(){
        String version=reviewed();var p=positions.open(owner.getEmail(),req("futures-review-0001",10));
        closureEvidence(version,p.id(),DATE,"120.00","3.00",10);
        markEvidence(version,DATE,"110.00","600.00","0.00",false);
        var before=futuresReport.read(owner.getEmail(),p.id());
        var cash=settlement.summary(owner.getId());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->marking.apply(owner.getId(),p.id(),DATE)).getStatusCode().value());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresClosure.close(owner.getEmail(),p.id())).getStatusCode().value());
        source.selected=FuturesTransitionReview.Action.MARK;source.reviewChanges=true;
        assertEquals(503,assertThrows(ResponseStatusException.class,()->marking.apply(owner.getId(),p.id(),DATE)).getStatusCode().value());
        source.reviewChanges=false;source.reviewMissing=true;
        assertEquals(503,assertThrows(ResponseStatusException.class,()->marking.apply(owner.getId(),p.id(),DATE)).getStatusCode().value());
        assertEquals(before,futuresReport.read(owner.getEmail(),p.id()));assertEquals(cash,settlement.summary(owner.getId()));
        source.reviewMissing=false;
        assertEquals(503,assertThrows(ResponseStatusException.class,()->futuresClosure.close(owner.getEmail(),p.id())).getStatusCode().value());
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_decisions WHERE user_id=?",Integer.class,owner.getId()));
        db.execute("ALTER TABLE paper_futures_decisions ADD CONSTRAINT synthetic_review_failure CHECK(review_version<>'synthetic-review')");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->marking.apply(owner.getId(),p.id(),DATE));}
        finally{db.execute("ALTER TABLE paper_futures_decisions DROP CONSTRAINT synthetic_review_failure");}
        assertEquals(before,futuresReport.read(owner.getEmail(),p.id()));assertEquals(cash,settlement.summary(owner.getId()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_marks WHERE position_id=?",Integer.class,p.id()));
        var expected=source.review(FuturesTransitionReview.Proposal.mark(owner.getId(),p.id(),source.mark),source.now).orElseThrow();
        var mark=marking.apply(owner.getId(),p.id(),DATE);assertEquals(money("100.00"),mark.variation());
        var evidence=db.queryForMap("SELECT selected_action,review_version,evidence_payload,evidence_sha256 FROM paper_futures_decisions WHERE user_id=? AND position_id=?",owner.getId(),p.id());
        String payload=FuturesTransitionReview.payload(expected);
        assertEquals("MARK",evidence.get("selected_action"));assertEquals("synthetic-review",evidence.get("review_version"));
        assertEquals(payload,evidence.get("evidence_payload"));assertEquals(FuturesTransitionReview.digest(payload),evidence.get("evidence_sha256"));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_futures_decisions WHERE user_id=? AND position_id=?",Integer.class,other.getId(),p.id()));
        source.reviewMissing=true;source.mark=null;assertEquals(mark,marking.apply(owner.getId(),p.id(),DATE));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_futures_decisions WHERE position_id=?",Integer.class,p.id()));
    }
}
