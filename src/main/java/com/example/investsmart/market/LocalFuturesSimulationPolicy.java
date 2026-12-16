package com.example.investsmart.market;

import java.math.*;
import java.time.*;

/** Explicit virtual scenario assumptions, not exchange margin, tick or tariff authority. */
final class LocalFuturesSimulationPolicy {
    static final ZoneId INDIA=ZoneId.of("Asia/Kolkata");
    static final String PREFIX="SIM_INDEX_V1:";
    static final BigDecimal TICK=new BigDecimal("0.01");
    static final BigDecimal ZERO=new BigDecimal("0.00");
    record Policy(int marginBps,int feeBps,int flatFeePaise){
        Policy{
            if(marginBps<100||marginBps>10000||feeBps<0||feeBps>100||flatFeePaise<0||flatFeePaise>100000)
                throw new IllegalArgumentException("Invalid local simulation policy.");
        }
        String version(){return "SIM_POLICY_V1:"+marginBps+":"+feeBps+":"+flatFeePaise;}
        static Policy parse(String version){
            if(version==null||!version.matches("SIM_POLICY_V1:[0-9]{1,5}:[0-9]{1,3}:[0-9]{1,6}"))
                throw new IllegalArgumentException("Unknown simulation policy.");
            var v=version.split(":");return new Policy(Integer.parseInt(v[1]),Integer.parseInt(v[2]),Integer.parseInt(v[3]));
        }
    }
    record Cost(BigDecimal notional,BigDecimal margin,BigDecimal fee,BigDecimal total){}
    static BigDecimal price(BigDecimal value){
        if(value==null||value.signum()<=0||value.compareTo(new BigDecimal("10000000"))>0)
            throw new IllegalArgumentException("Invalid simulation price.");
        return value.setScale(2,RoundingMode.UNNECESSARY);
    }
    static int units(int lots,int lotSize){
        if(lots<1||lotSize<1||((long)lots)*lotSize>1000000)throw new IllegalArgumentException("Invalid lot quantity.");
        return lots*lotSize;
    }
    static Cost cost(Policy policy,BigDecimal price,int units){
        if(units<1||units>1000000)throw new IllegalArgumentException("Invalid units.");
        var notional=price(price).multiply(BigDecimal.valueOf(units));
        var margin=notional.multiply(BigDecimal.valueOf(policy.marginBps())).movePointLeft(4).setScale(2,RoundingMode.CEILING);
        var fee=notional.multiply(BigDecimal.valueOf(policy.feeBps())).movePointLeft(4)
            .add(BigDecimal.valueOf(policy.flatFeePaise(),2)).setScale(2,RoundingMode.HALF_UP);
        return new Cost(notional,margin,fee,margin.add(fee));
    }
    static Instant open(LocalDate date){return date.atTime(9,15).atZone(INDIA).toInstant();}
    // Intentionally conservative simulation trading window, not the full exchange session.
    static Instant tradeEnd(LocalDate date){return date.atTime(15,30).atZone(INDIA).toInstant();}
    static Instant markAfter(LocalDate date){return date.atTime(15,45).atZone(INDIA).toInstant();}
    static boolean fresh(Instant trade,Instant received,Instant now){
        if(trade==null||received==null||now==null||received.isBefore(trade)||now.isBefore(received)
            ||trade.isBefore(now.minusSeconds(60))||received.isBefore(now.minusSeconds(30)))return false;
        var date=now.atZone(INDIA).toLocalDate();
        return !now.isBefore(open(date))&&now.isBefore(tradeEnd(date))&&!trade.isBefore(open(date));
    }
}
