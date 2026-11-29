package com.example.investsmart.quant;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static com.example.investsmart.quant.ResearchExecutionSettings.*;
import static org.junit.jupiter.api.Assertions.*;

class ResearchExecutionSettingsTests {
    private BigDecimal d(String value) { return new BigDecimal(value); }
    private ResearchExecutionSettings settings() { return new ResearchExecutionSettings(d("1000"),5000,100,10,d("20")); }
    @Test void adversePricesAndFeesMatchIndependentBuySellArithmetic() {
        var s=settings();var buy=s.quote(Side.BUY,d("100"),4);var sell=s.quote(Side.SELL,d("100"),4);
        assertEquals(d("101.00000000"),buy.executionPrice());assertEquals(d("404.00"),buy.notional());
        assertEquals(d("0.40"),buy.fee());assertEquals(d("404.40"),buy.cashAmount());
        assertEquals(d("99.00000000"),sell.executionPrice());assertEquals(d("396.00"),sell.notional());
        assertEquals(d("0.40"),sell.fee());assertEquals(d("395.60"),sell.cashAmount());
    }
    @Test void feesCannotBypassCashOrAllocationBoundary() {
        var s=settings();assertEquals(d("500.00"),s.allocationLimit());
        assertTrue(s.permitsEntry(d("100"),4,d("404.40")));
        assertFalse(s.permitsEntry(d("100"),4,d("404.39")));
        assertFalse(s.permitsEntry(d("100"),5,d("1000")));
        var exact=new ResearchExecutionSettings(d("100"),10000,0,100,d("20"));
        assertFalse(exact.permitsEntry(d("100"),1,d("100")));
    }
    @Test void capAndZeroCostAreExplicitAndSlippageCannotImproveEitherSide() {
        var capped=new ResearchExecutionSettings(d("1000"),10000,0,1000,d("1"));
        assertEquals(d("1.00"),capped.quote(Side.BUY,d("100"),1).fee());
        var free=new ResearchExecutionSettings(d("1000"),10000,0,0,d("0"));
        assertEquals(d("100.00"),free.quote(Side.SELL,d("100"),1).cashAmount());
        for(var side:Side.values()) {var q=settings().quote(side,d("1.23456789"),10);
            assertTrue(side==Side.BUY?q.executionPrice().compareTo(d("1.23456789"))>=0:q.executionPrice().compareTo(d("1.23456789"))<=0);}
    }
    @Test void invalidSettingsAndQuotesFailRatherThanRoundOrEnableLeverage() {
        for(String capital:new String[]{"0","-1","1.001","1000000000001"})assertThrows(IllegalArgumentException.class,()->new ResearchExecutionSettings(d(capital),10000,0,0,d("0")));
        assertThrows(IllegalArgumentException.class,()->new ResearchExecutionSettings(d("100"),10001,0,0,d("0")));
        assertThrows(IllegalArgumentException.class,()->new ResearchExecutionSettings(d("100"),1,1001,0,d("0")));
        assertThrows(IllegalArgumentException.class,()->new ResearchExecutionSettings(d("100"),1,0,-1,d("0")));
        for(int units:new int[]{0,-1,1000001})assertThrows(IllegalArgumentException.class,()->settings().quote(Side.BUY,d("10"),units));
        assertThrows(IllegalArgumentException.class,()->settings().quote(null,d("10"),1));
        assertThrows(IllegalArgumentException.class,()->settings().quote(Side.BUY,d("0.00000001"),1));
        assertThrows(IllegalArgumentException.class,()->settings().permitsEntry(d("10"),1,d("-1")));
    }
}
