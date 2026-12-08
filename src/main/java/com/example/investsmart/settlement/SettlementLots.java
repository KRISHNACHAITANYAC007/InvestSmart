package com.example.investsmart.settlement;

import java.math.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

/** Tracks settlement units. Historical weighted-average accounting continues to determine P&L. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class SettlementLots {
    public record Disposal(int settledUnits, int unsettledUnits) {}
    public record Units(long settled, long unsettled) {}
    private final JdbcTemplate db;
    private final SettlementFunds funds;
    private final SettlementCalendar calendar;
    private final Clock clock;

    public SettlementLots(JdbcTemplate db, SettlementFunds funds, SettlementCalendar calendar, Clock clock) {
        this.db = db; this.funds = funds; this.calendar = calendar; this.clock = clock;
    }

    /** Shared user-lock boundary for new legacy acquisitions/reservations. Existing dispositions are not migrated.
     * Explicit catalog identities only; unresolved historical aliases require separate review.
     */
    public void requireLegacyAcquisition(long owner,long stock){
        // Admission must lock the existing user row, not capture opening balances or holdings.
        // In particular basket/AMO admission deliberately rejects an uninitialized settlement account.
        if(!org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("Listing admission requires a financial transaction.");
        if(!Long.valueOf(owner).equals(db.queryForObject("SELECT id FROM users WHERE id=? FOR UPDATE",Long.class,owner)))
            throw new IllegalArgumentException("Account unavailable.");
        var matches=db.queryForList("""
            SELECT e.id FROM paper_listed_executions e JOIN stocks s ON s.id=?
            WHERE e.user_id=? AND (e.isin=UPPER(s.isin) OR
                UPPER(s.instrument_key)=CONCAT('NSE_EQ|',e.isin) OR
                UPPER(s.instrument_key)=CONCAT('BSE_EQ|',e.isin))
            LIMIT 1 FOR UPDATE
            """,String.class,stock,owner);
        if(matches.isEmpty())matches=db.queryForList("""
            SELECT e.id FROM paper_listed_pending e JOIN stocks s ON s.id=?
            WHERE e.user_id=? AND (e.isin=UPPER(s.isin) OR UPPER(s.instrument_key)=CONCAT('NSE_EQ|',e.isin) OR UPPER(s.instrument_key)=CONCAT('BSE_EQ|',e.isin))
            LIMIT 1 FOR UPDATE
            """,String.class,stock,owner);
        if(!matches.isEmpty())throw new IllegalArgumentException("Listed investment history conflicts with legacy equity acquisition.");
    }

    /** Invoke before changing aggregate holdings, so capture cannot treat the new units as opening stock. */
    public String purchase(long userId, String event, String source, long stockId, int units, BigDecimal cost,
                           String exchange, LocalDate tradeDate) {
        return acquire(userId, event, source, stockId, units, cost, exchange, tradeDate, false);
    }

    /** Provider-confirmed listing/allocation transfer; no cash is debited by this method. */
    public String deliverSettled(long userId, String event, String source, long stockId, int units, BigDecimal cost) {
        return acquire(userId, event, source, stockId, units, cost, null, null, true);
    }

    public Units units(long userId, long stockId) {
        funds.lock(userId);
        long settled = 0, unsettled = 0;
        for (var row : db.queryForList("SELECT settled,remaining_units FROM settlement_lots WHERE user_id=? AND stock_id=?", userId, stockId)) {
            if ((Boolean)row.get("settled")) settled += ((Number)row.get("remaining_units")).longValue();
            else unsettled += ((Number)row.get("remaining_units")).longValue();
        }
        return new Units(settled, unsettled);
    }

    /** Internal opening reservation; durable terminal closure releases only its linked reservation.
     * All pending equity sells are conservatively assumed to need delivered shares.
     * Legacy opening snapshots are not independently reviewed delivery evidence.
     */
    public record Collateral(String id,long ownerId,long stockId,String referenceId,int units){}
    public long protectedUnits(long owner,long stock){
        funds.lock(owner);
        return db.queryForObject("SELECT COALESCE(SUM(s.units),0) FROM paper_share_collateral s WHERE s.user_id=? AND s.stock_id=? AND NOT EXISTS(SELECT 1 FROM paper_secured_option_closures c WHERE c.user_id=s.user_id AND c.position_id=s.reference_id AND c.share_collateral_id=s.id AND c.kind='COVERED_CALL') AND NOT EXISTS(SELECT 1 FROM paper_secured_option_expiries e WHERE e.user_id=s.user_id AND e.position_id=s.reference_id AND e.share_collateral_id=s.id AND e.kind='COVERED_CALL') AND NOT EXISTS(SELECT 1 FROM paper_secured_option_assignments a WHERE a.user_id=s.user_id AND a.position_id=s.reference_id AND a.share_collateral_id=s.id AND a.stock_id=s.stock_id AND a.kind='COVERED_CALL' AND a.shares_delivered=s.units)",Long.class,owner,stock);
    }
    public Collateral reserveDeliveredCollateral(long owner,long stock,String reference,int quantity){
        validUnits(stock,quantity);
        if(owner<1||quantity>1000000||reference==null||!reference.matches("[a-z0-9-]{16,80}"))
            throw new IllegalArgumentException("Invalid share collateral identity.");
        funds.lock(owner);
        var prior=db.query("SELECT id,user_id,stock_id,reference_id,units FROM paper_share_collateral WHERE user_id=? AND reference_id=? FOR UPDATE",
            (rs,n)->new Collateral(rs.getString(1),rs.getLong(2),rs.getLong(3),rs.getString(4),rs.getInt(5)),owner,reference);
        if(!prior.isEmpty()){
            var p=prior.getFirst();
            if(p.stockId()!=stock||p.units()!=quantity)throw new IllegalArgumentException("Share collateral reference already used with different details.");
            return p;
        }
        long delivered=db.queryForObject("SELECT COALESCE(SUM(remaining_units),0) FROM settlement_lots WHERE user_id=? AND stock_id=? AND settled=TRUE AND cost_amount IS NOT NULL",Long.class,owner,stock);
        long aggregate=db.queryForObject("SELECT COALESCE(SUM(quantity),0) FROM holdings WHERE user_id=? AND stock_id=?",Long.class,owner,stock);
        var held=units(owner,stock);
        if(aggregate!=held.settled()+held.unsettled())throw new IllegalArgumentException("Holding and settlement lots do not reconcile.");
        long pending=db.queryForObject("SELECT COALESCE(SUM(units),0) FROM equity_pending_orders WHERE user_id=? AND stock_id=? AND side='SELL' AND status='PENDING'",Long.class,owner,stock);
        pending+=db.queryForObject("SELECT COALESCE(SUM(reserved_units),0) FROM paper_tickets WHERE user_id=? AND stock_id=? AND position_id IS NULL AND status IN ('PENDING','TRIGGERED','PART_FILLED')",Long.class,owner,stock);
        if(delivered-protectedUnits(owner,stock)-pending<quantity)
            throw new IllegalArgumentException("Insufficient unreserved reviewed delivered shares.");
        String id=UUID.randomUUID().toString();
        db.update("INSERT INTO paper_share_collateral(id,user_id,stock_id,reference_id,units,created_at) VALUES(?,?,?,?,?,?)",id,owner,stock,reference,quantity,Timestamp.from(clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS)));
        return new Collateral(id,owner,stock,reference,quantity);
    }

    /** Frozen disposition events retain the original BTST dependencies after a delivery clears. */
    public List<String> unsettledDeliveries(long userId, String disposalEvent) {
        funds.lock(userId);
        return db.queryForList("SELECT DISTINCT l.obligation_id FROM settlement_lot_events e JOIN settlement_lots l ON l.id=e.lot_id AND l.user_id=e.user_id WHERE e.user_id=? AND e.event_key=? AND e.action='DISPOSE' AND e.settled_at_event=FALSE AND l.obligation_id IS NOT NULL ORDER BY l.obligation_id", String.class, userId, disposalEvent);
    }

    /** Caller must enforce shared pending-sell reservations before invoking. Settled lots are sold first. */
    public Disposal dispose(long userId, String event, long stockId, int units) {
        validUnits(stockId, units); funds.lock(userId);
        if (!funds.journal(userId, event, "DISPOSE", BigDecimal.valueOf(units).setScale(2), "STOCK", Long.toString(stockId))) {
            int settled = 0, unsettled = 0;
            for (var row : db.queryForList("SELECT units,settled_at_event FROM settlement_lot_events WHERE user_id=? AND event_key=? AND action='DISPOSE'", userId, event)) {
                if ((Boolean)row.get("settled_at_event")) settled += ((Number)row.get("units")).intValue();
                else unsettled += ((Number)row.get("units")).intValue();
            }
            if ((long)settled + unsettled != units) throw new IllegalStateException("Disposal journal does not reconcile.");
            return new Disposal(settled, unsettled);
        }
        var rows = db.queryForList("SELECT id,remaining_units,settled,cost_amount FROM settlement_lots WHERE user_id=? AND stock_id=? AND remaining_units>0 ORDER BY settled DESC,created_at,id", userId, stockId);
        long available = rows.stream().mapToLong(row -> ((Number)row.get("remaining_units")).longValue()).sum();
        long pledged=protectedUnits(userId,stockId);
        long eligible=rows.stream().filter(row->Boolean.TRUE.equals(row.get("settled"))&&row.get("cost_amount")!=null)
            .mapToLong(row->((Number)row.get("remaining_units")).longValue()).sum();
        if(pledged>eligible)throw new IllegalStateException("Delivered-share collateral does not reconcile.");
        if (available-pledged < units) throw new IllegalArgumentException("Insufficient unreserved settlement lots for this account and listing.");
        long freeEligible=eligible-pledged;
        int left = units, settled = 0, unsettled = 0;
        for (var row : rows) {
            int take = Math.min(left, ((Number)row.get("remaining_units")).intValue());
            boolean cleared = (Boolean)row.get("settled");
            if(cleared&&row.get("cost_amount")!=null){take=(int)Math.min(take,freeEligible);freeEligible-=take;}
            if(take==0)continue;
            db.update("UPDATE settlement_lots SET remaining_units=remaining_units-? WHERE id=? AND user_id=?", take, row.get("id"), userId);
            db.update("INSERT INTO settlement_lot_events(user_id,event_key,lot_id,action,units,settled_at_event) VALUES(?,?,?,?,?,?)", userId, event, row.get("id"), "DISPOSE", take, cleared);
            if (cleared) settled += take; else unsettled += take;
            left -= take;
            if (left == 0) break;
        }
        if(left!=0)throw new IllegalStateException("Share collateral disposal did not reconcile.");
        return new Disposal(settled, unsettled);
    }

    /** Consume only known-cost delivered lots under the exact terminal assignment and shared user lock.
     * The caller inserts the reviewed terminal row in this same transaction before disposing the shares.
     * The row and all accounting/holding/order changes roll back together on any failure.
     */
    public void disposeAssignedCollateral(long owner,String position,String share,long stock,int quantity){
        validUnits(stock,quantity);funds.lock(owner);
        if(db.queryForObject("""
            SELECT COUNT(*) FROM paper_secured_option_assignments a
            JOIN paper_share_collateral s ON s.id=a.share_collateral_id AND s.user_id=a.user_id AND s.reference_id=a.position_id AND s.stock_id=a.stock_id AND s.units=a.shares_delivered
            WHERE a.user_id=? AND a.position_id=? AND a.share_collateral_id=? AND a.stock_id=? AND a.kind='COVERED_CALL' AND a.shares_delivered=?
            """,Integer.class,owner,position,share,stock,quantity)!=1)
            throw new IllegalArgumentException("Exact reviewed terminal share transfer is required.");
        String event="ASSIGNED_LOTS:"+position;
        if(!funds.journal(owner,event,"DISPOSE",BigDecimal.valueOf(quantity).setScale(2),"STOCK",Long.toString(stock),share)){
            long done=db.queryForObject("SELECT COALESCE(SUM(units),0) FROM settlement_lot_events WHERE user_id=? AND event_key=? AND action='DISPOSE' AND settled_at_event=TRUE",Long.class,owner,event);
            if(done!=quantity)throw new IllegalStateException("Assignment lot journal does not reconcile.");
            return;
        }
        var rows=db.queryForList("SELECT id,remaining_units FROM settlement_lots WHERE user_id=? AND stock_id=? AND settled=TRUE AND cost_amount IS NOT NULL AND remaining_units>0 ORDER BY created_at,id",owner,stock);
        long eligible=rows.stream().mapToLong(row->((Number)row.get("remaining_units")).longValue()).sum();
        long protectedRemaining=protectedUnits(owner,stock);
        if(eligible-protectedRemaining<quantity)throw new IllegalStateException("Insufficient reviewed delivered lots for assigned transfer.");
        int left=quantity;
        for(var row:rows){
            int take=Math.min(left,((Number)row.get("remaining_units")).intValue());
            if(db.update("UPDATE settlement_lots SET remaining_units=remaining_units-? WHERE id=? AND user_id=? AND remaining_units>=?",take,row.get("id"),owner,take)!=1)
                throw new IllegalStateException("Assigned lot changed.");
            db.update("INSERT INTO settlement_lot_events(user_id,event_key,lot_id,action,units,settled_at_event) VALUES(?,?,?,?,?,TRUE)",owner,event,row.get("id"),"DISPOSE",take);
            left-=take;if(left==0)break;
        }
        if(left!=0)throw new IllegalStateException("Assignment lot transfer did not reconcile.");
    }

    private String acquire(long userId, String event, String source, long stockId, int units, BigDecimal cost,
                           String exchange, LocalDate tradeDate, boolean cleared) {
        validUnits(stockId, units);
        if (source == null || source.isBlank() || source.length() > 160 || source.chars().anyMatch(Character::isISOControl)) throw new IllegalArgumentException("A bounded lot source is required.");
        if (cost == null || cost.signum() <= 0) throw new IllegalArgumentException("A positive acquisition cost is required.");
        try { cost = cost.setScale(2, RoundingMode.UNNECESSARY); }
        catch (ArithmeticException invalid) { throw new IllegalArgumentException("Acquisition cost cannot be rounded during accounting."); }
        if (cost.precision() > 19) throw new IllegalArgumentException("Acquisition cost exceeds the supported range.");
        if (!cleared && (exchange == null || !Set.of("NSE","BSE").contains(exchange) || tradeDate == null)) throw new IllegalArgumentException("Verified equity listing exchange and trade date are required.");
        funds.lock(userId);
        if (!funds.journal(userId, event, cleared ? "DELIVER_SETTLED" : "PURCHASE_LOT", cost, "STOCK", Long.toString(stockId), source, Integer.toString(units), exchange, tradeDate == null ? null : tradeDate.toString())) {
            return db.queryForObject("SELECT id FROM settlement_lots WHERE user_id=? AND source_key=?", String.class, userId, source);
        }
        String obligation = null;
        if (!cleared) {
            var next = calendar.next(exchange, "EQUITY", tradeDate);
            if ("TRADING_CLOSED".equals(next.status())) throw new IllegalArgumentException("Reviewed calendar marks this trading date closed.");
            obligation = UUID.randomUUID().toString();
            db.update("INSERT INTO settlement_obligations(id,user_id,source_key,exchange_code,segment_code,trade_date,obligation_kind,credit_policy,amount,remaining_credit,status,calendar_version,expected_date,cutoff_at,created_at) VALUES(?,?,?,?,?,?,?,?,0,0,?,?,?,?,?)", obligation, userId, "DELIVERY:" + UUID.randomUUID(), exchange, "EQUITY", tradeDate, "EQUITY_DELIVERY", "NONE", "PENDING", next.versionId(), next.expectedDate(), next.simulationCutoff() == null ? null : Timestamp.from(next.simulationCutoff()), Timestamp.from(clock.instant()));
        }
        String id = UUID.randomUUID().toString();
        db.update("INSERT INTO settlement_lots(id,user_id,stock_id,source_key,obligation_id,initial_units,remaining_units,settled,cost_amount,created_at) VALUES(?,?,?,?,?,?,?,?,?,?)", id, userId, stockId, source, obligation, units, units, cleared, cost, Timestamp.from(clock.instant()));
        db.update("INSERT INTO settlement_lot_events(user_id,event_key,lot_id,action,units,settled_at_event) VALUES(?,?,?,?,?,?)", userId, event, id, "ACQUIRE", units, cleared);
        return id;
    }

    private static void validUnits(long stockId, int units) {
        if (stockId < 1 || units < 1) throw new IllegalArgumentException("A listing and positive whole units are required.");
    }
}
