package com.example.investsmart.quant;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import static com.example.investsmart.quant.MovingAverageCrossoverSignals.*;
import static org.junit.jupiter.api.Assertions.*;

class MovingAverageCrossoverSignalsTests {
    private final Instant start=Instant.parse("2026-11-25T03:45:00Z");
    private QuantCandleSeries series(String... closes) {
        var bars=new ArrayList<QuantCandleSeries.Bar>();
        for(int i=0;i<closes.length;i++){var p=new BigDecimal(closes[i]);bars.add(new QuantCandleSeries.Bar(
                start.plusSeconds(i*60L),start.plusSeconds((i+1)*60L),p,p,p,p,BigDecimal.ZERO));}
        return new QuantCandleSeries("SYNTHETIC",Duration.ofMinutes(1),bars.getLast().end(),bars);
    }
    @Test void handCalculatedSmaCrossesPreserveEqualityAndExplanationEvidence() {
        var config=new Config(Average.SMA,2,3);
        var result=calculate(series("10","10","10","12","8","8","12"),config);
        assertEquals(List.of(Kind.WARMUP,Kind.WARMUP,Kind.BASELINE,Kind.CROSS_UP,Kind.NO_CROSS,Kind.CROSS_DOWN,Kind.CROSS_UP),result.stream().map(Point::kind).toList());
        var up=result.get(3);assertEquals(new BigDecimal("11.000000000000"),up.fastValue());
        assertEquals(new BigDecimal("10.666666666667"),up.slowValue());assertEquals(new BigDecimal("10.000000000000"),up.previousFastValue());
        assertEquals(up.previousFastValue(),up.previousSlowValue());assertEquals(start.plusSeconds(240),up.signalAt());
        assertEquals(SimpleMovingAverage.POLICY,config.indicatorPolicy());
    }
    @Test void emaSelectionUsesItsOwnVersionedKernel() {
        var config=new Config(Average.EMA,1,2);var points=calculate(series("10","10","10","12","8","8","12"),config);
        assertEquals(Kind.CROSS_UP,points.get(3).kind());assertEquals(Kind.CROSS_DOWN,points.get(4).kind());
        assertEquals(Kind.NO_CROSS,points.get(5).kind());assertEquals(Kind.CROSS_UP,points.get(6).kind());
        assertEquals(ExponentialMovingAverage.POLICY,config.indicatorPolicy());
    }
    @Test void initiallyAboveDoesNotInventACrossAndEqualDoesNotGenerateRepeatedSignals() {
        var rising=calculate(series("10","20","30","40"),new Config(Average.SMA,1,2));
        assertEquals(List.of(Kind.WARMUP,Kind.BASELINE,Kind.NO_CROSS,Kind.NO_CROSS),rising.stream().map(Point::kind).toList());
        var equal=calculate(series("10","10","10","10"),new Config(Average.SMA,1,2));
        assertTrue(equal.stream().noneMatch(p->p.kind()==Kind.CROSS_UP||p.kind()==Kind.CROSS_DOWN));
    }
    @Test void missingIntervalsRequireANewBaselineWithoutUsingPreGapComparisons() {
        var input=series("10","20","10","20");var bars=new ArrayList<>(input.bars());
        for(int i=2;i<bars.size();i++){var b=bars.get(i);bars.set(i,new QuantCandleSeries.Bar(b.start().plusSeconds(60),b.end().plusSeconds(60),b.open(),b.high(),b.low(),b.close(),b.volume()));}
        for(var average:Average.values()){
            var result=calculate(new QuantCandleSeries("SYNTHETIC",Duration.ofMinutes(1),bars.getLast().end(),bars),new Config(average,1,2));
            assertEquals(Kind.WARMUP,result.get(2).kind());assertEquals(Kind.BASELINE,result.get(3).kind());
            assertNull(result.get(3).previousFastValue());assertNull(result.get(3).previousSlowValue());
        }
    }
    @Test void prefixInvarianceImmutabilityAndNoInputMutation() {
        var config=new Config(Average.EMA,1,2);var input=series("10","12","8");var hash=input.contentSha256();
        var prefix=calculate(input,config);var extended=calculate(series("10","12","8","10000000"),config);
        assertEquals(prefix,extended.subList(0,prefix.size()));assertEquals(hash,input.contentSha256());
        assertThrows(UnsupportedOperationException.class,()->prefix.clear());
    }
    @Test void safeTypedConfigurationRejectsInvalidPeriodsAndNulls() {
        for(int[] pair:List.of(new int[]{0,2},new int[]{2,2},new int[]{3,2},new int[]{1,1001},new int[]{-1,2})){
            assertThrows(IllegalArgumentException.class,()->new Config(Average.SMA,pair[0],pair[1]));
        }
        assertThrows(IllegalArgumentException.class,()->new Config(null,1,2));
        assertThrows(IllegalArgumentException.class,()->calculate(null,new Config(Average.SMA,1,2)));
        assertThrows(IllegalArgumentException.class,()->calculate(series("10"),null));
        var maximum=new Config(Average.SMA,999,1000);
        assertEquals(Kind.WARMUP,calculate(series("10"),maximum).getFirst().kind());
    }
}
