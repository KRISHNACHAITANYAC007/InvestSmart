package com.example.investsmart.trading;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Pure transition plan, not a database lock or notification dispatcher. */
public final class PriceAlertTransition {
    public enum State { ACTIVE, TRIGGERED, CANCELLED, EXPIRED }
    public record Snapshot(PriceAlertPolicy.Definition definition,long revision,State state,Instant lastAccepted){
        public Snapshot {
            Objects.requireNonNull(definition);Objects.requireNonNull(state);
            if(revision<0||revision==Long.MAX_VALUE||lastAccepted!=null&&(lastAccepted.isBefore(definition.createdAt())||!lastAccepted.isBefore(definition.expiresAt()))||state==State.TRIGGERED&&lastAccepted==null)throw new IllegalArgumentException("Invalid alert snapshot.");
        }
    }
    /** Persist next state and optional history in the same transaction, conditional on owner/id/revision/ACTIVE. */
    public record Plan(long ownerId,UUID alertId,long expectedRevision,Snapshot next,boolean insertTriggerHistory) {}
    private PriceAlertTransition(){}
    public static Optional<Plan> evaluate(Snapshot current,long ownerId,PriceAlertPolicy.Observation quote,Instant now){
        Objects.requireNonNull(current);Objects.requireNonNull(now);
        if(!eligible(current,ownerId)||now.isBefore(current.definition().createdAt()))return Optional.empty();
        if(!now.isBefore(current.definition().expiresAt()))return plan(current,State.EXPIRED,current.lastAccepted(),false);
        var decision=PriceAlertPolicy.evaluate(current.definition(),true,current.lastAccepted(),quote,now);
        return switch(decision){
            case NO_MATCH -> plan(current,State.ACTIVE,quote.observedAt(),false);
            case TRIGGER_CANDIDATE -> plan(current,State.TRIGGERED,quote.observedAt(),true);
            default -> Optional.empty();
        };
    }
    public static Optional<Plan> cancel(Snapshot current,long ownerId,Instant now){
        Objects.requireNonNull(current);Objects.requireNonNull(now);
        if(!eligible(current,ownerId)||now.isBefore(current.definition().createdAt()))return Optional.empty();
        return plan(current,now.isBefore(current.definition().expiresAt())?State.CANCELLED:State.EXPIRED,current.lastAccepted(),false);
    }
    private static boolean eligible(Snapshot current,long ownerId){return ownerId>0&&ownerId==current.definition().ownerId()&&current.state()==State.ACTIVE&&current.revision()<Long.MAX_VALUE-1;}
    private static Optional<Plan> plan(Snapshot current,State state,Instant accepted,boolean history){
        var d=current.definition();return Optional.of(new Plan(d.ownerId(),d.id(),current.revision(),new Snapshot(d,current.revision()+1,state,accepted),history));
    }
}
