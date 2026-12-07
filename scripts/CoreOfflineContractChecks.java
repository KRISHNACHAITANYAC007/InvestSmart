import com.example.investsmart.trading.PaperBasketPreview;
import com.example.investsmart.trading.PriceAlertPolicy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/** Standalone synthetic test runner; compile with the two policy sources and run with Java 21. */
public final class CoreOfflineContractChecks {
    private static final Instant NOW=Instant.parse("2026-12-07T04:00:00Z");
    private static int basketChecks,alertChecks;
    private static BigDecimal cash(String value){return new BigDecimal(value);}
    private static void basket(boolean condition){if(!condition)throw new AssertionError("Basket check "+(basketChecks+1));basketChecks++;}
    private static void alert(boolean condition){if(!condition)throw new AssertionError("Alert check "+(alertChecks+1));alertChecks++;}
    private static PaperBasketPreview.Evidence evidence(long owner,PaperBasketPreview.Leg leg,String required,String fees,String policy,Instant expiry){return new PaperBasketPreview.Evidence(owner,leg,cash(required),cash(fees),policy,expiry);}
    private static void rejectDefinition(Runnable fn){try{fn.run();throw new AssertionError("Expected invalid definition");}catch(IllegalArgumentException expected){basketChecks++;}}
    public static void main(String[] args){
        var a=new PaperBasketPreview.Leg(1,"NSE_EQ|INE000000001",2,cash("100.05"));
        var b=new PaperBasketPreview.Leg(2,"BSE_EQ|INE000000002",3,cash("20.00"));
        var legs=List.of(a,b);var ea=evidence(7,a,"200.16","0.06","policy-1",NOW.plusSeconds(30));var eb=evidence(7,b,"60.02","0.02","policy-1",NOW.plusSeconds(30));
        var fit=PaperBasketPreview.preview(7,legs,List.of(eb,ea),cash("260.18"),NOW);
        basket(fit.status()==PaperBasketPreview.Status.FITS_SNAPSHOT_CASH);basket(fit.requiredCash().equals(cash("260.18")));basket(fit.estimatedFees().equals(cash("0.08")));
        basket(PaperBasketPreview.preview(7,legs,List.of(ea,eb),cash("260.17"),NOW).status()==PaperBasketPreview.Status.INSUFFICIENT_SNAPSHOT_CASH);
        for(var pair:List.of(List.of(ea,ea),List.of(ea,evidence(8,b,"60.02","0.02","policy-1",NOW.plusSeconds(30))),List.of(ea,evidence(7,b,"60.03","0.02","policy-1",NOW.plusSeconds(30))),List.of(ea,evidence(7,b,"60.02","0.02","policy-2",NOW.plusSeconds(30))),List.of(ea,evidence(7,b,"60.02","0.02","policy-1",NOW)),List.of(ea,evidence(7,b,"60.02","0.02","policy-1",NOW.plusSeconds(31))),List.of(ea,evidence(7,b,"59.99","-0.01","policy-1",NOW.plusSeconds(30))),List.of(ea))){var result=PaperBasketPreview.preview(7,legs,pair,cash("1000.00"),NOW);basket(result.status()==PaperBasketPreview.Status.UNAVAILABLE&&result.requiredCash()==null&&result.estimatedFees()==null);}
        for(var balance:new BigDecimal[]{null,cash("-0.01"),cash("1000.001")})basket(PaperBasketPreview.preview(7,legs,List.of(ea,eb),balance,NOW).status()==PaperBasketPreview.Status.UNAVAILABLE);
        rejectDefinition(()->PaperBasketPreview.definition(List.of()));rejectDefinition(()->PaperBasketPreview.definition(List.of(a,a)));rejectDefinition(()->PaperBasketPreview.definition(List.of(a,new PaperBasketPreview.Leg(3,a.instrumentKey(),1,cash("1")))));rejectDefinition(()->new PaperBasketPreview.Leg(1,"NFO|x",1,cash("1")));rejectDefinition(()->new PaperBasketPreview.Leg(1,a.instrumentKey(),1000001,cash("1")));rejectDefinition(()->new PaperBasketPreview.Leg(1,a.instrumentKey(),1,cash("0.001")));
        var mutable=new ArrayList<>(legs);var frozen=PaperBasketPreview.definition(mutable);mutable.clear();basket(frozen.size()==2);
        for(var condition:PriceAlertPolicy.Condition.values()){
            var d=new PriceAlertPolicy.Definition(UUID.fromString("00000000-0000-0000-0000-000000000001"),7,a.instrumentKey(),condition,cash("100.00"),NOW.minusSeconds(120),NOW.plusSeconds(60));
            for(var p:List.of("99.99","100.00","100.01")){var obs=new PriceAlertPolicy.Observation(a.instrumentKey(),cash(p),NOW);var expected=condition==PriceAlertPolicy.Condition.AT_OR_ABOVE?cash(p).compareTo(d.threshold())>=0:cash(p).compareTo(d.threshold())<=0;alert(PriceAlertPolicy.evaluate(d,true,null,obs,NOW)==(expected?PriceAlertPolicy.Decision.TRIGGER_CANDIDATE:PriceAlertPolicy.Decision.NO_MATCH));}
            var match=new PriceAlertPolicy.Observation(a.instrumentKey(),cash("100.00"),NOW);
            alert(PriceAlertPolicy.evaluate(d,false,null,match,NOW)==PriceAlertPolicy.Decision.INACTIVE);
            alert(PriceAlertPolicy.evaluate(d,true,null,match,d.expiresAt())==PriceAlertPolicy.Decision.INACTIVE);
            alert(PriceAlertPolicy.evaluate(d,true,NOW,match,NOW)==PriceAlertPolicy.Decision.WAIT_FOR_FRESH_QUOTE);
            alert(PriceAlertPolicy.evaluate(d,true,NOW.minusNanos(1),match,NOW)==PriceAlertPolicy.Decision.TRIGGER_CANDIDATE);
            for(var at:List.of(NOW.minusSeconds(60).minusNanos(1),NOW.plusNanos(1),d.createdAt().minusNanos(1)))alert(PriceAlertPolicy.evaluate(d,true,null,new PriceAlertPolicy.Observation(a.instrumentKey(),cash("100"),at),NOW)==PriceAlertPolicy.Decision.WAIT_FOR_FRESH_QUOTE);
            alert(PriceAlertPolicy.evaluate(d,true,null,new PriceAlertPolicy.Observation(a.instrumentKey(),cash("100"),NOW.minusSeconds(60)),NOW)==PriceAlertPolicy.Decision.TRIGGER_CANDIDATE);
            alert(PriceAlertPolicy.evaluate(d,true,null,new PriceAlertPolicy.Observation(b.instrumentKey(),cash("100"),NOW),NOW)==PriceAlertPolicy.Decision.WAIT_FOR_FRESH_QUOTE);
            alert(PriceAlertPolicy.evaluate(d,true,null,new PriceAlertPolicy.Observation(a.instrumentKey(),cash("100.001"),NOW),NOW)==PriceAlertPolicy.Decision.WAIT_FOR_FRESH_QUOTE);
            alert(PriceAlertPolicy.evaluate(d,true,null,null,NOW)==PriceAlertPolicy.Decision.WAIT_FOR_FRESH_QUOTE);
        }
        System.out.printf("Basket checks: %d; price-alert checks: %d; all passed%n",basketChecks,alertChecks);
    }
}
