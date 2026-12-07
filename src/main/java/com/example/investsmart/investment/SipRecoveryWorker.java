package com.example.investsmart.investment;

import java.time.LocalDate;
import java.util.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

/** Internal bounded recovery only. No scheduler, provider calls or bean registration. */
public final class SipRecoveryWorker {
    private final SipSchedules schedules;
    public SipRecoveryWorker(SipSchedules schedules){this.schedules=Objects.requireNonNull(schedules);}
    public record Outcome(UUID scheduleId,LocalDate due,String status,Integer failure){}
    public record Batch(List<Outcome> outcomes,UUID nextCursor){public Batch{outcomes=List.copyOf(outcomes);}}
    /** Call outside transactions; each occurrence obtains its own shared account lock.
     * Continue from returned cursor, or start a new pass at null after the last page.
     * Missing evidence/insufficient cash remain retryable; no synthetic catch-up dates.
     * Unexpected database failures abort the page and can safely replay from its input cursor.
     */
    public Batch recover(String email,UUID after,int limit){
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("SIP recovery requires independent transactions.");
        var page=schedules.duePage(email,after,limit);var outcomes=new ArrayList<Outcome>();
        for(var candidate:page.candidates()){
            try{
                if(!candidate.prepared())schedules.prepare(email,candidate.id(),candidate.revision(),candidate.due());
                var posted=schedules.execute(email,candidate.id(),candidate.due());
                outcomes.add(new Outcome(candidate.id(),candidate.due(),posted.status(),posted.lastFailure()));
            }catch(ResponseStatusException rejected){
                int code=rejected.getStatusCode().value();
                if(!Set.of(400,404,409,503).contains(code))throw rejected;
                outcomes.add(new Outcome(candidate.id(),candidate.due(),"RETRY_OR_REVIEW",code));
            }
        }
        return new Batch(outcomes,page.nextCursor());
    }
}
