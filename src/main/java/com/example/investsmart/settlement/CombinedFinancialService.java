package com.example.investsmart.settlement;

import com.example.investsmart.dto.CombinedFinancialEvidence;
import com.example.investsmart.dto.CombinedFinancialEvidence.*;
import com.example.investsmart.exception.ResourceNotFoundException;
import com.example.investsmart.repository.UserRepository;
import com.example.investsmart.trading.FuturesPositionReport;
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
    private static final int MAX_POSITIONS=10,MAX_MARKS=1000;
    private static final BigDecimal ZERO=new BigDecimal("0.00");
    private final UserRepository users;
    private final JdbcTemplate db;
    private final JournalPeriodService journal;
    private final CombinedTradeService trades;
    private final FuturesPositionReport futures;
    private final java.time.Clock clock;
    public CombinedFinancialService(UserRepository users,JdbcTemplate db,JournalPeriodService journal,CombinedTradeService trades){
        this(users,db,journal,trades,java.time.Clock.systemUTC());
    }
    @org.springframework.beans.factory.annotation.Autowired
    public CombinedFinancialService(UserRepository users,JdbcTemplate db,JournalPeriodService journal,CombinedTradeService trades,java.time.Clock clock){
        this.users=users;this.db=db;this.journal=journal;this.trades=trades;this.clock=clock;
        // Existing non-registered reader: direct use deliberately shares the enclosing snapshot.
        this.futures=new FuturesPositionReport(users,db);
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
        return new CombinedFinancialEvidence(period,tradeEvidence,futuresEvidence,coupons,redemptions,false,List.of(
            "Journal evidence is restricted to the requested half-open UTC period; trade identities, assignment amounts and futures lifecycle amounts are stored evidence as of the snapshot, not period totals.",
            "Journal direct and grouped changes, assignment measures and futures variation/fees can overlap. Never add these views or treat collateral movements as P&L.",
            "Coupon receipts are saved verified virtual credits posted within the period; they overlap with journal cash changes. No unpaid or inferred issuer income is counted.",
            "Redemption proceeds are virtual cash receipts, not profit. Acquisition cash is reported only for redeemed holdings without historical sales; includes fees and dirty price.",
            "No complete financial history, account P&L, historical balances, unrealized P&L, tax or account-wide expense total.",
            "At most 10 futures positions and 1000 aggregate marks for a reported summary; existing per-position event caps apply. Database scan cost is not certified."));
    }
    private FuturesSummary futures(long uid,String email){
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
