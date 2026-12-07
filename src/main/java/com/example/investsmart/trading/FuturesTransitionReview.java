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
    /**
     * Persist the exact adjudicated proposal alongside its resulting lifecycle event, in the
     * caller's existing financial transaction. One decision per position and reviewed session.
     * The length-prefixed v1 payload is unambiguous, preserves original decimal scales and
     * nanosecond timestamps, and does not depend on Java record toString formatting.
     * The digest is a consistency aid, not a signature or proof of source authority.
     */
    static void persist(org.springframework.jdbc.core.JdbcTemplate db,Decision decision,Instant appliedAt){
        Proposal p=decision.proposal();
        String payload=payload(decision);
        Instant published=p.action()==Action.MARK?p.mark().publishedAt():p.closure().publishedAt();
        db.update("""
            INSERT INTO paper_futures_decisions(position_id,user_id,session_date,selected_action,review_version,
            reviewed_at,published_at,applied_at,evidence_payload,evidence_sha256) VALUES(?,?,?,?,?,?,?,?,?,?)
            """,p.positionId(),p.owner(),p.date(),decision.selected().name(),decision.reviewVersion(),
            stamp(decision.reviewedAt()),stamp(published),stamp(appliedAt),payload,digest(payload));
    }
    private static java.sql.Timestamp stamp(Instant instant){
        return java.sql.Timestamp.from(instant.truncatedTo(java.time.temporal.ChronoUnit.MICROS));
    }
    static String payload(Decision decision){
        Proposal p=decision.proposal();
        StringBuilder result=new StringBuilder();
        append(result,"futures-decision-v1",p.owner(),p.positionId(),p.date(),p.action(),decision.selected(),
            decision.reviewVersion(),decision.reviewedAt());
        if(p.action()==Action.MARK){
            var e=p.mark();
            append(result,e.contractKey(),e.contractVersion(),e.date(),e.price(),e.finalSettlement(),
                e.cashSettlementPosted(),e.requiredMargin(),e.fee(),e.calendarVersion(),e.markVersion(),
                e.marginVersion(),e.sessionClose(),e.publishedAt());
        }else{
            var e=p.closure();
            append(result,e.positionId(),e.contractKey(),e.contractVersion(),e.closingSide(),e.units(),
                e.date(),e.price(),e.fee(),e.calendarVersion(),e.executionVersion(),e.cashSettlementPosted(),
                e.sessionOpen(),e.sessionClose(),e.executedAt(),e.publishedAt());
        }
        return result.toString();
    }
    private static void append(StringBuilder result,Object... values){
        for(Object value:values){
            String field=value.toString();
            result.append(field.length()).append(':').append(field);
        }
    }
    static String digest(String payload){
        try{
            return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    private static ResponseStatusException unavailable(){
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Reviewed futures transition decision unavailable or inconsistent.");
    }
}
