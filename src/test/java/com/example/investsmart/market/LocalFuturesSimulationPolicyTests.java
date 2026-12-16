package com.example.investsmart.market;
import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class LocalFuturesSimulationPolicyTests {
    @Test void marginAndFeeAreExplicitAndRounded(){
        var p=new LocalFuturesSimulationPolicy.Policy(2000,5,2000);
        var c=LocalFuturesSimulationPolicy.cost(p,new BigDecimal("25000.05"),65);
        assertEquals(new BigDecimal("1625003.25"),c.notional());
        assertEquals(new BigDecimal("325000.65"),c.margin());
        assertEquals(new BigDecimal("832.50"),c.fee());
        assertEquals(new BigDecimal("325833.15"),c.total());
        assertEquals(p,LocalFuturesSimulationPolicy.Policy.parse(p.version()));
    }
    @Test void exactLotsAndBoundedPrices(){
        assertEquals(130,LocalFuturesSimulationPolicy.units(2,65));
        assertThrows(IllegalArgumentException.class,()->LocalFuturesSimulationPolicy.units(1000000,65));
        assertThrows(ArithmeticException.class,()->LocalFuturesSimulationPolicy.price(new BigDecimal("1.001")));
        assertThrows(IllegalArgumentException.class,()->LocalFuturesSimulationPolicy.price(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,()->new LocalFuturesSimulationPolicy.Policy(0,5,0));
    }
    @Test void receiptIsNotTradeTimeAndWindowIsConservative(){
        var now=Instant.parse("2026-12-16T04:00:00Z");
        assertTrue(LocalFuturesSimulationPolicy.fresh(now.minusSeconds(59),now.minusSeconds(1),now));
        assertFalse(LocalFuturesSimulationPolicy.fresh(now.minusSeconds(61),now,now));
        assertFalse(LocalFuturesSimulationPolicy.fresh(now.minusSeconds(40),now.minusSeconds(31),now));
        assertFalse(LocalFuturesSimulationPolicy.fresh(now.plusSeconds(1),now,now));
        var cutoff=Instant.parse("2026-12-16T10:00:00Z");
        assertFalse(LocalFuturesSimulationPolicy.fresh(cutoff.minusSeconds(1),cutoff,cutoff));
        assertEquals(Instant.parse("2026-12-16T10:15:00Z"),LocalFuturesSimulationPolicy.markAfter(LocalDate.of(2026,12,16)));
    }
}
