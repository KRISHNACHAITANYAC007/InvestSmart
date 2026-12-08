package com.example.investsmart.investment;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.web.server.ResponseStatusException;

class FuturesOpeningControllerTests {
    @Test void intentOnlyAndExactUnits(){
        String valid="{\"requestId\":\"future-request-0001\",\"contractKey\":\"NSE_FO|123\",\"side\":\"LONG\",\"units\":\"10\"}";
        var request=FuturesOpeningController.parse(valid);
        assertEquals(10,request.units());
        assertEquals("NSE_FO|123",request.contractKey());
        for(String bad:new String[]{valid.replace("\"10\"","10"),valid.replace("\"10\"","\"010\""),
            valid.replace("\"10\"","\"1000001\""),valid.replace("LONG","BUY"),valid.replace("future-request","Future-request"),
            valid.replace("NSE_FO|123","NSE_EQ|123"),valid.replace("}",",\"price\":\"1.00\"}"),
            valid.replace("}",",\"units\":\"20\"}"),valid+" {}"}){
            assertThrows(ResponseStatusException.class,()->FuturesOpeningController.parse(bad),bad);
        }
    }
}
