package com.example.investsmart.trading;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Offline collateral estimate for reviewed physically settled stock option contracts only. */
public final class SecuredOptionCoverage {
    public enum Type { COVERED_CALL, CASH_SECURED_PUT }
    public enum Status { UNAVAILABLE, INSUFFICIENT, FITS_SNAPSHOT }
    public record Contract(String optionKey,String deliverableKey,Type type,int lotSize,int freezeQuantity,
                           BigDecimal strike,LocalDate expiry,boolean physicallySettled) {}
    public record Snapshot(long ownerId,String deliverableKey,long unreservedDeliveredUnits,BigDecimal unreservedCash) {}
    public record Result(Status status,long requiredUnits,BigDecimal requiredCash) {}
    private SecuredOptionCoverage(){}
    public static Result preview(long ownerId,Contract c,int lots,Snapshot s,LocalDate reviewedTradeDate,boolean verifiedEvidence){
        if(!verifiedEvidence||ownerId<1||c==null||s==null||s.ownerId()!=ownerId||c.optionKey()==null||!c.optionKey().matches("(NSE|BSE)_FO\\|[0-9]{1,30}")||c.deliverableKey()==null||!c.deliverableKey().matches("(NSE|BSE)_EQ\\|[A-Z0-9]{1,100}")||!c.optionKey().substring(0,3).equals(c.deliverableKey().substring(0,3))||!c.deliverableKey().equals(s.deliverableKey())||!c.physicallySettled()||c.type()==null||c.lotSize()<1||c.freezeQuantity()<c.lotSize()||lots<1||c.expiry()==null||reviewedTradeDate==null||!reviewedTradeDate.isBefore(c.expiry())||!money(c.strike())||c.strike().signum()<=0||c.strike().compareTo(new BigDecimal("10000000"))>0||s.unreservedDeliveredUnits()<0||!money(s.unreservedCash())||s.unreservedCash().signum()<0)return unavailable();
        long units=(long)lots*c.lotSize();
        if(units>c.freezeQuantity()||units>1000000)return unavailable();
        long requiredUnits=c.type()==Type.COVERED_CALL?units:0;
        BigDecimal requiredCash=c.type()==Type.CASH_SECURED_PUT?c.strike().multiply(BigDecimal.valueOf(units)).setScale(2):new BigDecimal("0.00");
        return new Result(requiredUnits>s.unreservedDeliveredUnits()||requiredCash.compareTo(s.unreservedCash())>0?Status.INSUFFICIENT:Status.FITS_SNAPSHOT,requiredUnits,requiredCash);
    }
    private static boolean money(BigDecimal v){return v!=null&&v.scale()>=0&&v.scale()<=2&&v.precision()<=19&&v.setScale(2).precision()<=19;}
    private static Result unavailable(){return new Result(Status.UNAVAILABLE,0,null);}
}
