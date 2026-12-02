package com.example.investsmart.trading;

import com.example.investsmart.market.EquityListingClassification;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class BrokerOrderRulesTests {
    BrokerListingObservation observation(String tick,int maximum){return new BrokerListingObservation(new EquityListingClassification("NSE","NSE_EQ|INE009A01021","INE009A01021","NSE_EQ","EQ","NORMAL",1,1,maximum,new BigDecimal(tick),"a".repeat(64)),"b".repeat(64),Instant.parse("2026-12-02T05:00:00Z"),Instant.parse("2026-12-02T05:00:00Z"),false);}
    AfterMarketSubmission request(int quantity,String price){return new AfterMarketSubmission(UUID.randomUUID().toString(),1,"NSE_EQ|INE009A01021",quantity,new BigDecimal(price));}
    @Test void explicitUnitsAreExactAndUnknownNeverGuessed(){
        var value=observation("5",100);assertEquals(new BigDecimal("0.05"),BrokerOrderRules.from(value,BrokerOrderRules.TickUnit.PAISE).priceTick());assertEquals(new BigDecimal("5.00"),BrokerOrderRules.from(value,BrokerOrderRules.TickUnit.RUPEES).priceTick());
        assertEquals(503,assertThrows(ResponseStatusException.class,()->BrokerOrderRules.from(value,BrokerOrderRules.TickUnit.UNVERIFIED)).getStatusCode().value());
    }
    @Test void offTickPricesAreRejectedWithoutRounding(){
        var terms=BrokerOrderRules.from(observation("5",100),BrokerOrderRules.TickUnit.PAISE);terms.validate(request(1,"100.00"));terms.validate(request(1,"100.05"));
        assertEquals(400,assertThrows(ResponseStatusException.class,()->terms.validate(request(1,"100.01"))).getStatusCode().value());
    }
    @Test void freezeLimitAndSupportedQuantityStepAreEnforced(){
        var terms=BrokerOrderRules.from(observation("1",10),BrokerOrderRules.TickUnit.PAISE);terms.validate(request(10,"100"));assertThrows(ResponseStatusException.class,()->terms.validate(request(11,"100")));
        var steps=new BrokerOrderRules.Terms(terms.eligibilityVersion(),terms.unit(),terms.priceTick(),5,10);steps.validate(request(5,"100"));assertThrows(ResponseStatusException.class,()->steps.validate(request(6,"100")));
    }
    @Test void unsupportedSubCentPrecisionIsUnavailable(){assertEquals(503,assertThrows(ResponseStatusException.class,()->BrokerOrderRules.from(observation("0.5",100),BrokerOrderRules.TickUnit.PAISE)).getStatusCode().value());}
    @Test void versionBindsUnitNormalizedTickAndLimits(){
        var observation=observation("5",10);var terms=BrokerOrderRules.from(observation,BrokerOrderRules.TickUnit.PAISE);assertTrue(terms.version().matches("amo-contract-v1:[0-9a-f]{64}"));
        assertNotEquals(terms.version(),BrokerOrderRules.from(observation,BrokerOrderRules.TickUnit.RUPEES).version());assertNotEquals(terms.version(),new BrokerOrderRules.Terms(terms.eligibilityVersion(),terms.unit(),terms.priceTick(),1,11).version());
    }
}
