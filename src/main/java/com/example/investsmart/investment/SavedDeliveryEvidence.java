package com.example.investsmart.investment;

import com.example.investsmart.settlement.SettlementFunds;
import java.math.BigDecimal;
import java.util.HashSet;
import org.springframework.jdbc.core.JdbcTemplate;

/** Owner-scoped pending and completed delivery evidence, including fully disposed lots. */
final class SavedDeliveryEvidence {
    private SavedDeliveryEvidence(){}
    private record Delivery(String id,String exchange,String segment,String date,String policy,
        BigDecimal amount,BigDecimal credit,String lot,Long stock,String source,Integer initial,Integer remaining,
        Boolean settled,BigDecimal cost,String event,Integer units,Boolean eventSettled,String action,
        BigDecimal journalAmount,String kind,String reference,String fingerprint,long disposed,long invalidDisposals,
        boolean terminalJournal,String status,boolean reusedAcquisition){}
    static boolean reconciles(JdbcTemplate db,long owner){
        var rows=db.query("""
            SELECT o.id,o.exchange_code,o.segment_code,CAST(o.trade_date AS CHAR),o.credit_policy,o.amount,o.remaining_credit,
                l.id,l.stock_id,l.source_key,l.initial_units,l.remaining_units,l.settled,l.cost_amount,
                e.event_key,e.units,e.settled_at_event,j.action,j.amount,j.reference_kind,j.reference_id,j.fingerprint,
                COALESCE(d.units,0),COALESCE(d.invalid,0)+CASE WHEN o.status='PENDING' THEN COALESCE(d.settled_disposals,0) ELSE 0 END,EXISTS(
                    SELECT 1 FROM settlement_journal terminal WHERE terminal.user_id=o.user_id AND terminal.event_key=CONCAT('SETTLE:',o.id)),o.status,EXISTS(
                    SELECT 1 FROM settlement_lot_events other WHERE other.user_id=e.user_id AND other.event_key=e.event_key
                    AND other.action='ACQUIRE' AND other.lot_id<>l.id)
            FROM settlement_obligations o
            LEFT JOIN settlement_lots l ON l.user_id=o.user_id AND l.obligation_id=o.id
            LEFT JOIN settlement_lot_events e ON e.user_id=l.user_id AND e.lot_id=l.id AND e.action='ACQUIRE'
            LEFT JOIN settlement_journal j ON j.user_id=e.user_id AND j.event_key=e.event_key
            LEFT JOIN (
                SELECT lot_id,SUM(units) AS units,SUM(CASE WHEN units<=0 THEN 1 ELSE 0 END) AS invalid,
                    SUM(CASE WHEN settled_at_event=TRUE THEN 1 ELSE 0 END) AS settled_disposals
                FROM settlement_lot_events WHERE user_id=? AND action='DISPOSE' GROUP BY lot_id
            ) d ON d.lot_id=l.id
            WHERE o.user_id=? AND o.obligation_kind='EQUITY_DELIVERY'
            ORDER BY o.id,l.id,e.event_key LIMIT 1001
            """,(rs,n)->new Delivery(rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),
                rs.getBigDecimal(6),rs.getBigDecimal(7),rs.getString(8),rs.getObject(9,Long.class),rs.getString(10),
                rs.getObject(11,Integer.class),rs.getObject(12,Integer.class),rs.getObject(13,Boolean.class),rs.getBigDecimal(14),
                rs.getString(15),rs.getObject(16,Integer.class),rs.getObject(17,Boolean.class),rs.getString(18),rs.getBigDecimal(19),
                rs.getString(20),rs.getString(21),rs.getString(22),rs.getLong(23),rs.getLong(24),rs.getBoolean(25),rs.getString(26),rs.getBoolean(27)),owner,owner);
        if(rows.size()>1000)return false;
        var ids=new HashSet<String>();var events=new HashSet<String>();
        for(var d:rows){
            boolean terminal="SETTLED".equals(d.status());
            if((!terminal&&!"PENDING".equals(d.status()))||!ids.add(d.id())||d.exchange()==null||!java.util.Set.of("NSE","BSE").contains(d.exchange())||
                !"EQUITY".equals(d.segment())||d.date()==null||!"NONE".equals(d.policy())||
                d.amount().signum()!=0||d.credit().signum()!=0||d.lot()==null||d.stock()==null||d.stock()<1||
                d.source()==null||d.initial()==null||d.initial()<=0||d.remaining()==null||d.remaining()<0||
                d.remaining()>d.initial()||!Boolean.valueOf(terminal).equals(d.settled())||d.cost()==null||d.cost().signum()<=0||
                d.event()==null||d.reusedAcquisition()||!events.add(d.event())||!d.initial().equals(d.units())||!Boolean.FALSE.equals(d.eventSettled())||
                !"PURCHASE_LOT".equals(d.action())||d.journalAmount()==null||d.cost().compareTo(d.journalAmount())!=0||
                !"STOCK".equals(d.kind())||!Long.toString(d.stock()).equals(d.reference())||
                d.invalidDisposals()!=0||d.disposed()!=((long)d.initial()-d.remaining())||d.terminalJournal()!=terminal)return false;
            if(!SettlementFunds.journalFingerprint("PURCHASE_LOT",d.journalAmount(),"STOCK",d.reference(),d.source(),
                d.initial().toString(),d.exchange(),d.date()).equals(d.fingerprint()))return false;
        }
        return true;
    }

    private record Dependency(String credit,String delivery,String creditKind,String creditPolicy,String creditStatus,
        String deliveryKind,String deliveryStatus,java.sql.Timestamp creditSettled,java.sql.Timestamp deliverySettled){}
    private record Link(String event,String credit,String kind,BigDecimal amount,String fingerprint){}
    /** Check both directions so a lost edge or a lost journal cannot silently free restricted sale cash. */
    static boolean dependenciesReconcile(JdbcTemplate db,long owner){
        var edges=db.query("""
            SELECT d.credit_obligation_id,d.delivery_obligation_id,c.obligation_kind,c.credit_policy,c.status,
                o.obligation_kind,o.status,c.settled_at,o.settled_at
            FROM settlement_dependencies d
            LEFT JOIN settlement_obligations c ON c.user_id=d.user_id AND c.id=d.credit_obligation_id
            LEFT JOIN settlement_obligations o ON o.user_id=d.user_id AND o.id=d.delivery_obligation_id
            WHERE d.user_id=? ORDER BY d.credit_obligation_id,d.delivery_obligation_id LIMIT 1001
            """,(rs,n)->new Dependency(rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4),
                rs.getString(5),rs.getString(6),rs.getString(7),rs.getTimestamp(8),rs.getTimestamp(9)),owner);
        if(edges.size()>1000)return false;
        var grouped=new java.util.HashMap<String,java.util.TreeSet<String>>();
        for(var e:edges){
            if(!"CASH_CREDIT".equals(e.creditKind())||!"RESTRICTED".equals(e.creditPolicy())||
                !"EQUITY_DELIVERY".equals(e.deliveryKind())||e.creditStatus()==null||e.deliveryStatus()==null||
                !java.util.Set.of("PENDING","SETTLED").contains(e.creditStatus())||
                !java.util.Set.of("PENDING","SETTLED").contains(e.deliveryStatus())||
                ("SETTLED".equals(e.creditStatus())&&(!"SETTLED".equals(e.deliveryStatus())||e.creditSettled()==null||
                    e.deliverySettled()==null||e.deliverySettled().after(e.creditSettled())))||
                !grouped.computeIfAbsent(e.credit(),k->new java.util.TreeSet<>()).add(e.delivery()))return false;
        }
        var links=db.query("""
            SELECT event_key,reference_id,reference_kind,amount,fingerprint FROM settlement_journal
            WHERE user_id=? AND action='LINK_DELIVERIES' ORDER BY event_key LIMIT 1001
            """,(rs,n)->new Link(rs.getString(1),rs.getString(2),rs.getString(3),rs.getBigDecimal(4),rs.getString(5)),owner);
        if(links.size()>1000)return false;
        var verified=new HashSet<String>();
        for(var link:links){
            var deliveries=grouped.get(link.credit());
            if(deliveries==null||!"OBLIGATION".equals(link.kind())||link.amount().signum()!=0||
                !SettlementFunds.journalFingerprint("LINK_DELIVERIES",link.amount(),"OBLIGATION",link.credit(),
                    deliveries.toArray(String[]::new)).equals(link.fingerprint()))return false;
            verified.add(link.credit());
        }
        if(!verified.equals(grouped.keySet()))return false;
        // The standard equity sale path uses a stable source suffix and journal key.
        // Check it independently, including when both the link and the edge were lost.
        var btst=db.query("""
            SELECT id,source_key FROM settlement_obligations
            WHERE user_id=? AND obligation_kind='CASH_CREDIT' AND credit_policy='RESTRICTED'
                AND source_key LIKE '%:BTST'
            ORDER BY id LIMIT 1001
            """,(rs,n)->new String[]{rs.getString(1),rs.getString(2)},owner);
        if(btst.size()>1000)return false;
        var byKey=new java.util.HashMap<String,String>();
        for(var link:links)byKey.put(link.event(),link.credit());
        for(var credit:btst){
            String source=credit[1];
            if(!credit[0].equals(byKey.get("BTST_DELIVERY:"+source.substring(0,source.length()-5))))return false;
        }
        return true;
    }
}
