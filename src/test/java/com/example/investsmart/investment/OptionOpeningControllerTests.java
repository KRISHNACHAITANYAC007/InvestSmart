package com.example.investsmart.investment;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class OptionOpeningControllerTests {
    @Test void acceptsOnlySecuredIntentAndCanonicalUnits(){
        String valid="{\"requestId\":\"option-request-0001\",\"contractKey\":\"NSE_FO|123\",\"kind\":\"SECURED_PUT\",\"units\":\"10\"}";
        assertEquals(10,OptionOpeningController.parse(valid).units());
        assertEquals("COVERED_CALL",OptionOpeningController.parse(valid.replace("SECURED_PUT","COVERED_CALL")).kind().name());
        for(String bad:new String[]{valid.replace("SECURED_PUT","NAKED_CALL"),valid.replace("\"10\"","10"),valid.replace("\"10\"","\"010\""),
            valid.replace("\"10\"","\"1000001\""),valid.replace("option-request","Option-request"),valid.replace("NSE_FO|123","NSE_EQ|123"),
            valid.replace("}",",\"collateral\":\"1.00\"}"),valid.replace("}",",\"units\":\"20\"}"),valid+" {}"}){
            assertThrows(ResponseStatusException.class,()->OptionOpeningController.parse(bad),bad);
        }
    }
}
