package com.example.investsmart.investment;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import com.example.investsmart.settlement.SettlementFunds;
import java.util.HashSet;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

/** Saved units and optional intact recorded acquisition-lot costs. No quotes, inferred cost basis, cash debit or valuation. */
public record SavedEquityPortfolioEvidence(String status,int instrumentLimit,List<Position> positions) {
    private static final long MAX_UNITS=10000000000L;
    public SavedEquityPortfolioEvidence {positions=List.copyOf(positions);}
    public record Position(String instrumentKey,long ownedUnits,long settledUnits,long pendingDeliveryUnits,
        long pendingSaleUnits,long conditionalSaleUnits,long protectedShareUnits,long unreservedUnits,
        long unreservedSettledUnits,String acquisitionCash){}
    private record Listing(String key,String isin,String exchange){}
    private record Lots(long settled,long unsettled,long reviewedDelivered,long invalid){}
    private static SavedEquityPortfolioEvidence unavailable(String status){
        return new SavedEquityPortfolioEvidence(status,20,List.of());
    }
    static SavedEquityPortfolioEvidence read(JdbcTemplate db,long uid,SavedSecuredOptionPortfolioEvidence options){
        // Never initialize legacy accounts during a read.
        if(db.queryForObject("SELECT COUNT(*) FROM settlement_accounts WHERE user_id=?",Integer.class,uid)!=1)
            return unavailable("UNINITIALIZED");
        var ids=db.query("""
            SELECT stock_id FROM (
                SELECT stock_id FROM holdings WHERE user_id=? AND (quantity<>0 OR quantity IS NULL)
                UNION SELECT stock_id FROM settlement_lots WHERE user_id=? AND remaining_units<>0
                UNION SELECT stock_id FROM equity_pending_orders WHERE user_id=? AND side='SELL' AND status='PENDING'
                UNION SELECT stock_id FROM paper_tickets WHERE user_id=? AND position_id IS NULL
                    AND status IN ('PENDING','TRIGGERED','PART_FILLED') AND reserved_units<>0
                UNION SELECT stock_id FROM paper_share_collateral s WHERE user_id=?
                    AND NOT EXISTS(SELECT 1 FROM paper_secured_option_closures c WHERE c.user_id=s.user_id AND c.position_id=s.reference_id AND c.share_collateral_id=s.id AND c.kind='COVERED_CALL')
                    AND NOT EXISTS(SELECT 1 FROM paper_secured_option_expiries e WHERE e.user_id=s.user_id AND e.position_id=s.reference_id AND e.share_collateral_id=s.id AND e.kind='COVERED_CALL')
                    AND NOT EXISTS(SELECT 1 FROM paper_secured_option_assignments a WHERE a.user_id=s.user_id AND a.position_id=s.reference_id AND a.share_collateral_id=s.id AND a.stock_id=s.stock_id AND a.kind='COVERED_CALL' AND a.shares_delivered=s.units)
            ) owned ORDER BY stock_id LIMIT 21
            """,(rs,n)->rs.getObject(1,Long.class),uid,uid,uid,uid,uid);
        if(ids.size()>20)return unavailable("INSTRUMENT_LIMIT_EXCEEDED");
        // A corrupt or over-limit option history cannot establish that a linked share reservation was released.
        if(!"VERIFIED_SAVED_POSITIONS".equals(options.status())&&
            db.queryForObject("SELECT COUNT(*) FROM paper_share_collateral WHERE user_id=?",Long.class,uid)>0)
            return unavailable("INCOMPLETE_EVIDENCE");
        if(ids.isEmpty())return new SavedEquityPortfolioEvidence("RECONCILED_SAVED_UNITS",20,List.of());
        if(ids.stream().anyMatch(id->id==null||id<1))return unavailable("INCOMPLETE_EVIDENCE");
        String in=String.join(",",java.util.Collections.nCopies(ids.size(),"?"));
        Object[] args=new Object[ids.size()+1];args[0]=uid;
        for(int i=0;i<ids.size();i++)args[i+1]=ids.get(i);
        var listings=new HashMap<Long,Listing>();
        db.query("SELECT id,instrument_key,isin,exchange FROM stocks WHERE id IN ("+in+")",
            rs->{listings.put(rs.getLong(1),new Listing(rs.getString(2),rs.getString(3),rs.getString(4)));},ids.toArray());
        var holdings=totals(db,"SELECT stock_id,COALESCE(SUM(quantity),0),SUM(CASE WHEN quantity IS NULL OR quantity<0 THEN 1 ELSE 0 END) FROM holdings WHERE user_id=? AND stock_id IN ("+in+") GROUP BY stock_id",args);
        var lotRows=new HashMap<Long,Lots>();
        db.query("""
            SELECT l.stock_id,COALESCE(SUM(CASE WHEN l.settled=TRUE THEN l.remaining_units ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN l.settled=FALSE THEN l.remaining_units ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN l.settled=TRUE AND l.cost_amount IS NOT NULL THEN l.remaining_units ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN l.initial_units<=0 OR l.remaining_units<0 OR l.remaining_units>l.initial_units
                    OR (l.cost_amount IS NOT NULL AND l.cost_amount<=0)
                    OR (l.settled=FALSE AND (o.id IS NULL OR o.obligation_kind<>'EQUITY_DELIVERY' OR o.status<>'PENDING'))
                    OR (l.settled=TRUE AND l.obligation_id IS NOT NULL AND (o.id IS NULL OR o.obligation_kind<>'EQUITY_DELIVERY' OR o.status<>'SETTLED'))
                    THEN 1 ELSE 0 END),0)
            FROM settlement_lots l LEFT JOIN settlement_obligations o ON o.id=l.obligation_id AND o.user_id=l.user_id
            WHERE l.user_id=? AND l.stock_id IN ("""+in+") GROUP BY l.stock_id",
            rs->{lotRows.put(rs.getLong(1),new Lots(rs.getLong(2),rs.getLong(3),rs.getLong(4),rs.getLong(5)));},args);
        var pendingRows=totals(db,"SELECT stock_id,COALESCE(SUM(units),0),SUM(CASE WHEN units<=0 THEN 1 ELSE 0 END) FROM equity_pending_orders WHERE user_id=? AND stock_id IN ("+in+") AND side='SELL' AND status='PENDING' GROUP BY stock_id",args);
        var conditionalRows=totals(db,"SELECT stock_id,COALESCE(SUM(reserved_units),0),SUM(CASE WHEN reserved_units<0 OR (reserved_units>0 AND side<>'SELL') THEN 1 ELSE 0 END) FROM paper_tickets WHERE user_id=? AND stock_id IN ("+in+") AND position_id IS NULL AND status IN ('PENDING','TRIGGERED','PART_FILLED') GROUP BY stock_id",args);
        var pledgedRows=totals(db,"""
            SELECT s.stock_id,COALESCE(SUM(s.units),0),SUM(CASE WHEN s.units<=0 THEN 1 ELSE 0 END)
            FROM paper_share_collateral s WHERE s.user_id=? AND s.stock_id IN ("""+in+") "+"""
                AND NOT EXISTS(SELECT 1 FROM paper_secured_option_closures c WHERE c.user_id=s.user_id AND c.position_id=s.reference_id AND c.share_collateral_id=s.id AND c.kind='COVERED_CALL')
                AND NOT EXISTS(SELECT 1 FROM paper_secured_option_expiries e WHERE e.user_id=s.user_id AND e.position_id=s.reference_id AND e.share_collateral_id=s.id AND e.kind='COVERED_CALL')
                AND NOT EXISTS(SELECT 1 FROM paper_secured_option_assignments a WHERE a.user_id=s.user_id AND a.position_id=s.reference_id AND a.share_collateral_id=s.id AND a.stock_id=s.stock_id AND a.kind='COVERED_CALL' AND a.shares_delivered=s.units)
            GROUP BY s.stock_id
            """,args);
        var costs=acquisitionCosts(db,uid);
        var result=new ArrayList<Position>();var keys=new HashSet<String>();
        for(Long id:ids){
            var listing=listings.get(id);
            if(listing==null)return unavailable("INCOMPLETE_EVIDENCE");
            String key=listing.key();
            if(key==null||!key.matches("(NSE|BSE)_EQ\\|[A-Z0-9]{1,100}")||!keys.add(key)||
                (listing.exchange()!=null&&!key.startsWith(listing.exchange()+"_EQ|"))||
                (listing.isin()!=null&&(!listing.isin().matches("IN[A-Z0-9]{10}")||
                    (key.substring(7).matches("IN[A-Z0-9]{10}")&&!listing.isin().equals(key.substring(7))))))
                return unavailable("INCOMPLETE_EVIDENCE");
            var held=holdings.getOrDefault(id,Totals.ZERO);
            var lots=lotRows.getOrDefault(id,new Lots(0,0,0,0));
            var sell=pendingRows.getOrDefault(id,Totals.ZERO);
            var ticket=conditionalRows.getOrDefault(id,Totals.ZERO);
            var share=pledgedRows.getOrDefault(id,Totals.ZERO);
            long owned=held.units(),pending=sell.units(),conditional=ticket.units(),pledged=share.units();
            if(held.invalid()!=0||sell.invalid()!=0||ticket.invalid()!=0||share.invalid()!=0||
                lots.invalid()!=0||!bounded(owned)||!bounded(lots.settled())||!bounded(lots.unsettled())||
                !bounded(pending)||!bounded(conditional)||!bounded(pledged)||owned!=lots.settled()+lots.unsettled()||
                pledged>lots.reviewedDelivered()||pending+conditional+pledged>owned)
                return unavailable("INCOMPLETE_EVIDENCE");
            if(owned==0)continue;
            long reserved=pending+conditional+pledged;
            result.add(new Position(key,owned,lots.settled(),lots.unsettled(),pending,conditional,pledged,
                owned-reserved,Math.max(0,lots.settled()-reserved),costs.get(id)));
        }
        result.sort(java.util.Comparator.comparing(Position::instrumentKey));
        return new SavedEquityPortfolioEvidence("RECONCILED_SAVED_UNITS",20,result);
    }
    private record Acquisition(long stock,String lot,String source,int initial,int remaining,BigDecimal cost,
        String obligation,String exchange,String date,String event,String action,Integer units,Boolean settledAtEvent,
        String journalAction,BigDecimal amount,String kind,String reference,String fingerprint,boolean disposed,boolean sharedEvent){}
    // One owner-scoped bounded read. Unknown or partial lots never receive a prorated or inferred basis.
    private static Map<Long,String> acquisitionCosts(JdbcTemplate db,long uid){
        var rows=db.query("""
            SELECT l.stock_id,l.id,l.source_key,l.initial_units,l.remaining_units,l.cost_amount,
                   l.obligation_id,o.exchange_code,CAST(o.trade_date AS CHAR),
                   e.event_key,e.action,e.units,e.settled_at_event,j.action,j.amount,j.reference_kind,j.reference_id,j.fingerprint,
                   EXISTS(SELECT 1 FROM settlement_lot_events d WHERE d.user_id=l.user_id AND d.lot_id=l.id AND d.action='DISPOSE'),
                   EXISTS(SELECT 1 FROM settlement_lot_events other WHERE other.user_id=e.user_id AND other.event_key=e.event_key AND other.lot_id<>e.lot_id)
            FROM settlement_lots l
            LEFT JOIN settlement_obligations o ON o.user_id=l.user_id AND o.id=l.obligation_id
            LEFT JOIN settlement_lot_events e ON e.user_id=l.user_id AND e.lot_id=l.id AND e.action='ACQUIRE'
            LEFT JOIN settlement_journal j ON j.user_id=e.user_id AND j.event_key=e.event_key
            WHERE l.user_id=? AND l.remaining_units>0
            ORDER BY l.stock_id,l.id,e.event_key LIMIT 1001
            """,(rs,n)->new Acquisition(rs.getLong(1),rs.getString(2),rs.getString(3),rs.getInt(4),rs.getInt(5),
                rs.getBigDecimal(6),rs.getString(7),rs.getString(8),rs.getString(9),rs.getString(10),rs.getString(11),
                rs.getObject(12,Integer.class),rs.getObject(13,Boolean.class),rs.getString(14),rs.getBigDecimal(15),
                rs.getString(16),rs.getString(17),rs.getString(18),rs.getBoolean(19),rs.getBoolean(20)),uid);
        if(rows.size()>1000)return Map.of();
        var totals=new HashMap<Long,BigDecimal>();var invalid=new HashSet<Long>();var seen=new HashSet<String>();
        for(var row:rows){
            if(!seen.add(row.lot())||!verifiedAcquisition(row)){
                invalid.add(row.stock());continue;
            }
            totals.merge(row.stock(),row.amount(),BigDecimal::add);
        }
        var result=new HashMap<Long,String>();
        totals.forEach((stock,total)->{if(!invalid.contains(stock)&&total.precision()<=27)result.put(stock,total.toPlainString());});
        return result;
    }
    private static boolean verifiedAcquisition(Acquisition row){
        if(row.cost()==null||row.cost().signum()<=0||row.initial()<=0||row.initial()!=row.remaining()||
            row.disposed()||row.sharedEvent()||row.source()==null||row.event()==null||!"ACQUIRE".equals(row.action())||
            row.units()==null||row.units()!=row.initial()||row.settledAtEvent()==null||
            row.amount()==null||row.amount().compareTo(row.cost())!=0||!"STOCK".equals(row.kind())||
            !Long.toString(row.stock()).equals(row.reference()))return false;
        boolean delivered=row.obligation()==null;
        if(delivered!=row.settledAtEvent())return false;
        if(!delivered&&(row.exchange()==null||!java.util.Set.of("NSE","BSE").contains(row.exchange())||row.date()==null))return false;
        String action=delivered?"DELIVER_SETTLED":"PURCHASE_LOT";
        return action.equals(row.journalAction())&&SettlementFunds.journalFingerprint(action,row.amount(),
            "STOCK",row.reference(),row.source(),Integer.toString(row.initial()),
            delivered?null:row.exchange(),delivered?null:row.date()).equals(row.fingerprint());
    }
    private record Totals(long units,long invalid){private static final Totals ZERO=new Totals(0,0);}
    private static Map<Long,Totals> totals(JdbcTemplate db,String sql,Object[] args){
        var result=new HashMap<Long,Totals>();
        db.query(sql,rs->{result.put(rs.getLong(1),new Totals(rs.getLong(2),rs.getLong(3)));},args);
        return result;
    }
    private static boolean bounded(long units){return units>=0&&units<=MAX_UNITS;}
}
