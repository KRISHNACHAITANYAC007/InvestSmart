package com.example.investsmart.settlement;

import com.example.investsmart.dto.CombinedFinancialEvidence;
import com.example.investsmart.dto.CombinedFinancialEvidence.*;
import com.example.investsmart.exception.ResourceNotFoundException;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.trading.FuturesPositionReport;
import com.example.investsmart.trading.SecuredOptionStatus;
import com.example.investsmart.trading.SecuredOptionEarlyClosure.Kind;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

/** Compose bounded saved evidence, without nested independent report transactions or cash mutations. */
@Service
public class CombinedFinancialService {
    private static final int MAX_POSITIONS=10,MAX_MARKS=1000,MAX_OPTION_TERMINALS=10;
    private static final BigDecimal ZERO=new BigDecimal("0.00");
    private final UserRepository users;
    private final JdbcTemplate db;
    private final JournalPeriodService journal;
    private final CombinedTradeService trades;
    private final FuturesPositionReport futures;
    private final SecuredOptionStatus options;
    private final java.time.Clock clock;
    public CombinedFinancialService(UserRepository users,JdbcTemplate db,JournalPeriodService journal,CombinedTradeService trades){
        this(users,db,journal,trades,java.time.Clock.systemUTC());
    }
    @org.springframework.beans.factory.annotation.Autowired
    public CombinedFinancialService(UserRepository users,JdbcTemplate db,JournalPeriodService journal,CombinedTradeService trades,java.time.Clock clock){
        this.users=users;this.db=db;this.journal=journal;this.trades=trades;this.clock=clock;
        // Existing non-registered reader: direct use deliberately shares the enclosing snapshot.
        this.futures=new FuturesPositionReport(users,db);
        this.options=new SecuredOptionStatus(users,db);
    }
    static void requireSnapshot(){
        if(!TransactionSynchronizationManager.isActualTransactionActive()
            ||!TransactionSynchronizationManager.isCurrentTransactionReadOnly()
            ||!Integer.valueOf(TransactionDefinition.ISOLATION_REPEATABLE_READ).equals(TransactionSynchronizationManager.getCurrentTransactionIsolationLevel()))
            throw new IllegalStateException("Read-only repeatable-read report snapshot required");
    }
    @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ,propagation=Propagation.REQUIRES_NEW)
    public CombinedFinancialEvidence read(String email,Instant from,Instant to){
        requireSnapshot();JournalPeriodService.validateRange(from,to);
        if(email==null||email.isBlank())throw missing();
        var user=users.findByEmailIgnoreCase(email).orElseThrow(CombinedFinancialService::missing);user.requireActive();
        var period=journal.readOwnedSnapshot(user,from,to);
        var tradeEvidence=trades.readOwnedSnapshot(user);
        var futuresEvidence=futures(user.getId(),user.getEmail());
        var coupons=com.example.investsmart.investment.BondCoupons.readOwnedSnapshot(db,user,from,to,clock.instant());
        var redemptions=com.example.investsmart.investment.BondRedemptions.readOwnedSnapshot(db,user,from,to,clock.instant());
        var optionTerminals=optionTerminals(user.getId(),user.getEmail());
        var funds=com.example.investsmart.investment.FundExecutions.readPeriod(db,user,from,to);
        var listed=com.example.investsmart.investment.ListedExecutions.readPeriod(db,user,from,to,clock.instant());
        return new CombinedFinancialEvidence(period,tradeEvidence,futuresEvidence,coupons,redemptions,optionTerminals,funds,listed,false,List.of(
            "Journal evidence is restricted to the requested half-open UTC period; trade identities, assignment amounts and futures lifecycle amounts are stored evidence as of the snapshot, not period totals.",
            "Journal direct and grouped changes, assignment measures and futures variation/fees can overlap. Never add these views or treat collateral movements as P&L.",
            "Coupon receipts are saved verified virtual credits posted within the period; they overlap with journal cash changes. No unpaid or inferred issuer income is counted.",
            "Redemption proceeds are virtual cash receipts, not profit. Acquisition cash is reported only for redeemed holdings without historical sales; includes fees and dirty price.",
            "Saved option buybacks and unassigned expiries are selected terminal lifecycles, not period or account-wide P&L; they exclude assignments and open positions.",
            "Fund direct and SIP purchase cash, redemption proceeds and embedded fees are saved execution amounts by local application time; not cost basis or profit.",
            "ETF and bond purchases and sales are saved execution cash by local application time; pending reservations, coupon and maturity receipts are excluded. Fees are already included in cash.",
            "No complete financial history, account P&L, historical balances, unrealized P&L, tax or account-wide expense total.",
            "At most 10 futures positions and 1000 aggregate marks for a reported summary; existing per-position event caps apply. Database scan cost is not certified."));
    }
    private record OptionTerminal(String id,String kind,SecuredOptionStatus.State state){}
    private OptionTerminalSummary optionTerminals(long uid,String email){
        if(com.example.investsmart.trading.SecuredOptionOrphanEvidence.exists(db,uid))return unavailableOptions(OptionTerminalStatus.INCOMPLETE_EVIDENCE);
        // A single bounded identity query; no source calls or nested transaction.
        var ids=db.query("""
            SELECT position_id,kind,terminal_state FROM (
                SELECT position_id,kind,'BOUGHT_BACK' AS terminal_state FROM paper_secured_option_closures WHERE user_id=?
                UNION ALL
                SELECT position_id,kind,'EXPIRED_UNASSIGNED' AS terminal_state FROM paper_secured_option_expiries WHERE user_id=?
                UNION ALL
                SELECT DISTINCT j.reference_id,'MISSING' AS kind,'BOUGHT_BACK' AS terminal_state
                FROM settlement_journal j WHERE j.user_id=? AND (
                    (j.reference_kind IN ('COVERED_CALL','SECURED_PUT')
                     AND (j.event_key LIKE '%:CLOSE:BUYBACK' OR j.event_key LIKE '%:CLOSE:FINAL')
                     AND NOT EXISTS(SELECT 1 FROM paper_secured_option_closures c
                         WHERE c.user_id=j.user_id AND c.position_id=j.reference_id AND c.kind=j.reference_kind))
                    OR (j.reference_kind IN ('COVERED_CALL','SECURED_PUT')
                     AND (j.event_key LIKE '%:EXPIRY:FEE' OR j.event_key LIKE '%:EXPIRY:FINAL')
                     AND NOT EXISTS(SELECT 1 FROM paper_secured_option_expiries e
                         WHERE e.user_id=j.user_id AND e.position_id=j.reference_id AND e.kind=j.reference_kind))
                    OR (j.reference_kind='PAYMENT' AND LEFT(j.reference_id,14)='SECURED_CLOSE:'
                     AND NOT EXISTS(SELECT 1 FROM paper_secured_option_closures c
                         WHERE c.user_id=j.user_id AND c.position_id=SUBSTRING(j.reference_id,15)))
                    OR (j.reference_kind='PAYMENT' AND LEFT(j.reference_id,15)='SECURED_EXPIRY:'
                     AND NOT EXISTS(SELECT 1 FROM paper_secured_option_expiries e
                         WHERE e.user_id=j.user_id AND e.position_id=SUBSTRING(j.reference_id,16)))
                )
            ) t ORDER BY position_id,kind,terminal_state LIMIT 11
            """,(rs,n)->new OptionTerminal(rs.getString(1),rs.getString(2),SecuredOptionStatus.State.valueOf(rs.getString(3))),uid,uid,uid);
        if(ids.stream().anyMatch(id->"MISSING".equals(id.kind())))return unavailableOptions(OptionTerminalStatus.INCOMPLETE_EVIDENCE);
        if(ids.size()>MAX_OPTION_TERMINALS)return unavailableOptions(OptionTerminalStatus.OPTION_TERMINAL_LIMIT_EXCEEDED);
        int bought=0,expired=0;
        BigDecimal premium=ZERO,opening=ZERO,terminal=ZERO,cost=ZERO,net=ZERO;
        var seen=new java.util.HashSet<String>();
        for(var id:ids){
            SecuredOptionStatus.View v;
            try{
                if(!seen.add(id.id()))return unavailableOptions(OptionTerminalStatus.INCOMPLETE_EVIDENCE);
                v=options.inspect(email,Kind.valueOf(id.kind()),id.id());
            }catch(IllegalArgumentException invalid){return unavailableOptions(OptionTerminalStatus.INCOMPLETE_EVIDENCE);}
            catch(ResponseStatusException invalid){
                if(invalid.getStatusCode().value()==404||invalid.getStatusCode().value()==503)return unavailableOptions(OptionTerminalStatus.INCOMPLETE_EVIDENCE);
                throw invalid;
            }
            if(v.state()!=id.state()||v.netOptionPnl()==null)return unavailableOptions(OptionTerminalStatus.INCOMPLETE_EVIDENCE);
            if(v.state()==SecuredOptionStatus.State.BOUGHT_BACK){bought++;cost=cost.add(v.buybackCost());}else expired++;
            premium=premium.add(v.grossPremium());opening=opening.add(v.openingFee());terminal=terminal.add(v.terminalFee());net=net.add(v.netOptionPnl());
        }
        if(premium.subtract(opening).subtract(terminal).subtract(cost).compareTo(net)!=0)
            return unavailableOptions(OptionTerminalStatus.INCOMPLETE_EVIDENCE);
        return new OptionTerminalSummary(OptionTerminalStatus.VERIFIED_SELECTED_LIFECYCLES,bought,expired,premium,opening,terminal,cost,net);
    }
    private static OptionTerminalSummary unavailableOptions(OptionTerminalStatus status){return new OptionTerminalSummary(status,null,null,null,null,null,null,null);}
    private FuturesSummary futures(long uid,String email){
        if(FuturesPositionReport.hasOrphanFinancialEvidence(db,uid))return unavailable(FuturesStatus.INCOMPLETE_EVIDENCE);
        var ids=db.queryForList("SELECT id FROM paper_futures_positions WHERE user_id=? ORDER BY id LIMIT "+(MAX_POSITIONS+1),String.class,uid);
        if(ids.size()>MAX_POSITIONS)return unavailable(FuturesStatus.POSITION_LIMIT_EXCEEDED);
        int marks=0;BigDecimal variation=ZERO,fees=ZERO,margin=ZERO;
        for(String id:ids){
            FuturesPositionReport.Report report;
            try{report=futures.read(email,id);}
            catch(ResponseStatusException invalid){
                if(invalid.getStatusCode().value()==404||invalid.getStatusCode().value()==503)return unavailable(FuturesStatus.INCOMPLETE_EVIDENCE);
                throw invalid;
            }
            marks+=report.marks().size();
            if(marks>MAX_MARKS)return unavailable(FuturesStatus.MARK_LIMIT_EXCEEDED);
            variation=variation.add(report.postedVariation());fees=fees.add(report.recordedFees());margin=margin.add(report.reservedMargin());
        }
        return new FuturesSummary(FuturesStatus.VERIFIED_SELECTED_LIFECYCLES,ids.size(),marks,variation,fees,variation.subtract(fees),margin);
    }
    private static FuturesSummary unavailable(FuturesStatus status){return new FuturesSummary(status,null,null,null,null,null,null);}
    private static ResourceNotFoundException missing(){return new ResourceNotFoundException("Financial evidence not found");}
}
