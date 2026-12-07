package com.example.investsmart.trading;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Offline daily variation calculation. All contract and session evidence must be server-reviewed. */
public final class FuturesMarkPolicy {
    public enum Side { LONG, SHORT }
    public record Position(long ownerId,String contractKey,Side side,int units,LocalDate expiry,
                           LocalDate lastMarkDate,BigDecimal lastPrice) {}
    public record Settlement(String contractKey,LocalDate date,BigDecimal price,boolean finalSettlement) {}
    public record Result(BigDecimal variation,BigDecimal cashDebit,BigDecimal cashCredit,boolean finalSettlement) {}
    private FuturesMarkPolicy(){}
    public static Result calculate(long ownerId,Position p,LocalDate reviewedNextSession,Settlement mark,boolean verifiedEvidence){
        return calculate(ownerId,p,reviewedNextSession,mark,verifiedEvidence,false);
    }
    /** Only the caller holding a durable position with no previous mark may use the opening-session transition. */
    public static Result calculateOpening(long ownerId,Position p,LocalDate reviewedOpeningSession,Settlement mark,boolean verifiedEvidence){
        return calculate(ownerId,p,reviewedOpeningSession,mark,verifiedEvidence,true);
    }
    private static Result calculate(long ownerId,Position p,LocalDate reviewedNextSession,Settlement mark,boolean verifiedEvidence,boolean opening){
        if(!verifiedEvidence||p==null||mark==null||ownerId<1||p.ownerId()!=ownerId||p.contractKey()==null||!p.contractKey().matches("(NSE|BSE)_FO\\|[0-9]{1,30}")||!p.contractKey().equals(mark.contractKey())||p.side()==null||p.units()<1||p.units()>1000000||p.expiry()==null||p.lastMarkDate()==null||reviewedNextSession==null||(opening?(!reviewedNextSession.equals(p.lastMarkDate())||mark.finalSettlement()):!reviewedNextSession.isAfter(p.lastMarkDate()))||reviewedNextSession.isAfter(p.expiry())||!reviewedNextSession.equals(mark.date())||mark.finalSettlement()!=reviewedNextSession.equals(p.expiry())||!price(p.lastPrice())||!price(mark.price()))return null;
        var variation=mark.price().subtract(p.lastPrice()).multiply(BigDecimal.valueOf(p.units()));
        if(p.side()==Side.SHORT)variation=variation.negate();
        variation=variation.setScale(2);
        return new Result(variation,variation.negate().max(BigDecimal.ZERO).setScale(2),variation.max(BigDecimal.ZERO).setScale(2),mark.finalSettlement());
    }
    private static boolean price(BigDecimal v){return v!=null&&v.signum()>0&&v.scale()>=0&&v.scale()<=2&&v.compareTo(new BigDecimal("10000000"))<=0;}
}
