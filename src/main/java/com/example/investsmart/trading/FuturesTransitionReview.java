package com.example.investsmart.trading;

import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Internal fail-closed boundary, deliberately not registered or scheduled.
 * An authorized local authority must independently adjudicate competing events for the same
 * owner, position and reviewed session, bind the full proposed evidence and return a stable
 * decision. Do not implement the source by echoing the requested action in production.
 * The source must use an immutable reviewed decision for the duration of a financial transaction;
 * no network I/O, guessed event precedence or liquidation policy is permitted.
 */
public final class FuturesTransitionReview {
    private FuturesTransitionReview(){}
    public enum Action {MARK,CLOSE}
    public record Proposal(long owner,String positionId,LocalDate date,Action action,
            FuturesMarking.Evidence mark,FuturesEarlyClosure.Evidence closure){
        public static Proposal mark(long owner,String id,FuturesMarking.Evidence e){
            return new Proposal(owner,id,e.date(),Action.MARK,e,null);
        }
        public static Proposal close(long owner,String id,FuturesEarlyClosure.Evidence e){
            return new Proposal(owner,id,e.date(),Action.CLOSE,null,e);
        }
    }
    public record Decision(Proposal proposal,Action selected,String reviewVersion,Instant reviewedAt){}
    @FunctionalInterface public interface Source {Optional<Decision> current(Proposal proposal,Instant now);}
    static Decision require(Source source,Proposal proposal,Instant now){
        var decision=source.current(proposal,now).orElseThrow(FuturesTransitionReview::unavailable);
        Instant published=proposal.action()==Action.MARK?proposal.mark().publishedAt():proposal.closure().publishedAt();
        if(!proposal.equals(decision.proposal())||decision.selected()!=proposal.action()||
            decision.reviewVersion()==null||!decision.reviewVersion().matches("[A-Za-z0-9_.:-]{1,120}")||
            decision.reviewedAt()==null||decision.reviewedAt().isBefore(published)||decision.reviewedAt().isAfter(now))
            throw unavailable();
        return decision;
    }
    static void recheck(Source source,Proposal proposal,Decision prior,Instant now){
        if(!prior.equals(require(source,proposal,now)))throw unavailable();
    }
    private static ResponseStatusException unavailable(){
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed futures transition decision unavailable or inconsistent.");
    }
}
