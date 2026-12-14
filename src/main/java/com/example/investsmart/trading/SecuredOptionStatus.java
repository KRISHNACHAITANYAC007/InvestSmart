package com.example.investsmart.trading;

import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.settlement.SettlementFunds;
import com.example.investsmart.trading.SecuredOptionEarlyClosure.Kind;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Objects;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Internal, owner-scoped projection of durable opening and terminal records.
 * A passed expiry date does not establish an outcome. No live source or money mutation.
 * Assignment premium is not total economic P&L.
 */
public class SecuredOptionStatus {
    private static final BigDecimal ZERO=new BigDecimal("0.00");
    private final UserRepository users;
    private final JdbcTemplate db;
    public SecuredOptionStatus(UserRepository users,JdbcTemplate db){this.users=users;this.db=db;}
    public enum State { OPEN, BOUGHT_BACK, EXPIRED_UNASSIGNED, ASSIGNED }
    public record View(String positionId,Kind kind,State state,String contractKey,String deliverableKey,int units,
        LocalDate expiry,BigDecimal strike,BigDecimal grossPremium,BigDecimal openingFee,
        BigDecimal originalCashCollateral,BigDecimal outstandingCashCollateral,int outstandingShareCollateral,
        LocalDate terminalDate,BigDecimal terminalFee,BigDecimal buybackCost,
        BigDecimal collateralSpent,BigDecimal collateralReleased,BigDecimal additionalPaid,
        BigDecimal assignmentNotional,BigDecimal assignmentCashReceived,int sharesReleased,int sharesDelivered,int sharesReceived,
        BigDecimal netOptionPnl,BigDecimal assignmentNetPremium,Long equityOrderId){}
    private static ResponseStatusException missing(){return new ResponseStatusException(HttpStatus.NOT_FOUND,"Position unavailable.");}
    private static ResponseStatusException inconsistent(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Position evidence does not reconcile.");}
    private static boolean equal(BigDecimal a,BigDecimal b){return a!=null&&b!=null&&a.compareTo(b)==0;}
    // Expressions are assembled exclusively from closed source constants, never caller input.
    // Zero amounts produce no journal row in SettlementAccounting; require absence as well as presence.
    private static String journal(String key,String action,String amount,String referenceKind,String reference){
        String refs=referenceKind==null?"j.reference_kind IS NULL AND j.reference_id IS NULL":
            "j.reference_kind='"+referenceKind+"' AND j.reference_id="+reference;
        return """
            (SELECT COUNT(*) FROM settlement_journal j WHERE j.user_id=o.user_id AND j.event_key=%s)
              = CASE WHEN COALESCE(%s,0)>0 THEN 1 ELSE 0 END
            AND (SELECT COUNT(*) FROM settlement_journal j WHERE j.user_id=o.user_id AND j.event_key=%s
              AND j.action='%s' AND j.amount=%s AND %s)
              = CASE WHEN COALESCE(%s,0)>0 THEN 1 ELSE 0 END
            """.formatted(key,amount,key,action,amount,refs,amount);
    }
    private static String key(String prefix,String suffix){
        return "CONCAT('"+prefix+"',o.id,'"+suffix+"')";
    }
    private static void payment(List<String> checks,String prefix,String amount){
        String reference=key(prefix,"");
        checks.add(journal(key("RESERVE:PAYMENT:"+prefix,""),"RESERVE",amount,"PAYMENT",reference));
        checks.add(journal(key("SPEND:PAYMENT:"+prefix,":FULL"),"SPEND",amount,"PAYMENT",reference));
    }
    private static String cashJournal(Kind kind){
        String k=kind.name();
        var checks=new ArrayList<String>();
        checks.add(journal(key("RESERVE:"+k+":",""),"RESERVE","o.collateral_cash",k,"o.id"));
        payment(checks,k+"_OPEN:","o.opening_fee");
        checks.add(journal(key("PENDING:"+k+"_PREMIUM:",""),"PENDING_CREDIT","o.premium_price*o.units",null,null));
        // Original restricted premium obligation remains evidence even after normal settlement.
        checks.add("""
            (SELECT COUNT(*) FROM settlement_obligations p WHERE p.user_id=o.user_id
              AND p.source_key=%s AND p.obligation_kind='CASH_CREDIT' AND p.credit_policy='RESTRICTED'
              AND p.amount=o.premium_price*o.units AND p.trade_date=o.opened_date
              AND p.exchange_code=SUBSTRING(o.contract_key,1,3) AND p.segment_code='FNO')=1
            """.formatted(key(k+"_PREMIUM:","")));
        String[][] terminals={{"c","CLOSE:BUYBACK","CLOSE:FINAL","SECURED_CLOSE:"},
            {"e","EXPIRY:FEE","EXPIRY:FINAL","SECURED_EXPIRY:"},
            {"a","ASSIGNMENT:PAY","ASSIGNMENT:FINAL","SECURED_ASSIGN:"}};
        for(var t:terminals){
            checks.add(journal(key("SPEND:"+k+":",":"+t[1]),"SPEND",t[0]+".cash_spent",k,"o.id"));
            checks.add(journal(key("RELEASE:"+k+":",":"+t[2]),"RELEASE",t[0]+".cash_released",k,"o.id"));
            payment(checks,t[3],t[0]+".additional_paid");
        }
        checks.add(journal(key("CREDIT:SECURED_ASSIGN_RECEIPT:",""),"SETTLED_CREDIT","a.cash_received",null,null));
        return "CASE WHEN ("+String.join(" AND ",checks)+") THEN 1 ELSE 0 END";
    }
    private record AllocationEvent(String key,String action,String amount){}
    // All secured-option reservations and fee payments use settled-only funding.
    // Validate both the exact allocation and all attached events, not just aggregate cash.
    private static String allocation(String kind,String reference,String original,String remaining,List<AllocationEvent> events){
        String scope="f.user_id=o.user_id AND f.reference_kind='"+kind+"' AND f.reference_id="+reference;
        String expected="CASE WHEN COALESCE("+original+",0)>0 THEN 1 ELSE 0 END";
        var checks=new ArrayList<String>();
        checks.add("(SELECT COUNT(*) FROM settlement_allocations f WHERE "+scope+")="+expected);
        checks.add("(SELECT COUNT(*) FROM settlement_allocations f WHERE "+scope+
            " AND f.source_key='SETTLED' AND f.amount="+original+" AND f.remaining_amount="+remaining+
            " AND f.status=CASE WHEN "+remaining+">0 THEN 'RESERVED' ELSE 'CLOSED' END)="+expected);
        var expectedEvents=new ArrayList<String>();
        for(var event:events){
            String present="CASE WHEN COALESCE("+event.amount()+",0)>0 THEN 1 ELSE 0 END";
            expectedEvents.add(present);
            checks.add("(SELECT COUNT(*) FROM settlement_allocation_events v WHERE v.user_id=o.user_id AND v.event_key="+event.key()+")="+present);
            checks.add("(SELECT COUNT(*) FROM settlement_allocation_events v JOIN settlement_allocations f ON f.id=v.allocation_id AND f.user_id=v.user_id WHERE "+
                scope+" AND v.event_key="+event.key()+" AND v.action='"+event.action()+"' AND v.amount="+event.amount()+")="+present);
        }
        checks.add("(SELECT COUNT(*) FROM settlement_allocation_events v JOIN settlement_allocations f ON f.id=v.allocation_id WHERE "+
            scope+")=("+String.join("+",expectedEvents)+")");
        return "("+String.join(" AND ",checks)+")";
    }
    private static String paymentAllocation(String prefix,String amount){
        return allocation("PAYMENT",key(prefix,""),amount,"0",List.of(
            new AllocationEvent(key("RESERVE:PAYMENT:"+prefix,""),"RESERVE",amount),
            new AllocationEvent(key("SPEND:PAYMENT:"+prefix,":FULL"),"SPEND",amount)));
    }
    private static String cashAllocations(Kind kind){
        String k=kind.name();
        var checks=new ArrayList<String>();
        var events=new ArrayList<AllocationEvent>();
        events.add(new AllocationEvent(key("RESERVE:"+k+":",""),"RESERVE","o.collateral_cash"));
        checks.add(paymentAllocation(k+"_OPEN:","o.opening_fee"));
        String[][] terminals={{"c","CLOSE:BUYBACK","CLOSE:FINAL","SECURED_CLOSE:"},
            {"e","EXPIRY:FEE","EXPIRY:FINAL","SECURED_EXPIRY:"},
            {"a","ASSIGNMENT:PAY","ASSIGNMENT:FINAL","SECURED_ASSIGN:"}};
        for(var t:terminals){
            events.add(new AllocationEvent(key("SPEND:"+k+":",":"+t[1]),"SPEND",t[0]+".cash_spent"));
            events.add(new AllocationEvent(key("RELEASE:"+k+":",":"+t[2]),"RELEASE",t[0]+".cash_released"));
            checks.add(paymentAllocation(t[3],t[0]+".additional_paid"));
        }
        checks.add(allocation(k,"o.id","o.collateral_cash",
            "CASE WHEN c.position_id IS NULL AND e.position_id IS NULL AND a.position_id IS NULL THEN o.collateral_cash ELSE 0 END",events));
        return "CASE WHEN ("+String.join(" AND ",checks)+") THEN 1 ELSE 0 END";
    }
    private static String assignmentLots(Kind kind){
        boolean call=kind==Kind.COVERED_CALL;
        String dispose=key("ASSIGNED_LOTS:","");
        String delivery=key("DELIVER:SECURED_ASSIGN_DELIVERY:","");
        String source=key("SECURED_ASSIGN_DELIVERY:","");
        // Unspecified CHAR width is dialect-dependent (H2 can truncate multi-digit ids).
        // Compare the writer's entire decimal reference, not a numeric coercion of journal text.
        String stock="CONCAT('',a.stock_id)";
        // Use historical acquisition/disposal events; subsequent sales may change remaining units.
        var checks=new ArrayList<String>();
        checks.add(journal(dispose,"DISPOSE",call?"a.shares_delivered":"0","STOCK",stock));
        checks.add(journal(delivery,"DELIVER_SETTLED",call?"0":"a.notional","STOCK",stock));
        checks.add("""
            (SELECT COALESCE(SUM(v.units),0) FROM settlement_lot_events v
                WHERE v.user_id=o.user_id AND v.event_key=%s)=COALESCE(%s,0)
            """.formatted(dispose,call?"a.shares_delivered":"0"));
        checks.add("""
            NOT EXISTS (SELECT 1 FROM settlement_lot_events v
                LEFT JOIN settlement_lots l ON l.id=v.lot_id AND l.user_id=v.user_id
                WHERE v.user_id=o.user_id AND v.event_key=%s AND
                (l.id IS NULL OR a.stock_id IS NULL OR l.stock_id<>a.stock_id OR v.action<>'DISPOSE'
                 OR v.settled_at_event<>TRUE OR l.settled<>TRUE OR l.cost_amount IS NULL
                 OR v.units<=0 OR v.units>l.initial_units))
            """.formatted(dispose));
        String expected=call?"0":"CASE WHEN a.position_id IS NULL THEN 0 ELSE 1 END";
        checks.add("(SELECT COUNT(*) FROM settlement_lots l WHERE l.user_id=o.user_id AND l.source_key="+source+")="+expected);
        checks.add("(SELECT COUNT(*) FROM settlement_lot_events v WHERE v.user_id=o.user_id AND v.event_key="+delivery+")="+expected);
        checks.add("""
            (SELECT COUNT(*) FROM settlement_lot_events v JOIN settlement_lots l ON l.id=v.lot_id AND l.user_id=v.user_id
                WHERE v.user_id=o.user_id AND v.event_key=%s AND v.action='ACQUIRE' AND v.settled_at_event=TRUE
                AND l.source_key=%s AND l.stock_id=a.stock_id AND l.obligation_id IS NULL AND l.settled=TRUE
                AND l.initial_units=a.shares_received AND v.units=a.shares_received AND l.cost_amount=a.notional)=%s
            """.formatted(delivery,source,expected));
        if(call)checks.add("(a.position_id IS NULL OR a.stock_id=o.stock_id)");
        return "CASE WHEN ("+String.join(" AND ",checks)+") THEN 1 ELSE 0 END";
    }
    private static final String[][] TERMINAL_EVENTS={{"close","CLOSE:BUYBACK","CLOSE:FINAL","SECURED_CLOSE:"},
        {"expiry","EXPIRY:FEE","EXPIRY:FINAL","SECURED_EXPIRY:"},
        {"assign","ASSIGNMENT:PAY","ASSIGNMENT:FINAL","SECURED_ASSIGN:"}};
    private static String fingerprintColumn(String expression,String alias){
        return "(SELECT j.fingerprint FROM settlement_journal j WHERE j.user_id=o.user_id AND j.event_key="+expression+") AS "+alias;
    }
    private static void paymentFingerprintColumns(List<String> columns,String prefix,String alias){
        columns.add(fingerprintColumn(key("RESERVE:PAYMENT:"+prefix,""),alias+"_reserve_fp"));
        columns.add(fingerprintColumn(key("SPEND:PAYMENT:"+prefix,":FULL"),alias+"_spend_fp"));
    }
    private static String fingerprintColumns(Kind kind){
        String k=kind.name();var columns=new ArrayList<String>();
        columns.add(fingerprintColumn(key("RESERVE:"+k+":",""),"collateral_fp"));
        paymentFingerprintColumns(columns,k+"_OPEN:","opening");
        columns.add(fingerprintColumn(key("PENDING:"+k+"_PREMIUM:",""),"premium_fp"));
        for(var t:TERMINAL_EVENTS){
            columns.add(fingerprintColumn(key("SPEND:"+k+":",":"+t[1]),t[0]+"_collateral_spend_fp"));
            columns.add(fingerprintColumn(key("RELEASE:"+k+":",":"+t[2]),t[0]+"_collateral_release_fp"));
            paymentFingerprintColumns(columns,t[3],t[0]+"_payment");
        }
        columns.add(fingerprintColumn(key("CREDIT:SECURED_ASSIGN_RECEIPT:",""),"receipt_fp"));
        columns.add(fingerprintColumn(key("ASSIGNED_LOTS:",""),"disposal_fp"));
        columns.add(fingerprintColumn(key("DELIVER:SECURED_ASSIGN_DELIVERY:",""),"delivery_fp"));
        return String.join(", ",columns);
    }
    private static void fingerprint(ResultSet rs,String alias,String action,BigDecimal amount,String kind,String reference,String... extra)throws SQLException{
        String recorded=rs.getString(alias);
        if(amount==null||amount.signum()==0){if(recorded!=null)throw inconsistent();return;}
        if(amount.signum()<0||!SettlementFunds.journalFingerprint(action,amount.setScale(2),kind,reference,extra).equals(recorded))throw inconsistent();
    }
    private static void paymentFingerprints(ResultSet rs,String alias,String reference,BigDecimal amount)throws SQLException{
        fingerprint(rs,alias+"_reserve_fp","RESERVE",amount,"PAYMENT",reference,"false");
        fingerprint(rs,alias+"_spend_fp","SPEND",amount,"PAYMENT",reference);
    }
    private static void verifyFingerprints(ResultSet rs,Kind kind,State state,BigDecimal premium)throws SQLException{
        String k=kind.name(),id=rs.getString("id");
        fingerprint(rs,"collateral_fp","RESERVE",rs.getBigDecimal("collateral_cash"),k,id,"false");
        paymentFingerprints(rs,"opening",k+"_OPEN:"+id,rs.getBigDecimal("opening_fee"));
        fingerprint(rs,"premium_fp","PENDING_CREDIT",premium,null,null,k+"_PREMIUM:"+id,
            rs.getString("contract_key").substring(0,3),"FNO",rs.getDate("opened_date").toLocalDate().toString(),"RESTRICTED");
        String active=switch(state){case OPEN->"";case BOUGHT_BACK->"close";case EXPIRED_UNASSIGNED->"expiry";case ASSIGNED->"assign";};
        for(var t:TERMINAL_EVENTS){
            boolean selected=t[0].equals(active);
            fingerprint(rs,t[0]+"_collateral_spend_fp","SPEND",selected?rs.getBigDecimal("terminal_spent"):ZERO,k,id);
            fingerprint(rs,t[0]+"_collateral_release_fp","RELEASE",selected?rs.getBigDecimal("terminal_released"):ZERO,k,id);
            paymentFingerprints(rs,t[0]+"_payment",t[3]+id,selected?rs.getBigDecimal("terminal_additional"):ZERO);
        }
        fingerprint(rs,"receipt_fp","SETTLED_CREDIT",rs.getBigDecimal("assignment_received"),null,null);
        boolean assigned=state==State.ASSIGNED,call=kind==Kind.COVERED_CALL;
        String stock=assigned?Long.toString(rs.getLong("assignment_stock_id")):null;
        fingerprint(rs,"disposal_fp","DISPOSE",assigned&&call?BigDecimal.valueOf(rs.getInt("shares_delivered")):ZERO,
            "STOCK",stock,rs.getString("opening_share"));
        fingerprint(rs,"delivery_fp","DELIVER_SETTLED",assigned&&!call?rs.getBigDecimal("assignment_notional"):ZERO,
            "STOCK",stock,"SECURED_ASSIGN_DELIVERY:"+id,Integer.toString(rs.getInt("shares_received")),null,null);
    }
    @Transactional(readOnly=true)
    public View inspect(String email,Kind kind,String id){
        if(email==null||email.isBlank()||kind==null||id==null||id.isBlank())throw missing();
        var user=users.findByEmailIgnoreCase(email).orElseThrow(SecuredOptionStatus::missing);user.requireActive();
        return readOwned(db,user.getId(),kind,id);
    }
    /** Reuse the same saved-evidence reconciliation inside the caller's owner-locked
     * write transaction or a repeatable-read inspection. No source calls or mutation. */
    static void requireTerminal(JdbcTemplate db,long owner,Kind kind,String id,State state){
        try{
            if(readOwned(db,owner,kind,id).state()!=state)throw inconsistent();
        }catch(ResponseStatusException invalid){
            if(invalid.getStatusCode().value()==404)throw inconsistent();
            throw invalid;
        }
    }
    private static View readOwned(JdbcTemplate db,long owner,Kind kind,String id){
        boolean call=kind==Kind.COVERED_CALL;
        // All terminal and allocation facts are read in one statement snapshot; table names are closed constants.
        String opening=call?"paper_covered_call_openings":"paper_secured_put_openings";
        String share=call?"o.share_collateral_id":"NULL";
        String linkedShares=call?"""
            (SELECT COUNT(*) FROM paper_share_collateral s
             WHERE s.id=o.share_collateral_id AND s.user_id=o.user_id
               AND s.reference_id=o.id AND s.stock_id=o.stock_id
               AND s.units=o.units AND o.collateral_units=o.units)
            """:"0";
        var rows=db.query("""
            SELECT o.id,o.contract_key,o.deliverable_key,o.units,o.expiry_date,o.strike_price,o.premium_price,
              o.opening_fee,o.collateral_cash,o.contract_version, %s AS opening_share, %s AS linked_shares,
              c.position_id AS close_id,e.position_id AS expiry_id,a.position_id AS assign_id,
              COALESCE(c.kind,e.kind,a.kind) AS terminal_kind,
              COALESCE(c.units,e.units,a.units) AS terminal_units,
              COALESCE(c.contract_version,e.contract_version,a.contract_version) AS terminal_version,
              COALESCE(c.share_collateral_id,e.share_collateral_id,a.share_collateral_id) AS terminal_share,
              COALESCE(c.close_date,e.expiry_date,a.settlement_date) AS terminal_date,
              COALESCE(c.cash_before,e.cash_before,a.cash_before) AS terminal_cash_before,
              COALESCE(c.cash_spent,e.cash_spent,a.cash_spent) AS terminal_spent,
              COALESCE(c.cash_released,e.cash_released,a.cash_released) AS terminal_released,
              COALESCE(c.additional_paid,e.additional_paid,a.additional_paid) AS terminal_additional,
              COALESCE(c.close_fee,e.expiry_fee,a.assignment_fee) AS terminal_fee,
              c.buyback_cost,c.close_price,c.price_tick AS close_tick,o.price_tick AS opening_tick,
              COALESCE(c.net_option_pnl,e.net_option_pnl) AS net_option_pnl,
              COALESCE(c.shares_released,e.shares_released,0) AS shares_released,
              a.notional AS assignment_notional,a.cash_received AS assignment_received,a.net_premium,
              COALESCE(a.shares_delivered,0) AS shares_delivered,COALESCE(a.shares_received,0) AS shares_received,
              o.opened_date,a.stock_id AS assignment_stock_id,
              a.equity_order_id, %s AS cash_journal_matches, %s AS cash_allocations_match, %s AS assignment_lots_match,
              %s,
              (SELECT COUNT(*) FROM orders q JOIN stocks d ON d.id=q.stock_id
                WHERE q.id=a.equity_order_id AND q.user_id=o.user_id AND q.stock_id=a.stock_id
                  AND d.instrument_key=o.deliverable_key AND q.quantity=o.units
                  AND q.price=o.strike_price AND a.strike_price=o.strike_price AND q.total_amount=a.notional
                  AND q.status='COMPLETED' AND q.source='OPTION_ASSIGNMENT'
                  AND q.order_type=CASE WHEN a.kind='COVERED_CALL' THEN 'SELL' ELSE 'BUY' END) AS linked_assignment_order,
              COALESCE((SELECT SUM(f.remaining_amount) FROM settlement_allocations f WHERE f.user_id=o.user_id
                AND f.reference_kind=? AND f.reference_id=o.id),0) AS outstanding_cash
            FROM %s o
            LEFT JOIN paper_secured_option_closures c ON c.position_id=o.id AND c.user_id=o.user_id
            LEFT JOIN paper_secured_option_expiries e ON e.position_id=o.id AND e.user_id=o.user_id
            LEFT JOIN paper_secured_option_assignments a ON a.position_id=o.id AND a.user_id=o.user_id
            WHERE o.user_id=? AND o.id=?
            """.formatted(share,linkedShares,cashJournal(kind),cashAllocations(kind),assignmentLots(kind),fingerprintColumns(kind),opening),(rs,n)->map(rs,kind),kind.name(),owner,id);
        if(rows.size()!=1)throw missing();return rows.getFirst();
    }
    private static View map(ResultSet rs,Kind kind)throws SQLException{
        boolean call=kind==Kind.COVERED_CALL;
        boolean closed=rs.getString("close_id")!=null,expired=rs.getString("expiry_id")!=null,assigned=rs.getString("assign_id")!=null;
        int terminals=(closed?1:0)+(expired?1:0)+(assigned?1:0);
        if(terminals>1||rs.getInt("cash_journal_matches")!=1||rs.getInt("cash_allocations_match")!=1||rs.getInt("assignment_lots_match")!=1)throw inconsistent();
        State state=closed?State.BOUGHT_BACK:expired?State.EXPIRED_UNASSIGNED:assigned?State.ASSIGNED:State.OPEN;
        var expiry=rs.getDate("expiry_date").toLocalDate();
        var opened=rs.getDate("opened_date").toLocalDate();
        var terminalDate=rs.getDate("terminal_date");
        if(!opened.isBefore(expiry)||terminals==0&&terminalDate!=null||terminals!=0&&terminalDate==null)throw inconsistent();
        if(terminalDate!=null){
            var terminal=terminalDate.toLocalDate();
            if(closed&&(terminal.isBefore(opened)||!terminal.isBefore(expiry))||
                expired&&!terminal.equals(expiry)||assigned&&terminal.isBefore(expiry))throw inconsistent();
        }
        int units=rs.getInt("units");
        // Reservation rows persist after terminal outcomes; validate the exact original link in all states.
        if(units<=0||rs.getInt("linked_shares")!=(call?1:0))throw inconsistent();
        BigDecimal collateral=rs.getBigDecimal("collateral_cash"),outstanding=rs.getBigDecimal("outstanding_cash").setScale(2);
        BigDecimal premium=rs.getBigDecimal("premium_price").multiply(BigDecimal.valueOf(units)).setScale(2);
        BigDecimal openingFee=rs.getBigDecimal("opening_fee");
        BigDecimal fee=rs.getBigDecimal("terminal_fee"),spent=rs.getBigDecimal("terminal_spent"),released=rs.getBigDecimal("terminal_released"),
            additional=rs.getBigDecimal("terminal_additional"),buyback=rs.getBigDecimal("buyback_cost"),pnl=rs.getBigDecimal("net_option_pnl"),
            netPremium=rs.getBigDecimal("net_premium"),notional=rs.getBigDecimal("assignment_notional"),received=rs.getBigDecimal("assignment_received");
        if(terminals==0){
            if(!equal(collateral,outstanding))throw inconsistent();
        }else{
            if(!kind.name().equals(rs.getString("terminal_kind"))||units!=rs.getInt("terminal_units")||
                !Objects.equals(rs.getString("contract_version"),rs.getString("terminal_version"))||
                !Objects.equals(rs.getString("opening_share"),rs.getString("terminal_share"))||
                !equal(outstanding,ZERO)||!equal(collateral,rs.getBigDecimal("terminal_cash_before"))||
                !equal(collateral,spent.add(released)))throw inconsistent();
            BigDecimal expected=premium.subtract(openingFee).subtract(fee);
            if(assigned){
                BigDecimal strikeNotional=rs.getBigDecimal("strike_price").multiply(BigDecimal.valueOf(units));
                if(rs.getInt("linked_assignment_order")!=1||!equal(expected,netPremium)||!equal(notional,strikeNotional)||!equal(received,call?notional:ZERO)||
                    !equal(spent.add(additional),fee.add(call?ZERO:notional))||
                    rs.getInt("shares_delivered")!=(call?units:0)||rs.getInt("shares_received")!=(call?0:units))throw inconsistent();
            }else{
                BigDecimal cost=closed?buyback:ZERO;
                if(closed){
                    BigDecimal price=rs.getBigDecimal("close_price"),tick=rs.getBigDecimal("close_tick");
                    if(price==null||price.signum()<=0||price.compareTo(new BigDecimal("10000000"))>0||
                        tick==null||tick.signum()<=0||!equal(tick,rs.getBigDecimal("opening_tick"))||
                        price.remainder(tick).signum()!=0||!equal(cost,price.multiply(BigDecimal.valueOf(units))))throw inconsistent();
                }
                if(!equal(expected.subtract(cost),pnl)||!equal(spent.add(additional),cost.add(fee))||
                    rs.getInt("shares_released")!=(call?units:0))throw inconsistent();
            }
        }
        verifyFingerprints(rs,kind,state,premium);
        var date=rs.getDate("terminal_date");long order=rs.getLong("equity_order_id");Long orderId=rs.wasNull()?null:order;
        return new View(rs.getString("id"),kind,state,rs.getString("contract_key"),rs.getString("deliverable_key"),units,
            rs.getDate("expiry_date").toLocalDate(),rs.getBigDecimal("strike_price"),premium,openingFee,collateral,outstanding,
            terminals==0&&call?units:0,date==null?null:date.toLocalDate(),fee,buyback,spent,released,additional,notional,received,
            rs.getInt("shares_released"),rs.getInt("shares_delivered"),rs.getInt("shares_received"),pnl,netPremium,orderId);
    }
}
