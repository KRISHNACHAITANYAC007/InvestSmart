package com.example.investsmart.market;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PrivateFuturesCatalogTests {
    private static final LocalDate TODAY=LocalDate.of(2026,12,16);
    private static final String ROW="""
        {"segment":"NSE_FO","exchange":"NSE","expiry":"2026-12-29",
        "instrument_key":"NSE_FO|12345","exchange_token":"12345","instrument_type":"FUT",
        "trading_symbol":"NIFTY FUT 29 DEC 26","lot_size":65,"tick_size":5.0,
        "underlying_key":"NSE_INDEX|Nifty 50","underlying_type":"INDEX","underlying_symbol":"NIFTY"}
        """;
    private byte[] response(String rows,int count,int pages){
        return ("{\"status\":\"success\",\"data\":["+rows+"],\"meta_data\":{\"page\":{\"page_number\":1,\"total_pages\":"+pages+",\"total_records\":"+count+"}}}").getBytes(StandardCharsets.UTF_8);
    }
    @Test void metadataRetainsRawTickAndNoPriceAuthority(){
        var rows=PrivateFuturesCatalog.parse(response(ROW,1,1),"NIFTY",TODAY);
        assertEquals(1,rows.size());var contract=rows.getFirst();
        assertEquals("NSE_FO|12345",contract.instrumentKey());
        assertEquals(65,contract.lotSize());assertEquals(LocalDate.of(2026,12,29),contract.expiry());
        assertEquals("UNVERIFIED",contract.tickUnitStatus());
        assertEquals(0,new java.math.BigDecimal("5").compareTo(new java.math.BigDecimal(contract.providerTickSize())));
    }
    @Test void equityAndBankIndexHaveSeparateIdentity(){
        var bank=ROW.replace("NIFTY FUT","BANKNIFTY FUT").replace("Nifty 50","Nifty Bank").replace("\"NIFTY\"","\"BANKNIFTY\"");
        assertEquals(1,PrivateFuturesCatalog.parse(response(bank,1,1),"BANKNIFTY",TODAY).size());
        var equity=ROW.replace("NIFTY FUT","RELIANCE FUT").replace("NSE_INDEX|Nifty 50","NSE_EQ|INE002A01018")
            .replace("\"INDEX\"","\"EQUITY\"").replace("\"NIFTY\"","\"RELIANCE\"");
        assertEquals(1,PrivateFuturesCatalog.parse(response(equity,1,1),"RELIANCE",TODAY).size());
        assertTrue(PrivateFuturesCatalog.parse(response(bank,1,1),"NIFTY",TODAY).isEmpty());
    }
    @Test void rejectsInvalidIdentityExpiryLotTickAndPagination(){
        for(String row:new String[]{ROW.replace("NSE_FO|12345","NSE_FO|12346"),ROW.replace("Nifty 50","Nifty Bank"),
            ROW.replace("2026-12-29","2026-11-29"),ROW.replace("29 DEC 26","30 DEC 26"),
            ROW.replace("\"lot_size\":65","\"lot_size\":0"),ROW.replace("\"tick_size\":5.0","\"tick_size\":0"),
            ROW.replace("\"FUT\"","\"CE\"")}){
            assertThrows(IllegalArgumentException.class,()->PrivateFuturesCatalog.parse(response(row,1,1),"NIFTY",TODAY));
        }
        assertThrows(IllegalArgumentException.class,()->PrivateFuturesCatalog.parse(response(ROW+","+ROW,2,1),"NIFTY",TODAY));
        assertThrows(IllegalArgumentException.class,()->PrivateFuturesCatalog.parse(response(ROW,1,2),"NIFTY",TODAY));
        assertFalse(PrivateFuturesCatalog.validSymbol("NIFTY&segments=EQ"));
    }
}
