package com.example.investsmart.quant;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class QuantCandleSeriesTests {
    final Instant at=Instant.parse("2026-11-25T05:00:00Z");
    QuantCandleSeries.Bar bar(Instant start){return new QuantCandleSeries.Bar(start,start.plusSeconds(60),new BigDecimal("10"),new BigDecimal("12"),new BigDecimal("9"),new BigDecimal("11"),BigDecimal.ZERO);}
    QuantCandleSeries series(List<QuantCandleSeries.Bar> bars){return new QuantCandleSeries("NSE_EQ|SYNTHETIC",Duration.ofMinutes(1),at.plusSeconds(600),bars);}
    @Test void immutableClosedSeriesRetainsExactValuesAndDoesNotCertifyCoverage(){var input=new ArrayList<>(List.of(bar(at),bar(at.plusSeconds(60))));var result=series(input);input.clear();assertEquals(2,result.bars().size());assertEquals(0,result.noncontiguousTransitions());assertFalse(result.historicalCoverageCertified());assertThrows(UnsupportedOperationException.class,()->result.bars().clear());}
    @Test void impossibleOhlcAndInvalidVolumesAreRejected(){for(var values:List.of(new String[]{"10","9","8","10","1"},new String[]{"10","12","11","11","1"},new String[]{"0","12","0","11","1"},new String[]{"10","12","9","11","-1"})){assertThrows(IllegalArgumentException.class,()->new QuantCandleSeries.Bar(at,at.plusSeconds(60),new BigDecimal(values[0]),new BigDecimal(values[1]),new BigDecimal(values[2]),new BigDecimal(values[3]),new BigDecimal(values[4])));}}
    @Test void duplicateUnsortedOverlappingWrongIntervalAndFutureBarsFail(){for(var input:List.of(List.of(bar(at),bar(at)),List.of(bar(at.plusSeconds(60)),bar(at)),List.of(bar(at),bar(at.plusSeconds(30))),List.of(bar(at.plusSeconds(600))))){assertThrows(IllegalArgumentException.class,()->series(input));}assertThrows(IllegalArgumentException.class,()->new QuantCandleSeries("x",Duration.ofSeconds(30),at.plusSeconds(60),List.of(bar(at))));}
    @Test void gapsStayVisibleAndAreNeverFilledOrInterpretedAsHolidays(){var result=series(List.of(bar(at),bar(at.plusSeconds(300))));assertEquals(1,result.noncontiguousTransitions());assertEquals(2,result.bars().size());assertFalse(result.historicalCoverageCertified());}
    @Test void digestNormalizesEquivalentDecimalsAndChangesWithContent(){var first=bar(at);var scaled=new QuantCandleSeries.Bar(first.start(),first.end(),new BigDecimal("10.00"),new BigDecimal("12.0"),new BigDecimal("9.00"),new BigDecimal("11.0"),new BigDecimal("0.00"));assertEquals(series(List.of(first)).contentSha256(),series(List.of(scaled)).contentSha256());assertNotEquals(series(List.of(first)).contentSha256(),series(List.of(first,bar(at.plusSeconds(60)))).contentSha256());}
    @Test void invalidSizeMetadataAndExtremeNumbersFailBeforeProcessing(){assertThrows(IllegalArgumentException.class,()->series(List.of()));assertThrows(IllegalArgumentException.class,()->series(Collections.nCopies(10001,bar(at))));assertThrows(IllegalArgumentException.class,()->new QuantCandleSeries("",Duration.ofMinutes(1),at,List.of(bar(at))));assertThrows(IllegalArgumentException.class,()->new QuantCandleSeries.Bar(at,at.plusSeconds(60),new BigDecimal("1E+1000000"),new BigDecimal("1E+1000000"),BigDecimal.ONE,BigDecimal.ONE,BigDecimal.ZERO));}
}
