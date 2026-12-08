package com.example.investsmart.investment;

import java.math.BigDecimal;
import org.springframework.jdbc.core.JdbcTemplate;

/** Saved balance projection with wallet, row-shape and active allocation evidence, not full journal reconciliation. */
public record SavedCashPortfolioEvidence(String status,boolean completeFinancialHistory,Amounts amounts) {
    public record Amounts(String settledCash,String reusableCredit,String restrictedCredit,String reservedCash,
        String cashDebt,String purchasableCash,String withdrawableCash,long pendingCashObligations,long pendingDeliveryObligations){}
    private record Credits(BigDecimal reusable,BigDecimal restricted,long cashCount,long deliveryCount,long invalid){}
    private record Allocations(BigDecimal reserved,long invalid){}
    private static SavedCashPortfolioEvidence unavailable(String status){
        return new SavedCashPortfolioEvidence(status,false,null);
    }
    static SavedCashPortfolioEvidence read(JdbcTemplate db,long uid){
        var balances=db.queryForList("SELECT settled_cash FROM settlement_accounts WHERE user_id=?",BigDecimal.class,uid);
        if(balances.size()!=1)return unavailable("UNINITIALIZED");
        var credits=db.query("""
            SELECT COALESCE(SUM(CASE WHEN status='PENDING' AND credit_policy='REUSABLE' THEN remaining_credit ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN status='PENDING' AND credit_policy='RESTRICTED' THEN remaining_credit ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN status='PENDING' AND obligation_kind='CASH_CREDIT' THEN 1 ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN status='PENDING' AND obligation_kind='EQUITY_DELIVERY' THEN 1 ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN amount<0 OR remaining_credit<0 OR remaining_credit>amount
                    OR status NOT IN ('PENDING','SETTLED')
                    OR (status='SETTLED' AND remaining_credit<>0)
                    OR obligation_kind NOT IN ('CASH_CREDIT','EQUITY_DELIVERY')
                    OR (obligation_kind='CASH_CREDIT' AND credit_policy NOT IN ('REUSABLE','RESTRICTED'))
                    OR (obligation_kind='EQUITY_DELIVERY' AND (credit_policy<>'NONE' OR amount<>0 OR remaining_credit<>0))
                    THEN 1 ELSE 0 END),0)
            FROM settlement_obligations WHERE user_id=?
            """,(rs,n)->new Credits(rs.getBigDecimal(1),rs.getBigDecimal(2),rs.getLong(3),rs.getLong(4),rs.getLong(5)),uid).getFirst();
        var allocations=db.query("""
            SELECT COALESCE(SUM(remaining_amount),0),
                COALESCE(SUM(CASE WHEN amount<=0 OR remaining_amount<0 OR remaining_amount>amount
                    OR (remaining_amount>0 AND status<>'RESERVED') OR (remaining_amount=0 AND status<>'CLOSED')
                    THEN 1 ELSE 0 END),0)
            FROM settlement_allocations WHERE user_id=?
            """,(rs,n)->new Allocations(rs.getBigDecimal(1),rs.getLong(2)),uid).getFirst();
        BigDecimal settled=balances.getFirst(),wallet=db.queryForObject("SELECT virtual_balance FROM users WHERE id=?",BigDecimal.class,uid);
        if(settled==null||wallet==null||credits.invalid()!=0||allocations.invalid()!=0||
            credits.reusable().signum()<0||credits.restricted().signum()<0||allocations.reserved().signum()<0||
            credits.cashCount()>10000000000L||credits.deliveryCount()>10000000000L||
            wallet.compareTo(settled.add(credits.reusable()))!=0||!activeAllocationsReconcile(db,uid))return unavailable("INCOMPLETE_EVIDENCE");
        BigDecimal zero=new BigDecimal("0.00");
        try{
            return new SavedCashPortfolioEvidence("SAVED_BALANCE_PROJECTION",false,new Amounts(
                money(settled),money(credits.reusable()),money(credits.restricted()),money(allocations.reserved()),
                money(settled.negate().max(zero)),money(settled.signum()<0?zero:settled.add(credits.reusable())),
                money(settled.max(zero)),credits.cashCount(),credits.deliveryCount()));
        }catch(ArithmeticException invalid){return unavailable("INCOMPLETE_EVIDENCE");}
    }
    private record Allocation(String source,BigDecimal amount,BigDecimal remaining,BigDecimal reserved,
        BigDecimal resolved,long invalid){}
    // Active reservation history only. Opening captures have a saved baseline rather than a RESERVE event.
    // The separate wallet projection is not a certification of the historical opening balance.
    private static boolean activeAllocationsReconcile(JdbcTemplate db,long uid){
        var rows=db.query("""
            SELECT a.source_key,a.amount,a.remaining_amount,
                COALESCE(SUM(CASE WHEN e.action='RESERVE' THEN e.amount ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN e.action IN ('SPEND','RELEASE') THEN e.amount ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN
                    (a.source_key NOT IN ('SETTLED','OPENING_SETTLED') AND
                        (o.id IS NULL OR o.obligation_kind<>'CASH_CREDIT' OR o.credit_policy<>'REUSABLE'))
                    OR (e.event_key IS NOT NULL AND (e.amount<=0 OR e.action NOT IN ('RESERVE','SPEND','RELEASE')
                        OR j.event_key IS NULL OR j.action<>e.action OR j.reference_kind IS NULL OR j.reference_kind<>a.reference_kind
                        OR j.reference_id IS NULL OR j.reference_id<>a.reference_id OR j.amount<e.amount))
                    THEN 1 ELSE 0 END),0)
            FROM settlement_allocations a
            LEFT JOIN settlement_obligations o ON o.user_id=a.user_id AND o.id=a.source_key
            LEFT JOIN settlement_allocation_events e ON e.user_id=a.user_id AND e.allocation_id=a.id
            LEFT JOIN settlement_journal j ON j.user_id=e.user_id AND j.event_key=e.event_key
            WHERE a.user_id=? AND a.remaining_amount>0
            GROUP BY a.id,a.source_key,a.amount,a.remaining_amount
            ORDER BY a.id LIMIT 1001
            """,(rs,n)->new Allocation(rs.getString(1),rs.getBigDecimal(2),rs.getBigDecimal(3),
                rs.getBigDecimal(4),rs.getBigDecimal(5),rs.getLong(6)),uid);
        if(rows.size()>1000)return false;
        for(var row:rows){
            if(row.invalid()!=0)return false;
            boolean opening="OPENING_SETTLED".equals(row.source());
            if(opening?row.reserved().signum()!=0:row.reserved().compareTo(row.amount())!=0)return false;
            if(row.amount().subtract(row.resolved()).compareTo(row.remaining())!=0)return false;
        }
        // Reconcile the complete set of slices for any journal event touching an active reservation,
        // even when other slices of the same event are already closed. No cross-owner lookup.
        var events=db.query("""
            SELECT j.action,j.amount,j.reference_kind,j.reference_id,j.fingerprint,
                SUM(e.amount),SUM(CASE WHEN a.id IS NULL OR e.amount<=0 OR e.action<>j.action
                    OR a.reference_kind<>j.reference_kind OR a.reference_id<>j.reference_id THEN 1 ELSE 0 END)
            FROM settlement_journal j
            JOIN settlement_allocation_events e ON e.user_id=j.user_id AND e.event_key=j.event_key
            LEFT JOIN settlement_allocations a ON a.user_id=e.user_id AND a.id=e.allocation_id
            WHERE j.user_id=? AND EXISTS (
                SELECT 1 FROM settlement_allocation_events touched
                JOIN settlement_allocations active ON active.user_id=touched.user_id AND active.id=touched.allocation_id
                WHERE touched.user_id=j.user_id AND touched.event_key=j.event_key AND active.remaining_amount>0)
            GROUP BY j.event_key,j.action,j.amount,j.reference_kind,j.reference_id,j.fingerprint
            ORDER BY j.event_key LIMIT 1001
            """,(rs,n)->new AllocationJournal(rs.getString(1),rs.getBigDecimal(2),rs.getString(3),rs.getString(4),
                rs.getString(5),rs.getBigDecimal(6),rs.getLong(7)),uid);
        if(events.size()>1000)return false;
        for(var event:events){
            if(event.invalid()!=0||event.amount()==null||event.slices()==null||event.amount().signum()<=0||
                event.amount().compareTo(event.slices())!=0||event.kind()==null||event.reference()==null)return false;
            if("RESERVE".equals(event.action())){
                if(!matches(event,"true")&&!matches(event,"false"))return false;
            }else if(!java.util.Set.of("SPEND","RELEASE").contains(event.action())||!matches(event))return false;
        }
        return true;
    }
    private record AllocationJournal(String action,BigDecimal amount,String kind,String reference,String fingerprint,
        BigDecimal slices,long invalid){}
    private static boolean matches(AllocationJournal event,String... extra){
        return com.example.investsmart.settlement.SettlementFunds.journalFingerprint(
            event.action(),event.amount(),event.kind(),event.reference(),extra).equals(event.fingerprint());
    }
    private static String money(BigDecimal value){
        var exact=value.setScale(2);
        if(exact.precision()>27)throw new ArithmeticException("Unsupported saved amount range");
        return exact.toPlainString();
    }
}
