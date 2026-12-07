package com.example.investsmart.trading;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Offline one-shot level alert decision. Never sends notifications or changes orders/accounts. */
public final class PriceAlertPolicy {
    public enum Condition { AT_OR_ABOVE, AT_OR_BELOW }
    public enum Decision { INACTIVE, WAIT_FOR_FRESH_QUOTE, NO_MATCH, TRIGGER_CANDIDATE }
    public record Definition(UUID id,long ownerId,String instrumentKey,Condition condition,BigDecimal threshold,Instant createdAt,Instant expiresAt){
        public Definition {
            if(id==null||ownerId<1||instrumentKey==null||!instrumentKey.matches("(NSE|BSE)_EQ\\|[A-Z0-9]{1,100}")||condition==null||!price(threshold)||createdAt==null||expiresAt==null||!createdAt.isBefore(expiresAt))throw new IllegalArgumentException("Invalid price alert definition.");
            threshold=threshold.setScale(2);
        }
    }
    /** Quote evidence is server supplied, not a client price. A durable claim is still required. */
    public record Observation(String instrumentKey,BigDecimal price,Instant observedAt) {}
    private PriceAlertPolicy(){}
    public static Decision evaluate(Definition alert,boolean active,Instant lastAccepted,Observation quote,Instant now){
        if(alert==null||now==null)throw new IllegalArgumentException("Alert and evaluation time required.");
        if(!active||!now.isBefore(alert.expiresAt()))return Decision.INACTIVE;
        if(now.isBefore(alert.createdAt())||quote==null||!alert.instrumentKey().equals(quote.instrumentKey())||!price(quote.price())||quote.observedAt()==null||quote.observedAt().isBefore(alert.createdAt())||quote.observedAt().isBefore(now.minusSeconds(60))||quote.observedAt().isAfter(now)||lastAccepted!=null&&!quote.observedAt().isAfter(lastAccepted))return Decision.WAIT_FOR_FRESH_QUOTE;
        int compare=quote.price().compareTo(alert.threshold());
        return (alert.condition()==Condition.AT_OR_ABOVE?compare>=0:compare<=0)?Decision.TRIGGER_CANDIDATE:Decision.NO_MATCH;
    }
    private static boolean price(BigDecimal value){return value!=null&&value.signum()>0&&value.scale()>=0&&value.scale()<=2&&value.precision()<=19&&value.compareTo(new BigDecimal("10000000"))<=0;}
}
