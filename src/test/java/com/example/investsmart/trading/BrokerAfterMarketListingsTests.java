package com.example.investsmart.trading;

import com.example.investsmart.market.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BrokerAfterMarketListingsTests {
    static final Instant NOW=Instant.parse("2026-12-02T05:00:00Z");
    static class Time extends Clock {Instant at=NOW;public ZoneId getZone(){return ZoneOffset.UTC;}public Clock withZone(ZoneId zone){return Clock.fixed(at,zone);}public Instant instant(){return at;}}
    final MarketDataProvider provider=mock(MarketDataProvider.class);final Time time=new Time();
    final BrokerListingObservationRepository store=mock(BrokerListingObservationRepository.class);
    final Map<String,BrokerListingObservation> saved=new ConcurrentHashMap<>();
    final BrokerAfterMarketListings cache=new BrokerAfterMarketListings(provider,time,store);
    MarketInstrument target(String suffix){return new MarketInstrument("NSE_EQ|"+suffix,"SYNTHETIC","Synthetic fixture","NSE","INE009A01021");}
    EquityListingClassification classification(MarketInstrument t,String security){return new EquityListingClassification(t.getExchange(),t.getInstrumentKey(),t.getIsin(),"NSE_EQ","EQ",security,1,1,100000,new BigDecimal("5"),"a".repeat(64));}
    @BeforeEach void setup(){doAnswer(call->{BrokerListingObservation value=call.getArgument(0);saved.put(value.decision().version(),value);return null;}).when(store).save(any());when(store.find(anyString())).thenAnswer(call->Optional.ofNullable(saved.get(call.getArgument(0))));when(provider.classifyEquity(any())).thenAnswer(call->Optional.of(classification(call.getArgument(0),"NORMAL")));when(provider.suspendedInstruments()).thenReturn(Optional.of(new SuspendedInstrumentSnapshot(Set.of(),"b".repeat(64))));}
    @Test void failedStoreNeverPublishesEligibility(){
        doThrow(new IllegalStateException("synthetic storage outage")).when(store).save(any());var t=target("A");assertThrows(ResponseStatusException.class,()->cache.prepare(t));assertTrue(cache.current("NSE",t.getInstrumentKey()).isEmpty());assertTrue(saved.isEmpty());
    }
    @Test void missingReceiptInvalidatesCacheAndFreshPrepareCanRecover(){
        var t=target("A");cache.prepare(t);saved.clear();assertTrue(cache.current("NSE",t.getInstrumentKey()).isEmpty());verify(provider,times(1)).classifyEquity(t);
        cache.prepare(t);assertTrue(cache.current("NSE",t.getInstrumentKey()).isPresent());verify(provider,times(2)).classifyEquity(t);
    }
    @Test void conflictingReceiptIsNotTreatedAsCachedPermission(){
        var t=target("A");cache.prepare(t);String version=cache.current("NSE",t.getInstrumentKey()).orElseThrow().version();
        saved.put(version,new BrokerListingObservation(classification(t,"SME"),"b".repeat(64),NOW,NOW,false));assertTrue(cache.current("NSE",t.getInstrumentKey()).isEmpty());verify(provider,times(1)).classifyEquity(t);
    }
    @Test void currentNeverFetchesAndPreparedVersionBindsFreshSource(){
        var t=target("A");assertTrue(cache.current("NSE",t.getInstrumentKey()).isEmpty());verifyNoInteractions(provider);
        cache.prepare(t);var evidence=cache.current("NSE",t.getInstrumentKey()).orElseThrow();assertTrue(evidence.available());assertEquals(NOW.plusSeconds(300),evidence.validUntil());
        assertEquals(evidence.version(),cache.requireVersion("NSE",t.getInstrumentKey(),NOW));cache.prepare(t);verify(provider,times(1)).classifyEquity(any());verify(provider,times(1)).suspendedInstruments();
        time.at=NOW.plusSeconds(300);assertTrue(cache.current("NSE",t.getInstrumentKey()).isEmpty());verify(provider,times(1)).classifyEquity(any());cache.prepare(t);assertNotEquals(evidence.version(),cache.current("NSE",t.getInstrumentKey()).orElseThrow().version());
    }
    @Test void classificationAloneCannotAuthorizeUnverifiedPriceUnits(){
        var t=target("A");cache.prepare(t);var request=new AfterMarketSubmission(UUID.randomUUID().toString(),1,t.getInstrumentKey(),1,new BigDecimal("100"));
        assertTrue(cache.current("NSE",t.getInstrumentKey()).isPresent());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->cache.requireOrder("NSE",request,NOW)).getStatusCode().value());
    }
    @Test void sharedSuspensionAgeLimitsNewerListingEvidence(){
        cache.prepare(target("A"));time.at=NOW.plusSeconds(240);cache.prepare(target("B"));assertEquals(NOW.plusSeconds(300),cache.current("NSE","NSE_EQ|B").orElseThrow().validUntil());
        time.at=NOW.plusSeconds(300);assertTrue(cache.current("NSE","NSE_EQ|B").isEmpty());verify(provider,times(1)).suspendedInstruments();
    }
    @Test void suspendedOrSpecialCategoryIsKnownDenied(){
        var t=target("A");when(provider.suspendedInstruments()).thenReturn(Optional.of(new SuspendedInstrumentSnapshot(Set.of(t.getInstrumentKey()),"b".repeat(64))));cache.prepare(t);
        assertFalse(cache.current("NSE",t.getInstrumentKey()).orElseThrow().available());assertEquals(400,assertThrows(ResponseStatusException.class,()->cache.requireVersion("NSE",t.getInstrumentKey(),NOW)).getStatusCode().value());
        var special=target("B");when(provider.classifyEquity(special)).thenReturn(Optional.of(classification(special,"SME")));cache.prepare(special);assertFalse(cache.current("NSE",special.getInstrumentKey()).orElseThrow().available());
    }
    @Test void failedRefreshNeverFallsBackToExpiredEvidence(){
        var t=target("A");cache.prepare(t);time.at=NOW.plusSeconds(300);when(provider.suspendedInstruments()).thenThrow(new IllegalStateException("private-provider-detail"));
        var failure=assertThrows(ResponseStatusException.class,()->cache.prepare(t));assertFalse(failure.getReason().contains("private"));assertTrue(cache.current("NSE",t.getInstrumentKey()).isEmpty());
    }
    @Test void malformedOrAbsentClassificationCannotPublish(){
        var t=target("A");when(provider.classifyEquity(t)).thenReturn(Optional.empty());assertThrows(ResponseStatusException.class,()->cache.prepare(t));assertTrue(cache.current("NSE",t.getInstrumentKey()).isEmpty());verify(provider,never()).suspendedInstruments();
        when(provider.classifyEquity(t)).thenReturn(Optional.of(classification(target("OTHER"),"NORMAL")));assertThrows(ResponseStatusException.class,()->cache.prepare(t));
    }
    @Test void boundedCacheEvictionCannotTriggerReadSideFetch(){
        for(int i=0;i<257;i++)cache.prepare(target("X"+i));assertTrue(cache.current("NSE","NSE_EQ|X0").isEmpty());assertTrue(cache.current("NSE","NSE_EQ|X256").isPresent());verify(provider,times(257)).classifyEquity(any());verify(provider,times(1)).suspendedInstruments();
    }
    @Test void moneyTransactionContextRejectsPreparationBeforeProviderCalls(){
        org.springframework.transaction.support.TransactionSynchronizationManager.setActualTransactionActive(true);
        try{assertThrows(IllegalStateException.class,()->cache.prepare(target("A")));verifyNoInteractions(provider);}finally{org.springframework.transaction.support.TransactionSynchronizationManager.setActualTransactionActive(false);}
    }
    @Test void concurrentPreparationDoesNotQueueUnboundedWaiters()throws Exception{
        var t=target("A");var entered=new CountDownLatch(1);var release=new CountDownLatch(1);var pool=Executors.newSingleThreadExecutor();
        when(provider.classifyEquity(t)).thenAnswer(call->{entered.countDown();assertTrue(release.await(5,TimeUnit.SECONDS));return Optional.of(classification(t,"NORMAL"));});
        try{var first=pool.submit(()->cache.prepare(t));assertTrue(entered.await(5,TimeUnit.SECONDS));assertThrows(ResponseStatusException.class,()->cache.prepare(t));assertTrue(cache.current("NSE",t.getInstrumentKey()).isEmpty());release.countDown();first.get(5,TimeUnit.SECONDS);assertTrue(cache.current("NSE",t.getInstrumentKey()).isPresent());verify(provider,times(1)).classifyEquity(t);}finally{release.countDown();pool.shutdownNow();}
    }
}
