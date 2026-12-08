package com.example.investsmart.dto;

import java.math.BigDecimal;
import java.util.List;

/** Internal bounded evidence only. Journal changes and product lifecycle amounts overlap;
 * scopes are intentionally separate and cannot be summed into an account total.
 */
public record CombinedFinancialEvidence(JournalPeriodEvidence journal,CombinedTradeEvidence trades,
        FuturesSummary futures,CouponSummary coupons,RedemptionSummary redemptions,OptionTerminalSummary optionTerminals,FundSummary funds,ListedSummary listed,boolean completeAccountFinancialHistory,List<String> limitations){
    public CombinedFinancialEvidence(JournalPeriodEvidence journal,CombinedTradeEvidence trades,FuturesSummary futures,
            boolean completeAccountFinancialHistory,List<String> limitations){
        this(journal,trades,futures,null,null,null,completeAccountFinancialHistory,limitations);
    }
    public CombinedFinancialEvidence(JournalPeriodEvidence journal,CombinedTradeEvidence trades,FuturesSummary futures,
            CouponSummary coupons,boolean completeAccountFinancialHistory,List<String> limitations){
        this(journal,trades,futures,coupons,null,null,completeAccountFinancialHistory,limitations);
    }
    public CombinedFinancialEvidence(JournalPeriodEvidence journal,CombinedTradeEvidence trades,FuturesSummary futures,
            CouponSummary coupons,RedemptionSummary redemptions,boolean completeAccountFinancialHistory,List<String> limitations){
        this(journal,trades,futures,coupons,redemptions,null,completeAccountFinancialHistory,limitations);
    }
    public CombinedFinancialEvidence(JournalPeriodEvidence journal,CombinedTradeEvidence trades,FuturesSummary futures,
            CouponSummary coupons,RedemptionSummary redemptions,OptionTerminalSummary optionTerminals,boolean completeAccountFinancialHistory,List<String> limitations){
        this(journal,trades,futures,coupons,redemptions,optionTerminals,null,completeAccountFinancialHistory,limitations);
    }
    public CombinedFinancialEvidence(JournalPeriodEvidence journal,CombinedTradeEvidence trades,FuturesSummary futures,
            CouponSummary coupons,RedemptionSummary redemptions,OptionTerminalSummary optionTerminals,FundSummary funds,boolean completeAccountFinancialHistory,List<String> limitations){
        this(journal,trades,futures,coupons,redemptions,optionTerminals,funds,null,completeAccountFinancialHistory,limitations);
    }
    public record ListedSummary(String status,ListedAmounts etf,ListedAmounts bond){}
    public record ListedAmounts(Integer purchaseCount,Integer saleCount,BigDecimal purchaseCash,BigDecimal saleProceeds,BigDecimal recordedFees){}
    public record FundSummary(String status,Integer directPurchaseCount,Integer sipPurchaseCount,Integer redemptionCount,
            BigDecimal directPurchaseCash,BigDecimal sipPurchaseCash,BigDecimal redemptionProceeds,BigDecimal recordedFees){}
    public enum OptionTerminalStatus { VERIFIED_SELECTED_LIFECYCLES, OPTION_TERMINAL_LIMIT_EXCEEDED, INCOMPLETE_EVIDENCE }
    public record OptionTerminalSummary(OptionTerminalStatus status,Integer buybackCount,Integer expiryCount,
            BigDecimal grossPremium,BigDecimal openingFees,BigDecimal terminalFees,BigDecimal buybackCost,BigDecimal netOptionPnl){}
    public enum RedemptionStatus { VERIFIED_SAVED_REDEMPTIONS, REDEMPTION_LIMIT_EXCEEDED, INCOMPLETE_EVIDENCE }
    public record RedemptionSummary(RedemptionStatus status,Integer receiptCount,Long redeemedUnits,BigDecimal proceeds,BigDecimal acquisitionCash){}
    public enum CouponStatus { VERIFIED_SAVED_PAYMENTS, COUPON_LIMIT_EXCEEDED, INCOMPLETE_EVIDENCE }
    public record CouponSummary(CouponStatus status,Integer paymentCount,BigDecimal postedIncome){}
    public enum FuturesStatus { VERIFIED_SELECTED_LIFECYCLES, POSITION_LIMIT_EXCEEDED, MARK_LIMIT_EXCEEDED, INCOMPLETE_EVIDENCE }
    public record FuturesSummary(FuturesStatus status,Integer positionCount,Integer markCount,
            BigDecimal postedVariation,BigDecimal recordedFees,BigDecimal postedVariationLessFees,BigDecimal reservedMargin){}
    public CombinedFinancialEvidence{limitations=List.copyOf(limitations);}
}
