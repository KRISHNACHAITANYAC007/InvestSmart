package com.example.investsmart.trading;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

/** Unregistered adapter contract. A server implementation must supply one consistent owned snapshot. */
public final class BasketPreviewAdapter {
    public record TicketPreview(long stockId,String instrumentKey,int quantity,BigDecimal limitPrice,
                                BigDecimal requiredCash,BigDecimal estimatedFees,String policyVersion,Instant expiresAt) {}
    public record OwnedSnapshot(long ownerId,boolean active,BigDecimal availableCash,List<TicketPreview> tickets) {}
    @FunctionalInterface public interface Source {
        OwnedSnapshot read(long authenticatedOwnerId,List<PaperBasketPreview.Leg> legs);
    }
    private final Source source;
    private final Clock clock;
    public BasketPreviewAdapter(Source source,Clock clock){this.source=Objects.requireNonNull(source);this.clock=Objects.requireNonNull(clock);}
    public PaperBasketPreview.Result preview(long authenticatedOwnerId,List<PaperBasketPreview.Leg> legs){
        var definition=PaperBasketPreview.definition(legs);
        if(authenticatedOwnerId<1)return unavailable();
        try{
            var snapshot=source.read(authenticatedOwnerId,definition);
            if(snapshot==null||snapshot.ownerId()!=authenticatedOwnerId||!snapshot.active()||snapshot.tickets()==null||snapshot.tickets().size()!=definition.size())return unavailable();
            var evidence=new ArrayList<PaperBasketPreview.Evidence>();
            for(var ticket:snapshot.tickets()){
                if(ticket==null)return unavailable();
                var leg=new PaperBasketPreview.Leg(ticket.stockId(),ticket.instrumentKey(),ticket.quantity(),ticket.limitPrice());
                evidence.add(new PaperBasketPreview.Evidence(snapshot.ownerId(),leg,ticket.requiredCash(),ticket.estimatedFees(),ticket.policyVersion(),ticket.expiresAt()));
            }
            return PaperBasketPreview.preview(authenticatedOwnerId,definition,evidence,snapshot.availableCash(),clock.instant());
        }catch(RuntimeException unavailable){return unavailable();}
    }
    private static PaperBasketPreview.Result unavailable(){return new PaperBasketPreview.Result(PaperBasketPreview.Status.UNAVAILABLE,null,null);}
}
