package com.example.investsmart.trading;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class AfterMarketSubmissionTests {
    AfterMarketSubmission request(String key,long stock,String instrument,int quantity,String price){return new AfterMarketSubmission(key,stock,instrument,quantity,new BigDecimal(price));}
    final String key="ABCDEF-1234567890";
    @Test void canonicalKeyAndDecimalPayloadAreStableWithoutLosingMoneyPrecision(){
        var a=request(key,1,"NSE_EQ|SYNTHETIC",2,"100");var b=request(key.toLowerCase(java.util.Locale.ROOT),1,"NSE_EQ|SYNTHETIC",2,"100.00");
        assertEquals(a,b);assertEquals("abcdef-1234567890",a.requestId());assertEquals(new BigDecimal("100.00"),a.limitPrice());assertEquals(a.payloadSha256(),b.payloadSha256());
    }
    @Test void economicChangesCannotReuseTheSameFingerprint(){
        var base=request(key,1,"NSE_EQ|SYNTHETIC",2,"100");
        assertNotEquals(base.payloadSha256(),request(key,2,"NSE_EQ|SYNTHETIC",2,"100").payloadSha256());
        assertNotEquals(base.payloadSha256(),request(key,1,"BSE_EQ|SYNTHETIC",2,"100").payloadSha256());
        assertNotEquals(base.payloadSha256(),request(key,1,"NSE_EQ|SYNTHETIC",3,"100").payloadSha256());
        assertNotEquals(base.payloadSha256(),request(key,1,"NSE_EQ|SYNTHETIC",2,"100.01").payloadSha256());
        assertEquals(base.payloadSha256(),request("another-1234567890",1,"NSE_EQ|SYNTHETIC",2,"100").payloadSha256());
    }
    @Test void unsupportedListingsAndAmbiguousRequestsFail(){
        for(String instrument:new String[]{"NSE_FO|OPTION","SYNTHETIC","NSE_EQ|bad\nkey","NSE_EQ|"})assertThrows(IllegalArgumentException.class,()->request(key,1,instrument,1,"100"));
        assertThrows(IllegalArgumentException.class,()->request("short",1,"NSE_EQ|SYNTHETIC",1,"100"));
        assertThrows(IllegalArgumentException.class,()->request(key,0,"NSE_EQ|SYNTHETIC",1,"100"));
    }
    @Test void invalidQuantityPrecisionAndPriceBoundsAreRejected(){
        for(int quantity:new int[]{-1,0,1000001})assertThrows(IllegalArgumentException.class,()->request(key,1,"NSE_EQ|SYNTHETIC",quantity,"100"));
        for(String price:new String[]{"0","-1","1.001","10000000.01","1E+1000000"})assertThrows(IllegalArgumentException.class,()->request(key,1,"NSE_EQ|SYNTHETIC",1,price));
        assertDoesNotThrow(()->request(key,1,"NSE_EQ|SYNTHETIC",1000000,"10000000.00"));
    }
}
