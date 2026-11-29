package com.example.investsmart.quant;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class NextBarExecutionPlanTests {
    private final Instant start=Instant.parse("2026-11-25T03:45:00Z");
    private QuantCandleSeries series() {
        var bars=new ArrayList<QuantCandleSeries.Bar>();String[] closes={"10","10","10","12","8","8","12"};
        for(int i=0;i<closes.length;i++){var close=new BigDecimal(closes[i]);var open=i==4?new BigDecimal("9"):close;
            bars.add(new QuantCandleSeries.Bar(start.plusSeconds(i*60L),start.plusSeconds((i+1)*60L),open,open.max(close),open.min(close),close,BigDecimal.ZERO));}
        return new QuantCandleSeries("SYNTHETIC",Duration.ofMinutes(1),bars.getLast().end(),bars);
    }
    private OfflineResearchRequest request(QuantCandleSeries series,int units) {
        return new OfflineResearchRequest(series,new MovingAverageCrossoverSignals.Config(MovingAverageCrossoverSignals.Average.SMA,2,3),
                new ResearchExecutionSettings(new BigDecimal("1000"),10000,0,0,BigDecimal.ZERO),units);
    }
    @Test void usesSubsequentOpenNotKnownSignalCloseOrFutureClose() {
        var request=request(series(),1);var plan=NextBarExecutionPlan.prepare(request);
        assertEquals(3,plan.intents().size());var buy=plan.intents().getFirst();
        assertEquals(3,buy.signalBarIndex());assertEquals(start.plusSeconds(240),buy.signalAt());
        assertEquals(ResearchExecutionSettings.Side.BUY,buy.side());
        assertEquals(new BigDecimal("9"),buy.referenceOpen()); // signal close12,next close8: neither is execution reference.
        assertEquals(start.plusSeconds(240),buy.candidateAt());
        assertEquals(NextBarExecutionPlan.Status.CANDIDATE_NEXT_OPEN,buy.status());
        assertEquals(ResearchExecutionSettings.Side.SELL,plan.intents().get(1).side());
        assertEquals(request.contentSha256(),plan.requestSha256());assertFalse(plan.researchReady());
    }
    @Test void finalSignalNeverInventsAFillBeyondTheDataset() {
        var last=NextBarExecutionPlan.prepare(request(series(),1)).intents().getLast();
        assertEquals(NextBarExecutionPlan.Status.NO_NEXT_BAR,last.status());
        assertNull(last.candidateAt());assertNull(last.referenceOpen());
    }
    @Test void gapCancelsIntentAndNeverCarriesItToANewSession() {
        var original=series();var bars=new ArrayList<>(original.bars());
        for(int i=4;i<bars.size();i++){var b=bars.get(i);bars.set(i,new QuantCandleSeries.Bar(b.start().plusSeconds(60),b.end().plusSeconds(60),b.open(),b.high(),b.low(),b.close(),b.volume()));}
        var shifted=new QuantCandleSeries("SYNTHETIC",Duration.ofMinutes(1),bars.getLast().end(),bars);
        var first=NextBarExecutionPlan.prepare(request(shifted,1)).intents().getFirst();
        assertEquals(NextBarExecutionPlan.Status.GAP_CANCELLED,first.status());assertNull(first.referenceOpen());
    }
    @Test void requestsBindConfigurationAndExactDataAndPlansAreImmutable() {
        var data=series();var original=request(data,1);var hash=data.contentSha256();
        assertEquals(original.contentSha256(),request(data,1).contentSha256());
        assertNotEquals(original.contentSha256(),request(data,2).contentSha256());
        var expensive=new OfflineResearchRequest(data,original.strategy(),new ResearchExecutionSettings(new BigDecimal("1000"),10000,1,1,BigDecimal.ONE),1);
        assertNotEquals(original.contentSha256(),expensive.contentSha256());
        var plan=NextBarExecutionPlan.prepare(original);assertThrows(UnsupportedOperationException.class,()->plan.intents().clear());
        assertEquals(hash,data.contentSha256());assertFalse(original.researchReady());
    }
    @Test void invalidInputsFailWithoutCreatingOrdersOrMutatingState() {
        var valid=request(series(),1);
        for(int units:new int[]{0,-1,1000001})assertThrows(IllegalArgumentException.class,()->request(series(),units));
        assertThrows(IllegalArgumentException.class,()->new OfflineResearchRequest(null,valid.strategy(),valid.execution(),1));
        assertThrows(IllegalArgumentException.class,()->NextBarExecutionPlan.prepare(null));
    }
}
