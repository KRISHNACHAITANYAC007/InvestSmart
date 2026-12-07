package com.example.investsmart.investment;

import java.math.*;
import java.time.*;

/** Internal pure validation of reviewed, already posted paper fund executions.
 * No provider, scheduler, accounting mutation, or permission to trade is implied.
 * A trusted adapter must independently verify eligibility, NAV, fee, rounding and settlement facts.
 */
public final class FundExecutionPolicy {
    private FundExecutionPolicy(){}
    private static final ZoneId INDIA=ZoneId.of("Asia/Kolkata");
    public enum Action { PURCHASE, REDEMPTION }
    public record Evidence(Action action,String scheme,FundPurchasePolicy.Nav nav,boolean eligible,
            String navVersion,String termsVersion,String executionVersion,BigDecimal units,
            RoundingMode cashRounding,BigDecimal gross,BigDecimal fees,LocalDate settlementDate,
            Instant navPublishedAt,Instant postedAt,boolean cashAndUnitsPosted){}
    public record Execution(Action action,String scheme,BigDecimal units,BigDecimal exactNavValue,
            BigDecimal gross,BigDecimal fees,BigDecimal cash,BigDecimal unusedBudget,
            LocalDate navDate,LocalDate settlementDate){}
    public static Execution purchase(String scheme,BigDecimal budget,LocalDate reviewedNavDate,
            LocalDate reviewedSettlementDate,Evidence e,Instant now,boolean verified){
        if(!valid(Action.PURCHASE,scheme,reviewedNavDate,reviewedSettlementDate,e,now,verified)||!money(budget))return null;
        var preview=FundPurchasePolicy.preview(scheme,budget,e.fees(),reviewedNavDate,e.nav(),true);
        if(preview==null||preview.units().compareTo(e.units())!=0)return null;
        BigDecimal exact=e.units().multiply(e.nav().price());
        if(!rounded(exact,e))return null;
        BigDecimal cash=e.gross().add(e.fees()).setScale(2);
        if(!money(cash)||cash.compareTo(budget)>0)return null;
        return new Execution(Action.PURCHASE,scheme,e.units().setScale(e.nav().unitScale()),exact,
            e.gross().setScale(2),e.fees().setScale(2),cash,budget.subtract(cash).setScale(2),reviewedNavDate,reviewedSettlementDate);
    }
    public static Execution redemption(String scheme,BigDecimal requestedUnits,BigDecimal ownedSettledUnits,
            LocalDate reviewedNavDate,LocalDate reviewedSettlementDate,Evidence e,Instant now,boolean verified){
        if(!valid(Action.REDEMPTION,scheme,reviewedNavDate,reviewedSettlementDate,e,now,verified)||
            !units(requestedUnits,e.nav().unitScale(),true)||!units(ownedSettledUnits,e.nav().unitScale(),false)||
            requestedUnits.compareTo(e.units())!=0||requestedUnits.compareTo(ownedSettledUnits)>0)return null;
        BigDecimal exact=e.units().multiply(e.nav().price());
        if(!rounded(exact,e))return null;
        BigDecimal cash=e.gross().subtract(e.fees()).setScale(2);
        if(!money(cash)||cash.signum()<=0)return null;
        return new Execution(Action.REDEMPTION,scheme,e.units().setScale(e.nav().unitScale()),exact,
            e.gross().setScale(2),e.fees().setScale(2),cash,new BigDecimal("0.00"),reviewedNavDate,reviewedSettlementDate);
    }
    private static boolean valid(Action action,String scheme,LocalDate navDate,LocalDate settlementDate,Evidence e,Instant now,boolean verified){
        if(!verified||e==null||e.action()!=action||!e.eligible()||!e.cashAndUnitsPosted()||scheme==null||
            !scheme.matches("[A-Za-z0-9_.:-]{1,100}")||!scheme.equals(e.scheme())||e.nav()==null||
            !scheme.equals(e.nav().scheme())||navDate==null||!navDate.equals(e.nav().date())||
            settlementDate==null||!settlementDate.equals(e.settlementDate())||settlementDate.isBefore(navDate)||
            !version(e.navVersion())||!version(e.termsVersion())||!version(e.executionVersion())||
            now==null||e.navPublishedAt()==null||e.postedAt()==null||e.navPublishedAt().isAfter(e.postedAt())||
            e.postedAt().isAfter(now)||e.navPublishedAt().atZone(INDIA).toLocalDate().isBefore(navDate)||
            !settlementDate.equals(e.postedAt().atZone(INDIA).toLocalDate())||
            e.cashRounding()==null||!money(e.gross())||e.gross().signum()<=0||!money(e.fees())||e.fees().signum()<0)return false;
        var nav=e.nav();
        return nav.price()!=null&&nav.price().scale()>=0&&nav.price().scale()<=6&&nav.price().signum()>0&&
            nav.price().compareTo(new BigDecimal("10000000"))<=0&&nav.unitScale()>=0&&nav.unitScale()<=6&&
            units(e.units(),nav.unitScale(),true);
    }
    private static boolean rounded(BigDecimal exact,Evidence e){
        try{return exact.setScale(2,e.cashRounding()).compareTo(e.gross())==0;}
        catch(ArithmeticException invalid){return false;}
    }
    private static boolean version(String s){return s!=null&&s.matches("[A-Za-z0-9_.:-]{1,120}");}
    private static boolean money(BigDecimal v){return v!=null&&v.scale()>=0&&v.scale()<=2&&v.setScale(2).precision()<=19;}
    private static boolean units(BigDecimal v,int scale,boolean positive){
        return v!=null&&v.scale()>=0&&v.scale()<=scale&&v.setScale(scale).precision()<=19&&
            (positive?v.signum()>0:v.signum()>=0);
    }
}
