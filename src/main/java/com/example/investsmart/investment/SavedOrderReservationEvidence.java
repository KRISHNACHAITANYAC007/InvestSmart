package com.example.investsmart.investment;

import java.math.BigDecimal;
import java.util.HashMap;
import org.springframework.jdbc.core.JdbcTemplate;

/** Compare live order reservations to their owned ledger references, in the same saved snapshot.
 * Covers live order, collateral and deferred listed-purchase cash; immutable terminal openings may retain original terms.
 * Retains the identity of closed historical references; full lifecycle evidence remains separate.
 */
final class SavedOrderReservationEvidence {
    private SavedOrderReservationEvidence(){}
    private record Key(String kind,String id){}
    private record Reservation(Key key,BigDecimal amount){}
    static boolean reconciles(JdbcTemplate db,long owner){
        var expected=db.query("""
            SELECT 'EQUITY_ORDER' AS kind,id AS reference_id,
                CASE WHEN status='PENDING' THEN reserved_cash ELSE NULL END AS expected
                FROM equity_pending_orders WHERE user_id=? AND (status='PENDING' OR reserved_cash<>0 OR reserved_cash IS NULL)
            UNION ALL
            SELECT 'OPTION_ORDER',id,CASE WHEN status='PENDING' THEN reserved_cash ELSE NULL END
                FROM option_orders WHERE user_id=? AND (status='PENDING' OR reserved_cash<>0 OR reserved_cash IS NULL)
            UNION ALL
            SELECT 'PAPER_TICKET',id,CASE WHEN status IN ('PENDING','TRIGGERED','PART_FILLED') THEN reserved_cash ELSE NULL END
                FROM paper_tickets WHERE user_id=? AND (status IN ('PENDING','TRIGGERED','PART_FILLED') OR reserved_cash<>0 OR reserved_cash IS NULL)
            UNION ALL
            SELECT 'IPO_APPLICATION',CONCAT('',id),CASE WHEN status IN ('PENDING','AWAITING_DATA') THEN reserved_amount ELSE NULL END
                FROM ipo_applications WHERE user_id=? AND (status IN ('PENDING','AWAITING_DATA') OR reserved_amount<>0 OR reserved_amount IS NULL)
            UNION ALL
            SELECT 'PAPER_AMO',id,CASE WHEN status='QUEUED' THEN reserved_cash ELSE NULL END
                FROM paper_amo_queue WHERE user_id=? AND (status='QUEUED' OR reserved_cash<>0 OR reserved_cash IS NULL)
            UNION ALL
            SELECT 'PAPER_BASKET',id,CASE WHEN status='RESERVED' THEN reserved_cash ELSE NULL END
                FROM paper_basket_legs WHERE user_id=? AND (status='RESERVED' OR reserved_cash<>0 OR reserved_cash IS NULL)
            UNION ALL
            SELECT 'PAPER_FUTURES',p.id,CASE
                WHEN EXISTS(SELECT 1 FROM paper_futures_closures c WHERE c.user_id=p.user_id AND c.position_id=p.id) THEN 0
                WHEN p.status IN ('OPEN','MARGIN_DEFICIT') THEN p.reserved_margin
                WHEN p.status='SETTLED' AND p.reserved_margin=0 THEN 0 ELSE NULL END
                FROM paper_futures_positions p WHERE p.user_id=?
            UNION ALL
            SELECT 'SECURED_PUT',p.id,CASE
                WHEN EXISTS(SELECT 1 FROM paper_secured_option_closures c WHERE c.user_id=p.user_id AND c.position_id=p.id AND c.kind='SECURED_PUT')
                  OR EXISTS(SELECT 1 FROM paper_secured_option_expiries e WHERE e.user_id=p.user_id AND e.position_id=p.id AND e.kind='SECURED_PUT')
                  OR EXISTS(SELECT 1 FROM paper_secured_option_assignments a WHERE a.user_id=p.user_id AND a.position_id=p.id AND a.kind='SECURED_PUT')
                THEN 0 ELSE p.collateral_cash END
                FROM paper_secured_put_openings p WHERE p.user_id=?
            UNION ALL
            SELECT 'COVERED_CALL',p.id,CASE
                WHEN EXISTS(SELECT 1 FROM paper_secured_option_closures c WHERE c.user_id=p.user_id AND c.position_id=p.id AND c.kind='COVERED_CALL')
                  OR EXISTS(SELECT 1 FROM paper_secured_option_expiries e WHERE e.user_id=p.user_id AND e.position_id=p.id AND e.kind='COVERED_CALL')
                  OR EXISTS(SELECT 1 FROM paper_secured_option_assignments a WHERE a.user_id=p.user_id AND a.position_id=p.id AND a.kind='COVERED_CALL')
                THEN 0 ELSE p.collateral_cash END
                FROM paper_covered_call_openings p WHERE p.user_id=?
            UNION ALL
            SELECT 'PAYMENT',CONCAT('LISTED:',id),cash FROM paper_listed_pending
                WHERE user_id=? AND status='PENDING' AND side_code='BUY'
            LIMIT 1001
            """,(rs,n)->new Reservation(new Key(rs.getString(1),rs.getString(2)),rs.getBigDecimal(3)),
            owner,owner,owner,owner,owner,owner,owner,owner,owner,owner);
        if(expected.size()>1000)return false;
        // Every live allocation must have a supported owned open reference. Synchronous payments
        // and realized charges are fully resolved in the same transaction; any remainder is contradictory.
        var actual=db.query("""
            SELECT reference_kind,reference_id,SUM(remaining_amount)
            FROM settlement_allocations
            WHERE user_id=? AND remaining_amount>0
            GROUP BY reference_kind,reference_id LIMIT 1001
            """,(rs,n)->new Reservation(new Key(rs.getString(1),rs.getString(2)),rs.getBigDecimal(3)),owner);
        if(actual.size()>1000)return false;
        var remaining=new HashMap<Key,BigDecimal>();
        for(var row:actual){
            if(row.key().id()==null||row.amount()==null||row.amount().signum()<=0||
                remaining.put(row.key(),row.amount())!=null)return false;
        }
        var seen=new java.util.HashSet<Key>();
        for(var row:expected){
            if(row.key().id()==null||!seen.add(row.key())||row.amount()==null||row.amount().signum()<0)return false;
            var amount=remaining.remove(row.key());
            if(row.amount().compareTo(amount==null?BigDecimal.ZERO:amount)!=0)return false;
        }
        return remaining.isEmpty() && historicalReferencesReconcile(db,owner);
    }
    /** Closing an allocation does not erase the identity of its original product record.
     * Generic PAYMENT references can predate durable order linkage, so only known namespaces are checked here.
     */
    private static boolean historicalReferencesReconcile(JdbcTemplate db,long owner){
        return java.util.Objects.equals(db.queryForObject("""
            WITH refs AS (
                SELECT reference_kind AS kind,reference_id AS ref FROM settlement_allocations WHERE user_id=?
                UNION
                SELECT reference_kind,reference_id FROM settlement_journal
                    WHERE user_id=? AND action IN ('RESERVE','SPEND','RELEASE')
            )
            SELECT COUNT(*) FROM refs r WHERE
                r.kind IS NULL OR r.ref IS NULL OR r.kind NOT IN
                  ('EQUITY_ORDER','OPTION_ORDER','PAPER_TICKET','IPO_APPLICATION','PAPER_AMO','PAPER_BASKET',
                   'PAPER_FUTURES','SECURED_PUT','COVERED_CALL','PAYMENT','CHARGE')
                OR (r.kind='EQUITY_ORDER' AND NOT EXISTS(SELECT 1 FROM equity_pending_orders p WHERE p.user_id=? AND p.id=r.ref))
                OR (r.kind='OPTION_ORDER' AND NOT EXISTS(SELECT 1 FROM option_orders p WHERE p.user_id=? AND p.id=r.ref))
                OR (r.kind='PAPER_TICKET' AND NOT EXISTS(SELECT 1 FROM paper_tickets p WHERE p.user_id=? AND p.id=r.ref))
                OR (r.kind='IPO_APPLICATION' AND NOT EXISTS(SELECT 1 FROM ipo_applications p WHERE p.user_id=? AND CONCAT('',p.id)=r.ref))
                OR (r.kind='PAPER_AMO' AND NOT EXISTS(SELECT 1 FROM paper_amo_queue p WHERE p.user_id=? AND p.id=r.ref))
                OR (r.kind='PAPER_BASKET' AND NOT EXISTS(SELECT 1 FROM paper_basket_legs p WHERE p.user_id=? AND p.id=r.ref))
                OR (r.kind='PAPER_FUTURES' AND NOT EXISTS(SELECT 1 FROM paper_futures_positions p WHERE p.user_id=? AND p.id=r.ref))
                OR (r.kind='SECURED_PUT' AND NOT EXISTS(SELECT 1 FROM paper_secured_put_openings p WHERE p.user_id=? AND p.id=r.ref))
                OR (r.kind='COVERED_CALL' AND NOT EXISTS(SELECT 1 FROM paper_covered_call_openings p WHERE p.user_id=? AND p.id=r.ref))
                OR (r.kind='PAYMENT' AND r.ref LIKE 'FUND:%' AND NOT EXISTS(
                    SELECT 1 FROM paper_fund_executions p WHERE p.user_id=? AND p.action_code='PURCHASE' AND CONCAT('FUND:',p.id)=r.ref))
                OR (r.kind='PAYMENT' AND r.ref LIKE 'LISTED:%' AND NOT EXISTS(
                    SELECT 1 FROM paper_listed_pending p WHERE p.user_id=? AND p.side_code='BUY' AND CONCAT('LISTED:',p.id)=r.ref)
                    AND NOT EXISTS(SELECT 1 FROM paper_listed_executions p WHERE p.user_id=? AND p.side_code='BUY' AND CONCAT('LISTED:',p.id)=r.ref))
                OR (r.kind='PAYMENT' AND r.ref LIKE 'FINANCE!_OPEN:%' ESCAPE '!' AND NOT EXISTS(
                    SELECT 1 FROM paper_financing p WHERE p.user_id=? AND CONCAT('FINANCE_OPEN:',p.id)=r.ref))
                OR (r.kind='PAYMENT' AND r.ref LIKE 'MIS!_OPEN:%' ESCAPE '!' AND NOT EXISTS(
                    SELECT 1 FROM paper_tickets p WHERE p.user_id=? AND p.product='MIS'
                        AND p.status='FILLED' AND CONCAT('MIS_OPEN:',p.id)=r.ref))
                OR (r.kind='PAYMENT' AND r.ref LIKE 'FUTURES!_OPEN:%' ESCAPE '!' AND NOT EXISTS(
                    SELECT 1 FROM paper_futures_positions p WHERE p.user_id=? AND CONCAT('FUTURES_OPEN:',p.id)=r.ref))
                OR (r.kind='PAYMENT' AND r.ref LIKE 'SECURED!_PUT!_OPEN:%' ESCAPE '!' AND NOT EXISTS(
                    SELECT 1 FROM paper_secured_put_openings p WHERE p.user_id=? AND CONCAT('SECURED_PUT_OPEN:',p.id)=r.ref))
                OR (r.kind='PAYMENT' AND r.ref LIKE 'COVERED!_CALL!_OPEN:%' ESCAPE '!' AND NOT EXISTS(
                    SELECT 1 FROM paper_covered_call_openings p WHERE p.user_id=? AND CONCAT('COVERED_CALL_OPEN:',p.id)=r.ref))
                OR (r.kind='PAYMENT' AND r.ref LIKE 'SECURED!_CLOSE:%' ESCAPE '!' AND NOT EXISTS(
                    SELECT 1 FROM paper_secured_option_closures p WHERE p.user_id=? AND CONCAT('SECURED_CLOSE:',p.position_id)=r.ref))
                OR (r.kind='PAYMENT' AND r.ref LIKE 'SECURED!_EXPIRY:%' ESCAPE '!' AND NOT EXISTS(
                    SELECT 1 FROM paper_secured_option_expiries p WHERE p.user_id=? AND CONCAT('SECURED_EXPIRY:',p.position_id)=r.ref))
                OR (r.kind='PAYMENT' AND r.ref LIKE 'SECURED!_ASSIGN:%' ESCAPE '!' AND NOT EXISTS(
                    SELECT 1 FROM paper_secured_option_assignments p WHERE p.user_id=? AND CONCAT('SECURED_ASSIGN:',p.position_id)=r.ref))
            """,Long.class,owner,owner,owner,owner,owner,owner,owner,owner,owner,owner,owner,owner,owner,owner,
                owner,owner,owner,owner,owner,owner,owner,owner),0L);
    }
}
