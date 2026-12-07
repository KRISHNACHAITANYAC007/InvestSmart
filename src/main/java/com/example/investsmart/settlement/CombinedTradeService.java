package com.example.investsmart.settlement;

import com.example.investsmart.dto.*;
import com.example.investsmart.exception.ResourceNotFoundException;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.trading.SecuredOptionStatus;
import com.example.investsmart.trading.SecuredOptionEarlyClosure.Kind;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.example.investsmart.dto.CombinedTradeEvidence.*;

/** Internal identity evidence only: includes unexecuted legacy orders, not financial totals. */
@Service
public class CombinedTradeService {
    private final UserRepository users;
    private final CombinedTradeRepository records;
    private final TradeRecordCombiner combiner;
    private final SecuredOptionStatus assignmentStatus;
    public CombinedTradeService(UserRepository users,CombinedTradeRepository records,TradeRecordCombiner combiner,JdbcTemplate db) {
        this.users=users;this.records=records;this.combiner=combiner;
        // Deliberately share the enclosing repeatable-read transaction; no nested proxy or new snapshot.
        this.assignmentStatus=new SecuredOptionStatus(users,db);
    }
    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ,propagation=Propagation.REQUIRES_NEW)
    public CombinedTradeEvidence read(String authenticatedEmail) {
        if(authenticatedEmail==null||authenticatedEmail.isBlank())throw missing();
        var user=users.findByEmailIgnoreCase(authenticatedEmail).orElseThrow(CombinedTradeService::missing);user.requireActive();
        var fills=records.fills(user.getId());
        var equities=records.equities(user.getId());
        var options=records.options(user.getId());
        var assignments=records.assignments(user.getId());
        if(assignments.size()>100)return new CombinedTradeEvidence(Status.INCOMPLETE,List.of(),List.of("ASSIGNMENT_EVIDENCE_LIMIT_EXCEEDED"));
        if((long)fills.size()+equities.size()+options.size()+assignments.size()>1000)
            return new CombinedTradeEvidence(Status.INCOMPLETE,List.of(),List.of("OWNED_RECORD_LIMIT_EXCEEDED"));
        var keys=new ArrayList<Key>();var equityById=new HashMap<Long,EquityLegacyRepository.Legacy>();
        var optionById=new HashMap<String,OptionLegacyRepository.Legacy>();
        var equityLinks=new HashSet<String>();var optionLinks=new HashSet<String>();
        for(var fill:fills) {
            keys.add(new Key(Source.PAPER_FILL,fill.id()));
            if(fill.ticketOwned()&&"CASH".equals(fill.equity().product())&&fill.equity().legacyId()!=null)
                (fill.equity().stock()==null?optionLinks:equityLinks).add(fill.equity().legacyId());
        }
        var assignmentOrders=new HashMap<Long,CombinedTradeRepository.Equity>();
        for(var order:equities){
            keys.add(new Key(Source.EQUITY_ORDER,Long.toString(order.id())));
            if(order.assignmentRelated()){
                assignmentOrders.put(order.id(),order);
                equityLinks.add(Long.toString(order.id()));
            }else equityById.put(order.id(),order.value());
        }
        for(var order:options){keys.add(new Key(Source.OPTION_ORDER,order.id()));optionById.put(order.id(),order.value());}
        for(var assignment:assignments){
            keys.add(new Key(Source.SECURED_OPTION_ASSIGNMENT,assignment.positionId()));
            equityLinks.add(Long.toString(assignment.equityOrderId()));
        }
        var equityRefs=records.references(equityLinks,true);var optionRefs=records.references(optionLinks,false);
        var equityProofs=new ArrayList<EquityLegacyEvidence>();var optionProofs=new ArrayList<OptionLegacyEvidence>();
        for(var fill:fills) {
            if(!fill.ticketOwned()) {
                equityProofs.add(new EquityLegacyEvidence(fill.id(),EquityLegacyEvidence.Verification.INCOMPLETE,"OWNED_TICKET_MISSING",null));
            } else if(fill.equity().stock()!=null) {
                equityProofs.add(EquityLegacyMatcher.match(fill.id(),fill.equity(),equityById::get,id->equityRefs.getOrDefault(id,List.of())));
            } else {
                optionProofs.add(OptionLegacyMatcher.match(fill.id(),fill.option(),optionById::get,id->optionRefs.getOrDefault(id,List.of())));
            }
        }
        var assignmentProofs=new ArrayList<TradeRecordCombiner.AssignmentLink>();
        var linkedOrders=new HashSet<Long>();
        for(var assignment:assignments){
            long orderId=assignment.equityOrderId();
            var order=assignmentOrders.get(orderId);
            boolean verified=false;
            if(order!=null&&"OPTION_ASSIGNMENT".equals(order.source())&&order.assignmentReferences()==1
                    &&equityRefs.getOrDefault(Long.toString(orderId),List.of()).isEmpty()){
                try{
                    var view=assignmentStatus.inspect(user.getEmail(),Kind.valueOf(assignment.kind()),assignment.positionId());
                    verified=view.state()==SecuredOptionStatus.State.ASSIGNED&&Objects.equals(view.equityOrderId(),orderId);
                }catch(ResponseStatusException invalid){
                    if(invalid.getStatusCode().value()!=404&&invalid.getStatusCode().value()!=503)throw invalid;
                }catch(IllegalArgumentException invalidKind){ /* Unknown durable kind: retain incomplete evidence. */ }
            }
            if(verified)linkedOrders.add(orderId);
            assignmentProofs.add(new TradeRecordCombiner.AssignmentLink(assignment.positionId(),orderId,verified));
        }
        var grouped=combiner.combine(keys,equityProofs,optionProofs,assignmentProofs,false);
        var limitations=new ArrayList<>(grouped.limitations());
        boolean orphanOrConflict=!linkedOrders.containsAll(assignmentOrders.keySet());
        if(orphanOrConflict)limitations.add("UNVERIFIED_ASSIGNMENT_ORDER_RETAINED");
        limitations.add("Owned identities read in one snapshot; legacy orders may be unexecuted. No period, amounts or complete financial-history claim.");
        return new CombinedTradeEvidence(orphanOrConflict?Status.INCOMPLETE:grouped.status(),grouped.groups(),limitations);
    }
    private static ResourceNotFoundException missing(){return new ResourceNotFoundException("Trade evidence not found");}
}
