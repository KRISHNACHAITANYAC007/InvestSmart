package com.example.investsmart.quant;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RelativeStrengthIndexTests {
    private final Instant start=Instant.parse("2026-11-25T03:45:00Z");
    private QuantCandleSeries series(String... closes) {
        var bars=new ArrayList<QuantCandleSeries.Bar>();
        for(int i=0;i<closes.length;i++){var p=new BigDecimal(closes[i]);bars.add(new QuantCandleSeries.Bar(
                start.plusSeconds(i*60L),start.plusSeconds((i+1)*60L),p,p,p,p,BigDecimal.ZERO));}
        return new QuantCandleSeries("SYNTHETIC",Duration.ofMinutes(1),bars.getLast().end(),bars);
    }
    @Test void independentlyCalculatedSeedAndWilderRecurrenceRequireNPlusOneCloses() {
        // Changes +2,-1,+2; seed gains=1,loss=.5 => 200/3; next gains=1.5,loss=.25 =>600/7.
        var result=RelativeStrengthIndex.calculate(series("10","12","11","13"),2);
        assertEquals(RelativeStrengthIndex.Status.WARMUP,result.get(0).status());assertNull(result.get(1).value());
        assertEquals(new BigDecimal("66.666666666667"),result.get(2).value());
        assertEquals(new BigDecimal("85.714285714286"),result.get(3).value());
        assertEquals(start.plusSeconds(180),result.get(2).availableAt());
    }
    @Test void allGainsAllLossesAndFlatUndefinedAreDistinct() {
        assertEquals(new BigDecimal("100.000000000000"),RelativeStrengthIndex.calculate(series("10","11","12"),2).getLast().value());
        assertEquals(new BigDecimal("0.000000000000"),RelativeStrengthIndex.calculate(series("12","11","10"),2).getLast().value());
        var flat=RelativeStrengthIndex.calculate(series("10","10","10","10"),2);
        assertEquals(RelativeStrengthIndex.Status.FLAT_WINDOW,flat.getLast().status());assertNull(flat.getLast().value());
        assertEquals(RelativeStrengthIndex.Status.WARMUP,flat.get(1).status());
    }
    @Test void periodOneAndInsufficientHistoryAreExplicit() {
        var result=RelativeStrengthIndex.calculate(series("10","11","11","10"),1);
        assertNull(result.get(0).value());assertEquals(new BigDecimal("100.000000000000"),result.get(1).value());
        assertEquals(RelativeStrengthIndex.Status.FLAT_WINDOW,result.get(2).status());
        assertEquals(new BigDecimal("0.000000000000"),result.get(3).value());
        assertTrue(RelativeStrengthIndex.calculate(series("10","11"),2).stream().allMatch(p->p.status()==RelativeStrengthIndex.Status.WARMUP));
    }
    @Test void futureExtensionDoesNotChangeEarlierPointsOrExactLargePriceDifferences() {
        var prefix=RelativeStrengthIndex.calculate(series("10","12","11"),2);
        var extended=RelativeStrengthIndex.calculate(series("10","12","11","1000000"),2);
        assertEquals(prefix,extended.subList(0,prefix.size()));
        var large=RelativeStrengthIndex.calculate(series("9007199254740993.25","9007199254740995.25","9007199254740994.25"),2);
        assertEquals(new BigDecimal("66.666666666667"),large.getLast().value());
    }
    @Test void gapsResetPreviousCloseAndAllSmoothingState() {
        var original=series("10","12","11","20","18","19");var bars=new ArrayList<>(original.bars());
        for(int i=3;i<bars.size();i++){var b=bars.get(i);bars.set(i,new QuantCandleSeries.Bar(b.start().plusSeconds(60),b.end().plusSeconds(60),b.open(),b.high(),b.low(),b.close(),b.volume()));}
        var result=RelativeStrengthIndex.calculate(new QuantCandleSeries("SYNTHETIC",Duration.ofMinutes(1),bars.getLast().end(),bars),2);
        assertEquals(new BigDecimal("66.666666666667"),result.get(2).value());
        assertEquals(RelativeStrengthIndex.Status.WARMUP,result.get(3).status());assertNull(result.get(4).value());
        assertEquals(new BigDecimal("33.333333333333"),result.get(5).value());
    }
    @Test void positivePriceScalingPreservesThisKnownRsiFixture() {
        var small=RelativeStrengthIndex.calculate(series("10","12","11","13"),2);
        var scaled=RelativeStrengthIndex.calculate(series("100","120","110","130"),2);
        assertEquals(small,scaled);
    }
    @Test void boundedParametersImmutableOutputAndNoInputMutation() {
        var input=series("10","12","11");var hash=input.contentSha256();
        for(int n:new int[]{-1,0,1001})assertThrows(IllegalArgumentException.class,()->RelativeStrengthIndex.calculate(input,n));
        assertThrows(IllegalArgumentException.class,()->RelativeStrengthIndex.calculate(null,2));
        var result=RelativeStrengthIndex.calculate(input,2);assertThrows(UnsupportedOperationException.class,()->result.clear());
        assertEquals(hash,input.contentSha256());
    }
}
