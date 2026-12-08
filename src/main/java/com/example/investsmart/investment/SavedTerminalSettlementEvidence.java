package com.example.investsmart.investment;

import com.example.investsmart.settlement.SettlementFunds;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

/** Terminal settlement journals, with conservative bounds where second-resolution release times tie. */
final class SavedTerminalSettlementEvidence {
    private SavedTerminalSettlementEvidence(){}
    private record Terminal(String id,String kind,String policy,BigDecimal original,String status,Instant settled,
        String action,BigDecimal posted,String referenceKind,String reference,String fingerprint,Instant occurred,
        BigDecimal reserved,BigDecimal beforeRelease,BigDecimal tiedRelease,long laterReserve){}
    static boolean reconciles(JdbcTemplate db,long uid){
        var rows=db.query("""
            SELECT o.id,o.obligation_kind,o.credit_policy,o.amount,o.status,o.settled_at,
                j.action,j.amount,j.reference_kind,j.reference_id,j.fingerprint,j.occurred_at,
                COALESCE(f.reserved,0),COALESCE(f.before_release,0),COALESCE(f.tied_release,0),COALESCE(f.later_reserve,0)
            FROM settlement_obligations o
            LEFT JOIN settlement_journal j ON j.user_id=o.user_id AND j.event_key=CONCAT('SETTLE:',o.id)
            LEFT JOIN (
                SELECT a.source_key,
                    SUM(CASE WHEN e.action='RESERVE' THEN e.amount ELSE 0 END) AS reserved,
                    SUM(CASE WHEN e.action='RELEASE' AND history.occurred_at<source.settled_at THEN e.amount ELSE 0 END) AS before_release,
                    SUM(CASE WHEN e.action='RELEASE' AND history.occurred_at=source.settled_at THEN e.amount ELSE 0 END) AS tied_release,
                    SUM(CASE WHEN e.action='RESERVE' AND history.occurred_at>source.settled_at THEN 1 ELSE 0 END) AS later_reserve
                FROM settlement_allocations a
                JOIN settlement_obligations source ON source.user_id=a.user_id AND source.id=a.source_key
                JOIN settlement_allocation_events e ON e.user_id=a.user_id AND e.allocation_id=a.id
                JOIN settlement_journal history ON history.user_id=e.user_id AND history.event_key=e.event_key
                WHERE a.user_id=? GROUP BY a.source_key
            ) f ON f.source_key=o.id
            WHERE o.user_id=? ORDER BY o.id LIMIT 1001
            """,(rs,n)->new Terminal(rs.getString(1),rs.getString(2),rs.getString(3),rs.getBigDecimal(4),rs.getString(5),
                instant(rs.getTimestamp(6)),rs.getString(7),rs.getBigDecimal(8),rs.getString(9),rs.getString(10),rs.getString(11),
                instant(rs.getTimestamp(12)),rs.getBigDecimal(13),rs.getBigDecimal(14),rs.getBigDecimal(15),rs.getLong(16)),uid,uid);
        if(rows.size()>1000)return false;
        long settled=0;
        for(var row:rows){
            if("PENDING".equals(row.status())){
                if(row.settled()!=null||row.action()!=null)return false;
                continue;
            }
            if(!"SETTLED".equals(row.status())||row.settled()==null||!"SETTLE".equals(row.action())||
                row.occurred()==null||row.occurred().isAfter(row.settled())||row.posted()==null||row.posted().signum()<0||
                !"OBLIGATION".equals(row.referenceKind())||!row.id().equals(row.reference())||
                !SettlementFunds.journalFingerprint("SETTLE",row.posted(),"OBLIGATION",row.id()).equals(row.fingerprint()))return false;
            settled++;
            if("EQUITY_DELIVERY".equals(row.kind())||"RESTRICTED".equals(row.policy())){
                if(row.posted().compareTo(row.original())!=0||row.reserved().signum()!=0)return false;
            }else{
                if(!"REUSABLE".equals(row.policy())||row.laterReserve()!=0)return false;
                var minimum=row.original().subtract(row.reserved()).add(row.beforeRelease()).max(BigDecimal.ZERO);
                var maximum=row.original().subtract(row.reserved()).add(row.beforeRelease()).add(row.tiedRelease()).min(row.original());
                if(row.posted().compareTo(minimum)<0||row.posted().compareTo(maximum)>0)return false;
            }
        }
        if(db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='SETTLE'",Long.class,uid)!=settled)return false;
        return !Boolean.TRUE.equals(db.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM settlement_obligations o
                LEFT JOIN settlement_lots l ON l.user_id=o.user_id AND l.obligation_id=o.id
                WHERE o.user_id=? AND o.obligation_kind='EQUITY_DELIVERY' AND o.status='SETTLED'
                AND (l.id IS NULL OR l.settled<>TRUE))
            """,Boolean.class,uid));
    }
    private static Instant instant(java.sql.Timestamp t){return t==null?null:t.toInstant();}
}
