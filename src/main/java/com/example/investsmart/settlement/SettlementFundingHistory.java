package com.example.investsmart.settlement;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;

/** Reconcile the affected owned funding history under the caller's shared user lock. */
final class SettlementFundingHistory {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final JdbcTemplate db;
    SettlementFundingHistory(JdbcTemplate db) { this.db = db; }

    private record Allocation(String source, BigDecimal amount, BigDecimal remaining, String status,
                              BigDecimal reserved, BigDecimal spent, BigDecimal released, BigDecimal before,
                              BigDecimal tied, BigDecimal after, long invalid) {}

    private List<Allocation> allocations(long owner, String key, boolean source) {
        return db.query("""
            SELECT a.source_key,a.amount,a.remaining_amount,a.status,
                COALESCE(SUM(CASE WHEN e.action='RESERVE' THEN e.amount ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN e.action='SPEND' THEN e.amount ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN e.action='RELEASE' THEN e.amount ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN e.action='RELEASE' AND j.occurred_at<o.settled_at THEN e.amount ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN e.action='RELEASE' AND j.occurred_at=o.settled_at THEN e.amount ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN e.action='RELEASE' AND j.occurred_at>o.settled_at THEN e.amount ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN e.event_key IS NOT NULL AND
                    (e.amount<=0 OR e.action NOT IN ('RESERVE','SPEND','RELEASE') OR j.event_key IS NULL
                    OR j.action<>e.action OR j.reference_kind IS NULL OR j.reference_kind<>a.reference_kind
                    OR j.reference_id IS NULL OR j.reference_id<>a.reference_id OR j.amount<e.amount
                    OR (e.action<>'RESERVE' AND j.occurred_at<a.created_at)
                    OR (o.id IS NOT NULL AND j.occurred_at<o.created_at)
                    OR (e.action='RESERVE' AND j.occurred_at>o.settled_at)
                    OR j.amount<>(SELECT COALESCE(SUM(other.amount),0) FROM settlement_allocation_events other
                        WHERE other.user_id=e.user_id AND other.event_key=e.event_key))
                    THEN 1 ELSE 0 END),0)
            FROM settlement_allocations a
            LEFT JOIN settlement_obligations o ON o.user_id=a.user_id AND o.id=a.source_key
            LEFT JOIN settlement_allocation_events e ON e.user_id=a.user_id AND e.allocation_id=a.id
            LEFT JOIN settlement_journal j ON j.user_id=e.user_id AND j.event_key=e.event_key
            WHERE a.user_id=? AND
            """ + (source ? " a.source_key=? " : " a.id=? ") + """
            GROUP BY a.id,a.source_key,a.amount,a.remaining_amount,a.status
            LIMIT 1001
            """,(rs,n)->new Allocation(rs.getString(1),rs.getBigDecimal(2),rs.getBigDecimal(3),rs.getString(4),
                rs.getBigDecimal(5),rs.getBigDecimal(6),rs.getBigDecimal(7),rs.getBigDecimal(8),
                rs.getBigDecimal(9),rs.getBigDecimal(10),rs.getLong(11)),owner,key);
    }

    private void check(Allocation row) {
        if (row.invalid()!=0) throw SettlementFundingInvariant.invalid();
        SettlementFundingInvariant.allocation("OPENING_SETTLED".equals(row.source()),row.amount(),row.remaining(),
                row.status(),row.reserved(),row.spent(),row.released());
    }

    void requireAllocation(long owner, String id) {
        var rows=allocations(owner,id,false);
        if(rows.size()!=1)throw SettlementFundingInvariant.invalid();
        check(rows.getFirst());
        if("OPENING_SETTLED".equals(rows.getFirst().source())&&!Objects.equals(db.queryForObject("""
            SELECT COUNT(*) FROM settlement_allocations a JOIN settlement_accounts o ON o.user_id=a.user_id
            WHERE a.user_id=? AND a.id=? AND a.created_at=o.initialized_at
            AND a.reference_kind IN ('EQUITY_ORDER','OPTION_ORDER','PAPER_TICKET','IPO_APPLICATION')
            """,Long.class,owner,id),1L))throw SettlementFundingInvariant.invalid();
        requireAllocationPrefixes(owner,id,false);
        requireJournals(owner,id,false);
    }

    private record AllocationPrefix(String id,String source,BigDecimal original,BigDecimal remaining,
                                    Timestamp occurred,BigDecimal reserved,BigDecimal resolved) {}

    private void requireAllocationPrefixes(long owner,String key,boolean source) {
        var rows=db.query("""
            SELECT a.id,a.source_key,a.amount,a.remaining_amount,j.occurred_at,
                COALESCE(SUM(CASE WHEN e.action='RESERVE' THEN e.amount ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN e.action IN ('SPEND','RELEASE') THEN e.amount ELSE 0 END),0)
            FROM settlement_allocations a
            LEFT JOIN settlement_allocation_events e ON e.user_id=a.user_id AND e.allocation_id=a.id
            LEFT JOIN settlement_journal j ON j.user_id=e.user_id AND j.event_key=e.event_key
            WHERE a.user_id=? AND
            """+(source?" a.source_key=? ":" a.id=? ")+"""
            GROUP BY a.id,a.source_key,a.amount,a.remaining_amount,j.occurred_at
            ORDER BY a.id,j.occurred_at LIMIT 1001
            """,(rs,n)->new AllocationPrefix(rs.getString(1),rs.getString(2),rs.getBigDecimal(3),
                rs.getBigDecimal(4),rs.getTimestamp(5),rs.getBigDecimal(6),rs.getBigDecimal(7)),owner,key);
        if(rows.isEmpty()||rows.size()>1000)throw SettlementFundingInvariant.invalid();
        Map<String,BigDecimal> balances=new HashMap<>(),expected=new HashMap<>();
        for(var row:rows){
            if(row.occurred()==null&&(row.reserved().signum()!=0||row.resolved().signum()!=0))
                throw SettlementFundingInvariant.invalid();
            var current=balances.getOrDefault(row.id(),"OPENING_SETTLED".equals(row.source())?row.original():ZERO);
            balances.put(row.id(),SettlementFundingInvariant.prefix(current,row.original(),row.reserved(),row.resolved()));
            expected.put(row.id(),row.remaining());
        }
        for(var entry:balances.entrySet())
            if(entry.getValue().compareTo(expected.get(entry.getKey()))!=0)throw SettlementFundingInvariant.invalid();
    }

    private record SourcePrefix(Timestamp occurred,BigDecimal reserved,BigDecimal released) {}

    /** Source usage must never exceed the original proceeds at any strictly ordered timestamp.
     * A release after settlement returns settled cash and cannot fund a new pending allocation.
     */
    private void requireSourcePrefixes(long owner,String id,BigDecimal amount,Timestamp created,Timestamp settled) {
        var rows=db.query("""
            SELECT j.occurred_at,
                SUM(CASE WHEN e.action='RESERVE' THEN e.amount ELSE 0 END),
                SUM(CASE WHEN e.action='RELEASE' THEN e.amount ELSE 0 END)
            FROM settlement_allocations a
            JOIN settlement_allocation_events e ON e.user_id=a.user_id AND e.allocation_id=a.id
            JOIN settlement_journal j ON j.user_id=e.user_id AND j.event_key=e.event_key
            WHERE a.user_id=? AND a.source_key=? AND e.action IN ('RESERVE','RELEASE')
            GROUP BY j.occurred_at ORDER BY j.occurred_at LIMIT 1001
            """,(rs,n)->new SourcePrefix(rs.getTimestamp(1),rs.getBigDecimal(2),rs.getBigDecimal(3)),owner,id);
        if(rows.size()>1000||created==null)throw SettlementFundingInvariant.invalid();
        BigDecimal used=ZERO;
        for(var row:rows){
            if(row.occurred()==null||row.occurred().before(created))throw SettlementFundingInvariant.invalid();
            if(settled!=null&&row.occurred().after(settled)){
                if(row.reserved().signum()!=0)throw SettlementFundingInvariant.invalid();
                continue;
            }
            used=SettlementFundingInvariant.prefix(used,amount,row.reserved(),row.released());
        }
    }

    private record FundingJournal(String action,BigDecimal amount,String kind,String reference,String fingerprint,
                                  BigDecimal slices,long invalid,long creditSlices) {}

    /** Validate complete sibling slices and instruction digests, not only the selected allocation's share. */
    private void requireJournals(long owner,String key,boolean source) {
        var rows=db.query("""
            SELECT j.action,j.amount,j.reference_kind,j.reference_id,j.fingerprint,
                COALESCE(SUM(e.amount),0),
                COALESCE(SUM(CASE WHEN e.event_key IS NULL OR a.id IS NULL OR e.amount<=0
                    OR e.action<>j.action OR a.reference_kind<>j.reference_kind OR a.reference_id<>j.reference_id
                    OR a.source_key IS NULL
                    OR (a.source_key NOT IN ('SETTLED','OPENING_SETTLED') AND
                        (o.id IS NULL OR o.obligation_kind<>'CASH_CREDIT' OR o.credit_policy<>'REUSABLE'
                         OR o.status NOT IN ('PENDING','SETTLED')))
                    THEN 1 ELSE 0 END),0),
                COALESCE(SUM(CASE WHEN a.source_key NOT IN ('SETTLED','OPENING_SETTLED') THEN 1 ELSE 0 END),0)
            FROM settlement_journal j
            JOIN (
                SELECT DISTINCT x.user_id,x.event_key
                FROM settlement_allocations target
                JOIN settlement_allocation_events x ON x.user_id=target.user_id AND x.allocation_id=target.id
                WHERE target.user_id=? AND
                """ + (source ? " target.source_key=? " : " target.id=? ") + """
            ) touched ON touched.user_id=j.user_id AND touched.event_key=j.event_key
            LEFT JOIN settlement_allocation_events e ON e.user_id=j.user_id AND e.event_key=j.event_key
            LEFT JOIN settlement_allocations a ON a.user_id=e.user_id AND a.id=e.allocation_id
            LEFT JOIN settlement_obligations o ON o.user_id=a.user_id AND o.id=a.source_key
            GROUP BY j.event_key,j.action,j.amount,j.reference_kind,j.reference_id,j.fingerprint
            LIMIT 1001
            """,(rs,n)->new FundingJournal(rs.getString(1),rs.getBigDecimal(2),rs.getString(3),rs.getString(4),
                rs.getString(5),rs.getBigDecimal(6),rs.getLong(7),rs.getLong(8)),owner,key);
        if(rows.size()>1000)throw SettlementFundingInvariant.invalid();
        for(var j:rows){
            if(j.invalid()!=0||j.amount()==null||j.amount().signum()<=0||j.kind()==null||j.reference()==null
                    ||j.amount().compareTo(j.slices())!=0)throw SettlementFundingInvariant.invalid();
            if("RESERVE".equals(j.action())){
                boolean reusable=SettlementFunds.journalFingerprint("RESERVE",j.amount(),j.kind(),j.reference(),"true").equals(j.fingerprint());
                boolean settledOnly=j.creditSlices()==0&&SettlementFunds.journalFingerprint("RESERVE",j.amount(),j.kind(),j.reference(),"false").equals(j.fingerprint());
                if(!reusable&&!settledOnly)throw SettlementFundingInvariant.invalid();
            }else if(!Set.of("SPEND","RELEASE").contains(j.action())
                    ||!SettlementFunds.journalFingerprint(j.action(),j.amount(),j.kind(),j.reference()).equals(j.fingerprint()))
                throw SettlementFundingInvariant.invalid();
        }
    }

    void requireSource(long owner,String id) {
        var rows=db.queryForList("SELECT * FROM settlement_obligations WHERE user_id=? AND id=?",owner,id);
        if(rows.size()!=1)throw SettlementFundingInvariant.invalid();
        requireSource(owner,rows.getFirst());
    }

    void requireSource(long owner,Map<String,Object> row) {
        String id=(String)row.get("id"), kind=(String)row.get("obligation_kind"), policy=(String)row.get("credit_policy");
        String status=(String)row.get("status");
        if(!"CASH_CREDIT".equals(kind))throw SettlementFundingInvariant.invalid();
        BigDecimal amount=(BigDecimal)row.get("amount"), remaining=(BigDecimal)row.get("remaining_credit");
        boolean pending="PENDING".equals(status);
        if(!pending&&!"SETTLED".equals(status))throw SettlementFundingInvariant.invalid();
        SettlementCreditEvidence.pending(kind,policy,amount,pending?remaining:amount);
        if(!pending&&(remaining==null||remaining.signum()!=0))throw SettlementFundingInvariant.invalid();
        var tradeDate=row.get("trade_date");
        if(!(tradeDate instanceof java.sql.Date date)||row.get("source_key")==null||row.get("exchange_code")==null
                ||row.get("segment_code")==null||row.get("created_at")==null)throw SettlementFundingInvariant.invalid();
        String fingerprint=SettlementFunds.journalFingerprint("PENDING_CREDIT",amount,null,null,
                (String)row.get("source_key"),(String)row.get("exchange_code"),(String)row.get("segment_code"),
                date.toLocalDate().toString(),policy);
        if(!Objects.equals(db.queryForObject("""
            SELECT COUNT(*) FROM settlement_journal WHERE user_id=? AND action='PENDING_CREDIT'
                AND amount=? AND reference_kind IS NULL AND reference_id IS NULL AND fingerprint=?
            """,Long.class,owner,amount,fingerprint),1L))throw SettlementFundingInvariant.invalid();
        var allocations=allocations(owner,id,true);
        if(allocations.size()>1000||(!"REUSABLE".equals(policy)&&!allocations.isEmpty()))
            throw SettlementFundingInvariant.invalid();
        BigDecimal reserved=ZERO,spent=ZERO,released=ZERO,active=ZERO,before=ZERO,tied=ZERO,after=ZERO;
        for(var a:allocations){
            check(a);reserved=reserved.add(a.reserved());spent=spent.add(a.spent());released=released.add(a.released());
            active=active.add(a.remaining());before=before.add(a.before());tied=tied.add(a.tied());after=after.add(a.after());
        }
        if(!allocations.isEmpty()){
            requireAllocationPrefixes(owner,id,true);
            if(!(row.get("created_at") instanceof Timestamp created)
                    ||(!pending&&!(row.get("settled_at") instanceof Timestamp)))throw SettlementFundingInvariant.invalid();
            requireSourcePrefixes(owner,id,amount,created,pending?null:(Timestamp)row.get("settled_at"));
            requireJournals(owner,id,true);
        }
        var journals=db.queryForList("SELECT * FROM settlement_journal WHERE user_id=? AND event_key=?",owner,"SETTLE:"+id);
        if(pending){
            if(row.get("settled_at")!=null||!journals.isEmpty())throw SettlementFundingInvariant.invalid();
            SettlementFundingInvariant.pending(amount,remaining,reserved,released);
        }else{
            if(journals.size()!=1||!(row.get("settled_at") instanceof Timestamp settledAt))throw SettlementFundingInvariant.invalid();
            var j=journals.getFirst();
            if(!"SETTLE".equals(j.get("action"))||!"OBLIGATION".equals(j.get("reference_kind"))||!id.equals(j.get("reference_id"))
                    ||!(j.get("amount") instanceof BigDecimal posted)||!(j.get("occurred_at") instanceof Timestamp occurred)
                    ||occurred.after(settledAt)||!SettlementFunds.journalFingerprint("SETTLE",posted,"OBLIGATION",id).equals(j.get("fingerprint"))
                    ||released.compareTo(before.add(tied).add(after))!=0)throw SettlementFundingInvariant.invalid();
            SettlementFundingInvariant.terminal(amount,posted,reserved,before,tied,after,spent,active);
        }
    }

    /** Validate every owned allocation, including resolved ones, and reject journals with no owned slice. */
    void requireReference(long owner,String kind,String reference) {
        var rows=db.queryForList("""
            SELECT id,source_key FROM settlement_allocations
            WHERE user_id=? AND reference_kind=? AND reference_id=? LIMIT 1001
            """,owner,kind,reference);
        if(rows.size()>1000)throw SettlementFundingInvariant.invalid();
        var sources=new HashSet<String>();
        for(var row:rows){
            String source=(String)row.get("source_key");
            if(source==null)throw SettlementFundingInvariant.invalid();
            if("SETTLED".equals(source)||"OPENING_SETTLED".equals(source))requireAllocation(owner,(String)row.get("id"));
            else if(sources.add(source))requireSource(owner,source);
        }
        if(!Objects.equals(db.queryForObject("""
            SELECT COUNT(*) FROM settlement_journal j
            WHERE j.user_id=? AND j.reference_kind=? AND j.reference_id=?
              AND j.action IN ('RESERVE','SPEND','RELEASE')
              AND NOT EXISTS (
                SELECT 1 FROM settlement_allocation_events e
                JOIN settlement_allocations a ON a.user_id=e.user_id AND a.id=e.allocation_id
                WHERE e.user_id=j.user_id AND e.event_key=j.event_key
                  AND a.reference_kind=j.reference_kind AND a.reference_id=j.reference_id)
            """,Long.class,owner,kind,reference),0L))throw SettlementFundingInvariant.invalid();
    }

    /** A replay may be returned after later fills, but the original event must still have all its owned slices. */
    void requireReplay(long owner,String event,String action,String kind,String reference,BigDecimal amount,boolean reusableAllowed) {
        var slices=db.queryForList("""
            SELECT e.action,e.amount,a.id,a.reference_kind,a.reference_id,a.source_key
            FROM settlement_allocation_events e
            LEFT JOIN settlement_allocations a ON a.id=e.allocation_id AND a.user_id=e.user_id
            WHERE e.user_id=? AND e.event_key=? LIMIT 1001
            """,owner,event);
        if(slices.isEmpty()||slices.size()>1000)throw SettlementFundingInvariant.invalid();
        BigDecimal sum=ZERO;
        Set<String> sources=new HashSet<>();
        for(var s:slices){
            if(s.get("id")==null||!action.equals(s.get("action"))||!kind.equals(s.get("reference_kind"))
                    ||!reference.equals(s.get("reference_id"))||!(s.get("amount") instanceof BigDecimal part)
                    ||part.signum()<=0)throw SettlementFundingInvariant.invalid();
            sum=sum.add(part);
            String source=(String)s.get("source_key");
            if(source==null)throw SettlementFundingInvariant.invalid();
            if("SETTLED".equals(source)||"OPENING_SETTLED".equals(source))requireAllocation(owner,(String)s.get("id"));
            else {
                if("RESERVE".equals(action)&&!reusableAllowed)throw SettlementFundingInvariant.invalid();
                if(sources.add(source))requireSource(owner,source);
            }
        }
        if(sum.compareTo(amount)!=0)throw SettlementFundingInvariant.invalid();
    }
}
