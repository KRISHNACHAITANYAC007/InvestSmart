package com.example.investsmart.investment;

import java.util.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

/** Internal bounded recovery adapter only; deliberately unregistered and unscheduled. */
public final class ListedRecoveryWorker {
    private final ListedExecutions executions;
    public ListedRecoveryWorker(ListedExecutions executions){this.executions=Objects.requireNonNull(executions);}
    public record Outcome(String id,String status,Integer failure){}
    public record Batch(List<Outcome> outcomes,String nextCursor){
        public Batch{outcomes=List.copyOf(outcomes);}
    }
    /** Each candidate obtains its own transaction and shared user lock through the service proxy. */
    public Batch recover(String after,int limit){
        if(TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("Listed recovery requires independent transactions.");
        var page=executions.recoveryPage(after,limit);
        var outcomes=new ArrayList<Outcome>();
        for(var candidate:page.candidates()){
            try{outcomes.add(new Outcome(candidate.id(),executions.recover(candidate),null));}
            catch(ResponseStatusException e){
                int code=e.getStatusCode().value();
                if(!Set.of(400,401,403,404,409,503).contains(code))throw e;
                outcomes.add(new Outcome(candidate.id(),"RETRY_OR_REVIEW",code));
            }
        }
        return new Batch(outcomes,page.nextCursor());
    }
}
