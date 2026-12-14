package com.example.investsmart.investment;

import java.math.BigDecimal;
import java.util.HashMap;
import org.springframework.jdbc.core.JdbcTemplate;

/** Compare live order reservations to their owned ledger references, in the same saved snapshot.
 * Closed historical references and other product/payment kinds have separate evidence checks.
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
            LIMIT 1001
            """,(rs,n)->new Reservation(new Key(rs.getString(1),rs.getString(2)),rs.getBigDecimal(3)),
            owner,owner,owner,owner,owner,owner);
        if(expected.size()>1000)return false;
        var actual=db.query("""
            SELECT reference_kind,reference_id,SUM(remaining_amount)
            FROM settlement_allocations
            WHERE user_id=? AND remaining_amount>0 AND reference_kind IN
                ('EQUITY_ORDER','OPTION_ORDER','PAPER_TICKET','IPO_APPLICATION','PAPER_AMO','PAPER_BASKET')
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
        return remaining.isEmpty();
    }
}
