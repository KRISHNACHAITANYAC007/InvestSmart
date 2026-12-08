package com.example.investsmart.investment;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.HashMap;
import org.springframework.jdbc.core.JdbcTemplate;

/** Reconcile chronological funding prefixes without guessing order inside a stored timestamp. */
final class SavedFundingChronology {
    private SavedFundingChronology(){}
    private record Slice(String allocation,String source,BigDecimal original,BigDecimal remaining,
        Timestamp occurred,BigDecimal reserved,BigDecimal resolved){}
    static boolean reconciles(JdbcTemplate db,long owner){
        var rows=db.query("""
            SELECT a.id,a.source_key,a.amount,a.remaining_amount,j.occurred_at,
                COALESCE(SUM(CASE WHEN e.action='RESERVE' THEN e.amount ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN e.action IN ('SPEND','RELEASE') THEN e.amount ELSE 0 END),0)
            FROM settlement_allocations a
            LEFT JOIN settlement_allocation_events e ON e.user_id=a.user_id AND e.allocation_id=a.id
            LEFT JOIN settlement_journal j ON j.user_id=e.user_id AND j.event_key=e.event_key
            WHERE a.user_id=?
            GROUP BY a.id,a.source_key,a.amount,a.remaining_amount,j.occurred_at
            ORDER BY a.id,j.occurred_at LIMIT 11001
            """,(rs,n)->new Slice(rs.getString(1),rs.getString(2),rs.getBigDecimal(3),rs.getBigDecimal(4),
                rs.getTimestamp(5),rs.getBigDecimal(6),rs.getBigDecimal(7)),owner);
        if(rows.size()>11000)return false;
        var balances=new HashMap<String,BigDecimal>();
        var expected=new HashMap<String,BigDecimal>();
        for(var row:rows){
            if(row.reserved().signum()<0||row.resolved().signum()<0||
                (row.occurred()==null&&(row.reserved().signum()!=0||row.resolved().signum()!=0)))return false;
            var current=balances.getOrDefault(row.allocation(),"OPENING_SETTLED".equals(row.source())?row.original():BigDecimal.ZERO);
            var next=current.add(row.reserved()).subtract(row.resolved());
            if(next.signum()<0||next.compareTo(row.original())>0)return false;
            balances.put(row.allocation(),next);
            expected.put(row.allocation(),row.remaining());
        }
        return balances.entrySet().stream().allMatch(e->e.getValue().compareTo(expected.get(e.getKey()))==0)&&sourcesReconcile(db,owner);
    }
    private record SourceSlice(String source,BigDecimal original,Timestamp created,Timestamp settled,
        Timestamp occurred,BigDecimal reserved,BigDecimal released){}
    /** A reusable source cannot temporarily fund more than its original credit.
     * Releases after settlement restore settled cash, not the old source. Tied times are deliberately unordered.
     */
    private static boolean sourcesReconcile(JdbcTemplate db,long owner){
        var rows=db.query("""
            SELECT o.id,o.amount,o.created_at,o.settled_at,j.occurred_at,
                SUM(CASE WHEN e.action='RESERVE' THEN e.amount ELSE 0 END),
                SUM(CASE WHEN e.action='RELEASE' THEN e.amount ELSE 0 END)
            FROM settlement_obligations o
            JOIN settlement_allocations a ON a.user_id=o.user_id AND a.source_key=o.id
            JOIN settlement_allocation_events e ON e.user_id=a.user_id AND e.allocation_id=a.id
            JOIN settlement_journal j ON j.user_id=e.user_id AND j.event_key=e.event_key
            WHERE o.user_id=? AND o.obligation_kind='CASH_CREDIT' AND o.credit_policy='REUSABLE'
                AND e.action IN ('RESERVE','RELEASE')
            GROUP BY o.id,o.amount,o.created_at,o.settled_at,j.occurred_at
            ORDER BY o.id,j.occurred_at LIMIT 10001
            """,(rs,n)->new SourceSlice(rs.getString(1),rs.getBigDecimal(2),rs.getTimestamp(3),rs.getTimestamp(4),
                rs.getTimestamp(5),rs.getBigDecimal(6),rs.getBigDecimal(7)),owner);
        if(rows.size()>10000)return false;
        var used=new HashMap<String,BigDecimal>();
        for(var row:rows){
            if(row.created()==null||row.occurred()==null||row.occurred().before(row.created())||
                row.reserved().signum()<0||row.released().signum()<0)return false;
            if(row.settled()!=null&&row.occurred().after(row.settled())){
                if(row.reserved().signum()!=0)return false;
                continue;
            }
            var next=used.getOrDefault(row.source(),BigDecimal.ZERO).add(row.reserved()).subtract(row.released());
            if(next.signum()<0||next.compareTo(row.original())>0)return false;
            used.put(row.source(),next);
        }
        return true;
    }
}
