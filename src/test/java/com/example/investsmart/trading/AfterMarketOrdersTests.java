package com.example.investsmart.trading;

import com.example.investsmart.entity.*;
import com.example.investsmart.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:amo-orders;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@ActiveProfiles("test") @Import(AfterMarketOrdersTests.Config.class)
class AfterMarketOrdersTests {
    static final Instant NOW=Instant.parse("2026-11-29T05:00:00Z");
    static class Windows implements AfterMarketOrders.SessionWindows {
        volatile Optional<AfterMarketOrders.Session> value;
        volatile AfterMarketOrders.SessionWindows reviewed;
        volatile Instant now=NOW;
        public Optional<AfterMarketOrders.Session> next(String exchange){return reviewed==null?value:reviewed.next(exchange);}
    }
    static final String LISTING_VERSION="amo-listing-v1:"+"a".repeat(64);
    static class Listings implements AfterMarketListingEligibility {
        final Windows time;volatile boolean missing;volatile Evidence override;volatile AfterMarketListingEligibility source;
        Listings(Windows time){this.time=time;}
        public Optional<Evidence> current(String exchange,String key){return source!=null?source.current(exchange,key):missing?Optional.empty():Optional.of(override==null?new Evidence(exchange,key,exchange+"_EQ","EQ",LISTING_VERSION,time.now,time.now.plusSeconds(3600),true):override);}
        public BrokerOrderRules.Terms requireOrder(String exchange,AfterMarketSubmission request,Instant now){
            if(source!=null)return source.requireOrder(exchange,request,now);
            var terms=new BrokerOrderRules.Terms(requireVersion(exchange,request.instrumentKey(),now),BrokerOrderRules.TickUnit.RUPEES,new BigDecimal("0.01"),1,1_000_000);terms.validate(request);return terms;
        }
    }
    @org.springframework.boot.test.context.TestConfiguration static class Config {
        @Bean Windows amoWindows(){return new Windows();}
        @Bean Listings amoListings(Windows w){return new Listings(w);}
        @Bean @Primary Clock amoAccountingClock(Windows w){return new Clock(){public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return Clock.fixed(w.now,zone);}public Instant instant(){return w.now;}};}
        @Bean AfterMarketExpiryRecovery amoExpiryRecovery(JdbcTemplate db,AfterMarketOrders orders,Clock clock){return new AfterMarketExpiryRecovery(db,orders,clock);}
        @Bean AfterMarketOrders amoOrders(UserRepository u,StockRepository s,JdbcTemplate db,com.example.investsmart.settlement.SettlementAccounting a,PaperPolicy p,Windows w,Listings listings){return new AfterMarketOrders(u,s,db,a,p,new Clock(){public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return Clock.fixed(w.now,zone);}public Instant instant(){return w.now;}},w,listings);}
    }
    @Autowired AfterMarketOrders service;@Autowired Windows windows;@Autowired UserRepository users;
    @Autowired StockRepository stocks;@Autowired JdbcTemplate db;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
    @Autowired com.example.investsmart.settlement.SettlementAccounting accounting;
    @Autowired com.example.investsmart.settlement.SettlementFunds funds;
    @Autowired com.example.investsmart.service.WalletService wallet;
    @Autowired com.example.investsmart.settlement.JournalPeriodService periods;
    @Autowired com.example.investsmart.reports.JournalPeriodReportMapper reports;
    @Autowired AfterMarketExpiryRecovery recovery;
    @Autowired Clock accountingClock;
    @Autowired Listings listings;
    User user,other;Stock stock;
    User user(){var u=new User();u.setEmail(UUID.randomUUID()+"@example.invalid");u.setEmailVerified(true);u.setRole("USER");u.setVirtualBalance(new BigDecimal("10000"));return users.saveAndFlush(u);}
    @BeforeEach void setup(){windows.now=NOW;windows.reviewed=null;listings.missing=false;listings.override=null;listings.source=null;user=user();other=user();stock=new Stock();stock.setSymbol(UUID.randomUUID().toString());stock.setInstrumentKey("NSE_EQ|"+UUID.randomUUID());stock.setExchange("NSE");stock=stocks.saveAndFlush(stock);windows.value=Optional.of(new AfterMarketOrders.Session("NSE","synthetic-v1",new AfterMarketDispatchPolicy.Window(NOW.plusSeconds(86400),NOW.plusSeconds(100000))));}
    @AfterEach void cleanup(){for(var u:List.of(user,other)){db.update("DELETE FROM paper_amo_queue WHERE user_id=?",u.getId());com.example.investsmart.settlement.SettlementTestCleanup.account(db,u.getId());users.deleteById(u.getId());}db.update("DELETE FROM paper_amo_listing_observations WHERE instrument_key=?",stock.getInstrumentKey());stocks.deleteById(stock.getId());}
    AfterMarketSubmission request(String key,int quantity){return new AfterMarketSubmission(key,stock.getId(),stock.getInstrumentKey(),quantity,new BigDecimal("100"));}
    BigDecimal cash(){return users.findById(user.getId()).orElseThrow().getVirtualBalance();}
    @Test void ownedReadsAreBoundedAndDoNotMoveMoney(){
        assertTrue(service.list(other.getEmail(),100,0).isEmpty());
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,other.getId()));
        var first=service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1));
        var second=service.submit(user.getEmail(),request(UUID.randomUUID().toString(),2));
        var expected=new ArrayList<>(List.of(first.id(),second.id()));expected.sort(Comparator.reverseOrder());
        var before=cash();var journal=db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=?",Integer.class,user.getId());
        listings.missing=true;windows.value=Optional.empty();
        assertEquals(expected,service.list(user.getEmail(),100,0).stream().map(AfterMarketOrders.Detail::id).toList());
        assertEquals(expected.get(1),service.list(user.getEmail(),1,1).getFirst().id());
        var detail=service.inspect(user.getEmail(),first.id());assertEquals(stock.getInstrumentKey(),detail.instrumentKey());assertEquals(1,detail.quantity());assertEquals(first.reservedCash(),detail.reservedCash());
        assertEquals(before,cash());assertEquals(journal,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=?",Integer.class,user.getId()));
        assertTrue(service.list(user.getEmail(),100,10000).isEmpty());
        for(String id:List.of(first.id(),UUID.randomUUID().toString(),"invalid"))assertEquals(404,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.inspect(other.getEmail(),id)).getStatusCode().value());
        for(var bounds:List.of(new int[]{0,0},new int[]{101,0},new int[]{1,-1},new int[]{1,10001}))assertEquals(400,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.list(user.getEmail(),bounds[0],bounds[1])).getStatusCode().value());
    }
    @Test void readsRequireActiveAccountAndShowCancellation(){
        var order=service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1));service.cancel(user.getEmail(),order.id());
        assertEquals("CANCELLED",service.inspect(user.getEmail(),order.id()).status());assertEquals(new BigDecimal("0.00"),service.list(user.getEmail(),1,0).getFirst().reservedCash());
        for(String email:Arrays.asList(null,"",UUID.randomUUID()+"@example.invalid")){
            assertEquals(401,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.list(email,1,0)).getStatusCode().value());
            assertEquals(401,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.inspect(email,order.id())).getStatusCode().value());
        }
        user.setAccountStatus("SUSPENDED");users.saveAndFlush(user);
        assertEquals(403,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.list(user.getEmail(),1,0)).getStatusCode().value());
        assertEquals(403,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.inspect(user.getEmail(),order.id())).getStatusCode().value());
    }
    @Test void sourceCachePreparationAndExpiryPreserveMoneyWithoutLockedProviderCalls(){sourceCacheFlow(false);}
    @Test void corruptedDurableEvidenceBlocksNewMoneyButPreservesRetryAndRefund(){sourceCacheFlow(true);}
    void sourceCacheFlow(boolean corrupt){
        stock.setInstrumentKey("NSE_EQ|INE000000001");stock.setIsin("INE000000001");stock=stocks.saveAndFlush(stock);
        var target=new com.example.investsmart.market.MarketInstrument(stock.getInstrumentKey(),stock.getSymbol(),"Synthetic fixture","NSE",stock.getIsin());
        var provider=org.mockito.Mockito.mock(com.example.investsmart.market.MarketDataProvider.class);
        org.mockito.Mockito.when(provider.classifyEquity(org.mockito.ArgumentMatchers.argThat((com.example.investsmart.market.MarketInstrument value)->value!=null&&target.getInstrumentKey().equals(value.getInstrumentKey())&&target.getIsin().equals(value.getIsin())&&target.getExchange().equals(value.getExchange())))).thenAnswer(call->{assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());return Optional.of(new com.example.investsmart.market.EquityListingClassification("NSE",target.getInstrumentKey(),target.getIsin(),"NSE_EQ","EQ","NORMAL",1,1,100000,new BigDecimal("5"),"a".repeat(64)));});
        org.mockito.Mockito.when(provider.suspendedInstruments()).thenAnswer(call->{assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());return Optional.of(new com.example.investsmart.market.SuspendedInstrumentSnapshot(Set.of(),"b".repeat(64)));});
        var store=new BrokerListingObservationRepository(db,transactions);var cache=new BrokerAfterMarketListings(provider,accountingClock,store,BrokerOrderRules.TickUnit.PAISE);listings.source=cache;
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1)));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));org.mockito.Mockito.verifyNoInteractions(provider);
        var gateway=new AfterMarketSubmissionGateway(service,stocks,cache::prepare);var input=request(UUID.randomUUID().toString(),1);var order=gateway.submit(user.getEmail(),input);
        assertEquals(cache.current("NSE",stock.getInstrumentKey()).orElseThrow().version(),db.queryForObject("SELECT eligibility_version FROM paper_amo_queue WHERE id=?",String.class,order.id()));
        String version=db.queryForObject("SELECT eligibility_version FROM paper_amo_queue WHERE id=?",String.class,order.id());
        assertEquals(cache.current("NSE",stock.getInstrumentKey()).orElseThrow(),store.find(version).orElseThrow().decision());
        assertEquals(new BigDecimal("0.05"),db.queryForObject("SELECT price_tick FROM paper_amo_queue WHERE id=?",BigDecimal.class,order.id()));
        assertEquals("PAISE",db.queryForObject("SELECT tick_unit FROM paper_amo_queue WHERE id=?",String.class,order.id()));
        var frozen=BrokerOrderRules.from(store.find(version).orElseThrow(),BrokerOrderRules.TickUnit.PAISE);
        assertEquals(frozen.version(),db.queryForObject("SELECT contract_version FROM paper_amo_queue WHERE id=?",String.class,order.id()));
        assertEquals(frozen.maximumQuantity(),db.queryForObject("SELECT maximum_quantity FROM paper_amo_queue WHERE id=?",Integer.class,order.id()));
        assertEquals(frozen.quantityStep(),db.queryForObject("SELECT quantity_step FROM paper_amo_queue WHERE id=?",Integer.class,order.id()));
        assertTrue(new BrokerAfterMarketListings(provider,accountingClock,store).current("NSE",stock.getInstrumentKey()).isEmpty());assertTrue(store.find(version).isPresent());
        if(corrupt){db.update("UPDATE paper_amo_listing_observations SET security_type='SME' WHERE version_id=?",version);
            assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1)));
            assertEquals(order,gateway.submit(user.getEmail(),input));assertEquals(new BigDecimal("9899.97"),cash());}
        assertEquals(new BigDecimal("9899.97"),cash());windows.now=NOW.plusSeconds(300);
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1)));assertEquals(order,service.submit(user.getEmail(),input));
        windows.now=NOW.plusSeconds(100000);assertEquals("EXPIRED",service.expire(user.getId(),order.id()).status());assertEquals(new BigDecimal("10000.00"),cash());
        org.mockito.Mockito.verify(provider,org.mockito.Mockito.times(1)).classifyEquity(org.mockito.ArgumentMatchers.argThat((com.example.investsmart.market.MarketInstrument value)->value!=null&&target.getInstrumentKey().equals(value.getInstrumentKey())&&target.getIsin().equals(value.getIsin())&&target.getExchange().equals(value.getExchange())));org.mockito.Mockito.verify(provider,org.mockito.Mockito.times(1)).suspendedInstruments();
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RESERVE'",Integer.class,user.getId()));
    }
    @Test void sourceGatewayRejectsAnonymousIdentityAndAmbientTransactionsBeforePreparation(){
        var preparation=org.mockito.Mockito.mock(AfterMarketSubmissionGateway.Preparation.class);
        var gateway=new AfterMarketSubmissionGateway(service,stocks,preparation);var input=request(UUID.randomUUID().toString(),1);
        assertEquals(401,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->gateway.submit(null,input)).getStatusCode().value());
        assertEquals(400,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->gateway.submit(user.getEmail(),input)).getStatusCode().value());
        new org.springframework.transaction.support.TransactionTemplate(transactions).executeWithoutResult(tx->assertThrows(IllegalStateException.class,()->gateway.submit(user.getEmail(),input)));
        org.mockito.Mockito.verifyNoInteractions(preparation);assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));
    }
    @Test void sourceGatewayFailureIsSanitizedAndCommittedConcurrentRetryStillWorks(){
        stock.setInstrumentKey("NSE_EQ|INE000000001");stock.setIsin("INE000000001");stock=stocks.saveAndFlush(stock);
        var input=request(UUID.randomUUID().toString(),1);
        var failed=new AfterMarketSubmissionGateway(service,stocks,target->{assertFalse(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive());throw new IllegalStateException("private provider detail");});
        var failure=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->failed.submit(user.getEmail(),input));assertEquals(503,failure.getStatusCode().value());assertFalse(failure.getReason().contains("private"));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));
        var racing=new AfterMarketSubmissionGateway(service,stocks,target->{service.submit(user.getEmail(),input);throw new IllegalStateException("source unavailable after another commit");});
        var order=racing.submit(user.getEmail(),input);assertEquals(new BigDecimal("9899.97"),cash());assertEquals(order,failed.submit(user.getEmail(),input));
        var changed=request(input.requestId(),2);assertEquals(409,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->failed.submit(user.getEmail(),changed)).getStatusCode().value());
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RESERVE'",Integer.class,user.getId()));
    }
    @Test void contractRejectionsOccurBeforeLedgerInitialization(){
        listings.source=new AfterMarketListingEligibility(){
            public Optional<Evidence> current(String exchange,String key){return Optional.of(new Evidence(exchange,key,exchange+"_EQ","EQ",LISTING_VERSION,NOW,NOW.plusSeconds(300),true));}
            public BrokerOrderRules.Terms requireOrder(String exchange,AfterMarketSubmission request,Instant now){var terms=new BrokerOrderRules.Terms(requireVersion(exchange,request.instrumentKey(),now),BrokerOrderRules.TickUnit.RUPEES,new BigDecimal("0.05"),1,10);terms.validate(request);return terms;}
        };
        for(var input:List.of(request(UUID.randomUUID().toString(),11),new AfterMarketSubmission(UUID.randomUUID().toString(),stock.getId(),stock.getInstrumentKey(),1,new BigDecimal("100.01")))){
            var failure=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),input));assertEquals(400,failure.getStatusCode().value());
        }
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));assertEquals(0,cash().compareTo(new BigDecimal("10000")));
    }
    @Test void listingEvidenceVersionIsSavedButRetryAndCancelNeedNoNewEligibility(){
        var input=request(UUID.randomUUID().toString(),1);var order=service.submit(user.getEmail(),input);
        assertEquals(LISTING_VERSION,db.queryForObject("SELECT eligibility_version FROM paper_amo_queue WHERE id=?",String.class,order.id()));
        listings.missing=true;assertEquals(order,service.submit(user.getEmail(),input));
        service.cancel(user.getEmail(),order.id());assertEquals(new BigDecimal("10000.00"),cash());
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RESERVE'",Integer.class,user.getId()));
    }
    @Test void missingListingEvidenceCannotInitializeOrReserveMoney(){
        listings.missing=true;
        var failure=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1)));
        assertEquals(503,failure.getStatusCode().value());assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_amo_queue WHERE user_id=?",Integer.class,user.getId()));assertEquals(0,cash().compareTo(new BigDecimal("10000")));
    }
    @Test void staleOrExcludedListingCannotInitializeOrReserveMoney(){
        for(var evidence:List.of(new AfterMarketListingEligibility.Evidence("NSE",stock.getInstrumentKey(),"NSE_EQ","EQ",LISTING_VERSION,NOW.minusSeconds(7200),NOW,false),
                new AfterMarketListingEligibility.Evidence("NSE",stock.getInstrumentKey(),"NSE_EQ","ETF",LISTING_VERSION,NOW,NOW.plusSeconds(3600),true),
                new AfterMarketListingEligibility.Evidence("NSE",stock.getInstrumentKey(),"NSE_EQ","EQ",LISTING_VERSION,NOW,NOW.plusSeconds(3600),false))){
            listings.override=evidence;assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1)));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));
        }
        assertEquals(0,cash().compareTo(new BigDecimal("10000")));
    }
    @Test void reviewedScheduleBindsSavedWindowAndMissingCoverageNeverReservesAgain(){
        String csv="date,state,open_utc,close_utc\n2026-11-29,CLOSED,,\n2026-11-30,OPEN,2026-11-30T03:45:00Z,2026-11-30T10:00:00Z\n";
        var schedule=ReviewedEquitySessionSchedule.fromReviewedCsv(csv.getBytes(java.nio.charset.StandardCharsets.UTF_8),"NSE","https://example.invalid/synthetic.csv",accountingClock);windows.reviewed=schedule;
        var input=request(UUID.randomUUID().toString(),1);var order=service.submit(user.getEmail(),input);
        assertEquals(schedule.version(),db.queryForObject("SELECT session_version FROM paper_amo_queue WHERE id=?",String.class,order.id()));
        assertEquals(Instant.parse("2026-11-30T03:45:00Z"),db.queryForObject("SELECT session_open FROM paper_amo_queue WHERE id=?",java.sql.Timestamp.class,order.id()).toInstant());
        windows.now=Instant.parse("2026-11-30T03:45:00Z");
        var blocked=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1)));assertEquals(503,blocked.getStatusCode().value());
        assertEquals(order,service.submit(user.getEmail(),input));
        windows.now=Instant.parse("2026-12-01T05:00:00Z");
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1)));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RESERVE'",Integer.class,user.getId()));
        assertEquals(new BigDecimal("9899.97"),cash());assertEquals("EXPIRED",service.expire(user.getId(),order.id()).status());assertEquals(new BigDecimal("10000.00"),cash());
    }
    com.example.investsmart.dto.JournalPeriodEvidence period(){
        var from=db.queryForObject("SELECT initialized_at FROM settlement_accounts WHERE user_id=?",java.sql.Timestamp.class,user.getId()).toInstant();
        var to=db.queryForObject("SELECT MAX(occurred_at) FROM settlement_journal WHERE user_id=?",java.sql.Timestamp.class,user.getId()).toInstant().plusSeconds(1);
        return periods.read(user.getEmail(),from,to);
    }
    void changes(com.example.investsmart.reports.JournalPeriodReport report,String settled,String reserved){
        for(var list:List.of(report.directChanges(),report.groupedChanges())){
            assertEquals(settled,list.get(0).change());assertEquals(reserved,list.get(1).change());
            assertEquals(settled==null?"UNAVAILABLE":"VERIFIED_SUPPLIED_CHANGE",list.get(0).status());
            assertEquals("VERIFIED_SUPPLIED_CHANGE",list.get(1).status());
        }
        assertFalse(report.coverage().completeFinancialHistory());
        assertTrue(report.unavailableScopes().stream().allMatch(s->"UNAVAILABLE".equals(s.status())));
    }
    @Test void actualAmoFundingReportsSelectedChangesWithoutLeakingOrderIdentity(){
        var input=request(UUID.randomUUID().toString(),10);var order=service.submit(user.getEmail(),input);
        var queued=period();assertEquals(1,queued.entries().size());
        assertEquals("PAPER_AMO",queued.entries().getFirst().raw().referenceKind());
        assertEquals(com.example.investsmart.dto.SettlementFundingPage.Verification.MATCHED,queued.entries().getFirst().funding().verification());
        changes(reports.map(queued),"-1000.30","1000.30");
        assertTrue(periods.read(other.getEmail(),queued.fromInclusive(),queued.toExclusive()).entries().isEmpty());
        service.cancel(user.getEmail(),order.id());service.cancel(user.getEmail(),order.id());
        var cancelled=period();assertEquals(2,cancelled.entries().size());
        assertTrue(cancelled.entries().stream().allMatch(e->e.funding().verification()==com.example.investsmart.dto.SettlementFundingPage.Verification.MATCHED));
        var external=reports.map(cancelled);changes(external,"0.00","0.00");
        assertEquals(Set.of("RESERVATION","REFUND"),external.rows().stream().map(r->r.interpretationStatus()).collect(java.util.stream.Collectors.toSet()));
        for(String privateValue:List.of(order.id(),input.requestId(),stock.getInstrumentKey(),user.getEmail()))assertFalse(external.toString().contains(privateValue));
    }
    @Test void creditFundedExpiryDoesNotInventHistoricalRefundDestination(){
        user.setVirtualBalance(new BigDecimal("100"));users.saveAndFlush(user);
        new org.springframework.transaction.support.TransactionTemplate(transactions).executeWithoutResult(tx->{
            var locked=users.findByEmailForUpdate(user.getEmail()).orElseThrow();accounting.prepare(locked);
            accounting.pending(locked,"amo-report-credit","NSE","EQUITY",LocalDate.of(2026,11,30),new BigDecimal("700"),false);
        });
        var order=service.submit(user.getEmail(),request(UUID.randomUUID().toString(),5));
        changes(reports.map(period()),"-100.00","500.15");
        windows.now=NOW.plusSeconds(100000);service.expire(user.getId(),order.id());
        var expired=period();var refund=expired.entries().stream().filter(e->"RELEASE".equals(e.raw().action())).findFirst().orElseThrow();
        assertEquals(com.example.investsmart.settlement.FundingEffectClassifier.Coverage.UNKNOWN_CREDIT_REFUND_DESTINATION,refund.fundingEffect().coverage());
        changes(reports.map(expired),null,"0.00");
        assertEquals(new BigDecimal("800.00"),cash());
    }
    @Test void missingAmoAllocationEvidenceWithholdsChangesAndNeverRepairsMoneyOnRead(){
        var order=service.submit(user.getEmail(),request(UUID.randomUUID().toString(),10));var before=balances();
        db.update("DELETE FROM settlement_allocation_events WHERE user_id=?",user.getId());
        var evidence=period();assertEquals(com.example.investsmart.dto.SettlementFundingPage.Verification.INCOMPLETE,evidence.entries().getFirst().funding().verification());
        var report=reports.map(evidence);assertEquals(1,report.rows().size());
        for(var list:List.of(report.directChanges(),report.groupedChanges()))assertTrue(list.stream().allMatch(c->"UNAVAILABLE".equals(c.status())&&c.change()==null));
        assertEquals(before,balances());assertEquals(order.reservedCash(),db.queryForObject("SELECT reserved_cash FROM paper_amo_queue WHERE id=?",BigDecimal.class,order.id()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_allocation_events WHERE user_id=?",Integer.class,user.getId()));
    }
    @Test void boundedExpiryPagesReturnFundsAcrossOwnersAndRepeatEmpty(){
        service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1));service.submit(user.getEmail(),request(UUID.randomUUID().toString(),2));
        service.submit(other.getEmail(),request(UUID.randomUUID().toString(),3));assertEquals(0,recovery.run(1,null).selected());
        windows.now=NOW.plusSeconds(100000);var first=recovery.run(1,null);assertEquals(1,first.expired());assertNotNull(first.next());
        var rest=recovery.run(100,first.next());assertEquals(2,rest.expired());assertNull(rest.next());assertEquals(0,recovery.run(100,null).selected());
        assertEquals(new BigDecimal("10000.00"),cash());assertEquals(new BigDecimal("10000.00"),users.findById(other.getId()).orElseThrow().getVirtualBalance());
        assertEquals(3,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id IN (?,?) AND action='RELEASE'",Integer.class,user.getId(),other.getId()));
    }
    @Test void enclosingTransactionCannotMergeExpiryBatchMoneyChanges(){
        var order=service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1));windows.now=NOW.plusSeconds(100000);var before=balances();
        assertThrows(IllegalStateException.class,()->new org.springframework.transaction.support.TransactionTemplate(transactions).execute(tx->recovery.run(100,null)));
        assertEquals(before,balances());assertEquals("QUEUED",db.queryForObject("SELECT status FROM paper_amo_queue WHERE id=?",String.class,order.id()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,user.getId()));
        assertEquals(1,recovery.run(100,null).expired());assertEquals(new BigDecimal("10000.00"),cash());
    }
    @Test void failedExpiryRollsBackOnlyItsOwnMoneyAndLaterPassRecovers(){
        var bad=service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1));
        service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1));service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1));
        db.execute("ALTER TABLE paper_amo_queue ADD CONSTRAINT amo_expiry_test_failure CHECK(status<>'EXPIRED' OR id<>'"+bad.id()+"')");
        windows.now=NOW.plusSeconds(100000);
        try{var batch=recovery.run(100,null);assertEquals(3,batch.selected());assertEquals(2,batch.expired());assertEquals(1,batch.failed());
            assertEquals(new BigDecimal("9899.97"),cash());assertEquals(new BigDecimal("100.03"),balances().reserved());
            assertEquals("QUEUED",db.queryForObject("SELECT status FROM paper_amo_queue WHERE id=?",String.class,bad.id()));
            assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,user.getId()));
        }finally{db.execute("ALTER TABLE paper_amo_queue DROP CONSTRAINT amo_expiry_test_failure");}
        assertEquals(1,recovery.run(100,null).expired());assertEquals(new BigDecimal("10000.00"),cash());assertEquals(new BigDecimal("0.00"),balances().reserved());
        assertEquals(3,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,user.getId()));
    }
    @Test void submitRetryAndCancelReserveAndReleaseExactlyOnce(){
        var input=request(UUID.randomUUID().toString(),10);var first=service.submit(user.getEmail(),input);
        assertEquals(new BigDecimal("1000.30"),first.reservedCash());assertEquals(new BigDecimal("8999.70"),cash());
        int events=db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=?",Integer.class,user.getId());
        windows.value=Optional.empty();assertEquals(first,service.submit(user.getEmail(),input));
        assertEquals(events,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=?",Integer.class,user.getId()));
        var cancelled=service.cancel(user.getEmail(),first.id());assertEquals("CANCELLED",cancelled.status());
        assertEquals(new BigDecimal("10000.00"),cash());assertEquals(cancelled,service.cancel(user.getEmail(),first.id()));
        assertEquals(cancelled,service.submit(user.getEmail(),input));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,user.getId()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM orders WHERE user_id=?",Integer.class,user.getId()));
    }
    @Test void reducedSavedReservationCannotStrandCashOnCancelExpiryOrReplay(){
        var input=request(UUID.randomUUID().toString(),1);var order=service.submit(user.getEmail(),input);
        var before=balances();int events=db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=?",Integer.class,user.getId());
        db.update("UPDATE paper_amo_queue SET reserved_cash=reserved_cash-1 WHERE id=?",order.id());
        try{
            assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.inspect(user.getEmail(),order.id())).getStatusCode().value());
            assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.replay(user.getEmail(),input)).getStatusCode().value());
            assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),input)).getStatusCode().value());
            assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.cancel(user.getEmail(),order.id())).getStatusCode().value());
            windows.now=NOW.plusSeconds(100000);
            assertEquals(503,assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.expire(user.getId(),order.id())).getStatusCode().value());
            assertEquals(before,balances());
            assertEquals(events,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=?",Integer.class,user.getId()));
        }finally{db.update("UPDATE paper_amo_queue SET reserved_cash=reserved_cash+1 WHERE id=?",order.id());}
        listings.missing=true;windows.value=Optional.empty();
        assertEquals("EXPIRED",service.expire(user.getId(),order.id()).status());
        assertEquals(new BigDecimal("10000.00"),cash());assertEquals(new BigDecimal("0.00"),balances().reserved());
    }
    @Test void changedPayloadAndOtherOwnerCannotMutateQueue(){
        String key=UUID.randomUUID().toString();var view=service.submit(user.getEmail(),request(key,1));var before=cash();
        var conflict=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(key,2)));assertEquals(409,conflict.getStatusCode().value());
        var denied=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.cancel(other.getEmail(),view.id()));assertEquals(404,denied.getStatusCode().value());assertEquals(before,cash());
    }
    @Test void unavailableSessionAndInsufficientCashCreateNoReservation(){
        windows.value=Optional.empty();assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1)));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));
        setupWindow();assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1000)));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));assertEquals(0,cash().compareTo(new BigDecimal("10000")));
    }
    void setupWindow(){windows.value=Optional.of(new AfterMarketOrders.Session("NSE","synthetic-v1",new AfterMarketDispatchPolicy.Window(NOW.plusSeconds(86400),NOW.plusSeconds(100000))));}
    @Test void expiryIsInclusiveAtReviewedCloseAndIdempotent(){
        var input=request(UUID.randomUUID().toString(),10);var order=service.submit(user.getEmail(),input);
        windows.now=NOW.plusSeconds(100000).minusNanos(1);assertEquals(order,service.expire(user.getId(),order.id()));assertEquals(new BigDecimal("8999.70"),cash());
        windows.now=NOW.plusSeconds(100000);var expired=service.expire(user.getId(),order.id());assertEquals("EXPIRED",expired.status());
        assertEquals(new BigDecimal("10000.00"),cash());assertEquals(expired,service.expire(user.getId(),order.id()));
        assertEquals(expired,service.cancel(user.getEmail(),order.id()));assertEquals(expired,service.submit(user.getEmail(),input));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,user.getId()));
    }
    @Test void internalExpiryCanReturnFundsToSuspendedOwnerButCannotSelectAnotherOwner(){
        var order=service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1));windows.now=NOW.plusSeconds(100000);
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.expire(other.getId(),order.id()));
        user=users.findById(user.getId()).orElseThrow();user.setAccountStatus("SUSPENDED");users.saveAndFlush(user);
        assertEquals("EXPIRED",service.expire(user.getId(),order.id()).status());assertEquals(new BigDecimal("10000.00"),cash());
    }
    @Test void cancelRacingWithExpiryReturnsFundsOnce()throws Exception{
        var order=service.submit(user.getEmail(),request(UUID.randomUUID().toString(),10));windows.now=NOW.plusSeconds(100000);
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);var gate=new java.util.concurrent.CyclicBarrier(2);
        try{var cancel=pool.submit(()->{gate.await(5,java.util.concurrent.TimeUnit.SECONDS);return service.cancel(user.getEmail(),order.id());});
            var expiry=pool.submit(()->{gate.await(5,java.util.concurrent.TimeUnit.SECONDS);return service.expire(user.getId(),order.id());});
            var a=cancel.get(20,java.util.concurrent.TimeUnit.SECONDS);var b=expiry.get(20,java.util.concurrent.TimeUnit.SECONDS);assertEquals(a,b);
            assertTrue(List.of("CANCELLED","EXPIRED").contains(a.status()));assertEquals(new BigDecimal("10000.00"),cash());assertEquals(new BigDecimal("0.00"),balances().reserved());
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,user.getId()));
        }finally{pool.shutdownNow();}
    }
    @Test void queueInsertFailureRollsBackReserveAndInitialization(){
        db.execute("ALTER TABLE paper_amo_queue ADD CONSTRAINT amo_test_failure CHECK(quantity<>77)");
        try{assertThrows(org.springframework.dao.DataAccessException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),77)));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=?",Integer.class,user.getId()));assertEquals(0,cash().compareTo(new BigDecimal("10000")));
        }finally{db.execute("ALTER TABLE paper_amo_queue DROP CONSTRAINT amo_test_failure");}
    }
    @Test void competingRetriesShareOneReservation()throws Exception{
        var input=request(UUID.randomUUID().toString(),10);var pool=java.util.concurrent.Executors.newFixedThreadPool(2);
        try{var gate=new java.util.concurrent.CyclicBarrier(2);java.util.concurrent.Callable<AfterMarketOrders.View> call=()->{gate.await(5,java.util.concurrent.TimeUnit.SECONDS);return service.submit(user.getEmail(),input);};
            var a=pool.submit(call);var b=pool.submit(call);assertEquals(a.get(20,java.util.concurrent.TimeUnit.SECONDS),b.get(20,java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM paper_amo_queue WHERE user_id=?",Integer.class,user.getId()));assertEquals(new BigDecimal("8999.70"),cash());
        }finally{pool.shutdownNow();}
    }
    com.example.investsmart.settlement.SettlementFunds.Balances balances(){
        return new org.springframework.transaction.support.TransactionTemplate(transactions).execute(tx->{users.findByEmailForUpdate(user.getEmail()).orElseThrow();return funds.balances(user.getId());});
    }
    @Test void mixedFundingRestoresOriginalBucketsAndRestrictedCreditCannotFundOrders(){
        user.setVirtualBalance(new BigDecimal("100"));users.saveAndFlush(user);
        new org.springframework.transaction.support.TransactionTemplate(transactions).executeWithoutResult(tx->{
            var locked=users.findByEmailForUpdate(user.getEmail()).orElseThrow();accounting.prepare(locked);
            accounting.pending(locked,"reusable-fixture","NSE","EQUITY",LocalDate.of(2026,11,30),new BigDecimal("700"),false);
            accounting.pending(locked,"restricted-fixture","NSE","EQUITY",LocalDate.of(2026,11,30),new BigDecimal("200"),true);
        });
        var before=balances();assertEquals(new BigDecimal("800.00"),before.purchasable());assertEquals(new BigDecimal("200.00"),before.restricted());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),9)));
        assertEquals(before,balances());
        var order=service.submit(user.getEmail(),request(UUID.randomUUID().toString(),5));var reserved=balances();
        assertEquals(new BigDecimal("500.15"),reserved.reserved());assertEquals(new BigDecimal("0.00"),reserved.settled());
        assertEquals(new BigDecimal("299.85"),reserved.reusable());assertEquals(new BigDecimal("200.00"),reserved.restricted());
        service.cancel(user.getEmail(),order.id());assertEquals(before,balances());
        service.cancel(user.getEmail(),order.id());assertEquals(before,balances());
    }
    @Test void inactiveIdentityMismatchAndInvalidSessionCannotInitializeFunds(){
        var invalid=new AfterMarketSubmission(UUID.randomUUID().toString(),stock.getId(),"NSE_EQ|DIFFERENT",1,new BigDecimal("100"));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),invalid));
        windows.value=Optional.of(new AfterMarketOrders.Session("BSE","fixture",new AfterMarketDispatchPolicy.Window(NOW.plusSeconds(60),NOW.plusSeconds(120))));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1)));
        windows.value=Optional.of(new AfterMarketOrders.Session("NSE","fixture",new AfterMarketDispatchPolicy.Window(NOW,NOW.plusSeconds(60))));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1)));
        setupWindow();user.setAccountStatus("SUSPENDED");users.saveAndFlush(user);
        assertThrows(RuntimeException.class,()->service.submit(user.getEmail(),request(UUID.randomUUID().toString(),1)));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,user.getId()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM paper_amo_queue WHERE user_id=?",Integer.class,user.getId()));
    }
    @Test void cancelRacingWithReplayCannotCreateANewReservation()throws Exception{
        var input=request(UUID.randomUUID().toString(),10);var first=service.submit(user.getEmail(),input);
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);var gate=new java.util.concurrent.CyclicBarrier(2);
        try{
            var cancel=pool.submit(()->{gate.await(5,java.util.concurrent.TimeUnit.SECONDS);return service.cancel(user.getEmail(),first.id());});
            var replay=pool.submit(()->{gate.await(5,java.util.concurrent.TimeUnit.SECONDS);return service.submit(user.getEmail(),input);});
            assertEquals("CANCELLED",cancel.get(20,java.util.concurrent.TimeUnit.SECONDS).status());
            assertEquals(first.id(),replay.get(20,java.util.concurrent.TimeUnit.SECONDS).id());
            assertEquals(new BigDecimal("10000.00"),cash());assertEquals(new BigDecimal("0.00"),balances().reserved());
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RESERVE'",Integer.class,user.getId()));
            assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='RELEASE'",Integer.class,user.getId()));
        }finally{pool.shutdownNow();}
    }
    boolean attempt(Runnable operation){try{operation.run();return true;}catch(RuntimeException rejected){
        assertTrue(rejected instanceof org.springframework.web.server.ResponseStatusException||rejected instanceof com.example.investsmart.exception.BadRequestException);return false;}}
    @Test void walletWithdrawalAndSubmissionCannotSpendTheSameCash()throws Exception{
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);var gate=new java.util.concurrent.CyclicBarrier(2);
        var input=request(UUID.randomUUID().toString(),90);
        var withdrawal=new com.example.investsmart.dto.WalletRequest();withdrawal.setAmount(new BigDecimal("5000"));
        try{
            var buy=pool.submit(()->{gate.await(5,java.util.concurrent.TimeUnit.SECONDS);return attempt(()->service.submit(user.getEmail(),input));});
            var withdraw=pool.submit(()->{gate.await(5,java.util.concurrent.TimeUnit.SECONDS);return attempt(()->wallet.withdraw(user.getEmail(),withdrawal));});
            boolean bought=buy.get(20,java.util.concurrent.TimeUnit.SECONDS),withdrawn=withdraw.get(20,java.util.concurrent.TimeUnit.SECONDS);
            assertNotEquals(bought,withdrawn);var result=balances();
            assertEquals(new BigDecimal(withdrawn?"5000.00":"10000.00"),result.settled().add(result.reserved()));
            if(bought){String id=db.queryForObject("SELECT id FROM paper_amo_queue WHERE user_id=?",String.class,user.getId());service.cancel(user.getEmail(),id);}
            assertEquals(new BigDecimal(withdrawn?"5000.00":"10000.00"),cash());
        }finally{pool.shutdownNow();}
    }
}
