package com.example.investsmart.investment;
import java.math.*;
import java.time.*;
import java.util.*;
public class FundPolicyStandaloneChecks {
    static int count;
    static BigDecimal n(String s){return new BigDecimal(s);}
    static void check(boolean ok){if(!ok)throw new AssertionError("check "+(count+1));count++;}
    public static void main(String[] args){
        var day=LocalDate.of(2026,12,7);
        var nav=new FundPurchasePolicy.Nav("synthetic-1",day,n("12.345678"),3);
        var p=FundPurchasePolicy.preview("synthetic-1",n("100.00"),n("1.00"),day,nav,true);
        check(p.units().compareTo(n("8.019"))==0);
        check(p.exactUnitValue().add(p.residual()).add(p.fees()).compareTo(n("100.00"))==0);
        check(p.residual().signum()>=0);
        check(p.residual().compareTo(nav.price().movePointLeft(3))<0);
        check(FundPurchasePolicy.preview("synthetic-1",n("100.00"),n("1.00"),day.plusDays(1),nav,true)==null);
        check(FundPurchasePolicy.preview("synthetic-1",n("100.00"),n("1.00"),day,nav,false)==null);
        check(FundPurchasePolicy.preview("other",n("100.00"),n("1.00"),day,nav,true)==null);
        check(FundPurchasePolicy.preview("synthetic-1",n("100.00"),n("100.00"),day,nav,true)==null);
        check(FundPurchasePolicy.preview("synthetic-1",n("100.00"),n("-1.00"),day,nav,true)==null);
        check(FundPurchasePolicy.preview("synthetic-1",n("100.001"),n("1.00"),day,nav,true)==null);
        var id=UUID.fromString("00000000-0000-0000-0000-000000000001");
        var s=new FundPurchasePolicy.Schedule(id,7,"synthetic-1",n("100.00"),2,true);
        var occurrence=FundPurchasePolicy.occurrence(7,s,day,day,true);
        check(occurrence.key().equals(id+":"+day));
        check(occurrence.expectedRevision()==2);
        check(FundPurchasePolicy.occurrence(8,s,day,day,true)==null);
        check(FundPurchasePolicy.occurrence(7,s,day,day.plusDays(1),true)==null);
        check(FundPurchasePolicy.occurrence(7,s,day,day,false)==null);
        check(FundPurchasePolicy.occurrence(7,new FundPurchasePolicy.Schedule(id,7,"synthetic-1",n("100.00"),2,false),day,day,true)==null);
        System.out.println(count+"/"+count+" checks passed");
    }
}
