package com.example.investsmart.trading;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class AfterMarketListingEligibilityTests {
    static final Instant NOW=Instant.parse("2026-11-30T03:00:00Z");
    static final String KEY="NSE_EQ|SYNTHETIC",VERSION="amo-listing-v1:"+"a".repeat(64);
    AfterMarketListingEligibility.Evidence evidence(String exchange,String key,String segment,String type,String version,Instant at,Instant until,boolean available){return new AfterMarketListingEligibility.Evidence(exchange,key,segment,type,version,at,until,available);}
    void denied(AfterMarketListingEligibility policy,int status){var error=assertThrows(ResponseStatusException.class,()->policy.requireVersion("NSE",KEY,NOW));assertEquals(status,error.getStatusCode().value());assertFalse(error.getReason().contains(KEY));}
    @Test void currentCashEquityRequiresFreshIdentityBoundVersion(){
        AfterMarketListingEligibility p=(exchange,key)->Optional.of(evidence(exchange,key,exchange+"_EQ","EQ",VERSION,NOW,NOW.plusSeconds(3600),true));
        assertEquals(VERSION,p.requireVersion("NSE",KEY,NOW));assertEquals(VERSION,p.requireVersion("BSE","BSE_EQ|SYNTHETIC",NOW));
    }
    @Test void expiredFutureAndOverlongValidityEvidenceIsUnavailable(){
        for(var times:new Instant[][]{{NOW.minusSeconds(3600),NOW},{NOW.plusSeconds(6),NOW.plusSeconds(3600)},{NOW,NOW.plusSeconds(86401)},{NOW,NOW},{null,NOW.plusSeconds(1)},{NOW,null}})
            denied((exchange,key)->Optional.of(evidence(exchange,key,"NSE_EQ","EQ",VERSION,times[0],times[1],true)),503);
        AfterMarketListingEligibility edge=(exchange,key)->Optional.of(evidence(exchange,key,"NSE_EQ","EQ",VERSION,NOW.plusSeconds(5),NOW.plusSeconds(86405),true));
        assertEquals(VERSION,edge.requireVersion("NSE",KEY,NOW));
    }
    @Test void absentFailedMismatchedOrMalformedEvidenceCannotAuthorize(){
        denied((exchange,key)->Optional.empty(),503);denied((exchange,key)->null,503);
        denied((exchange,key)->{throw new IllegalStateException("private-provider-detail");},503);
        for(var values:new String[][]{{"BSE",KEY,VERSION},{"NSE","NSE_EQ|OTHER",VERSION},{"NSE",KEY,"bad-version"},{"NSE",KEY,null}})
            denied((exchange,key)->Optional.of(evidence(values[0],values[1],"NSE_EQ","EQ",values[2],NOW,NOW.plusSeconds(3600),true)),503);
    }
    @Test void unsupportedProductOrUnavailableListingIsRejected(){
        for(String[] product:new String[][]{{"NSE_EQ","ETF"},{"NSE_FO","EQ"},{null,"EQ"},{"NSE_EQ",null}})
            denied((exchange,key)->Optional.of(evidence(exchange,key,product[0],product[1],VERSION,NOW,NOW.plusSeconds(3600),true)),400);
        denied((exchange,key)->Optional.of(evidence(exchange,key,"NSE_EQ","EQ",VERSION,NOW,NOW.plusSeconds(3600),false)),400);
    }
    @Test void invalidCallerContextDoesNotInvokeSnapshotLookup(){
        AfterMarketListingEligibility p=(exchange,key)->{fail("No lookup for invalid context");return Optional.empty();};
        assertThrows(ResponseStatusException.class,()->p.requireVersion(null,KEY,NOW));assertThrows(ResponseStatusException.class,()->p.requireVersion("NFO",KEY,NOW));
        assertThrows(ResponseStatusException.class,()->p.requireVersion("NSE",null,NOW));assertThrows(ResponseStatusException.class,()->p.requireVersion("NSE","BSE_EQ|OTHER",NOW));assertThrows(ResponseStatusException.class,()->p.requireVersion("NSE",KEY,null));
    }
}
