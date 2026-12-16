package com.example.investsmart.market;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class LocalFuturesSimulationControllerTests {
    @Test void onlyExactTextIntentAndNoExecutionEvidence(){
        var keys=Set.of("requestId","instrumentKey","side","units");
        String s="{\"requestId\":\"1234567890123456\",\"instrumentKey\":\"NSE_FO|123\",\"side\":\"LONG\",\"units\":\"65\"}";
        assertEquals(65,LocalFuturesSimulationController.intent(LocalFuturesSimulationController.input(s,keys)).units());
        assertThrows(RuntimeException.class,()->LocalFuturesSimulationController.input(s.replace("\"65\"","65"),keys));
        assertThrows(RuntimeException.class,()->LocalFuturesSimulationController.input(s.replace("\"units\"","\"price\""),keys));
        assertThrows(RuntimeException.class,()->LocalFuturesSimulationController.intent(LocalFuturesSimulationController.input(s.replace("LONG","BUY"),keys)));
    }
    @Test void decimalRejectsNegativeFractionalPaiseAndExponent(){
        assertEquals("10.00",LocalFuturesSimulationController.decimal("10").toPlainString());
        for(String invalid:new String[]{"0","-1","1.001","1e3","NaN","01"})
            assertThrows(RuntimeException.class,()->LocalFuturesSimulationController.decimal(invalid));
    }
}
