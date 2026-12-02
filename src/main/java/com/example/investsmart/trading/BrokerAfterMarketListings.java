package com.example.investsmart.trading;

import com.example.investsmart.market.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

/** Unregistered source bridge. prepare performs bounded provider reads outside financial transactions;
 * current is local-only. This is listing evidence, not tick/quantity validation or fill authorization.
 * Freshness means server observation age, not proof of an exchange publication timestamp. */
public final class BrokerAfterMarketListings implements AfterMarketListingEligibility {
    private static final Duration TTL=Duration.ofMinutes(5);
    private static final int MAX_LISTINGS=256;
    private record Identity(String exchange,String key) {}
    private record Suspension(SuspendedInstrumentSnapshot snapshot,Instant at) {}
    private record Cached(String isin,Evidence evidence,String suspensionHash) {}
    private final MarketDataProvider provider;private final Clock clock;
    private final Object state=new Object();
    private final LinkedHashMap<Identity,Cached> listings=new LinkedHashMap<>(16,.75f,true);
    private final ReentrantLock[] preparation=new ReentrantLock[16];
    private final ReentrantLock suspensionRefresh=new ReentrantLock();
    private Suspension suspension;
    public BrokerAfterMarketListings(MarketDataProvider provider,Clock clock){
        this.provider=Objects.requireNonNull(provider);this.clock=Objects.requireNonNull(clock);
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
            synchronized(state){var cached=listings.get(id);if(cached!=null&&target.getIsin().equals(cached.isin())&&usable(cached,clock.instant()))return;listings.remove(id);}
            var result=provider.classifyEquity(target);if(result==null||result.isEmpty())throw unavailable();
            var c=result.get();var observed=clock.instant();
            if(!id.exchange().equals(c.exchange())||!id.key().equals(c.instrumentKey())||!target.getIsin().equals(c.isin())
                ||!hash(c.sourceSha256())||c.segment()==null||c.instrumentType()==null||c.securityType()==null
                ||c.lotSize()<1||c.quantityMultiplier()<1||c.freezeQuantity()<1||c.rawTickSize()==null||c.rawTickSize().signum()<=0)throw unavailable();
            var source=suspensions();var until=observed.plus(TTL).isBefore(source.at().plus(TTL))?observed.plus(TTL):source.at().plus(TTL);
            boolean allowed=(id.exchange()+"_EQ").equals(c.segment())&&"EQ".equals(c.instrumentType())&&"NORMAL".equals(c.securityType())
                &&c.lotSize()==1&&c.quantityMultiplier()==1&&!source.snapshot().instrumentKeys().contains(id.key());
            String material="broker-listing-v1\n"+id.exchange()+"\n"+id.key()+"\n"+target.getIsin()+"\n"+c.sourceSha256()+"\n"+source.snapshot().sourceSha256()+"\n"+observed+"\n"+source.at()+"\n"+until;
            String version="amo-listing-v1:"+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(material.getBytes(StandardCharsets.UTF_8)));
            var cached=new Cached(target.getIsin(),new Evidence(id.exchange(),id.key(),c.segment(),c.instrumentType(),version,observed,until,allowed),source.snapshot().sourceSha256());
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
        synchronized(state){var id=new Identity(exchange,key);var cached=listings.get(id);if(cached==null)return Optional.empty();
            if(!usable(cached,clock.instant())){listings.remove(id);return Optional.empty();}return Optional.of(cached.evidence());}
    }
    private boolean usable(Cached cached,Instant now){return fresh(suspension,now)&&cached.suspensionHash().equals(suspension.snapshot().sourceSha256())
        &&!cached.evidence().observedAt().isAfter(now.plusSeconds(5))&&now.isBefore(cached.evidence().validUntil());}
    private static boolean fresh(Suspension source,Instant now){return source!=null&&!source.at().isAfter(now.plusSeconds(5))&&now.isBefore(source.at().plus(TTL));}
    private static boolean hash(String value){return value!=null&&value.matches("[0-9a-f]{64}");}
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Fresh paper listing evidence is unavailable or being refreshed.");}
}
