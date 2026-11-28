package com.example.investsmart.quant;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ExponentialMovingAverageTests {
    private final Instant start=Instant.parse("2026-11-25T03:45:00Z");
    private QuantCandleSeries series(String... closes) {
        var bars=new ArrayList<QuantCandleSeries.Bar>();
        for(int i=0;i<closes.length;i++){var p=new BigDecimal(closes[i]);bars.add(new QuantCandleSeries.Bar(
                start.plusSeconds(i*60L),start.plusSeconds((i+1)*60L),p,p,p,p,BigDecimal.ZERO));}
        return new QuantCandleSeries("SYNTHETIC",Duration.ofMinutes(1),start.plusSeconds(closes.length*60L),bars);
    }
    @Test void handCalculatedSmaSeedAndRecursiveValuesHaveExplicitWarmup() {
        var result=ExponentialMovingAverage.calculate(series("10","12","14","20","10"),3);
        assertEquals(ExponentialMovingAverage.Status.WARMUP,result.get(0).status());assertNull(result.get(1).value());
        assertEquals(new BigDecimal("12.000000000000"),result.get(2).value());
        assertEquals(new BigDecimal("16.000000000000"),result.get(3).value());
        assertEquals(new BigDecimal("13.000000000000"),result.get(4).value());
        assertEquals(start.plusSeconds(180),result.get(2).availableAt());
    }
    @Test void nonTerminatingAlphaUsesUnroundedCoefficientAndIndependentRationalExpectations() {
        // n=2: seed=15; next=(2*40+15)/3=95/3; next=(2*10+95/3)/3=155/9.
        var result=ExponentialMovingAverage.calculate(series("10","20","40","10"),2);
        assertEquals(new BigDecimal("31.666666666667"),result.get(2).value());
        assertEquals(new BigDecimal("17.222222222222"),result.get(3).value());
    }
    @Test void periodOneIsTheCloseAndInsufficientHistoryIsNotZero() {
        assertEquals(new BigDecimal("10.123456789012"),ExponentialMovingAverage.calculate(series("10.123456789012","20"),1).getFirst().value());
        assertEquals(new BigDecimal("20.000000000000"),ExponentialMovingAverage.calculate(series("10","20"),1).getLast().value());
        assertTrue(ExponentialMovingAverage.calculate(series("10","20"),3).stream().allMatch(p->p.value()==null));
    }
    @Test void futureExtensionsNeverChangeEarlierOutputsAndLargeDecimalsStayExact() {
        var prefix=ExponentialMovingAverage.calculate(series("10","20","40"),2);
        var extended=ExponentialMovingAverage.calculate(series("10","20","40","1000000000"),2);
        assertEquals(prefix,extended.subList(0,prefix.size()));
        var constant=ExponentialMovingAverage.calculate(series("9007199254740993.25","9007199254740993.25","9007199254740993.25"),2);
        assertEquals(new BigDecimal("9007199254740993.250000000000"),constant.getLast().value());
    }
    @Test void discontinuityResetsSeedAndRecurrenceWithoutFillingPrices() {
        var original=series("10","20","40","60");var bars=new ArrayList<>(original.bars());
        for(int i=2;i<bars.size();i++){var b=bars.get(i);bars.set(i,new QuantCandleSeries.Bar(b.start().plusSeconds(60),b.end().plusSeconds(60),b.open(),b.high(),b.low(),b.close(),b.volume()));}
        var result=ExponentialMovingAverage.calculate(new QuantCandleSeries("SYNTHETIC",Duration.ofMinutes(1),bars.getLast().end(),bars),2);
        assertEquals(new BigDecimal("15.000000000000"),result.get(1).value());assertNull(result.get(2).value());
        assertEquals(new BigDecimal("50.000000000000"),result.get(3).value());
    }
    @Test void parametersOutputsAndInputImmutabilityAreBounded() {
        var input=series("10","20");var hash=input.contentSha256();
        for(int n:new int[]{0,-1,1001})assertThrows(IllegalArgumentException.class,()->ExponentialMovingAverage.calculate(input,n));
        assertThrows(IllegalArgumentException.class,()->ExponentialMovingAverage.calculate(null,2));
        var output=ExponentialMovingAverage.calculate(input,2);assertThrows(UnsupportedOperationException.class,()->output.clear());
        assertEquals(hash,input.contentSha256());
    }
}
