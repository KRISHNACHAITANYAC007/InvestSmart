package com.example.investsmart.investment;

import java.math.BigDecimal;
import org.springframework.jdbc.core.JdbcTemplate;

/** Saved balance projection with wallet, row-shape and bounded allocation evidence, not full journal reconciliation. */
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
        if(!boundedHistory(db,uid))return unavailable("INCOMPLETE_EVIDENCE");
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
            wallet.compareTo(settled.add(credits.reusable()))!=0||!allocationsReconcile(db,uid)||!SavedOrderReservationEvidence.reconciles(db,uid)||!SavedProductCashIdentity.reconciles(db,uid)||!SavedPaperFeeCashEvidence.reconciles(db,uid)||!SavedFundingChronology.reconciles(db,uid)||!creditOriginsReconcile(db,uid)||!SavedDeliveryEvidence.reconciles(db,uid)||!SavedDeliveryEvidence.dependenciesReconcile(db,uid)||!SavedTerminalSettlementEvidence.reconciles(db,uid)||!SavedCashConservation.reconciles(db,uid,settled.add(credits.reusable()).add(credits.restricted()).add(allocations.reserved())))return unavailable("INCOMPLETE_EVIDENCE");
        BigDecimal zero=new BigDecimal("0.00");
        try{
            return new SavedCashPortfolioEvidence("SAVED_BALANCE_PROJECTION",false,new Amounts(
                money(settled),money(credits.reusable()),money(credits.restricted()),money(allocations.reserved()),
                money(settled.negate().max(zero)),money(settled.signum()<0?zero:settled.add(credits.reusable())),
                money(settled.max(zero)),credits.cashCount(),credits.deliveryCount()));
        }catch(ArithmeticException invalid){return unavailable("INCOMPLETE_EVIDENCE");}
    }
    /** Bound owner history before grouped joins, not merely the number of rows returned by them. */
    private static boolean boundedHistory(JdbcTemplate db,long uid){
        return Boolean.TRUE.equals(db.queryForObject("""
            SELECT CASE WHEN
                EXISTS(SELECT 1 FROM settlement_journal WHERE user_id=? LIMIT 1 OFFSET 1000)
                OR EXISTS(SELECT 1 FROM settlement_obligations WHERE user_id=? LIMIT 1 OFFSET 1000)
                OR EXISTS(SELECT 1 FROM settlement_allocations WHERE user_id=? LIMIT 1 OFFSET 1000)
                OR EXISTS(SELECT 1 FROM settlement_dependencies WHERE user_id=? LIMIT 1 OFFSET 1000)
                OR EXISTS(SELECT 1 FROM settlement_allocation_events WHERE user_id=? LIMIT 1 OFFSET 10000)
                OR EXISTS(SELECT 1 FROM settlement_lot_events WHERE user_id=? LIMIT 1 OFFSET 10000)
                OR EXISTS(SELECT 1 FROM settlement_lots WHERE user_id=? LIMIT 1 OFFSET 10000)
                OR EXISTS(SELECT 1 FROM option_orders WHERE user_id=? LIMIT 1 OFFSET 1000)
                OR EXISTS(SELECT 1 FROM paper_intraday_events WHERE user_id=? LIMIT 1 OFFSET 1000)
                OR EXISTS(SELECT 1 FROM paper_finance_events WHERE user_id=? LIMIT 1 OFFSET 1000)
                OR EXISTS(SELECT 1 FROM paper_tickets WHERE user_id=? LIMIT 1 OFFSET 1000)
                OR EXISTS(SELECT 1 FROM paper_fills WHERE user_id=? LIMIT 1 OFFSET 1000)
                OR EXISTS(SELECT 1 FROM paper_amo_queue WHERE user_id=? LIMIT 1 OFFSET 1000)
                OR EXISTS(SELECT 1 FROM paper_basket_legs WHERE user_id=? LIMIT 1 OFFSET 1000)
                OR EXISTS(SELECT 1 FROM paper_fills f JOIN paper_tickets t ON t.id=f.ticket_id WHERE t.user_id=? LIMIT 1 OFFSET 1000)
                THEN FALSE ELSE TRUE END
            """,Boolean.class,uid,uid,uid,uid,uid,uid,uid,uid,uid,uid,uid,uid,uid,uid,uid));
    }
    private record Allocation(String source,BigDecimal amount,BigDecimal remaining,BigDecimal reserved,
        BigDecimal resolved,long invalid){}
    // Bounded active and closed reservation history. Opening captures have a saved baseline rather than a RESERVE event.
    // The separate wallet projection is not a certification of the historical opening balance.
    private static boolean allocationsReconcile(JdbcTemplate db,long uid){
        var rows=db.query("""
            SELECT a.source_key,a.amount,a.remaining_amount,
                COALESCE(SUM(CASE WHEN e.action='RESERVE' THEN e.amount ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN e.action IN ('SPEND','RELEASE') THEN e.amount ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN
                    (a.source_key NOT IN ('SETTLED','OPENING_SETTLED') AND
                        (o.id IS NULL OR o.obligation_kind<>'CASH_CREDIT' OR o.credit_policy<>'REUSABLE'))
                    OR (a.source_key='OPENING_SETTLED' AND (opening.user_id IS NULL OR a.created_at<>opening.initialized_at
                        OR a.reference_kind NOT IN ('EQUITY_ORDER','OPTION_ORDER','PAPER_TICKET','IPO_APPLICATION')))
                    OR (e.event_key IS NOT NULL AND (e.amount<=0 OR e.action NOT IN ('RESERVE','SPEND','RELEASE')
                        OR j.event_key IS NULL OR j.action<>e.action OR j.reference_kind IS NULL OR j.reference_kind<>a.reference_kind
                        OR j.reference_id IS NULL OR j.reference_id<>a.reference_id OR j.amount<e.amount))
                    THEN 1 ELSE 0 END),0)
            FROM settlement_allocations a
            LEFT JOIN settlement_accounts opening ON opening.user_id=a.user_id
            LEFT JOIN settlement_obligations o ON o.user_id=a.user_id AND o.id=a.source_key
            LEFT JOIN settlement_allocation_events e ON e.user_id=a.user_id AND e.allocation_id=a.id
            LEFT JOIN settlement_journal j ON j.user_id=e.user_id AND j.event_key=e.event_key
            WHERE a.user_id=?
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
        // Reconcile every funding journal with its complete set of slices, including closed allocations.
        // A journal with no slices is contradictory, as is an event with no owned allocation/journal.
        var events=db.query("""
            SELECT j.action,j.amount,j.reference_kind,j.reference_id,j.fingerprint,
                SUM(e.amount),SUM(CASE WHEN e.event_key IS NULL OR a.id IS NULL OR e.amount<=0 OR e.action<>j.action
                    OR a.reference_kind<>j.reference_kind OR a.reference_id<>j.reference_id THEN 1 ELSE 0 END),
                SUM(CASE WHEN a.source_key NOT IN ('SETTLED','OPENING_SETTLED') THEN e.amount ELSE 0 END)
            FROM settlement_journal j
            LEFT JOIN settlement_allocation_events e ON e.user_id=j.user_id AND e.event_key=j.event_key
            LEFT JOIN settlement_allocations a ON a.user_id=e.user_id AND a.id=e.allocation_id
            WHERE j.user_id=? AND j.action IN ('RESERVE','SPEND','RELEASE')
            GROUP BY j.event_key,j.action,j.amount,j.reference_kind,j.reference_id,j.fingerprint
            ORDER BY j.event_key LIMIT 1001
            """,(rs,n)->new AllocationJournal(rs.getString(1),rs.getBigDecimal(2),rs.getString(3),rs.getString(4),
                rs.getString(5),rs.getBigDecimal(6),rs.getLong(7),rs.getBigDecimal(8)),uid);
        if(events.size()>1000)return false;
        if(Boolean.TRUE.equals(db.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM settlement_allocation_events e
                LEFT JOIN settlement_allocations a ON a.user_id=e.user_id AND a.id=e.allocation_id
                LEFT JOIN settlement_journal j ON j.user_id=e.user_id AND j.event_key=e.event_key
                WHERE e.user_id=? AND (a.id IS NULL OR j.event_key IS NULL))
            """,Boolean.class,uid)))return false;
        for(var event:events){
            if(event.invalid()!=0||event.amount()==null||event.slices()==null||event.amount().signum()<=0||
                event.amount().compareTo(event.slices())!=0||event.kind()==null||event.reference()==null)return false;
            if("RESERVE".equals(event.action())){
                if(!matches(event,"true")&&(event.reusableSlices()==null||event.reusableSlices().signum()!=0||!matches(event,"false")))return false;
            }else if(!java.util.Set.of("SPEND","RELEASE").contains(event.action())||!matches(event))return false;
        }
        return true;
    }
    private record AllocationJournal(String action,BigDecimal amount,String kind,String reference,String fingerprint,
        BigDecimal slices,long invalid,BigDecimal reusableSlices){}
    private static boolean matches(AllocationJournal event,String... extra){
        return com.example.investsmart.settlement.SettlementFunds.journalFingerprint(
            event.action(),event.amount(),event.kind(),event.reference(),extra).equals(event.fingerprint());
    }
    private record PendingCredit(String source,String exchange,String segment,String date,String policy,
        BigDecimal amount,BigDecimal remaining,BigDecimal allocated,BigDecimal returned,long allocations,String status){}
    /** Verify original cash credits, pending or settled; only pending reusable balances use all release slices.
     * Restricted credits must not fund reservations. Opening balances remain uncertified.
     */
    private static boolean creditOriginsReconcile(JdbcTemplate db,long uid){
        var rows=db.query("""
            SELECT o.source_key,o.exchange_code,o.segment_code,CAST(o.trade_date AS CHAR),o.credit_policy,
                o.amount,o.remaining_credit,COALESCE(SUM(a.amount),0),
                COALESCE(SUM(released.amount),0),COUNT(a.id),o.status
            FROM settlement_obligations o
            LEFT JOIN settlement_allocations a ON a.user_id=o.user_id AND a.source_key=o.id
            LEFT JOIN (
                SELECT allocation_id,SUM(amount) AS amount
                FROM settlement_allocation_events WHERE user_id=? AND action='RELEASE'
                GROUP BY allocation_id
            ) released ON released.allocation_id=a.id
            WHERE o.user_id=? AND o.obligation_kind='CASH_CREDIT'
            GROUP BY o.id,o.source_key,o.exchange_code,o.segment_code,o.trade_date,o.credit_policy,o.amount,o.remaining_credit,o.status
            ORDER BY o.id LIMIT 1001
            """,(rs,n)->new PendingCredit(rs.getString(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),
                rs.getBigDecimal(6),rs.getBigDecimal(7),rs.getBigDecimal(8),rs.getBigDecimal(9),rs.getLong(10),rs.getString(11)),uid,uid);
        if(rows.size()>1000)return false;
        if(rows.isEmpty())return db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='PENDING_CREDIT'",Long.class,uid)==0;
        var expected=new java.util.HashMap<String,BigDecimal>();
        for(var row:rows){
            if(row.source()==null||row.source().isBlank()||row.exchange()==null||row.segment()==null||row.date()==null||
                row.amount().signum()<=0||row.allocated().signum()<0||row.returned().signum()<0||
                row.returned().compareTo(row.allocated())>0)return false;
            if("RESTRICTED".equals(row.policy())){
                if(row.allocations()!=0||("PENDING".equals(row.status())&&row.remaining().compareTo(row.amount())!=0))return false;
            }else if(!"REUSABLE".equals(row.policy())||
                ("PENDING".equals(row.status())&&row.amount().subtract(row.allocated()).add(row.returned()).compareTo(row.remaining())!=0))return false;
            var fp=com.example.investsmart.settlement.SettlementFunds.journalFingerprint(
                "PENDING_CREDIT",row.amount(),null,null,row.source(),row.exchange(),row.segment(),row.date(),row.policy());
            if(expected.put(fp,row.amount())!=null)return false;
        }
        String in=String.join(",",java.util.Collections.nCopies(expected.size(),"?"));
        Object[] args=new Object[expected.size()+1];args[0]=uid;int i=1;
        for(String fp:expected.keySet())args[i++]=fp;
        var journals=db.query("SELECT fingerprint,amount,reference_kind,reference_id FROM settlement_journal WHERE user_id=? AND action='PENDING_CREDIT' AND fingerprint IN ("+in+") LIMIT 1001",
            (rs,n)->new CreditJournal(rs.getString(1),rs.getBigDecimal(2),rs.getString(3),rs.getString(4)),args);
        if(journals.size()!=expected.size()||db.queryForObject("SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='PENDING_CREDIT'",Long.class,uid)!=expected.size())return false;
        for(var journal:journals){
            var amount=expected.remove(journal.fingerprint());
            if(amount==null||journal.amount()==null||amount.compareTo(journal.amount())!=0||
                journal.kind()!=null||journal.reference()!=null)return false;
        }
        return expected.isEmpty();
    }
    private record CreditJournal(String fingerprint,BigDecimal amount,String kind,String reference){}
    private static String money(BigDecimal value){
        var exact=value.setScale(2);
        if(exact.precision()>27)throw new ArithmeticException("Unsupported saved amount range");
        return exact.toPlainString();
    }
}
