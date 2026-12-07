package com.example.investsmart.trading;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/** Offline, read-only CASH limit-buy basket contract. Not a bean or an order authorization. */
public final class PaperBasketPreview {
    private static final BigDecimal MAX_PRICE=new BigDecimal("10000000");
    public record Leg(long stockId,String instrumentKey,int quantity,BigDecimal limitPrice){
        public Leg {
            if(stockId<1||instrumentKey==null||!instrumentKey.matches("(NSE|BSE)_EQ\\|[A-Z0-9]{1,100}")||quantity<1||quantity>1_000_000||!money(limitPrice)||limitPrice.signum()<=0||limitPrice.compareTo(MAX_PRICE)>0)throw new IllegalArgumentException("Invalid basket leg.");
            limitPrice=limitPrice.setScale(2);
        }
    }
    /** Server-produced per-ticket preview, bound to the resolved owner and exact leg; never client evidence. */
    public record Evidence(long ownerId,Leg leg,BigDecimal requiredCash,BigDecimal estimatedFees,String policyVersion,Instant expiresAt) {}
    public enum Status { UNAVAILABLE, INSUFFICIENT_SNAPSHOT_CASH, FITS_SNAPSHOT_CASH }
    public record Result(Status status,BigDecimal requiredCash,BigDecimal estimatedFees) {}
    private PaperBasketPreview(){}
    public static List<Leg> definition(List<Leg> legs){
        if(legs==null||legs.isEmpty()||legs.size()>10)throw new IllegalArgumentException("Choose 1-10 distinct basket legs.");
        var ids=new HashSet<Long>();var keys=new HashSet<String>();var copy=new ArrayList<Leg>();
        for(var leg:legs){if(leg==null||!ids.add(leg.stockId())||!keys.add(leg.instrumentKey()))throw new IllegalArgumentException("Basket listings must be distinct.");copy.add(leg);}
        return List.copyOf(copy);
    }
    /** All evidence and available cash must come from the same owned server snapshot/preview flow.
     * FITS is an estimate only; no cash is reserved and later execution must revalidate under lock. */
    public static Result preview(long ownerId,List<Leg> legs,List<Evidence> evidence,BigDecimal availableCash,Instant now){
        var defined=definition(legs);
        if(ownerId<1||now==null||!money(availableCash)||availableCash.signum()<0||evidence==null||evidence.size()!=defined.size())return unavailable();
        var byLeg=new HashMap<Leg,Evidence>();String policy=null;
        for(var item:evidence){
            if(item==null||item.ownerId()!=ownerId||item.leg()==null||!defined.contains(item.leg())||byLeg.putIfAbsent(item.leg(),item)!=null||!money(item.requiredCash())||!money(item.estimatedFees())||item.estimatedFees().signum()<0||item.policyVersion()==null||!item.policyVersion().matches("[A-Za-z0-9_.:-]{1,120}")||item.expiresAt()==null||!now.isBefore(item.expiresAt())||item.expiresAt().isAfter(now.plusSeconds(30)))return unavailable();
            if(policy==null)policy=item.policyVersion();else if(!policy.equals(item.policyVersion()))return unavailable();
            var notional=item.leg().limitPrice().multiply(BigDecimal.valueOf(item.leg().quantity()));
            if(item.requiredCash().compareTo(notional.add(item.estimatedFees()))!=0)return unavailable();
        }
        var total=new BigDecimal("0.00");var fees=new BigDecimal("0.00");
        for(var leg:defined){var item=byLeg.get(leg);if(item==null)return unavailable();total=total.add(item.requiredCash());fees=fees.add(item.estimatedFees());}
        if(!money(total)||!money(fees))return unavailable();
        return new Result(total.compareTo(availableCash)>0?Status.INSUFFICIENT_SNAPSHOT_CASH:Status.FITS_SNAPSHOT_CASH,total.setScale(2),fees.setScale(2));
    }
    private static boolean money(BigDecimal value){return value!=null&&value.scale()>=0&&value.scale()<=2&&value.precision()<=19&&value.setScale(2).precision()<=19;}
    private static Result unavailable(){return new Result(Status.UNAVAILABLE,null,null);}
}
