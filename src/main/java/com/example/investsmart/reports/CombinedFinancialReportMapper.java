package com.example.investsmart.reports;

import com.example.investsmart.dto.CombinedFinancialEvidence;
import com.example.investsmart.dto.CombinedTradeEvidence;
import com.example.investsmart.dto.CombinedFinancialEvidence.FuturesStatus;
import com.example.investsmart.reports.CombinedFinancialReport.*;
import java.math.*;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CombinedFinancialReportMapper {
    private static final String ASSIGNMENT="STORED_ASSIGNMENT_LIFECYCLES",FUTURES="STORED_FUTURES_LIFECYCLES";
    private static final String VERIFIED="VERIFIED_SELECTED_LIFECYCLES",INCOMPLETE="INCOMPLETE_EVIDENCE",INVALID="INVALID_EVIDENCE";
    private final JournalPeriodReportMapper journal;
    public CombinedFinancialReportMapper(JournalPeriodReportMapper journal){this.journal=journal;}
    public CombinedFinancialReport map(CombinedFinancialEvidence evidence){
        return new CombinedFinancialReport("investsmart-combined-financial-v1","EDUCATIONAL_PAPER_ONLY","INR",false,
            journal.map(evidence.journal()),assignment(evidence.trades()),futures(evidence.futures()),coupons(evidence.coupons()),redemptions(evidence.redemptions()),optionTerminals(evidence.optionTerminals()),funds(evidence.funds()),listed(evidence.listed()),List.of(
                "Journal evidence covers the requested half-open UTC period; assignment and futures amounts are stored lifecycle evidence as of this request, NOT period totals.",
                "Direct and grouped journal changes are alternatives. Journal and product amounts overlap; do not add them or sum collateral, notional, premiums and cash receipts.",
                "Coupon income is verified saved virtual receipts posted in the requested UTC period, not extra cash beyond the journal or a prediction of issuer income.",
                "Redemption proceeds are not profit; acquisition cash includes fees and dirty price, and is unavailable where prior sales require a cost-basis allocation.",
                "Buybacks and unassigned expiries are selected stored option lifecycle results; not period totals, and exclude assignments and open positions.",
                "Fund cash and embedded fees are selected saved execution amounts by local application time; not cost basis or profit. Do not subtract fees a second time.",
                "ETF and bond execution cash excludes pending reservations, coupons and maturity receipts. Purchase cash and net sale proceeds already include fees; no cost basis or profit is inferred.",
                "Assignment net premium is not total economic P&L; futures posted variation less fees is selected posted evidence only and can include explicitly simulated margin, charges and settlement inputs.",
                "Unavailable is not zero. No complete account history, account P&L, historical balances, unrealized P&L, tax or account-wide expense total.",
                "Limits: 1000 journal rows, 1000 combined trade records, 100 assignments, 10 futures positions and 1000 aggregate marks, 20 saved coupon records and 20 redemption receipts; scan cost not certified.",
                "Amounts are exact decimal strings. Export requests read a fresh snapshot; results can differ from earlier requests."));
    }
    private static Listed listed(CombinedFinancialEvidence.ListedSummary value){
        String scope="SAVED_LISTED_EXECUTIONS_IN_APPLICATION_PERIOD";
        if(value==null||value.status()==null)return new Listed(scope,INCOMPLETE,null);
        if(!"VERIFIED_SAVED_EXECUTIONS".equals(value.status()))
            return new Listed(scope,"LISTED_HISTORY_LIMIT_EXCEEDED".equals(value.status())?value.status():INCOMPLETE,null);
        var etf=listedProduct(value.etf());var bond=listedProduct(value.bond());
        if(etf==null||bond==null||etf.purchaseCount()+etf.saleCount()+bond.purchaseCount()+bond.saleCount()>1000)
            return new Listed(scope,INVALID,null);
        return new Listed(scope,value.status(),new ListedAmounts(etf,bond));
    }
    private static ListedProductAmounts listedProduct(CombinedFinancialEvidence.ListedAmounts v){
        if(v==null||!countCash(v.purchaseCount(),v.purchaseCash())||!countCash(v.saleCount(),v.saleProceeds())||
            !magnitudes(v.recordedFees())||(v.purchaseCount()+v.saleCount()==0&&v.recordedFees().signum()!=0))return null;
        return new ListedProductAmounts(v.purchaseCount(),v.saleCount(),decimal(v.purchaseCash()),decimal(v.saleProceeds()),decimal(v.recordedFees()));
    }
    private static Funds funds(CombinedFinancialEvidence.FundSummary f){
        String scope="SAVED_FUND_EXECUTIONS_IN_APPLICATION_PERIOD";
        if(f==null||f.status()==null)return new Funds(scope,INCOMPLETE,null);
        if(!"VERIFIED_SAVED_EXECUTIONS".equals(f.status()))
            return new Funds(scope,"FUND_HISTORY_LIMIT_EXCEEDED".equals(f.status())?f.status():INCOMPLETE,null);
        if(!countCash(f.directPurchaseCount(),f.directPurchaseCash())||!countCash(f.sipPurchaseCount(),f.sipPurchaseCash())||
            !countCash(f.redemptionCount(),f.redemptionProceeds())||
            f.directPurchaseCount()+f.sipPurchaseCount()+f.redemptionCount()>1000||!magnitudes(f.recordedFees())||
            (f.directPurchaseCount()+f.sipPurchaseCount()+f.redemptionCount()==0&&f.recordedFees().signum()!=0))
            return new Funds(scope,INVALID,null);
        return new Funds(scope,f.status(),new FundAmounts(f.directPurchaseCount(),f.sipPurchaseCount(),f.redemptionCount(),
            decimal(f.directPurchaseCash()),decimal(f.sipPurchaseCash()),decimal(f.redemptionProceeds()),decimal(f.recordedFees())));
    }
    private static boolean countCash(Integer count,BigDecimal amount){
        return count!=null&&count>=0&&count<=1000&&magnitudes(amount)&&(count==0?amount.signum()==0:amount.signum()>0);
    }
    private static OptionTerminals optionTerminals(CombinedFinancialEvidence.OptionTerminalSummary o){
        String scope="STORED_OPTION_BUYBACK_AND_EXPIRY_LIFECYCLES";
        if(o==null||o.status()==null)return new OptionTerminals(scope,INCOMPLETE,null);
        if(o.status()!=CombinedFinancialEvidence.OptionTerminalStatus.VERIFIED_SELECTED_LIFECYCLES)
            return new OptionTerminals(scope,o.status().name(),null);
        if(o.buybackCount()==null||o.expiryCount()==null||o.buybackCount()<0||o.expiryCount()<0||
            o.buybackCount()>10||o.expiryCount()>10||o.buybackCount()+o.expiryCount()>10||
            !magnitudes(o.grossPremium(),o.openingFees(),o.terminalFees(),o.buybackCost())||decimal(o.netOptionPnl())==null||
            o.grossPremium().subtract(o.openingFees()).subtract(o.terminalFees()).subtract(o.buybackCost()).compareTo(o.netOptionPnl())!=0||
            (o.buybackCount()==0&&o.buybackCost().signum()!=0)||
            (o.buybackCount()+o.expiryCount()==0&&!zeros(o.grossPremium(),o.openingFees(),o.terminalFees(),o.buybackCost(),o.netOptionPnl())))
            return new OptionTerminals(scope,INVALID,null);
        return new OptionTerminals(scope,VERIFIED,new OptionTerminalAmounts(o.buybackCount(),o.expiryCount(),decimal(o.grossPremium()),
            decimal(o.openingFees()),decimal(o.terminalFees()),decimal(o.buybackCost()),decimal(o.netOptionPnl())));
    }
    private static Assignment assignment(CombinedTradeEvidence trade){
        if(trade==null||trade.status()!=CombinedTradeEvidence.Status.COMBINED_SUPPLIED_RECORDS||trade.assignmentSummary()==null)
            return new Assignment(ASSIGNMENT,INCOMPLETE,null);
        var a=trade.assignmentSummary();
        long assignmentGroups=trade.groups().stream().filter(g->g.records().stream().anyMatch(k->k.source()==CombinedTradeEvidence.Source.SECURED_OPTION_ASSIGNMENT)).count();
        if(a.assignments()<0||a.assignments()>100||trade.groups().size()>1000||a.assignments()!=assignmentGroups||
                !magnitudes(a.grossPremium(),a.openingFees(),a.assignmentFees(),a.equityPurchaseNotional(),a.equitySaleNotional(),a.originalCashCollateral(),
                    a.collateralSpent(),a.collateralReleased(),a.additionalCashPaid(),a.assignmentCashReceived())||
                decimal(a.netPremium())==null||a.grossPremium().subtract(a.openingFees()).subtract(a.assignmentFees()).compareTo(a.netPremium())!=0||
                a.originalCashCollateral().compareTo(a.collateralSpent().add(a.collateralReleased()))!=0||
                a.collateralSpent().add(a.additionalCashPaid()).compareTo(a.equityPurchaseNotional().add(a.assignmentFees()))!=0||
                a.assignmentCashReceived().compareTo(a.equitySaleNotional())!=0||
                (a.assignments()>0&&a.equityPurchaseNotional().add(a.equitySaleNotional()).signum()<=0)||
                (a.assignments()==0&&!zeros(a.grossPremium(),a.openingFees(),a.assignmentFees(),a.netPremium(),a.equityPurchaseNotional(),a.equitySaleNotional(),
                    a.originalCashCollateral(),a.collateralSpent(),a.collateralReleased(),a.additionalCashPaid(),a.assignmentCashReceived())))
            return new Assignment(ASSIGNMENT,INVALID,null);
        return new Assignment(ASSIGNMENT,VERIFIED,new AssignmentAmounts(a.assignments(),decimal(a.grossPremium()),decimal(a.openingFees()),
            decimal(a.assignmentFees()),decimal(a.netPremium()),decimal(a.equityPurchaseNotional()),decimal(a.equitySaleNotional()),
            decimal(a.originalCashCollateral()),decimal(a.collateralSpent()),decimal(a.collateralReleased()),decimal(a.additionalCashPaid()),decimal(a.assignmentCashReceived())));
    }
    private static Futures futures(CombinedFinancialEvidence.FuturesSummary f){
        if(f==null||f.status()==null)return new Futures(FUTURES,INCOMPLETE,null);
        if(f.status()!=FuturesStatus.VERIFIED_SELECTED_LIFECYCLES)return new Futures(FUTURES,f.status().name(),null);
        if(f.positionCount()==null||f.positionCount()<0||f.positionCount()>10||f.markCount()==null||f.markCount()<0||f.markCount()>1000||
                !magnitudes(f.recordedFees(),f.reservedMargin())||decimal(f.postedVariation())==null||decimal(f.postedVariationLessFees())==null||
                f.postedVariation().subtract(f.recordedFees()).compareTo(f.postedVariationLessFees())!=0||
                (f.positionCount()==0&&(f.markCount()!=0||!zeros(f.postedVariation(),f.recordedFees(),f.postedVariationLessFees(),f.reservedMargin()))))
            return new Futures(FUTURES,INVALID,null);
        return new Futures(FUTURES,VERIFIED,new FuturesAmounts(f.positionCount(),f.markCount(),decimal(f.postedVariation()),decimal(f.recordedFees()),
            decimal(f.postedVariationLessFees()),decimal(f.reservedMargin())));
    }
    private static Coupons coupons(CombinedFinancialEvidence.CouponSummary c){
        String scope="SAVED_COUPON_CREDITS_IN_POSTING_PERIOD";
        if(c==null||c.status()==null)return new Coupons(scope,INCOMPLETE,null);
        if(c.status()!=CombinedFinancialEvidence.CouponStatus.VERIFIED_SAVED_PAYMENTS)
            return new Coupons(scope,c.status().name(),null);
        if(c.paymentCount()==null||c.paymentCount()<0||c.paymentCount()>20||!magnitudes(c.postedIncome())||
            (c.paymentCount()==0?c.postedIncome().signum()!=0:c.postedIncome().signum()<=0))
            return new Coupons(scope,INVALID,null);
        return new Coupons(scope,c.status().name(),new CouponAmounts(c.paymentCount(),decimal(c.postedIncome())));
    }
    private static Redemptions redemptions(CombinedFinancialEvidence.RedemptionSummary r){
        String scope="SAVED_REDEMPTION_CREDITS_IN_POSTING_PERIOD";
        if(r==null||r.status()==null)return new Redemptions(scope,INCOMPLETE,null);
        if(r.status()!=CombinedFinancialEvidence.RedemptionStatus.VERIFIED_SAVED_REDEMPTIONS)
            return new Redemptions(scope,r.status().name(),null);
        if(r.receiptCount()==null||r.receiptCount()<0||r.receiptCount()>20||r.redeemedUnits()==null||
            r.redeemedUnits()<r.receiptCount()||r.redeemedUnits()>10000000000L*r.receiptCount()||
            !magnitudes(r.proceeds())||(r.acquisitionCash()!=null&&!magnitudes(r.acquisitionCash()))||
            (r.receiptCount()==0?(!zeros(r.proceeds(),r.acquisitionCash())):
                (r.proceeds().signum()<=0||(r.acquisitionCash()!=null&&r.acquisitionCash().signum()<=0))))
            return new Redemptions(scope,INVALID,null);
        return new Redemptions(scope,r.status().name(),new RedemptionAmounts(r.receiptCount(),r.redeemedUnits(),
            decimal(r.proceeds()),decimal(r.acquisitionCash())));
    }
    private static boolean magnitudes(BigDecimal... values){for(var v:values)if(decimal(v)==null||v.signum()<0)return false;return true;}
    private static boolean zeros(BigDecimal... values){for(var v:values)if(v==null||v.signum()!=0)return false;return true;}
    private static String decimal(BigDecimal value){
        if(value==null)return null;
        try{var v=value.setScale(2,RoundingMode.UNNECESSARY);return v.precision()<=22?v.toPlainString():null;}
        catch(ArithmeticException invalid){return null;}
    }
}
