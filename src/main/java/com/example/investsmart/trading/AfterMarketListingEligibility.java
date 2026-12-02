package com.example.investsmart.trading;

import java.time.*;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Trusted local snapshot lookup only; implementations must not call a remote provider under the
 * financial user lock. No default allow adapter is registered. Hash shape does not prove source trust. */
@FunctionalInterface
public interface AfterMarketListingEligibility {
    record Evidence(String exchange,String instrumentKey,String segment,String instrumentType,String version,
                    Instant observedAt,Instant validUntil,boolean available) {}
    Optional<Evidence> current(String exchange,String instrumentKey);
    /** Classification alone cannot authorize a request with unverified contract units. */
    default BrokerOrderRules.Terms requireOrder(String exchange,AfterMarketSubmission request,Instant now){throw unavailable();}
    default String requireVersion(String exchange,String instrumentKey,Instant now){
        if(!("NSE".equals(exchange)||"BSE".equals(exchange))||instrumentKey==null||!instrumentKey.startsWith(exchange+"_EQ|")||now==null)throw unavailable();
        Optional<Evidence> result;
        try{result=current(exchange,instrumentKey);}catch(RuntimeException failure){throw unavailable();}
        if(result==null||result.isEmpty()||now==null)throw unavailable();
        var e=result.get();
        if(!exchange.equals(e.exchange())||!instrumentKey.equals(e.instrumentKey())
            ||e.version()==null||!e.version().matches("amo-listing-v1:[0-9a-f]{64}")
            ||e.observedAt()==null||e.validUntil()==null||!e.observedAt().isBefore(e.validUntil())
            ||e.observedAt().isAfter(now.plusSeconds(5))||!now.isBefore(e.validUntil())
            ||Duration.between(e.observedAt(),e.validUntil()).compareTo(Duration.ofHours(24))>0)throw unavailable();
        if(!e.available()||!(exchange+"_EQ").equals(e.segment())||!"EQ".equals(e.instrumentType()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Listing is not eligible for this paper order type.");
        return e.version();
    }
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Current paper listing eligibility is unavailable.");}
}
