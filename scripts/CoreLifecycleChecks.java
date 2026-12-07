import com.example.investsmart.trading.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public final class CoreLifecycleChecks {
    private static final Instant NOW=Instant.parse("2026-12-07T04:00:00Z");
    private static final Clock CLOCK=Clock.fixed(NOW,ZoneOffset.UTC);
    private static int basket,alert;
    private static BigDecimal n(String value){return new BigDecimal(value);}
    private static void b(boolean pass){if(!pass)throw new AssertionError("basket "+(basket+1));basket++;}
    private static void a(boolean pass){if(!pass)throw new AssertionError("alert "+(alert+1));alert++;}
    public static void main(String[] args){
        var leg=new PaperBasketPreview.Leg(1,"NSE_EQ|INE000000001",2,n("100"));
        var legs=List.of(leg);
        var ticket=new BasketPreviewAdapter.TicketPreview(1,leg.instrumentKey(),2,n("100"),n("200.06"),n("0.06"),"policy-1",NOW.plusSeconds(30));
        var good=new BasketPreviewAdapter.OwnedSnapshot(7,true,n("200.06"),List.of(ticket));
        var adapter=new BasketPreviewAdapter((owner,requested)->{b(owner==7&&requested.equals(legs));return good;},CLOCK);
        var fit=adapter.preview(7,legs);b(fit.status()==PaperBasketPreview.Status.FITS_SNAPSHOT_CASH);b(fit.requiredCash().equals(n("200.06")));
        var badKey=new BasketPreviewAdapter.TicketPreview(1,"BSE_EQ|INE000000001",2,n("100"),n("200.06"),n("0.06"),"policy-1",NOW.plusSeconds(30));
        var badQuantity=new BasketPreviewAdapter.TicketPreview(1,leg.instrumentKey(),3,n("100"),n("300.09"),n("0.09"),"policy-1",NOW.plusSeconds(30));
        for(var snap:Arrays.asList(null,new BasketPreviewAdapter.OwnedSnapshot(8,true,n("200.06"),List.of(ticket)),new BasketPreviewAdapter.OwnedSnapshot(7,false,n("200.06"),List.of(ticket)),new BasketPreviewAdapter.OwnedSnapshot(7,true,n("200.06"),List.of(badKey)),new BasketPreviewAdapter.OwnedSnapshot(7,true,n("200.06"),List.of(badQuantity)),new BasketPreviewAdapter.OwnedSnapshot(7,true,n("200.06"),List.of()),new BasketPreviewAdapter.OwnedSnapshot(7,true,null,List.of(ticket)))){
            var result=new BasketPreviewAdapter((id,requested)->snap,CLOCK).preview(7,legs);b(result.status()==PaperBasketPreview.Status.UNAVAILABLE&&result.requiredCash()==null);
        }
        b(new BasketPreviewAdapter((id,requested)->{throw new IllegalStateException("private");},CLOCK).preview(7,legs).status()==PaperBasketPreview.Status.UNAVAILABLE);
        b(new BasketPreviewAdapter((id,requested)->{throw new AssertionError("must not read");},CLOCK).preview(0,legs).status()==PaperBasketPreview.Status.UNAVAILABLE);
        var d=new PriceAlertPolicy.Definition(UUID.fromString("00000000-0000-0000-0000-000000000001"),7,leg.instrumentKey(),PriceAlertPolicy.Condition.AT_OR_ABOVE,n("100"),NOW.minusSeconds(60),NOW.plusSeconds(60));
        var initial=new PriceAlertTransition.Snapshot(d,0,PriceAlertTransition.State.ACTIVE,null);
        var low=new PriceAlertPolicy.Observation(d.instrumentKey(),n("99"),NOW.minusSeconds(1));
        var high=new PriceAlertPolicy.Observation(d.instrumentKey(),n("100"),NOW);
        a(PriceAlertTransition.evaluate(initial,8,high,NOW).isEmpty());
        a(PriceAlertTransition.cancel(initial,8,NOW).isEmpty());
        var observed=PriceAlertTransition.evaluate(initial,7,low,NOW).orElseThrow();a(observed.expectedRevision()==0&&observed.next().revision()==1&&!observed.insertTriggerHistory());
        a(observed.next().lastAccepted().equals(low.observedAt()));a(PriceAlertTransition.evaluate(observed.next(),7,low,NOW).isEmpty());
        var trigger=PriceAlertTransition.evaluate(observed.next(),7,high,NOW).orElseThrow();a(trigger.ownerId()==7&&trigger.alertId().equals(d.id())&&trigger.expectedRevision()==1);a(trigger.insertTriggerHistory()&&trigger.next().state()==PriceAlertTransition.State.TRIGGERED&&trigger.next().revision()==2);
        a(PriceAlertTransition.evaluate(trigger.next(),7,high,NOW).isEmpty());a(PriceAlertTransition.cancel(trigger.next(),7,NOW).isEmpty());
        var cancel=PriceAlertTransition.cancel(observed.next(),7,NOW).orElseThrow();a(cancel.expectedRevision()==trigger.expectedRevision()&&!cancel.insertTriggerHistory()&&cancel.next().state()==PriceAlertTransition.State.CANCELLED);
        a(PriceAlertTransition.evaluate(cancel.next(),7,high,NOW).isEmpty());
        var expiry=PriceAlertTransition.evaluate(initial,7,null,d.expiresAt()).orElseThrow();a(expiry.next().state()==PriceAlertTransition.State.EXPIRED&&!expiry.insertTriggerHistory());
        a(PriceAlertTransition.cancel(initial,7,d.expiresAt()).orElseThrow().next().state()==PriceAlertTransition.State.EXPIRED);
        a(PriceAlertTransition.evaluate(initial,7,high,d.createdAt().minusNanos(1)).isEmpty());
        a(PriceAlertTransition.evaluate(initial,7,new PriceAlertPolicy.Observation(d.instrumentKey(),n("100"),NOW.plusNanos(1)),NOW).isEmpty());
        a(PriceAlertTransition.cancel(new PriceAlertTransition.Snapshot(d,Long.MAX_VALUE-1,PriceAlertTransition.State.ACTIVE,null),7,NOW).isEmpty());
        System.out.printf("Basket adapter: %d; alert transitions: %d; all passed%n",basket,alert);
    }
}
