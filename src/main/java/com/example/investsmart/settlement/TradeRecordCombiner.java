package com.example.investsmart.settlement;

import com.example.investsmart.dto.*;
import java.util.*;
import org.springframework.stereotype.Component;
import static com.example.investsmart.dto.CombinedTradeEvidence.*;

/** Pure evidence grouping. Caller must retrieve/authorize records and proofs in one snapshot. */
@Component
public class TradeRecordCombiner {
    /** Supplied assignment proof; the caller must independently verify ownership and all durable evidence. */
    public record AssignmentLink(String positionId,Long equityOrderId,boolean verified) {}
    private record Proof(Key primary,Key legacy,boolean matched,boolean ignored) {}
    public CombinedTradeEvidence combine(List<Key> records,List<EquityLegacyEvidence> equities,
                                          List<OptionLegacyEvidence> options,boolean truncated) {
        return combine(records,equities,options,List.of(),truncated);
    }
    public CombinedTradeEvidence combine(List<Key> records,List<EquityLegacyEvidence> equities,
                                          List<OptionLegacyEvidence> options,List<AssignmentLink> assignments,boolean truncated) {
        if(records==null||equities==null||options==null||assignments==null||truncated||records.size()>1000
                ||(long)equities.size()+options.size()+assignments.size()>1000)return unavailable("INPUT_UNAVAILABLE_OR_LIMITED");
        var present=new LinkedHashSet<Key>();
        for(var key:records)if(!valid(key)||!present.add(key))return unavailable("INVALID_OR_DUPLICATE_RECORD_IDENTITY");
        var proofs=new ArrayList<Proof>();
        for(var link:equities){
            if(link==null){proofs.add(new Proof(null,null,false,false));continue;}
            proofs.add(new Proof(new Key(Source.PAPER_FILL,link.fillId()),link.duplicateOrderId()==null||link.duplicateOrderId()<1?null:
                    new Key(Source.EQUITY_ORDER,link.duplicateOrderId().toString()),
                    link.verification()==EquityLegacyEvidence.Verification.MATCHED_DUPLICATE,
                    link.verification()==EquityLegacyEvidence.Verification.NOT_EVALUATED));
        }
        for(var link:options){
            if(link==null){proofs.add(new Proof(null,null,false,false));continue;}
            proofs.add(new Proof(new Key(Source.PAPER_FILL,link.fillId()),link.duplicateOptionOrderId()==null?null:
                    new Key(Source.OPTION_ORDER,link.duplicateOptionOrderId()),
                    link.verification()==OptionLegacyEvidence.Verification.MATCHED_DUPLICATE,
                    link.verification()==OptionLegacyEvidence.Verification.NOT_EVALUATED));
        }
        for(var link:assignments){
            if(link==null){proofs.add(new Proof(null,null,false,false));continue;}
            proofs.add(new Proof(new Key(Source.SECURED_OPTION_ASSIGNMENT,link.positionId()),
                link.equityOrderId()==null||link.equityOrderId()<1?null:new Key(Source.EQUITY_ORDER,link.equityOrderId().toString()),
                link.verified(),false));
        }
        var issues=new LinkedHashSet<String>();var blocked=new HashSet<Key>();
        var candidates=new ArrayList<Proof>();var primaryCounts=new HashMap<Key,Integer>();var legacyCounts=new HashMap<Key,Integer>();
        for(var proof:proofs){
            if(proof.ignored())continue;
            var primary=proof.primary();
            // Even an unverified competing claim with a known legacy identity blocks hiding it.
            if(valid(primary))primaryCounts.merge(primary,1,Integer::sum);
            if(valid(proof.legacy()))legacyCounts.merge(proof.legacy(),1,Integer::sum);
            if(!proof.matched()||!valid(primary)||!valid(proof.legacy())){
                issues.add("UNVERIFIED_OR_INVALID_LINK");blocked.add(primary);continue;
            }
            if(!present.contains(primary)||!present.contains(proof.legacy())){
                issues.add("LINKED_RECORD_NOT_IN_INPUT");blocked.add(primary);continue;
            }
            candidates.add(proof);
        }
        for(var key:present)if(key.source()==Source.SECURED_OPTION_ASSIGNMENT&&!primaryCounts.containsKey(key))
            issues.add("ASSIGNMENT_PROOF_MISSING");
        var merged=new HashMap<Key,Key>();var hidden=new HashSet<Key>();
        for(var proof:candidates){
            var primary=proof.primary();
            if(blocked.contains(primary)||primaryCounts.get(primary)!=1||legacyCounts.get(proof.legacy())!=1){
                issues.add("AMBIGUOUS_LINKS_RETAINED");continue;
            }
            merged.put(primary,proof.legacy());hidden.add(proof.legacy());
        }
        var groups=new ArrayList<Group>();
        for(var key:records){
            if(hidden.contains(key))continue;
            var legacy=merged.get(key);groups.add(new Group(key,legacy==null?List.of(key):List.of(key,legacy)));
        }
        var limitations=new ArrayList<String>();
        limitations.add("Only supplied records/proofs are grouped; ownership, snapshot consistency and complete history are not established here.");
        limitations.addAll(issues);
        return new CombinedTradeEvidence(issues.isEmpty()?Status.COMBINED_SUPPLIED_RECORDS:Status.INCOMPLETE,groups,limitations);
    }
    private static boolean valid(Key key){return key!=null&&key.source()!=null&&key.id()!=null&&!key.id().isBlank()&&key.id().length()<=140;}
    private static CombinedTradeEvidence unavailable(String reason){return new CombinedTradeEvidence(Status.INCOMPLETE,List.of(),List.of(reason));}
}
