package com.example.investsmart.investment;

import java.math.*;
import java.time.LocalDate;
import java.util.UUID;

/** Offline subscription and occurrence calculation; no NAV lookup, cash movement or schedule execution. */
public final class FundPurchasePolicy {
    public record Nav(String scheme,LocalDate date,BigDecimal price,int unitScale) {}
    public record Preview(BigDecimal units,BigDecimal exactUnitValue,BigDecimal residual,BigDecimal fees) {}
    public record Schedule(UUID id,long ownerId,String scheme,BigDecimal amount,long revision,boolean active) {}
    public record Occurrence(String key,long ownerId,long expectedRevision,String scheme,BigDecimal amount,LocalDate dueDate) {}
    private FundPurchasePolicy(){}
    public static Preview preview(String scheme,BigDecimal budget,BigDecimal fees,LocalDate reviewedNavDate,Nav nav,boolean verified){
        if(!verified||!scheme(scheme)||nav==null||!scheme.equals(nav.scheme())||reviewedNavDate==null||!reviewedNavDate.equals(nav.date())||!money(budget)||!money(fees)||budget.signum()<=0||fees.signum()<0||fees.compareTo(budget)>=0||nav.price()==null||nav.price().signum()<=0||nav.price().scale()<0||nav.price().scale()>6||nav.price().compareTo(new BigDecimal("10000000"))>0||nav.unitScale()<0||nav.unitScale()>6)return null;
        BigDecimal net=budget.subtract(fees),units=net.divide(nav.price(),nav.unitScale(),RoundingMode.DOWN);
        if(units.signum()==0||units.precision()>19)return null;
        var value=units.multiply(nav.price());
        return new Preview(units,value,net.subtract(value),fees.setScale(2));
    }
    /** The due date is supplied by a reviewed schedule/calendar adapter, never inferred from weekdays. */
    public static Occurrence occurrence(long ownerId,Schedule s,LocalDate reviewedDueDate,LocalDate processingDate,boolean verified){
        if(!verified||s==null||s.id()==null||ownerId<1||s.ownerId()!=ownerId||!s.active()||s.revision()<0||!scheme(s.scheme())||!money(s.amount())||s.amount().signum()<=0||reviewedDueDate==null||!reviewedDueDate.equals(processingDate))return null;
        return new Occurrence(s.id()+":"+reviewedDueDate,ownerId,s.revision(),s.scheme(),s.amount().setScale(2),reviewedDueDate);
    }
    private static boolean scheme(String s){return s!=null&&s.matches("[A-Za-z0-9_.:-]{1,100}");}
    private static boolean money(BigDecimal v){return v!=null&&v.scale()>=0&&v.scale()<=2&&v.precision()<=19&&v.setScale(2).precision()<=19;}
}
