package com.example.investsmart.investment;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class ListedExecutionControllerTests {
    @Test void acceptsOnlyExactRequestIntent(){
        String body="{\"requestId\":\"listed-request-001\",\"product\":\"ETF\",\"instrumentKey\":\"NSE_EQ|INE000000001\",\"side\":\"BUY\",\"units\":\"4\"}";
        assertEquals(4,ListedExecutionController.parse(body).units());
        for(String invalid:new String[]{body.replace("\"4\"","4"),body.replace("\"4\"","\"4.0\""),body.replace("\"4\"","\"1000001\""),body.replace("}",",\"price\":\"100\"}"),body.replace("}",",\"units\":\"1\"}"),body+"{}",body.replace("NSE_EQ|","NSE_EQ:")})
            assertEquals(400,assertThrows(ResponseStatusException.class,()->ListedExecutionController.parse(invalid)).getStatusCode().value());
    }
}
