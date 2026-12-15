package com.example.investsmart.options;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Exact educational expiry arithmetic; no exchange settlement-price certification. */
public final class OptionExpiryCash {
    private static final BigDecimal HALF_PAISE=new BigDecimal("0.005");
    private OptionExpiryCash(){}
    public record Evidence(BigDecimal unitPrice,BigDecimal cash,BigDecimal realized){}
    public static Evidence calculate(String closeText,BigDecimal strike,String type,int units,BigDecimal cost){
        if(closeText==null||closeText.length()>128||units<=0||!nonnegativeMoney(strike)||strike.signum()==0||!nonnegativeMoney(cost)||!("CE".equals(type)||"PE".equals(type)))
            throw new IllegalArgumentException("Invalid expiry evidence");
        BigDecimal close=new BigDecimal(closeText);
        if(close.signum()<=0||close.scale() < -17||close.scale()>64||close.precision()>80)
            throw new IllegalArgumentException("Invalid expiry close precision");
        BigDecimal payout=("CE".equals(type)?close.subtract(strike):strike.subtract(close)).max(BigDecimal.ZERO);
        BigDecimal price=money(payout),cash=money(payout.multiply(BigDecimal.valueOf(units))),realized=cash.subtract(cost);
        if(!nonnegativeMoney(price)||!nonnegativeMoney(cash)||!exactMoney(realized))throw new IllegalArgumentException("Expiry evidence exceeds money range");
        return new Evidence(price,cash,realized);
    }
    /** A legacy rounded unit price establishes an interval, not an exact cash amount. */
    public static boolean legacyPossible(BigDecimal unit,int units,BigDecimal cash){
        if(units<=0||!nonnegativeMoney(unit)||!nonnegativeMoney(cash))return false;
        BigDecimal n=BigDecimal.valueOf(units),lower=unit.subtract(HALF_PAISE).max(BigDecimal.ZERO).multiply(n),upper=unit.add(HALF_PAISE).multiply(n);
        return lower.compareTo(cash.add(HALF_PAISE))<0&&upper.compareTo(cash.subtract(HALF_PAISE).max(BigDecimal.ZERO))>0;
    }
    private static BigDecimal money(BigDecimal x){return x.setScale(2,RoundingMode.HALF_UP);}
    private static boolean nonnegativeMoney(BigDecimal x){return exactMoney(x)&&x.signum()>=0;}
    private static boolean exactMoney(BigDecimal x){
        if(x==null)return false;
        try{return x.setScale(2,RoundingMode.UNNECESSARY).precision()<=19;}catch(ArithmeticException invalid){return false;}
    }
}
