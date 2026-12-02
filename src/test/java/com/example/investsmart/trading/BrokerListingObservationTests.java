package com.example.investsmart.trading;

import com.example.investsmart.market.EquityListingClassification;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BrokerListingObservationTests {
    static final Instant AT=Instant.parse("2026-12-02T05:00:00Z");
    EquityListingClassification classification(String type){return new EquityListingClassification("NSE","NSE_EQ|INE009A01021","INE009A01021","NSE_EQ","EQ",type,1,1,100000,new BigDecimal("5"),"a".repeat(64));}
    @Test void immutableFactsReproduceDecisionAndPreserveRawContractUnits(){
        var observation=new BrokerListingObservation(classification("NORMAL"),"b".repeat(64),AT,AT,false);
        assertEquals(observation.decision(),new BrokerListingObservation(observation.classification(),observation.suspensionHash(),observation.classificationAt(),observation.suspensionAt(),observation.suspended()).decision());
        assertTrue(observation.decision().available());assertEquals(new BigDecimal("5"),observation.classification().rawTickSize());assertEquals(AT.plusSeconds(300),observation.decision().validUntil());
    }
    @Test void normalizationCannotExtendOlderSourceFreshness(){
        var observation=new BrokerListingObservation(classification("NORMAL"),"b".repeat(64),AT.plusNanos(900_000_000),AT.minusSeconds(60).plusNanos(900_000_000),false);
        assertEquals(AT,observation.classificationAt());assertEquals(AT.plusSeconds(240),observation.decision().validUntil());
    }
    @Test void suspensionAndSpecialClassificationDenyWithoutLosingFacts(){
        assertFalse(new BrokerListingObservation(classification("NORMAL"),"b".repeat(64),AT,AT,true).decision().available());
        var special=new BrokerListingObservation(classification("SME"),"b".repeat(64),AT,AT,false);assertFalse(special.decision().available());assertEquals("SME",special.classification().securityType());
    }
    @Test void changedSourceOrObservationTimeChangesVersionAndInvalidHashFails(){
        var original=new BrokerListingObservation(classification("NORMAL"),"b".repeat(64),AT,AT,false);
        assertNotEquals(original.decision().version(),new BrokerListingObservation(classification("NORMAL"),"c".repeat(64),AT,AT,false).decision().version());
        assertNotEquals(original.decision().version(),new BrokerListingObservation(classification("NORMAL"),"b".repeat(64),AT.plusSeconds(1),AT,false).decision().version());
        assertNotEquals(original.decision().version(),new BrokerListingObservation(classification("NORMAL"),"b".repeat(64),AT,AT,true).decision().version());
        assertNotEquals(original.decision().version(),new BrokerListingObservation(classification("SME"),"b".repeat(64),AT,AT,false).decision().version());
        assertThrows(IllegalArgumentException.class,()->new BrokerListingObservation(classification("NORMAL"),"bad",AT,AT,false));
    }
}
