package com.example.investsmart.market;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/** Exact provider-identified last trade, never a display quote or receipt-time surrogate. */
public record EquityLastTrade(String exchange,String instrumentKey,BigDecimal price,Instant observedAt){
    public EquityLastTrade{
        if(!validListing(exchange,instrumentKey)||price==null||price.signum()<=0||
            price.compareTo(new BigDecimal("10000000"))>0||price.stripTrailingZeros().scale()>2||
            observedAt==null||!observedAt.isAfter(Instant.EPOCH))throw new IllegalArgumentException("Invalid equity last-trade evidence.");
        price=price.setScale(2,RoundingMode.UNNECESSARY);
    }
    public static boolean validListing(String exchange,String key){
        return ("NSE".equals(exchange)||"BSE".equals(exchange))&&key!=null&&key.matches(exchange+"_EQ\\|[A-Z0-9]{1,100}");
    }
}
