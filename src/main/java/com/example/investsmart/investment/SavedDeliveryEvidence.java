package com.example.investsmart.investment;

import com.example.investsmart.settlement.SettlementFunds;
import java.math.BigDecimal;
import java.util.HashSet;
import org.springframework.jdbc.core.JdbcTemplate;

/** Owner-scoped pending delivery evidence, including lots already sold before settlement. */
final class SavedDeliveryEvidence {
    private SavedDeliveryEvidence(){}
    private record Delivery(String id,String exchange,String segment,String date,String policy,
        BigDecimal amount,BigDecimal credit,String lot,Long stock,String source,Integer initial,Integer remaining,
        Boolean settled,BigDecimal cost,String event,Integer units,Boolean eventSettled,String action,
        BigDecimal journalAmount,String kind,String reference,String fingerprint,long disposed,long invalidDisposals,
        boolean terminalJournal){}
    static boolean pendingReconciles(JdbcTemplate db,long owner){
        var rows=db.query("""
            SELECT o.id,o.exchange_code,o.segment_code,CAST(o.trade_date AS CHAR),o.credit_policy,o.amount,o.remaining_credit,
                l.id,l.stock_id,l.source_key,l.initial_units,l.remaining_units,l.settled,l.cost_amount,
                e.event_key,e.units,e.settled_at_event,j.action,j.amount,j.reference_kind,j.reference_id,j.fingerprint,
                COALESCE(d.units,0),COALESCE(d.invalid,0),EXISTS(
                    SELECT 1 FROM settlement_journal terminal WHERE terminal.user_id=o.user_id AND terminal.event_key=CONCAT('SETTLE:',o.id))
            FROM settlement_obligations o
            LEFT JOIN settlement_lots l ON l.user_id=o.user_id AND l.obligation_id=o.id
            LEFT JOIN settlement_lot_events e ON e.user_id=l.user_id AND e.lot_id=l.id AND e.action='ACQUIRE'
            LEFT JOIN settlement_journal j ON j.user_id=e.user_id AND j.event_key=e.event_key
            LEFT JOIN (
                SELECT lot_id,SUM(units) AS units,SUM(CASE WHEN units<=0 OR settled_at_event<>FALSE THEN 1 ELSE 0 END) AS invalid
                FROM settlement_lot_events WHERE user_id=? AND action='DISPOSE' GROUP BY lot_id
            ) d ON d.lot_id=l.id
            WHERE o.user_id=? AND o.obligation_kind='EQUITY_DELIVERY' AND o.status='PENDING'
            ORDER BY o.id,l.id,e.event_key LIMIT 1001
            """,(rs,n)->new Delivery(rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),
                rs.getBigDecimal(6),rs.getBigDecimal(7),rs.getString(8),rs.getObject(9,Long.class),rs.getString(10),
                rs.getObject(11,Integer.class),rs.getObject(12,Integer.class),rs.getObject(13,Boolean.class),rs.getBigDecimal(14),
                rs.getString(15),rs.getObject(16,Integer.class),rs.getObject(17,Boolean.class),rs.getString(18),rs.getBigDecimal(19),
                rs.getString(20),rs.getString(21),rs.getString(22),rs.getLong(23),rs.getLong(24),rs.getBoolean(25)),owner,owner);
        if(rows.size()>1000)return false;
        var ids=new HashSet<String>();var events=new HashSet<String>();
        for(var d:rows){
            if(!ids.add(d.id())||d.exchange()==null||!java.util.Set.of("NSE","BSE").contains(d.exchange())||
                !"EQUITY".equals(d.segment())||d.date()==null||!"NONE".equals(d.policy())||
                d.amount().signum()!=0||d.credit().signum()!=0||d.lot()==null||d.stock()==null||d.stock()<1||
                d.source()==null||d.initial()==null||d.initial()<=0||d.remaining()==null||d.remaining()<0||
                d.remaining()>d.initial()||!Boolean.FALSE.equals(d.settled())||d.cost()==null||d.cost().signum()<=0||
                d.event()==null||!events.add(d.event())||!d.initial().equals(d.units())||!Boolean.FALSE.equals(d.eventSettled())||
                !"PURCHASE_LOT".equals(d.action())||d.journalAmount()==null||d.cost().compareTo(d.journalAmount())!=0||
                !"STOCK".equals(d.kind())||!Long.toString(d.stock()).equals(d.reference())||
                d.invalidDisposals()!=0||d.disposed()!=((long)d.initial()-d.remaining())||d.terminalJournal())return false;
            if(!SettlementFunds.journalFingerprint("PURCHASE_LOT",d.cost(),"STOCK",d.reference(),d.source(),
                d.initial().toString(),d.exchange(),d.date()).equals(d.fingerprint()))return false;
        }
        return true;
    }
}
