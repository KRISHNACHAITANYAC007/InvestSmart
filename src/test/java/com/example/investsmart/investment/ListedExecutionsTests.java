package com.example.investsmart.investment;

import com.example.investsmart.entity.User;
import com.example.investsmart.security.SecurityAccounts;
import jakarta.servlet.http.Cookie;
import org.springframework.boot.webmvc.test.autoconfigure.*;
import org.springframework.mock.web.*;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.*;
import java.math.*;
import java.time.*;
import java.util.*;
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

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:listed-executions;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE","investsmart.paper.listed.api-enabled=true","investsmart.paper.listed.write-enabled=true"})
@AutoConfigureMockMvc(print=MockMvcPrint.NONE)
@ActiveProfiles("test") @Import(ListedExecutionsTests.Config.class)
class ListedExecutionsTests {
    static final LocalDate TRADE=LocalDate.of(2026,12,7),SETTLED=TRADE.plusDays(2);
    static final Instant NOW=Instant.parse("2026-12-09T05:00:00Z");
    static final String ETF="NSE_EQ|INE000000001",BOND="NSE_EQ|INE000000002";
    static BigDecimal n(String s){return new BigDecimal(s);}
    static class Source implements ListedExecutions.Source{
        volatile ListedExecutions.Review review;
        volatile ListedExecutions.Cancellation cancellation;
        Runnable afterDeliveryRead,afterCancellationRead;
        public Optional<ListedExecutions.Cancellation> cancellation(long owner,ListedExecutions.Request request,Instant now){
            var result=Optional.ofNullable(cancellation);if(afterCancellationRead!=null)afterCancellationRead.run();return result;
        }
        public Optional<ListedExecutions.Review> current(long owner,ListedExecutions.Request request,Instant now){
            var result=Optional.ofNullable(review);if(afterDeliveryRead!=null)afterDeliveryRead.run();return result;
        }
    }
    static class CouponSource implements BondCoupons.Source{
        BondCoupons.EntitlementReview entitlement;BondCoupons.PaymentReview payment;
        public Optional<BondCoupons.EntitlementReview> entitlement(long owner,BondCoupons.Request r,Instant now){return Optional.ofNullable(entitlement);}
        public Optional<BondCoupons.PaymentReview> payment(long owner,BondCoupons.Request r,Instant now){return Optional.ofNullable(payment);}
    }
    static class RedemptionSource implements BondRedemptions.Source{
        BondRedemptions.Review review;
        public Optional<BondRedemptions.Review> current(long owner,BondRedemptions.Request r,Instant now){return Optional.ofNullable(review);}
    }
    @TestConfiguration static class Config{
        @Bean RedemptionSource redemptionSource(){return new RedemptionSource();}
        @Bean BondRedemptions redemptions(UserRepository u,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock clock,RedemptionSource source){
            return new BondRedemptions(u,db,a,s,clock,source);
        }
        @Bean CouponSource couponSource(){return new CouponSource();}
        @Bean BondCoupons coupons(UserRepository u,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,ListedExecutions listed,Clock clock,CouponSource source){
            return new BondCoupons(u,db,a,s,listed,clock,source);
        }
        @Bean Source listedSource(){return new Source();}
        @Bean @Primary Clock listedClock(){return Clock.fixed(NOW,ZoneOffset.UTC);}
        @Bean ListedExecutions listed(UserRepository users,JdbcTemplate db,SettlementAccounting a,SettlementStatus s,Clock c,Source source){return new ListedExecutions(users,db,a,s,c,source);}
    }
    @Autowired com.example.investsmart.settlement.CombinedFinancialService combinedFinancial;
    @Autowired BondRedemptions redemptions;@Autowired RedemptionSource redemptionSource;
    @Autowired BondCoupons coupons;@Autowired CouponSource couponSource;
    @Autowired ListedExecutions listed;@Autowired Source source;@Autowired UserRepository users;@Autowired JdbcTemplate db;
    @Autowired SettlementAccounting accounting;@Autowired SettlementStatus settlement;@Autowired PlatformTransactionManager transactions;
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setRole("USER");u.setEmailVerified(true);u.setVirtualBalance(n("1000.00"));u=users.saveAndFlush(u);
        long id=u.getId();new TransactionTemplate(transactions).executeWithoutResult(t->accounting.prepare(users.findByIdForUpdate(id).orElseThrow()));return u;}
    ListedExecutions.Request req(String id,boolean bond,ListedExecutions.Side side,int units){
        return new ListedExecutions.Request(id,bond?ListedInvestmentPreview.Product.BOND:ListedInvestmentPreview.Product.ETF,bond?BOND:ETF,side,units);
    }
    void review(User u,ListedExecutions.Request r,String execution,String price,String fees,boolean posted){
        boolean bond=r.product()==ListedInvestmentPreview.Product.BOND;
        var e=new ListedInvestmentPreview.Evidence(r.product(),r.key(),r.key().substring(7),true,bond?2:1,100,
            bond?ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT:ListedInvestmentPreview.Basis.INR_PER_UNIT,n(price),TRADE,SETTLED,bond?TRADE.plusYears(2):null);
        source.review=new ListedExecutions.Review(u.getId(),r,execution,e,n(fees),"terms","execution","calendar",NOW.minusSeconds(172800),NOW,posted);
    }
    void cash(User u,String amount){assertEquals(n(amount),settlement.summary(u.getId()).settled());}
    int rejected(Runnable action){return assertThrows(ResponseStatusException.class,action::run).getStatusCode().value();}
    @Autowired MockMvc mvc;@Autowired SecurityAccounts security;
    private static final String LISTED_HTTP="/investments/listed-executions";
    private Cookie listedCookie(User u){return new Cookie(SecurityAccounts.COOKIE,security.issue(u,new MockHttpServletRequest(),new MockHttpServletResponse()));}
    private String listedBody(ListedExecutions.Request r){
        return String.format("{\"requestId\":\"%s\",\"product\":\"%s\",\"instrumentKey\":\"%s\",\"side\":\"%s\",\"units\":\"%d\"}",r.requestId(),r.product(),r.key(),r.side(),r.units());
    }
    private void pendingReview(User u,ListedExecutions.Request r,String execution,String price,String fees){
        review(u,r,execution,price,fees,false);var v=source.review;
        source.review=new ListedExecutions.Review(v.owner(),v.request(),v.executionId(),v.evidence(),v.fees(),v.termsVersion(),v.executionVersion(),v.calendarVersion(),v.executedAt(),null,false);
    }
    @Test void listedHttpReviewedReservationDeliveryAndExactSourceFreeRecovery()throws Exception{
        var u=user();var other=user();var a=listedCookie(u);var b=listedCookie(other);
        var r=req("listed-http-buy-001",false,ListedExecutions.Side.BUY,4);String body=listedBody(r);
        source.review=null;source.cancellation=null;
        try{
            mvc.perform(post(LISTED_HTTP+"/stage").cookie(a).contentType("application/json").content(body)).andExpect(status().isForbidden());
            mvc.perform(post(LISTED_HTTP+"/stage").cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isServiceUnavailable()).andExpect(header().string("Cache-Control","no-store"));
            cash(u,"1000.00");
            pendingReview(u,r,"http-etf-buy","100.00","2.00");
            mvc.perform(post(LISTED_HTTP+"/stage").cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING")).andExpect(jsonPath("$.cash").value("402.00")).andExpect(jsonPath("$.units").value("4"));
            cash(u,"598.00");assertEquals(0,listed.holding(u.getEmail(),r.product(),ETF.substring(7)));
            source.review=null;
            mvc.perform(get(LISTED_HTTP+"/requests/"+r.requestId()).cookie(a)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.status").value("PENDING"));
            mvc.perform(get(LISTED_HTTP+"/requests/"+r.requestId()).cookie(b)).andExpect(status().isNotFound());
            mvc.perform(post(LISTED_HTTP+"/apply").cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isServiceUnavailable());
            review(u,r,"http-etf-buy","100.00","2.00",true);
            mvc.perform(post(LISTED_HTTP+"/apply").cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("POSTED")).andExpect(jsonPath("$.gross").value("400.00"));
            source.review=null;
            mvc.perform(post(LISTED_HTTP+"/apply").cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("POSTED"));
            mvc.perform(get(LISTED_HTTP+"/requests/"+r.requestId()).cookie(a)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("POSTED"));
            mvc.perform(get(LISTED_HTTP).cookie(a).param("product","ETF").param("isin",ETF.substring(7)).param("limit","1")).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.rows.length()").value(1)).andExpect(jsonPath("$.rows[0].status").value("POSTED"));
            mvc.perform(get(LISTED_HTTP).cookie(b).param("product","ETF").param("isin",ETF.substring(7))).andExpect(status().isOk()).andExpect(jsonPath("$.rows.length()").value(0));
            mvc.perform(get(LISTED_HTTP).cookie(a).param("product","ETF").param("isin",ETF.substring(7)).param("limit","51")).andExpect(status().isBadRequest());
            mvc.perform(get(LISTED_HTTP).cookie(a).param("product","ETF").param("isin",ETF.substring(7)).param("limit","1","2")).andExpect(status().isBadRequest());
            cash(u,"598.00");cash(other,"1000.00");assertEquals(4,listed.holding(u.getEmail(),r.product(),ETF.substring(7)));
        }finally{source.review=null;source.cancellation=null;}
    }
    @Test void listedHttpBondCancellationAndClientAuthorityRejection()throws Exception{
        var u=user();var other=user();var a=listedCookie(u);var b=listedCookie(other);
        var r=req("listed-http-bond-01",true,ListedExecutions.Side.BUY,2);String body=listedBody(r);
        source.review=null;source.cancellation=null;
        try{
            mvc.perform(post(LISTED_HTTP+"/stage").cookie(a).with(csrf().asHeader()).contentType("application/json").content(body.replace("}",",\"price\":\"1.00\"}"))).andExpect(status().isBadRequest());
            mvc.perform(get(LISTED_HTTP+"/requests/"+r.requestId()+"?owner=1").cookie(a)).andExpect(status().isBadRequest());
            pendingReview(u,r,"http-bond-buy","200.00","1.00");
            mvc.perform(post(LISTED_HTTP+"/stage").cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.product").value("BOND")).andExpect(jsonPath("$.status").value("PENDING"));
            cash(u,"599.00");source.review=null;
            mvc.perform(post(LISTED_HTTP+"/cancel").cookie(b).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isNotFound());
            mvc.perform(post(LISTED_HTTP+"/cancel").cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isServiceUnavailable());
            cash(u,"599.00");
            source.cancellation=new ListedExecutions.Cancellation(u.getId(),r,"http-bond-buy","http-cancel-reviewed",NOW);
            mvc.perform(post(LISTED_HTTP+"/cancel").cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
            source.cancellation=null;
            mvc.perform(post(LISTED_HTTP+"/cancel").cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
            mvc.perform(get(LISTED_HTTP+"/requests/"+r.requestId()).cookie(a)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
            cash(u,"1000.00");cash(other,"1000.00");assertEquals(0,listed.holding(u.getEmail(),r.product(),BOND.substring(7)));
        }finally{source.review=null;source.cancellation=null;}
    }
    @Test void lockedListedSessionCannotReadOrReleasePendingCash()throws Exception{
        var u=user();var other=user();var a=listedCookie(u);var b=listedCookie(other);
        var r=req("listed-http-locked-01",false,ListedExecutions.Side.BUY,4);String body=listedBody(r);long uid=u.getId();
        try{
            pendingReview(u,r,"locked-etf-buy","100.00","2.00");
            mvc.perform(post(LISTED_HTTP+"/stage").cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk());
            String sid=db.queryForObject("SELECT id FROM auth_sessions WHERE user_id=?",String.class,uid);
            db.update("INSERT INTO trusted_device_locks(session_id,locked_at) VALUES(?,?)",sid,java.sql.Timestamp.from(NOW));
            source.cancellation=new ListedExecutions.Cancellation(uid,r,"locked-etf-buy","locked-cancel-reviewed",NOW);
            for(String endpoint:List.of(LISTED_HTTP+"?product=ETF&isin="+ETF.substring(7),LISTED_HTTP+"/requests/"+r.requestId()))
                mvc.perform(get(endpoint).cookie(a)).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
            for(String operation:List.of("stage","apply","cancel"))
                mvc.perform(post(LISTED_HTTP+"/"+operation).cookie(a).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isLocked()).andExpect(header().string("Cache-Control","no-store"));
            cash(u,"598.00");cash(other,"1000.00");assertEquals(n("402.00"),settlement.summary(uid).reserved());
            assertEquals(0,listed.holding(u.getEmail(),r.product(),ETF.substring(7)));
            var fresh=listedCookie(u);
            mvc.perform(get(LISTED_HTTP+"/requests/"+r.requestId()).cookie(fresh)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"));
            mvc.perform(post(LISTED_HTTP+"/cancel").cookie(fresh).with(csrf().asHeader()).contentType("application/json").content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
            mvc.perform(get(LISTED_HTTP+"/requests/"+r.requestId()).cookie(b)).andExpect(status().isNotFound());
            cash(u,"1000.00");assertEquals(n("0.00"),settlement.summary(uid).reserved());
        }finally{source.review=null;source.cancellation=null;}
    }
    @Test void etfBuySellReplayAndOwnership(){
        var u=user();var foreign=user();var buy=req("listed-etf-buy-001",false,ListedExecutions.Side.BUY,4);review(u,buy,"etf-buy","100.00","2.00",true);
        var p=listed.apply(u.getEmail(),buy);cash(u,"598.00");assertEquals(4,listed.holding(u.getEmail(),buy.product(),ETF.substring(7)));
        assertEquals(404,rejected(()->listed.inspect(foreign.getEmail(),p.id())));
        source.review=null;assertEquals(p,listed.apply(u.getEmail(),buy));cash(u,"598.00");
        var wrong=req(buy.requestId(),false,ListedExecutions.Side.BUY,3);assertEquals(409,rejected(()->listed.apply(u.getEmail(),wrong)));
        var sell=req("listed-etf-sell-01",false,ListedExecutions.Side.SELL,2);review(u,sell,"etf-sell","110.00","1.00",true);
        assertEquals(n("219.00"),listed.apply(u.getEmail(),sell).cash());cash(u,"817.00");assertEquals(2,listed.holding(u.getEmail(),buy.product(),ETF.substring(7)));
        var excess=req("listed-etf-sell-02",false,ListedExecutions.Side.SELL,3);review(u,excess,"etf-excess","110.00","1.00",true);
        assertEquals(503,rejected(()->listed.apply(u.getEmail(),excess)));cash(u,"817.00");cash(foreign,"1000.00");
    }
    @Test void stageAcknowledgementRollsBackWithReservationAndReplaysTerminalEvidence(){
        var u=user();var other=user();var r=req("listed-atomic-ack-01",false,ListedExecutions.Side.BUY,4);
        try{
            pendingReview(u,r,"atomic-ack","100.00","2.00");
            new TransactionTemplate(transactions).executeWithoutResult(t->{
                var saved=listed.stageSaved(u.getEmail(),r);assertNull(saved.posted());assertEquals("PENDING",saved.pending().status());
                t.setRollbackOnly();
            });
            cash(u,"1000.00");assertEquals(404,rejected(()->listed.inspectRequest(u.getEmail(),r.requestId())));
            var pending=listed.stageSaved(u.getEmail(),r).pending();
            review(u,r,"atomic-ack","100.00","2.00",true);
            assertEquals(pending.id(),listed.apply(u.getEmail(),r).id());source.review=null;
            assertEquals(pending.id(),listed.stageSaved(u.getEmail(),r).posted().id());
            cash(u,"598.00");cash(other,"1000.00");assertEquals(4,listed.holding(u.getEmail(),r.product(),ETF.substring(7)));
        }finally{source.review=null;source.cancellation=null;}
    }
    @Test void ownerRequestLookupReconcilesPendingAndPostedWithoutAuthority(){
        var u=user();var foreign=user();var r=req("listed-lookup-buy-01",false,ListedExecutions.Side.BUY,4);
        review(u,r,"lookup-buy","100.00","2.00",false);
        var v=source.review;
        source.review=new ListedExecutions.Review(v.owner(),v.request(),v.executionId(),v.evidence(),v.fees(),v.termsVersion(),v.executionVersion(),v.calendarVersion(),v.executedAt(),null,false);
        var staged=listed.stage(u.getEmail(),r);source.review=null;
        var saved=listed.inspectRequest(u.getEmail(),r.requestId());
        assertNull(saved.posted());assertEquals(staged.id(),saved.pending().id());assertEquals("PENDING",saved.pending().status());
        assertEquals(404,rejected(()->listed.inspectRequest(foreign.getEmail(),r.requestId())));
        review(u,r,"lookup-buy","100.00","2.00",true);
        var posted=listed.apply(u.getEmail(),r);source.review=null;
        saved=listed.inspectRequest(u.getEmail(),r.requestId());
        assertEquals(posted.id(),saved.posted().id());assertEquals("POSTED",saved.pending().status());
        cash(u,"598.00");cash(foreign,"1000.00");
        assertEquals(400,rejected(()->listed.inspectRequest(u.getEmail(),"bad")));
    }
    @Test void listedHistoryPagesDeduplicatePostedReservationsAndKeepCancelledEvidence(){
        var u=user();var other=user();var first=req("listed-history-buy-01",false,ListedExecutions.Side.BUY,2);
        var second=req("listed-history-buy-02",false,ListedExecutions.Side.BUY,1);
        source.review=null;source.cancellation=null;
        try{
            pendingReview(u,first,"history-delivered","100.00","1.00");listed.stage(u.getEmail(),first);
            review(u,first,"history-delivered","100.00","1.00",true);listed.apply(u.getEmail(),first);
            pendingReview(u,second,"history-cancelled","100.00","1.00");listed.stage(u.getEmail(),second);
            source.cancellation=new ListedExecutions.Cancellation(u.getId(),second,"history-cancelled","history-cancel-version",NOW);
            listed.cancel(u.getEmail(),second);source.review=null;source.cancellation=null;
            var page=listed.savedHistory(u.getEmail(),first.product(),ETF.substring(7),null,1);
            assertEquals(1,page.rows().size());assertEquals(first.requestId(),page.next());
            assertNotNull(page.rows().getFirst().posted());assertEquals("POSTED",page.rows().getFirst().pending().status());
            var last=listed.savedHistory(u.getEmail(),first.product(),ETF.substring(7),page.next(),1);
            assertEquals(1,last.rows().size());assertNull(last.next());assertNull(last.rows().getFirst().posted());
            assertEquals("CANCELLED",last.rows().getFirst().pending().status());
            assertTrue(listed.savedHistory(other.getEmail(),first.product(),ETF.substring(7),null,1).rows().isEmpty());
            assertEquals(400,rejected(()->listed.savedHistory(u.getEmail(),first.product(),ETF.substring(7),"bad",1)));
            cash(u,"799.00");cash(other,"1000.00");
        }finally{source.review=null;source.cancellation=null;}
    }
    @Test void bondDirtyPriceLotAndSettledEvidenceFailClosed(){
        var u=user();var r=req("listed-bond-buy-01",true,ListedExecutions.Side.BUY,2);source.review=null;
        assertEquals(503,rejected(()->listed.apply(u.getEmail(),r)));review(u,r,"bond-buy","200.00","1.00",false);
        assertEquals(503,rejected(()->listed.apply(u.getEmail(),r)));
        var odd=req("listed-bond-buy-02",true,ListedExecutions.Side.BUY,3);review(u,odd,"odd-lot","200.00","1.00",true);
        assertEquals(503,rejected(()->listed.apply(u.getEmail(),odd)));
        review(u,r,"bond-buy","200.00","1.00",true);var p=listed.apply(u.getEmail(),r);assertEquals(n("401.00"),p.cash());cash(u,"599.00");
        var expensive=req("listed-bond-buy-03",true,ListedExecutions.Side.BUY,4);review(u,expensive,"expensive","200.00","1.00",true);
        assertEquals(400,rejected(()->listed.apply(u.getEmail(),expensive)));
        var sale=req("listed-bond-sell-01",true,ListedExecutions.Side.SELL,2);review(u,sale,"bond-sale","205.00","1.00",true);
        new TransactionTemplate(transactions).executeWithoutResult(t->{listed.apply(u.getEmail(),sale);t.setRollbackOnly();});
        cash(u,"599.00");assertEquals(2,listed.holding(u.getEmail(),r.product(),BOND.substring(7)));
        assertEquals(n("409.00"),listed.apply(u.getEmail(),sale).cash());cash(u,"1008.00");assertEquals(0,listed.holding(u.getEmail(),r.product(),BOND.substring(7)));
    }
    @Test void historicalBondRecordPositionExcludesLaterSalesAndUnsettledPurchases(){
        var u=user();var other=user();
        var buy=req("bond-record-history-buy-01",true,ListedExecutions.Side.BUY,4);
        review(u,buy,"record-history-buy","100.00","2.00",true);
        var original=source.review;var e=original.evidence();
        var earlier=new ListedInvestmentPreview.Evidence(e.product(),e.key(),e.isin(),e.eligible(),e.lotSize(),e.maxUnits(),e.basis(),
            e.price(),TRADE.minusDays(3),SETTLED.minusDays(3),e.maturity());
        source.review=new ListedExecutions.Review(u.getId(),buy,original.executionId(),earlier,original.fees(),original.termsVersion(),original.executionVersion(),original.calendarVersion(),
            NOW.minusSeconds(5*86400),NOW.minusSeconds(3*86400),true);
        var posted=listed.apply(u.getEmail(),buy);
        var sale=req("bond-record-history-sale-01",true,ListedExecutions.Side.SELL,2);
        review(u,sale,"record-history-sale","110.00","1.00",true);listed.apply(u.getEmail(),sale);
        Instant cutoff=NOW.minusSeconds(86400);
        assertEquals(4,listed.bondRecordPosition(u.getEmail(),BOND.substring(7),cutoff).settledUnits());
        assertEquals(2,listed.bondRecordPosition(u.getEmail(),BOND.substring(7),NOW).settledUnits());
        assertEquals(0,listed.bondRecordPosition(other.getEmail(),BOND.substring(7),cutoff).settledUnits());
        var pending=req("bond-record-history-pending",true,ListedExecutions.Side.BUY,2);
        review(u,pending,"record-history-pending","100.00","1.00",false);
        var p=source.review;
        source.review=new ListedExecutions.Review(p.owner(),p.request(),p.executionId(),p.evidence(),p.fees(),p.termsVersion(),p.executionVersion(),p.calendarVersion(),p.executedAt(),null,false);
        listed.stage(u.getEmail(),pending);
        assertEquals(4,listed.bondRecordPosition(u.getEmail(),BOND.substring(7),cutoff).settledUnits());
        assertEquals(503,rejected(()->listed.bondRecordPosition(u.getEmail(),BOND.substring(7),NOW)));
        assertEquals(400,rejected(()->listed.bondRecordPosition(u.getEmail(),BOND.substring(7),NOW.plusSeconds(1))));
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",u.getId(),"SPEND:PAYMENT:LISTED:"+posted.id()+":FULL");
        assertEquals(503,rejected(()->listed.bondRecordPosition(u.getEmail(),BOND.substring(7),cutoff)));
    }
    @Test void reviewedCouponEntitlementAndPaymentAreSeparateAndIdempotent()throws Exception{
        var u=user();var foreign=user();
        var purchase=req("coupon-synthetic-buy-01",true,ListedExecutions.Side.BUY,2);
        review(u,purchase,"coupon-buy","100.00","1.00",true);listed.apply(u.getEmail(),purchase);cash(u,"799.00");
        var request=new BondCoupons.Request(BOND.substring(7),"coupon-synthetic-event");
        couponSource.entitlement=null;couponSource.payment=null;
        assertEquals(503,rejected(()->coupons.record(u.getEmail(),request)));
        couponSource.entitlement=new BondCoupons.EntitlementReview(u.getId(),request,NOW,SETTLED,2,n("5.25"),"terms","record",false);
        assertEquals(503,rejected(()->coupons.record(u.getEmail(),request)));
        couponSource.entitlement=new BondCoupons.EntitlementReview(u.getId(),request,NOW,SETTLED,4,n("5.25"),"terms","record",true);
        assertEquals(503,rejected(()->coupons.record(u.getEmail(),request)));
        couponSource.entitlement=new BondCoupons.EntitlementReview(u.getId(),request,NOW,SETTLED,2,n("5.251"),"terms","record",true);
        assertEquals(503,rejected(()->coupons.record(u.getEmail(),request)));
        couponSource.entitlement=new BondCoupons.EntitlementReview(u.getId(),request,NOW,SETTLED,2,n("5.25"),"terms","record",true);
        var recorded=coupons.record(u.getEmail(),request);assertEquals("ENTITLED",recorded.status());assertEquals(n("10.50"),recorded.amount());cash(u,"799.00");
        String path=LISTED_HTTP+"/bonds/"+request.isin()+"/coupons";var a=listedCookie(u);var b=listedCookie(foreign);
        mvc.perform(get(path)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(get(path).cookie(a).param("owner","1")).andExpect(status().isBadRequest());
        mvc.perform(get(LISTED_HTTP+"/bonds/bad/coupons").cookie(a)).andExpect(status().isBadRequest());
        mvc.perform(get(path).cookie(a)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
            .andExpect(jsonPath("$[0].id").value(recorded.id())).andExpect(jsonPath("$[0].status").value("ENTITLED"))
            .andExpect(jsonPath("$[0].amount").value("10.50")).andExpect(jsonPath("$[0].paymentId").doesNotExist());
        mvc.perform(get(path).cookie(b)).andExpect(status().isOk()).andExpect(content().json("[]"));
        String exact=LISTED_HTTP+"/bonds/"+request.isin()+"/coupon-receipt";
        mvc.perform(get(exact).param("eventId",request.eventId())).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(get(exact).param("eventId",request.eventId()).cookie(a)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
            .andExpect(jsonPath("$.id").value(recorded.id())).andExpect(jsonPath("$.status").value("ENTITLED"));
        mvc.perform(get(exact).param("eventId",request.eventId()).cookie(b)).andExpect(status().isNotFound());
        mvc.perform(get(exact).param("eventId","missing-event").cookie(a)).andExpect(status().isNotFound());
        mvc.perform(get(exact).param("eventId","bad!").cookie(a)).andExpect(status().isBadRequest());
        mvc.perform(get(exact).param("eventId",request.eventId()).cookie(a).param("owner","1")).andExpect(status().isBadRequest());
        mvc.perform(get(exact).cookie(a)).andExpect(status().isBadRequest());
        mvc.perform(get(exact).param("eventId",request.eventId(),"another").cookie(a)).andExpect(status().isBadRequest());
        assertEquals(404,rejected(()->coupons.inspect(foreign.getEmail(),request)));
        assertEquals(503,rejected(()->coupons.pay(u.getEmail(),request)));cash(u,"799.00");
        // Once entitlement is recorded, reject a new backdated settlement.
        var backdated=req("coupon-synthetic-late-01",true,ListedExecutions.Side.BUY,2);
        review(u,backdated,"coupon-late","100.00","1.00",true);
        assertEquals(503,rejected(()->listed.apply(u.getEmail(),backdated)));
        couponSource.payment=new BondCoupons.PaymentReview(u.getId(),request,"coupon-payment","payment",NOW,n("10.49"),true);
        assertEquals(503,rejected(()->coupons.pay(u.getEmail(),request)));
        couponSource.payment=new BondCoupons.PaymentReview(u.getId(),request,"coupon-payment","payment",NOW,n("10.50"),true);
        new TransactionTemplate(transactions).executeWithoutResult(t->{coupons.pay(u.getEmail(),request);t.setRollbackOnly();});
        assertEquals(recorded,coupons.inspect(u.getEmail(),request));cash(u,"799.00");
        var paid=coupons.pay(u.getEmail(),request);assertEquals("PAID",paid.status());cash(u,"809.50");
        var report=combinedFinancial.read(u.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).coupons();
        assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.CouponStatus.VERIFIED_SAVED_PAYMENTS,report.status());
        assertEquals(1,report.paymentCount());assertEquals(n("10.50"),report.postedIncome());
        assertEquals(n("0.00"),combinedFinancial.read(u.getEmail(),NOW.minusSeconds(2),NOW).coupons().postedIncome());
        assertEquals(n("0.00"),combinedFinancial.read(foreign.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).coupons().postedIncome());
        couponSource.payment=null;couponSource.entitlement=null;
        assertEquals(paid,coupons.pay(u.getEmail(),request));assertEquals(paid,coupons.record(u.getEmail(),request));cash(u,"809.50");
        source.review=null;
        mvc.perform(get(path).cookie(a)).andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("PAID"))
            .andExpect(jsonPath("$[0].amount").value("10.50")).andExpect(jsonPath("$[0].termsVersion").doesNotExist());
        mvc.perform(get(exact).param("eventId",request.eventId()).cookie(a)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"))
            .andExpect(jsonPath("$.amount").value("10.50")).andExpect(jsonPath("$.termsVersion").doesNotExist());
        cash(u,"809.50");cash(foreign,"1000.00");
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",u.getId(),"CREDIT:BOND_COUPON:"+paid.id());
        mvc.perform(get(exact).param("eventId",request.eventId()).cookie(a)).andExpect(status().isServiceUnavailable());
        mvc.perform(get(exact).param("eventId",request.eventId()).cookie(b)).andExpect(status().isNotFound());
        mvc.perform(get(path).cookie(a)).andExpect(status().isServiceUnavailable());
        mvc.perform(get(path).cookie(b)).andExpect(status().isOk()).andExpect(content().json("[]"));
        assertEquals(503,rejected(()->coupons.inspect(u.getEmail(),request)));
        assertEquals(503,rejected(()->coupons.pay(u.getEmail(),request)));cash(foreign,"1000.00");
        var invalid=combinedFinancial.read(u.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).coupons();
        assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.CouponStatus.INCOMPLETE_EVIDENCE,invalid.status());
        assertNull(invalid.postedIncome());
    }
    @Test void couponCommonTermsAndPaymentIdentityAcrossOwners(){
        var first=user();var second=user();
        String isin="INE000000082",key="NSE_EQ|"+isin;
        for(var u:List.of(first,second)){
            var purchase=new ListedExecutions.Request("coupon-common-purchase-"+u.getId(),ListedInvestmentPreview.Product.BOND,key,ListedExecutions.Side.BUY,2);
            var evidence=new ListedInvestmentPreview.Evidence(purchase.product(),key,isin,true,2,100,
                ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE.minusDays(3),SETTLED.minusDays(3),TRADE.plusYears(2));
            var reviewed=new ListedExecutions.Review(u.getId(),purchase,"common-buy-"+u.getId(),evidence,n("1.00"),
                "terms","execution","calendar",NOW.minusSeconds(5*86400),NOW.minusSeconds(3*86400),true);
            source.review=reviewed;
            listed.apply(u.getEmail(),purchase);
        }
        Instant cutoff=NOW.minusSeconds(2*86400),later=NOW.minusSeconds(86400);
        var request=new BondCoupons.Request(isin,"common-coupon");
        var alias=new BondCoupons.Request(isin,"common-coupon-alias");
        couponSource.entitlement=new BondCoupons.EntitlementReview(first.getId(),request,cutoff,SETTLED,2,n("5.25"),"terms","record",true);
        var a=coupons.record(first.getEmail(),request);
        couponSource.entitlement=new BondCoupons.EntitlementReview(second.getId(),request,cutoff,SETTLED,2,n("6.25"),"terms","record",true);
        assertEquals(409,rejected(()->coupons.record(second.getEmail(),request)));
        couponSource.entitlement=new BondCoupons.EntitlementReview(second.getId(),alias,cutoff,SETTLED,2,n("5.25"),"terms","record",true);
        assertEquals(409,rejected(()->coupons.record(second.getEmail(),alias)));
        couponSource.entitlement=new BondCoupons.EntitlementReview(second.getId(),request,cutoff,SETTLED,2,n("5.25"),"terms","record",true);
        db.update("UPDATE paper_bond_coupons SET record_version='corrupt' WHERE id=?",a.id());
        assertEquals(503,rejected(()->coupons.record(second.getEmail(),request)));
        db.update("UPDATE paper_bond_coupons SET record_version='record' WHERE id=?",a.id());
        var b=coupons.record(second.getEmail(),request);
        assertNotEquals(a.id(),b.id());assertEquals(a.amount(),b.amount());
        cash(first,"799.00");cash(second,"799.00");
        couponSource.payment=new BondCoupons.PaymentReview(first.getId(),request,"coupon-reused-payment","payment",NOW,n("10.50"),true);
        var paid=coupons.pay(first.getEmail(),request);cash(first,"809.50");cash(second,"799.00");
        var next=new BondCoupons.Request(isin,"common-next-coupon");
        couponSource.entitlement=new BondCoupons.EntitlementReview(first.getId(),next,later,SETTLED,2,n("5.25"),"terms","record",true);
        var pending=coupons.record(first.getEmail(),next);
        couponSource.payment=new BondCoupons.PaymentReview(first.getId(),next,"coupon-reused-payment","payment",NOW,n("10.50"),true);
        assertEquals(409,rejected(()->coupons.pay(first.getEmail(),next)));
        assertEquals(pending,coupons.inspect(first.getEmail(),next));assertEquals(paid,coupons.inspect(first.getEmail(),request));
        couponSource.payment=new BondCoupons.PaymentReview(second.getId(),request,"coupon-reused-payment","payment",NOW,n("10.50"),true);
        assertEquals("PAID",coupons.pay(second.getEmail(),request).status());
        cash(first,"809.50");cash(second,"809.50");
    }

    @Test void reviewedBondMaturityConsumesUnitsOnlyAfterAllReviewedEvidence()throws Exception{
        var owner=user();var foreign=user();
        String isin="INE000000080",key="NSE_EQ|"+isin;
        var purchase=new ListedExecutions.Request("maturity-seed-purchase-01",ListedInvestmentPreview.Product.BOND,key,ListedExecutions.Side.BUY,2);
        var seedEvidence=new ListedInvestmentPreview.Evidence(purchase.product(),key,isin,true,2,100,
            ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE.minusDays(3),SETTLED.minusDays(3),SETTLED);
        var seed=new ListedExecutions.Review(owner.getId(),purchase,"maturity-seed",seedEvidence,n("1.00"),
            "terms","execution","calendar",NOW.minusSeconds(5*86400),NOW.minusSeconds(3*86400),true);
        source.review=seed;
        var bought=listed.apply(owner.getEmail(),purchase);cash(owner,"799.00");
        var request=new BondRedemptions.Request(isin,"maturity-event");
        String path=LISTED_HTTP+"/bonds/"+isin+"/redemption";var a=listedCookie(owner);var b=listedCookie(foreign);
        mvc.perform(get(path).cookie(a)).andExpect(status().isNotFound());
        mvc.perform(get(path)).andExpect(status().isUnauthorized()).andExpect(header().string("Cache-Control","no-store"));
        var emptyCoverage=new BondRedemptions.Review(owner.getId(),request,SETTLED,2,n("100"),n("200.00"),"terms","review","maturity-payment",NOW,true,true,List.of());
        redemptionSource.review=null;
        assertEquals(503,rejected(()->redemptions.apply(owner.getEmail(),request)));
        redemptionSource.review=emptyCoverage;
        var pending=new ListedExecutions.Request("maturity-pending-buy-01",purchase.product(),key,ListedExecutions.Side.BUY,2);
        var pendingEvidence=new ListedInvestmentPreview.Evidence(pending.product(),key,isin,true,2,100,
            ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE.minusDays(1),SETTLED.minusDays(1),SETTLED);
        var pendingReview=new ListedExecutions.Review(owner.getId(),pending,"maturity-pending",pendingEvidence,n("1.00"),
            "terms","execution","calendar",NOW.minusSeconds(3*86400),null,false);
        source.review=pendingReview;
        listed.stage(owner.getEmail(),pending);cash(owner,"598.00");
        assertEquals(503,rejected(()->redemptions.apply(owner.getEmail(),request)));
        var cancellation=new ListedExecutions.Cancellation(owner.getId(),pending,pendingReview.executionId(),"reviewed-cancel",NOW);
        source.cancellation=cancellation;
        listed.cancel(owner.getEmail(),pending);cash(owner,"799.00");
        var pendingSale=new ListedExecutions.Request("maturity-pending-sale-01",purchase.product(),key,ListedExecutions.Side.SELL,2);
        var saleReview=new ListedExecutions.Review(owner.getId(),pendingSale,"maturity-pending-sale",pendingEvidence,n("1.00"),
            "terms","execution","calendar",NOW.minusSeconds(3*86400),null,false);
        source.review=saleReview;
        listed.stage(owner.getEmail(),pendingSale);
        assertEquals(503,rejected(()->redemptions.apply(owner.getEmail(),request)));
        var saleCancellation=new ListedExecutions.Cancellation(owner.getId(),pendingSale,saleReview.executionId(),"reviewed-cancel",NOW);
        source.cancellation=saleCancellation;
        listed.cancel(owner.getEmail(),pendingSale);
        var coupon=new BondCoupons.Request(isin,"last-coupon");
        Instant cutoff=NOW.minusSeconds(86400);
        var entitlement=new BondCoupons.EntitlementReview(owner.getId(),coupon,cutoff,SETTLED,2,n("5.25"),"terms","record",true);
        couponSource.entitlement=entitlement;
        var owed=coupons.record(owner.getEmail(),coupon);
        assertEquals(503,rejected(()->redemptions.apply(owner.getEmail(),request)));cash(owner,"799.00");
        var payment=new BondCoupons.PaymentReview(owner.getId(),coupon,"last-coupon-payment","payment",NOW.minusSeconds(60),n("10.50"),true);
        couponSource.payment=payment;
        var paid=coupons.pay(owner.getEmail(),coupon);assertEquals(owed.id(),paid.id());cash(owner,"809.50");
        assertEquals(503,rejected(()->redemptions.apply(owner.getEmail(),request)));
        var reused=new BondRedemptions.Review(owner.getId(),request,SETTLED,2,n("100"),n("200.00"),"terms","review","last-coupon-payment",NOW,true,true,List.of(coupon.eventId()));
        redemptionSource.review=reused;
        assertEquals(409,rejected(()->redemptions.apply(owner.getEmail(),request)));
        var finalReview=new BondRedemptions.Review(owner.getId(),request,SETTLED,2,n("100"),n("200.00"),"terms","review","maturity-payment",NOW,true,true,List.of(coupon.eventId()));
        redemptionSource.review=finalReview;
        
        new TransactionTemplate(transactions).executeWithoutResult(tx->{redemptions.apply(owner.getEmail(),request);tx.setRollbackOnly();});
        
        cash(owner,"809.50");assertEquals(2,listed.holding(owner.getEmail(),purchase.product(),isin));
        var receipt=redemptions.apply(owner.getEmail(),request);
        assertEquals(n("200.00"),receipt.amount());assertEquals(1,receipt.couponCount());
        cash(owner,"1009.50");cash(foreign,"1000.00");
        var report=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1));
        assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionStatus.VERIFIED_SAVED_REDEMPTIONS,report.redemptions().status());
        assertEquals(1,report.redemptions().receiptCount());assertEquals(2L,report.redemptions().redeemedUnits());
        assertEquals(n("200.00"),report.redemptions().proceeds());assertEquals(n("201.00"),report.redemptions().acquisitionCash());
        assertEquals(n("10.50"),report.coupons().postedIncome());
        assertEquals(n("0.00"),combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(2),NOW).redemptions().proceeds());
        assertEquals(n("0.00"),combinedFinancial.read(foreign.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).redemptions().proceeds());
        assertEquals(0,listed.holding(owner.getEmail(),purchase.product(),isin));
        assertEquals(2,listed.bondRecordPosition(owner.getEmail(),isin,cutoff).settledUnits());
        assertEquals(0,listed.bondRecordPosition(owner.getEmail(),isin,NOW).settledUnits());
        assertEquals(bought,listed.inspect(owner.getEmail(),bought.id()));
        assertEquals(paid,coupons.inspect(owner.getEmail(),coupon));
        assertEquals(404,rejected(()->redemptions.inspect(foreign.getEmail(),request)));
        assertEquals(409,rejected(()->redemptions.apply(owner.getEmail(),new BondRedemptions.Request(isin,"other-maturity-event"))));
        assertEquals(503,rejected(()->coupons.record(owner.getEmail(),new BondCoupons.Request(isin,"late-coupon"))));
        var late=new ListedExecutions.Request("maturity-late-purchase-01",purchase.product(),key,ListedExecutions.Side.BUY,2);
        var lateReview=new ListedExecutions.Review(owner.getId(),late,"maturity-late",seedEvidence,n("1.00"),
            "terms","execution","calendar",seed.executedAt(),seed.settledAt(),true);
        source.review=lateReview;
        assertEquals(503,rejected(()->listed.apply(owner.getEmail(),late)));
        redemptionSource.review=null;
        assertEquals(receipt,redemptions.apply(owner.getEmail(),request));cash(owner,"1009.50");
        couponSource.payment=null;couponSource.entitlement=null;source.review=null;
        mvc.perform(get(path).cookie(a)).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"))
            .andExpect(jsonPath("$.id").value(receipt.id())).andExpect(jsonPath("$.amount").value("200.00"))
            .andExpect(jsonPath("$.couponCount").value(1)).andExpect(jsonPath("$.couponFingerprint").doesNotExist());
        mvc.perform(get(path).cookie(b)).andExpect(status().isNotFound());
        cash(owner,"1009.50");cash(foreign,"1000.00");
        
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",owner.getId(),"CREDIT:BOND_REDEMPTION:"+receipt.id());
        mvc.perform(get(path).cookie(a)).andExpect(status().isServiceUnavailable());
        mvc.perform(get(path).cookie(b)).andExpect(status().isNotFound());
        assertEquals(503,rejected(()->redemptions.inspect(owner.getEmail(),request)));
        assertEquals(503,rejected(()->listed.holding(owner.getEmail(),purchase.product(),isin)));
        var invalid=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).redemptions();
        assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionStatus.INCOMPLETE_EVIDENCE,invalid.status());
        assertNull(invalid.proceeds());
        
    }

    @Test void savedCouponRejectsCrossBondRedemptionPaymentIdentityConflict(){
        var owner=user();var foreign=user();
        String couponIsin="INE000000082";
        var buy=new ListedExecutions.Request("coupon-cross-payment-buy",ListedInvestmentPreview.Product.BOND,
            "NSE_EQ|"+couponIsin,ListedExecutions.Side.BUY,2);
        review(owner,buy,"coupon-cross-buy","100.00","1.00",true);listed.apply(owner.getEmail(),buy);
        var coupon=new BondCoupons.Request(couponIsin,"cross-payment-coupon");
        couponSource.entitlement=new BondCoupons.EntitlementReview(owner.getId(),coupon,NOW,SETTLED,2,n("5.25"),"terms","record",true);
        coupons.record(owner.getEmail(),coupon);
        couponSource.payment=new BondCoupons.PaymentReview(owner.getId(),coupon,"cross-coupon-payment","payment",NOW,n("10.50"),true);
        var paid=coupons.pay(owner.getEmail(),coupon);
        String isin="INE000000081",key="NSE_EQ|"+isin;
        var maturityBuy=new ListedExecutions.Request("cross-maturity-seed-buy",ListedInvestmentPreview.Product.BOND,key,ListedExecutions.Side.BUY,2);
        var evidence=new ListedInvestmentPreview.Evidence(maturityBuy.product(),key,isin,true,2,100,
            ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE.minusDays(3),SETTLED.minusDays(3),SETTLED);
        source.review=new ListedExecutions.Review(owner.getId(),maturityBuy,"cross-maturity-buy",evidence,n("1.00"),
            "terms","execution","calendar",NOW.minusSeconds(5*86400),NOW.minusSeconds(3*86400),true);
        listed.apply(owner.getEmail(),maturityBuy);
        var request=new BondRedemptions.Request(isin,"cross-maturity-event");
        redemptionSource.review=new BondRedemptions.Review(owner.getId(),request,SETTLED,2,n("100"),n("200.00"),
            "terms","review","cross-maturity-payment",NOW,true,true,List.of());
        var receipt=redemptions.apply(owner.getEmail(),request);
        assertEquals(paid,coupons.inspect(owner.getEmail(),coupon));cash(owner,"808.50");
        couponSource.entitlement=null;couponSource.payment=null;redemptionSource.review=null;source.review=null;
        assertEquals(1,db.update("UPDATE paper_bond_redemptions SET payment_id=? WHERE id=? AND user_id=?",paid.paymentId(),receipt.id(),owner.getId()));
        try{
            assertEquals(503,rejected(()->coupons.inspect(owner.getEmail(),coupon)));
            assertEquals(503,rejected(()->coupons.pay(owner.getEmail(),coupon)));
            var invalid=combinedFinancial.read(owner.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).coupons();
            assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.CouponStatus.INCOMPLETE_EVIDENCE,invalid.status());
            assertNull(invalid.postedIncome());
            assertEquals(n("0.00"),combinedFinancial.read(foreign.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).coupons().postedIncome());
            cash(owner,"808.50");cash(foreign,"1000.00");
        }finally{
            db.update("UPDATE paper_bond_redemptions SET payment_id=? WHERE id=? AND user_id=?",receipt.paymentId(),receipt.id(),owner.getId());
        }
        assertEquals(paid,coupons.inspect(owner.getEmail(),coupon));
        assertEquals(receipt,redemptions.inspect(owner.getEmail(),request));
        cash(owner,"808.50");
    }

    @Test void orphanBondJournalCreditsFailClosedOnlyForTheirOwner(){
        var owner=user();var foreign=user();
        new TransactionTemplate(transactions).executeWithoutResult(tx->{accounting.prepare(users.findByIdForUpdate(owner.getId()).orElseThrow());accounting.prepare(users.findByIdForUpdate(foreign.getId()).orElseThrow());});
        var from=NOW.minusSeconds(1);var to=NOW.plusSeconds(1);
        var baseline=combinedFinancial.read(foreign.getEmail(),from,to);
        for(String kind:List.of("COUPON","REDEMPTION")){
            String key="CREDIT:BOND_"+kind+":"+UUID.randomUUID();
            db.update("INSERT INTO settlement_journal(user_id,event_key,action,fingerprint,amount,reference_kind,reference_id,occurred_at) VALUES(?,?,'CREDIT',?,1,NULL,NULL,?)",
                owner.getId(),key,"a".repeat(64),java.sql.Timestamp.from(NOW));
            try{
                var invalid=combinedFinancial.read(owner.getEmail(),from,to);
                if(kind.equals("COUPON")){
                    assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.CouponStatus.INCOMPLETE_EVIDENCE,invalid.coupons().status());
                    assertNull(invalid.coupons().postedIncome());
                }else{
                    assertEquals(com.example.investsmart.dto.CombinedFinancialEvidence.RedemptionStatus.INCOMPLETE_EVIDENCE,invalid.redemptions().status());
                    assertNull(invalid.redemptions().proceeds());
                }
                assertEquals(baseline,combinedFinancial.read(foreign.getEmail(),from,to));
            }finally{
                db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",owner.getId(),key);
            }
            var recovered=combinedFinancial.read(owner.getEmail(),from,to);
            assertEquals(n("0.00"),recovered.coupons().postedIncome());
            assertEquals(n("0.00"),recovered.redemptions().proceeds());
        }
    }

    @Test void delayedRedemptionAndCommonTermsPreserveOwnerHistory(){
        var first=user();var second=user();
        String isin="INE000000078",key="NSE_EQ|"+isin;
        LocalDate maturity=SETTLED.minusDays(2);
        for(var u:List.of(first,second)){
            var buy=new ListedExecutions.Request("delayed-bond-buy-"+u.getId(),ListedInvestmentPreview.Product.BOND,key,ListedExecutions.Side.BUY,u.equals(first)?4:2);
            var evidence=new ListedInvestmentPreview.Evidence(buy.product(),key,isin,true,2,100,
                ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("100.00"),TRADE.minusDays(5),SETTLED.minusDays(5),maturity);
            var reviewed=new ListedExecutions.Review(u.getId(),buy,"delayed-buy-"+u.getId(),evidence,n("1.00"),
                "terms","execution","calendar",NOW.minusSeconds(7*86400),NOW.minusSeconds(5*86400),true);
            source.review=reviewed;
            listed.apply(u.getEmail(),buy);
        }
        var sale=new ListedExecutions.Request("delayed-bond-sale-01",ListedInvestmentPreview.Product.BOND,key,ListedExecutions.Side.SELL,2);
        var evidence=new ListedInvestmentPreview.Evidence(sale.product(),key,isin,true,2,100,
            ListedInvestmentPreview.Basis.DIRTY_INR_PER_UNIT,n("110.00"),TRADE.minusDays(3),SETTLED.minusDays(3),maturity);
        var reviewedSale=new ListedExecutions.Review(first.getId(),sale,"delayed-sale",evidence,n("1.00"),
            "terms","execution","calendar",NOW.minusSeconds(5*86400),NOW.minusSeconds(3*86400),true);
        source.review=reviewedSale;
        listed.apply(first.getEmail(),sale);
        cash(first,"818.00");cash(second,"799.00");
        var request=new BondRedemptions.Request(isin,"delayed-maturity");
        var alias=new BondRedemptions.Request(isin,"alternate-maturity");
        var premature=new BondRedemptions.Review(first.getId(),request,maturity,2,n("100"),n("200.00"),"terms","review","delayed-payment",
            NOW.minusSeconds(3*86400),true,true,List.of());
        redemptionSource.review=premature;
        assertEquals(503,rejected(()->redemptions.apply(first.getEmail(),request)));
        Instant between=NOW.minusSeconds(86400);
        assertEquals(503,rejected(()->listed.bondRecordPosition(first.getEmail(),isin,between)));
        var approved=new BondRedemptions.Review(first.getId(),request,maturity,2,n("100"),n("200.00"),"terms","review","delayed-payment",NOW,true,true,List.of());
        redemptionSource.review=approved;
        var a=redemptions.apply(first.getEmail(),request);
        cash(first,"1018.00");cash(second,"799.00");
        assertEquals(2,listed.bondRecordPosition(first.getEmail(),isin,between).settledUnits());
        assertEquals(0,listed.bondRecordPosition(first.getEmail(),isin,NOW).settledUnits());
        var different=new BondRedemptions.Review(second.getId(),request,maturity,2,n("101"),n("202.00"),"terms","review","delayed-payment",NOW,true,true,List.of());
        redemptionSource.review=different;
        assertEquals(409,rejected(()->redemptions.apply(second.getEmail(),request)));
        var wrongAlias=new BondRedemptions.Review(second.getId(),alias,maturity,2,n("100"),n("200.00"),"terms","review","delayed-payment",NOW,true,true,List.of());
        redemptionSource.review=wrongAlias;
        assertEquals(409,rejected(()->redemptions.apply(second.getEmail(),alias)));
        var valid=new BondRedemptions.Review(second.getId(),request,maturity,2,n("100"),n("200.00"),"terms","review","delayed-payment",NOW,true,true,List.of());
        redemptionSource.review=valid;
        db.update("UPDATE paper_bond_redemptions SET review_version='corrupt' WHERE id=?",a.id());
        assertEquals(503,rejected(()->redemptions.apply(second.getEmail(),request)));
        db.update("UPDATE paper_bond_redemptions SET review_version='review' WHERE id=?",a.id());
        var b=redemptions.apply(second.getEmail(),request);
        assertNotEquals(a.id(),b.id());cash(second,"999.00");
        assertEquals(0,listed.holding(second.getEmail(),ListedInvestmentPreview.Product.BOND,isin));
        var one=combinedFinancial.read(first.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).redemptions();
        var two=combinedFinancial.read(second.getEmail(),NOW.minusSeconds(1),NOW.plusSeconds(1)).redemptions();
        assertEquals(n("200.00"),one.proceeds());assertNull(one.acquisitionCash());
        assertEquals(n("200.00"),two.proceeds());assertEquals(n("201.00"),two.acquisitionCash());
    }

    @Test void historicalJournalAndReviewedTermsCorruptionFailsClosed(){
        var u=user();var foreign=user();var buy=req("listed-corrupt-buy-01",false,ListedExecutions.Side.BUY,4);
        review(u,buy,"corrupt-buy","100.00","2.00",true);
        var p=listed.apply(u.getEmail(),buy);cash(u,"598.00");source.review=null;
        db.update("UPDATE paper_listed_executions SET terms_version=? WHERE id=?","invalid version",p.id());
        assertEquals(503,rejected(()->listed.inspect(u.getEmail(),p.id())));
        assertEquals(503,rejected(()->listed.apply(u.getEmail(),buy)));
        db.update("UPDATE paper_listed_executions SET terms_version=? WHERE id=?","terms",p.id());
        assertEquals(p,listed.inspect(u.getEmail(),p.id()));
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",u.getId(),"SPEND:PAYMENT:LISTED:"+p.id()+":FULL");
        assertEquals(503,rejected(()->listed.holding(u.getEmail(),buy.product(),ETF.substring(7))));
        assertEquals(503,rejected(()->listed.inspect(u.getEmail(),p.id())));
        assertEquals(503,rejected(()->listed.apply(u.getEmail(),buy)));
        assertEquals(0,listed.holding(foreign.getEmail(),buy.product(),ETF.substring(7)));
        db.update("DELETE FROM paper_listed_executions WHERE id=?",p.id());
        assertEquals(503,rejected(()->listed.holding(u.getEmail(),buy.product(),ETF.substring(7))));
        cash(foreign,"1000.00");
    }
    @Autowired com.example.investsmart.repository.StockRepository stocks;
    @Test void explicitLegacyCatalogAndCrossProductHistoryPreventNewMutations(){
        var u=user();var other=user();
        String overlapKey="NSE_EQ|INE000000099";
        var r=new ListedExecutions.Request("listed-overlap-buy-01",ListedInvestmentPreview.Product.ETF,overlapKey,ListedExecutions.Side.BUY,2);
        review(u,r,"overlap-buy","100.00","1.00",true);
        // Same ISIN cannot be assigned to two product ledgers even with different reviewed terms.
        var posted=listed.apply(u.getEmail(),r);cash(u,"799.00");
        var bond=new ListedExecutions.Request("listed-overlap-bond-1",ListedInvestmentPreview.Product.BOND,overlapKey,ListedExecutions.Side.BUY,2);
        review(u,bond,"overlap-bond","100.00","1.00",true);
        assertEquals(503,rejected(()->listed.apply(u.getEmail(),bond)));cash(u,"799.00");
        // A later legacy import with the opposite exchange key is also quarantined.
        var stock=new com.example.investsmart.entity.Stock();stock.setSymbol("SYNTHETIC");stock.setInstrumentKey("BSE_EQ|"+overlapKey.substring(7));stock.setExchange("BSE");
        long sid=stocks.saveAndFlush(stock).getId();
        var newRequest=new ListedExecutions.Request("listed-overlap-buy-02",ListedInvestmentPreview.Product.ETF,overlapKey,ListedExecutions.Side.BUY,1);
        review(u,newRequest,"overlap-new","100.00","1.00",true);
        assertEquals(503,rejected(()->listed.apply(u.getEmail(),newRequest)));
        var foreign=new ListedExecutions.Request("listed-overlap-buy-03",ListedInvestmentPreview.Product.ETF,overlapKey,ListedExecutions.Side.BUY,1);
        review(other,foreign,"overlap-other","100.00","1.00",true);
        assertEquals(503,rejected(()->listed.apply(other.getEmail(),foreign)));
        var tx=new TransactionTemplate(transactions);
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->tx.executeWithoutResult(status->{
            var locked=users.findByIdForUpdate(u.getId()).orElseThrow();
            accounting.deliver(locked,"legacy-overlap-delivery",sid,1,n("100.00"));
        }));
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->tx.executeWithoutResult(status->{
            var locked=users.findByIdForUpdate(u.getId()).orElseThrow();
            accounting.requireLegacyAcquisition(locked,sid);
        }));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_lots WHERE user_id=? AND stock_id=?",Integer.class,u.getId(),sid));
        // Preserve valid historical read/replay, but prohibit NEW acquisitions by any account.
        source.review=null;assertEquals(posted,listed.apply(u.getEmail(),r));assertEquals(posted,listed.inspect(u.getEmail(),posted.id()));
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->tx.executeWithoutResult(status->
            accounting.requireLegacyAcquisition(users.findByIdForUpdate(other.getId()).orElseThrow(),sid)));
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->tx.executeWithoutResult(status->
            accounting.deliver(users.findByIdForUpdate(other.getId()).orElseThrow(),"foreign-overlap-delivery",sid,1,n("100.00"))));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_lots WHERE user_id=? AND stock_id=?",Integer.class,other.getId(),sid));
        cash(u,"799.00");cash(other,"1000.00");
    }
    @Autowired com.example.investsmart.service.StockService stockService;
    @Test void crossOwnerProductConflictAndReciprocalCatalogWrite(){
        var u=user();var other=user();String key="NSE_EQ|INE000000098";
        var etf=new ListedExecutions.Request("listed-global-etf-01",ListedInvestmentPreview.Product.ETF,key,ListedExecutions.Side.BUY,2);
        review(u,etf,"global-etf","100.00","1.00",true);
        var posted=listed.apply(u.getEmail(),etf);
        var bond=new ListedExecutions.Request("listed-global-bond-01",ListedInvestmentPreview.Product.BOND,key,ListedExecutions.Side.BUY,2);
        review(other,bond,"global-bond","100.00","1.00",true);
        assertEquals(503,rejected(()->listed.apply(other.getEmail(),bond)));
        var stock=new com.example.investsmart.entity.Stock();stock.setSymbol("SYNTHETIC98");stock.setInstrumentKey("BSE_EQ|"+key.substring(7));
        assertThrows(com.example.investsmart.exception.BadRequestException.class,()->stockService.createStock(stock));
        assertTrue(stocks.findByInstrumentKey(stock.getInstrumentKey()).isEmpty());
        assertEquals(posted,listed.inspect(u.getEmail(),posted.id()));cash(u,"799.00");cash(other,"1000.00");
    }
    @Test void reviewedPendingPurchaseReserveDeliverReplayCancelAndCorruption(){
        var u=user();var foreign=user();var buy=req("listed-pending-buy-01",false,ListedExecutions.Side.BUY,4);
        review(u,buy,"pending-buy","100.00","2.00",false);var r=source.review;
        source.review=new ListedExecutions.Review(r.owner(),r.request(),r.executionId(),r.evidence(),r.fees(),r.termsVersion(),r.executionVersion(),r.calendarVersion(),r.executedAt(),null,false);
        var p=listed.stage(u.getEmail(),buy);cash(u,"598.00");assertEquals("PENDING",p.status());assertEquals(0,listed.holding(u.getEmail(),buy.product(),ETF.substring(7)));
        assertEquals(p,listed.stage(u.getEmail(),buy));assertTrue(listed.due(100).stream().anyMatch(d->d.owner()==u.getId()&&d.request().equals(buy)));
        assertEquals(503,rejected(()->listed.apply(u.getEmail(),buy)));assertEquals(404,rejected(()->listed.cancel(foreign.getEmail(),buy)));
        source.cancellation=null;assertEquals(503,rejected(()->listed.cancel(u.getEmail(),buy)));
        review(u,buy,"pending-buy","101.00","2.00",true);assertEquals(503,rejected(()->listed.apply(u.getEmail(),buy)));cash(u,"598.00");
        review(u,buy,"pending-buy","100.00","2.00",true);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{listed.apply(u.getEmail(),buy);tx.setRollbackOnly();});
        assertEquals(p,listed.stage(u.getEmail(),buy));assertEquals(0,listed.holding(u.getEmail(),buy.product(),ETF.substring(7)));
        var posted=listed.apply(u.getEmail(),buy);assertEquals(p.id(),posted.id());cash(u,"598.00");assertEquals(4,listed.holding(u.getEmail(),buy.product(),ETF.substring(7)));
        source.review=null;assertEquals(posted,listed.apply(u.getEmail(),buy));assertEquals("POSTED",listed.stage(u.getEmail(),buy).status());assertEquals(409,rejected(()->listed.cancel(u.getEmail(),buy)));
        var next=req("listed-pending-buy-02",false,ListedExecutions.Side.BUY,2);review(u,next,"pending-cancel","100.00","1.00",false);r=source.review;
        source.review=new ListedExecutions.Review(r.owner(),r.request(),r.executionId(),r.evidence(),r.fees(),r.termsVersion(),r.executionVersion(),r.calendarVersion(),r.executedAt(),null,false);
        var reserved=listed.stage(u.getEmail(),next);cash(u,"397.00");
        source.cancellation=new ListedExecutions.Cancellation(u.getId(),next,"pending-cancel","cancel-evidence",NOW);
        var cancelled=listed.cancel(u.getEmail(),next);assertEquals("CANCELLED",cancelled.status());cash(u,"598.00");source.cancellation=null;
        assertEquals(cancelled,listed.cancel(u.getEmail(),next));assertEquals(409,rejected(()->listed.apply(u.getEmail(),next)));
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",u.getId(),"RELEASE:PAYMENT:LISTED:"+reserved.id()+":CANCEL");
        assertEquals(503,rejected(()->listed.cancel(u.getEmail(),next)));cash(foreign,"1000.00");
    }
    @Test void recoveryRefusesChangedOrCompetingTerminalEvidenceBeforePosting(){
        var u=user();var buy=req("listed-recovery-change-01",false,ListedExecutions.Side.BUY,2);
        review(u,buy,"recovery-change","100.00","1.00",false);var r=source.review;
        source.review=new ListedExecutions.Review(r.owner(),r.request(),r.executionId(),r.evidence(),r.fees(),r.termsVersion(),r.executionVersion(),r.calendarVersion(),r.executedAt(),null,false);
        source.cancellation=null;
        var pending=listed.stage(u.getEmail(),buy);
        var candidate=new ListedExecutions.RecoveryCandidate(pending.id(),u.getId(),buy);
        review(u,buy,"recovery-change","100.00","1.00",true);
        var delivery=source.review;
        var cancel=new ListedExecutions.Cancellation(u.getId(),buy,"recovery-change","cancel-version",NOW);
        try{
            source.afterDeliveryRead=()->source.review=new ListedExecutions.Review(delivery.owner(),delivery.request(),delivery.executionId(),
                delivery.evidence(),delivery.fees(),delivery.termsVersion(),delivery.executionVersion(),delivery.calendarVersion(),
                delivery.executedAt(),delivery.settledAt().minusSeconds(1),true);
            assertEquals(503,rejected(()->listed.recover(candidate)));
            source.afterDeliveryRead=null;source.review=delivery;
            source.afterCancellationRead=()->source.cancellation=cancel;
            assertEquals(503,rejected(()->listed.recover(candidate)));
            source.afterCancellationRead=null;source.review=null;source.cancellation=cancel;
            source.afterCancellationRead=()->source.review=delivery;
            assertEquals(503,rejected(()->listed.recover(candidate)));
            assertEquals("PENDING",listed.inspectRequest(u.getEmail(),buy.requestId()).pending().status());
            assertEquals(n("201.00"),settlement.summary(u.getId()).reserved());cash(u,"799.00");
            assertEquals(0,listed.holding(u.getEmail(),buy.product(),ETF.substring(7)));
        }finally{source.afterDeliveryRead=null;source.afterCancellationRead=null;source.review=null;source.cancellation=null;}
        source.cancellation=cancel;
        try{assertEquals("CANCELLED",listed.recover(candidate));cash(u,"1000.00");}
        finally{source.cancellation=null;}
    }

    @Test void pendingRecoveryPagesRequireUnambiguousEvidenceAndRejectHistoricalCorruption(){
        var u=user();var other=user();
        var buy=req("listed-recover-buy-01",false,ListedExecutions.Side.BUY,2);
        review(u,buy,"recovery-buy","100.00","1.00",false);var r=source.review;
        source.review=new ListedExecutions.Review(r.owner(),r.request(),r.executionId(),r.evidence(),r.fees(),r.termsVersion(),r.executionVersion(),r.calendarVersion(),r.executedAt(),null,false);
        var p=listed.stage(u.getEmail(),buy);cash(u,"799.00");
        var candidate=new ListedExecutions.RecoveryCandidate(p.id(),u.getId(),buy);
        assertEquals(503,rejected(()->listed.recover(candidate)));
        assertEquals(409,rejected(()->listed.recover(new ListedExecutions.RecoveryCandidate(UUID.randomUUID().toString(),u.getId(),buy))));
        assertEquals(404,rejected(()->listed.recover(new ListedExecutions.RecoveryCandidate(p.id(),other.getId(),buy))));
        review(u,buy,"recovery-buy","100.00","1.00",true);
        source.cancellation=new ListedExecutions.Cancellation(u.getId(),buy,"recovery-buy","cancel-version",NOW);
        assertEquals(503,rejected(()->listed.recover(candidate)));cash(u,"799.00");
        source.cancellation=null;
        var worker=new ListedRecoveryWorker(listed);String cursor=null;boolean found=false;
        do{
            var batch=worker.recover(cursor,1);
            assertTrue(batch.outcomes().size()<=1);
            found|=batch.outcomes().stream().anyMatch(x->x.id().equals(p.id())&&"POSTED".equals(x.status()));
            cursor=batch.nextCursor();
        }while(cursor!=null);
        assertTrue(found);assertEquals("POSTED",listed.recover(candidate));cash(u,"799.00");
        assertEquals(2,listed.holding(u.getEmail(),buy.product(),ETF.substring(7)));
        assertThrows(IllegalArgumentException.class,()->worker.recover(null,101));
        assertThrows(IllegalStateException.class,()->new TransactionTemplate(transactions).executeWithoutResult(tx->worker.recover(null,1)));
        db.update("UPDATE paper_listed_pending SET terms_version='changed' WHERE id=?",p.id());
        assertEquals(503,rejected(()->listed.holding(u.getEmail(),buy.product(),ETF.substring(7))));
        db.update("UPDATE paper_listed_pending SET terms_version='terms' WHERE id=?",p.id());
        db.update("DELETE FROM settlement_journal WHERE user_id=? AND event_key=?",u.getId(),"SPEND:PAYMENT:LISTED:"+p.id()+":FULL");
        assertEquals(503,rejected(()->listed.holding(u.getEmail(),ListedInvestmentPreview.Product.BOND,BOND.substring(7))));
        cash(other,"1000.00");
    }
    @Test void postedPendingOriginCannotSilentlyDisappearOrBecomeDirect(){
        var u=user();var buy=req("listed-origin-buy-01",false,ListedExecutions.Side.BUY,2);
        review(u,buy,"origin-buy","100.00","1.00",false);var r=source.review;
        source.review=new ListedExecutions.Review(r.owner(),r.request(),r.executionId(),r.evidence(),r.fees(),r.termsVersion(),r.executionVersion(),r.calendarVersion(),r.executedAt(),null,false);
        var p=listed.stage(u.getEmail(),buy);
        review(u,buy,"origin-buy","100.00","1.00",true);
        var posted=listed.apply(u.getEmail(),buy);cash(u,"799.00");
        assertEquals(p.id(),db.queryForObject("SELECT pending_id FROM paper_listed_executions WHERE id=?",String.class,posted.id()));
        db.update("UPDATE paper_listed_executions SET pending_id=NULL WHERE id=?",posted.id());
        assertEquals(503,rejected(()->listed.inspect(u.getEmail(),posted.id())));
        db.update("UPDATE paper_listed_executions SET pending_id=id WHERE id=?",posted.id());
        assertEquals(posted,listed.inspect(u.getEmail(),posted.id()));
        db.update("DELETE FROM paper_listed_pending WHERE id=?",p.id());
        assertEquals(503,rejected(()->listed.inspect(u.getEmail(),posted.id())));
        assertEquals(503,rejected(()->listed.apply(u.getEmail(),buy)));
        assertEquals(503,rejected(()->listed.holding(u.getEmail(),buy.product(),ETF.substring(7))));
        cash(u,"799.00");
    }
    @Test void pendingSalesReserveSettledUnitsAndCreditOnlyOnReviewedDelivery(){
        var u=user();var other=user();source.cancellation=null;
        var buy=req("listed-sales-seed-01",false,ListedExecutions.Side.BUY,4);
        // Seed genuinely settled units before the sale trade date.
        var e=new ListedInvestmentPreview.Evidence(buy.product(),buy.key(),buy.key().substring(7),true,1,100,
            ListedInvestmentPreview.Basis.INR_PER_UNIT,n("100.00"),TRADE.minusDays(5),TRADE.minusDays(3),null);
        source.review=new ListedExecutions.Review(u.getId(),buy,"sale-seed",e,n("2.00"),"terms","execution","calendar",NOW.minusSeconds(7*86400),NOW.minusSeconds(5*86400),true);
        listed.apply(u.getEmail(),buy);cash(u,"598.00");
        var sell=req("listed-sales-stage-01",false,ListedExecutions.Side.SELL,3);
        review(u,sell,"sale-stage","110.00","1.00",false);var finalReview=source.review;
        source.review=new ListedExecutions.Review(finalReview.owner(),sell,finalReview.executionId(),finalReview.evidence(),finalReview.fees(),finalReview.termsVersion(),finalReview.executionVersion(),finalReview.calendarVersion(),finalReview.executedAt(),null,false);
        var p=listed.stage(u.getEmail(),sell);assertEquals(n("329.00"),p.cash());cash(u,"598.00");
        assertEquals(4,listed.holding(u.getEmail(),sell.product(),ETF.substring(7)));
        assertEquals(1,listed.availableUnits(u.getEmail(),sell.product(),ETF.substring(7)));
        assertEquals(p,listed.stage(u.getEmail(),sell));assertEquals(503,rejected(()->listed.apply(u.getEmail(),sell)));
        var competing=req("listed-sales-compete-1",false,ListedExecutions.Side.SELL,2);
        review(u,competing,"competing-sale","110.00","1.00",true);
        assertEquals(503,rejected(()->listed.apply(u.getEmail(),competing)));
        review(other,competing,"foreign-sale","110.00","1.00",false);var foreign=source.review;
        source.review=new ListedExecutions.Review(foreign.owner(),competing,foreign.executionId(),foreign.evidence(),foreign.fees(),foreign.termsVersion(),foreign.executionVersion(),foreign.calendarVersion(),foreign.executedAt(),null,false);
        assertEquals(503,rejected(()->listed.stage(other.getEmail(),competing)));
        review(u,sell,"sale-stage","110.00","1.00",true);
        new TransactionTemplate(transactions).executeWithoutResult(tx->{listed.apply(u.getEmail(),sell);tx.setRollbackOnly();});
        cash(u,"598.00");assertEquals(1,listed.availableUnits(u.getEmail(),sell.product(),ETF.substring(7)));
        var posted=listed.apply(u.getEmail(),sell);assertEquals(p.id(),posted.id());cash(u,"927.00");
        assertEquals(1,listed.availableUnits(u.getEmail(),sell.product(),ETF.substring(7)));
        assertEquals(posted,listed.apply(u.getEmail(),sell));
        var cancel=req("listed-sales-cancel-01",false,ListedExecutions.Side.SELL,1);
        // For a later staged sale the reviewed trade cannot precede the last settlement.
        var ce=new ListedInvestmentPreview.Evidence(cancel.product(),cancel.key(),cancel.key().substring(7),true,1,100,
            ListedInvestmentPreview.Basis.INR_PER_UNIT,n("110.00"),SETTLED,SETTLED.plusDays(2),null);
        source.review=new ListedExecutions.Review(u.getId(),cancel,"sale-cancel",ce,n("1.00"),"terms","execution","calendar",NOW,null,false);
        var c=listed.stage(u.getEmail(),cancel);assertEquals(0,listed.availableUnits(u.getEmail(),sell.product(),ETF.substring(7)));
        source.cancellation=new ListedExecutions.Cancellation(u.getId(),cancel,"sale-cancel","cancel-review",NOW);
        assertEquals("CANCELLED",listed.cancel(u.getEmail(),cancel).status());cash(u,"927.00");
        assertEquals(1,listed.availableUnits(u.getEmail(),sell.product(),ETF.substring(7)));
        db.update("DELETE FROM paper_listed_pending WHERE id=?",c.id());
        assertEquals(503,rejected(()->listed.holding(u.getEmail(),sell.product(),ETF.substring(7))));
        cash(other,"1000.00");source.cancellation=null;
    }
}
