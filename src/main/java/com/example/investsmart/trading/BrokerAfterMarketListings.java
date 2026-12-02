package com.example.investsmart.trading;

import com.example.investsmart.market.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

/** Unregistered source bridge. prepare performs bounded provider reads outside financial transactions;
 * current uses only local cache and durable storage. This is listing evidence, not fill authorization.
 * Freshness means server observation age, not proof of an exchange publication timestamp. */
public final class BrokerAfterMarketListings implements AfterMarketListingEligibility {
    private static final Duration TTL=Duration.ofMinutes(5);
    private static final int MAX_LISTINGS=256;
    private record Identity(String exchange,String key) {}
    private record Suspension(SuspendedInstrumentSnapshot snapshot,Instant at) {}
    private record Cached(String isin,Evidence evidence,String suspensionHash) {}
    private final MarketDataProvider provider;private final Clock clock;
    private final BrokerListingObservationRepository observations;
    private final BrokerOrderRules.TickUnit tickUnit;
    private final Object state=new Object();
    private final LinkedHashMap<Identity,Cached> listings=new LinkedHashMap<>(16,.75f,true);
    private final ReentrantLock[] preparation=new ReentrantLock[16];
    private final ReentrantLock suspensionRefresh=new ReentrantLock();
    private Suspension suspension;
    public BrokerAfterMarketListings(MarketDataProvider provider,Clock clock,BrokerListingObservationRepository observations){
        this(provider,clock,observations,BrokerOrderRules.TickUnit.UNVERIFIED);
    }
    public BrokerAfterMarketListings(MarketDataProvider provider,Clock clock,BrokerListingObservationRepository observations,BrokerOrderRules.TickUnit tickUnit){
        this.provider=Objects.requireNonNull(provider);this.clock=Objects.requireNonNull(clock);
        this.observations=Objects.requireNonNull(observations);
        this.tickUnit=Objects.requireNonNull(tickUnit);
        Arrays.setAll(preparation,i->new ReentrantLock());
    }
    public void prepare(MarketInstrument target){
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("Listing preparation must run outside financial transactions.");
        if(target==null||!("NSE".equals(target.getExchange())||"BSE".equals(target.getExchange()))||target.getInstrumentKey()==null
            ||!target.getInstrumentKey().matches(target.getExchange()+"_EQ\\|[A-Z0-9]{1,100}")||target.getIsin()==null||!target.getIsin().matches("[A-Z]{2}[A-Z0-9]{9}[0-9]"))throw unavailable();
        var id=new Identity(target.getExchange(),target.getInstrumentKey());
        var lock=preparation[Math.floorMod(id.hashCode(),preparation.length)];
        if(!lock.tryLock())throw unavailable();
        try{
            boolean candidate;synchronized(state){var cached=listings.get(id);candidate=cached!=null&&target.getIsin().equals(cached.isin());}
            if(candidate&&current(id.exchange(),id.key()).isPresent())return;
            synchronized(state){listings.remove(id);}
            var result=provider.classifyEquity(target);if(result==null||result.isEmpty())throw unavailable();
            var c=result.get();var observed=clock.instant();
            if(!id.exchange().equals(c.exchange())||!id.key().equals(c.instrumentKey())||!target.getIsin().equals(c.isin())
                ||!hash(c.sourceSha256())||c.segment()==null||c.instrumentType()==null||c.securityType()==null
                ||c.lotSize()<1||c.quantityMultiplier()<1||c.freezeQuantity()<1||c.rawTickSize()==null||c.rawTickSize().signum()<=0)throw unavailable();
            var source=suspensions();
            var observation=new BrokerListingObservation(c,source.snapshot().sourceSha256(),observed,source.at(),source.snapshot().instrumentKeys().contains(id.key()));
            observations.save(observation);
            var cached=new Cached(target.getIsin(),observation.decision(),source.snapshot().sourceSha256());
            synchronized(state){if(!usable(cached,clock.instant()))throw unavailable();listings.put(id,cached);while(listings.size()>MAX_LISTINGS)listings.remove(listings.keySet().iterator().next());}
        }catch(Exception failure){synchronized(state){listings.remove(id);}throw unavailable();}
        finally{lock.unlock();}
    }
    private Suspension suspensions(){
        synchronized(state){if(fresh(suspension,clock.instant()))return suspension;}
        if(!suspensionRefresh.tryLock())throw unavailable();
        try{
            synchronized(state){if(fresh(suspension,clock.instant()))return suspension;}
            var result=provider.suspendedInstruments();if(result==null||result.isEmpty()||!hash(result.get().sourceSha256())||result.get().instrumentKeys().size()>20000)throw unavailable();
            var source=new Suspension(result.get(),clock.instant());synchronized(state){suspension=source;}return source;
        }catch(RuntimeException failure){synchronized(state){suspension=null;listings.clear();}throw unavailable();}
        finally{suspensionRefresh.unlock();}
    }
    @Override public Optional<Evidence> current(String exchange,String key){
        var id=new Identity(exchange,key);Cached cached;
        synchronized(state){cached=listings.get(id);if(cached==null)return Optional.empty();if(!usable(cached,clock.instant())){listings.remove(id);return Optional.empty();}}
        try{
            var saved=observations.find(cached.evidence().version());
            if(saved.isEmpty()||!saved.get().decision().equals(cached.evidence())){evict(id,cached);return Optional.empty();}
        }catch(RuntimeException failure){evict(id,cached);throw failure;}
        synchronized(state){if(listings.get(id)==cached&&usable(cached,clock.instant()))return Optional.of(cached.evidence());}
        evict(id,cached);return Optional.empty();
    }
    private void evict(Identity id,Cached cached){synchronized(state){if(listings.get(id)==cached)listings.remove(id);}}
    @Override public BrokerOrderRules.Terms requireOrder(String exchange,AfterMarketSubmission request,Instant now){
        if(request==null)throw unavailable();
        try{
            String version=requireVersion(exchange,request.instrumentKey(),now);
            var observation=observations.find(version).orElseThrow(BrokerAfterMarketListings::unavailable);
            var terms=BrokerOrderRules.from(observation,tickUnit);terms.validate(request);return terms;
        }catch(ResponseStatusException failure){throw failure;}catch(RuntimeException failure){throw unavailable();}
    }
    private boolean usable(Cached cached,Instant now){return fresh(suspension,now)&&cached.suspensionHash().equals(suspension.snapshot().sourceSha256())
        &&!cached.evidence().observedAt().isAfter(now.plusSeconds(5))&&now.isBefore(cached.evidence().validUntil());}
    private static boolean fresh(Suspension source,Instant now){return source!=null&&!source.at().isAfter(now.plusSeconds(5))&&now.isBefore(source.at().plus(TTL));}
    private static boolean hash(String value){return value!=null&&value.matches("[0-9a-f]{64}");}
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Fresh paper listing evidence is unavailable or being refreshed.");}
}
