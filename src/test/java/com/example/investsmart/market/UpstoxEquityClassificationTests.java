package com.example.investsmart.market;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UpstoxEquityClassificationTests {
    static final String ROW="""
        {"exchange":"NSE","instrument_key":"NSE_EQ|INE009A01021","isin":"INE009A01021",
        "segment":"NSE_EQ","instrument_type":"EQ","security_type":"NORMAL","lot_size":1,
        "qty_multiplier":1.0,"freeze_quantity":100000.0,"tick_size":5.0}
        """;
    static MarketInstrument target(){return new MarketInstrument("NSE_EQ|INE009A01021","INFY","Synthetic instrument fixture","NSE");}
    static String payload(String rows){return "{\"status\":\"success\",\"data\":["+rows+"],\"meta_data\":{\"page\":{\"page_number\":1,\"total_pages\":1}}}";}
    static java.util.Optional<EquityListingClassification> parse(String text){return UpstoxEquityClassificationParser.parse(text.getBytes(StandardCharsets.UTF_8),target());}
    @Test void exactIdentityPreservesProviderClassificationAndRawUnits(){
        var result=parse(payload(ROW)).orElseThrow();assertEquals("INE009A01021",result.isin());assertEquals("NSE_EQ",result.segment());assertEquals("EQ",result.instrumentType());
        assertEquals("NORMAL",result.securityType());assertEquals(1,result.lotSize());assertEquals(1,result.quantityMultiplier());assertEquals(100000,result.freezeQuantity());
        assertEquals(0,new BigDecimal("5").compareTo(result.rawTickSize()));assertTrue(result.sourceSha256().matches("[0-9a-f]{64}"));
        assertEquals(result,parse(payload(ROW)).orElseThrow());
        assertNotEquals(result.sourceSha256(),parse(payload(ROW.replace("NORMAL","SME"))).orElseThrow().sourceSha256());
    }
    @Test void noMatchNeverUsesFirstSearchResult(){assertTrue(parse(payload(ROW.replace("NSE_EQ|INE009A01021","NSE_EQ|OTHER"))).isEmpty());assertTrue(parse(payload("")).isEmpty());}
    @Test void duplicatesPaginationOrMissingSuccessAreAmbiguous(){
        for(String text:new String[]{payload(ROW+","+ROW),payload(ROW).replace("\"total_pages\":1","\"total_pages\":2"),payload(ROW).replace("\"page_number\":1","\"page_number\":2"),payload(ROW).replace("\"status\":\"success\",",""),payload(ROW).replace("\"status\":\"success\"","\"status\":\"error\""),payload(ROW)+" {}",payload(ROW).replace("\"lot_size\":1","\"lot_size\":1,\"lot_size\":1")})
            assertThrows(IllegalArgumentException.class,()->parse(text));
    }
    @Test void conflictingIdentityOrMissingClassificationFailsClosed(){
        for(String row:new String[]{ROW.replace("\"NSE\"","\"BSE\""),ROW.replace("\"isin\":\"INE009A01021\"","\"isin\":\"INE000000001\""),ROW.replace("\"security_type\":\"NORMAL\",",""),ROW.replace("\"segment\":\"NSE_EQ\"","\"segment\":null")})
            assertThrows(IllegalArgumentException.class,()->parse(payload(row)));
    }
    @Test void invalidContractMagnitudesAreNotInventedOrRounded(){
        for(String row:new String[]{ROW.replace("\"lot_size\":1","\"lot_size\":1.5"),ROW.replace("\"qty_multiplier\":1.0","\"qty_multiplier\":0"),ROW.replace("\"freeze_quantity\":100000.0","\"freeze_quantity\":1000000001"),ROW.replace("\"tick_size\":5.0","\"tick_size\":0"),ROW.replace("\"tick_size\":5.0","\"tick_size\":\"5\"")})
            assertThrows(IllegalArgumentException.class,()->parse(payload(row)));
    }
    @Test void payloadAndParserResourceLimitsAreEnforced(){
        assertThrows(IllegalArgumentException.class,()->parse(payload(ROW.replace("\"tick_size\":5.0","\"tick_size\":1e999999999"))));
        assertThrows(IllegalArgumentException.class,()->UpstoxEquityClassificationParser.parse(new byte[128*1024+1],target()));
        assertThrows(IllegalArgumentException.class,()->UpstoxEquityClassificationParser.parse(new byte[]{(byte)0xff},target()));
        assertThrows(IllegalArgumentException.class,()->parse(payload(String.join(",",java.util.Collections.nCopies(31,ROW)))));
        assertThrows(IllegalArgumentException.class,()->parse(payload(ROW.replace("NORMAL","X".repeat(2049)))));
    }
}
