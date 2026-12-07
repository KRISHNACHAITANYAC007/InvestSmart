package com.example.investsmart.investment;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Unregistered conservative ETF/bond buy estimate; requires explicit server-reviewed product evidence. */
public final class ListedInvestmentPreview {
    public enum Product { ETF, BOND }
    public enum Basis { INR_PER_UNIT, DIRTY_INR_PER_UNIT }
    public record Evidence(Product product,String key,String isin,boolean eligible,int lotSize,int maxUnits,
                           Basis basis,BigDecimal price,LocalDate tradeDate,LocalDate settlementDate,LocalDate maturity) {}
    public record Estimate(BigDecimal consideration,BigDecimal fees,BigDecimal requiredCash) {}
    private ListedInvestmentPreview(){}
    public static Estimate preview(Product product,String key,int units,BigDecimal fees,LocalDate reviewedTradeDate,Evidence e,boolean verified){
        if(!verified||product==null||e==null||!e.eligible()||e.product()!=product||key==null||e.isin()==null||!e.isin().matches("IN[A-Z0-9]{10}")||!(key.equals("NSE_EQ|"+e.isin())||key.equals("BSE_EQ|"+e.isin()))||!key.equals(e.key())||units<1||units>1000000||e.lotSize()<1||e.maxUnits()<e.lotSize()||units>e.maxUnits()||units%e.lotSize()!=0||!money(e.price())||e.price().signum()<=0||e.price().compareTo(new BigDecimal("10000000"))>0||!money(fees)||fees.signum()<0||reviewedTradeDate==null||!reviewedTradeDate.equals(e.tradeDate())||e.settlementDate()==null||!e.settlementDate().isAfter(reviewedTradeDate))return null;
        if(product==Product.ETF?(e.basis()!=Basis.INR_PER_UNIT||e.maturity()!=null):(e.basis()!=Basis.DIRTY_INR_PER_UNIT||e.maturity()==null||!e.settlementDate().isBefore(e.maturity())))return null;
        var consideration=e.price().multiply(BigDecimal.valueOf(units)).setScale(2);var total=consideration.add(fees).setScale(2);
        return money(total)?new Estimate(consideration,fees.setScale(2),total):null;
    }
    private static boolean money(BigDecimal v){return v!=null&&v.scale()>=0&&v.scale()<=2&&v.precision()<=19&&v.setScale(2).precision()<=19;}
}
