package com.example.investsmart.reports;

import java.util.List;

/** Explicit external field allowlist; no internal record identifiers or additive account total. */
public record CombinedFinancialReport(String format,String simulation,String currency,boolean completeAccountFinancialHistory,
        JournalPeriodReport journal,Assignment assignment,Futures futures,Coupons coupons,Redemptions redemptions,OptionTerminals optionTerminals,Funds funds,Listed listed,List<String> limitations){
    public CombinedFinancialReport{limitations=List.copyOf(limitations);}
    public CombinedFinancialReport(String format,String simulation,String currency,boolean completeAccountFinancialHistory,
            JournalPeriodReport journal,Assignment assignment,Futures futures,Coupons coupons,Redemptions redemptions,List<String> limitations){
        this(format,simulation,currency,completeAccountFinancialHistory,journal,assignment,futures,coupons,redemptions,null,limitations);
    }
    public CombinedFinancialReport(String format,String simulation,String currency,boolean completeAccountFinancialHistory,
            JournalPeriodReport journal,Assignment assignment,Futures futures,Coupons coupons,Redemptions redemptions,OptionTerminals optionTerminals,List<String> limitations){
        this(format,simulation,currency,completeAccountFinancialHistory,journal,assignment,futures,coupons,redemptions,optionTerminals,null,limitations);
    }
    public CombinedFinancialReport(String format,String simulation,String currency,boolean completeAccountFinancialHistory,
            JournalPeriodReport journal,Assignment assignment,Futures futures,Coupons coupons,Redemptions redemptions,OptionTerminals optionTerminals,Funds funds,List<String> limitations){
        this(format,simulation,currency,completeAccountFinancialHistory,journal,assignment,futures,coupons,redemptions,optionTerminals,funds,null,limitations);
    }
    public record Listed(String scope,String status,ListedAmounts amounts){}
    public record ListedAmounts(ListedProductAmounts etf,ListedProductAmounts bond){}
    public record ListedProductAmounts(int purchaseCount,int saleCount,String purchaseCash,String saleProceeds,String recordedFees){}
    public record Funds(String scope,String status,FundAmounts amounts){}
    public record FundAmounts(int directPurchaseCount,int sipPurchaseCount,int redemptionCount,String directPurchaseCash,
            String sipPurchaseCash,String redemptionProceeds,String recordedFees){}
    public record OptionTerminals(String scope,String status,OptionTerminalAmounts amounts){}
    public record OptionTerminalAmounts(int buybackCount,int expiryCount,String grossPremium,String openingFees,String terminalFees,String buybackCost,String netOptionPnl){}
    public record Assignment(String scope,String status,AssignmentAmounts amounts){}
    public record AssignmentAmounts(int assignmentCount,String grossPremium,String openingFees,String assignmentFees,String netPremium,
            String equityPurchaseNotional,String equitySaleNotional,String originalCashCollateral,String collateralSpent,
            String collateralReleased,String additionalCashPaid,String assignmentCashReceived){}
    public record Redemptions(String scope,String status,RedemptionAmounts amounts){}
    public record RedemptionAmounts(int receiptCount,long redeemedUnits,String proceeds,String acquisitionCash){}
    public record Coupons(String scope,String status,CouponAmounts amounts){}
    public record CouponAmounts(int paymentCount,String postedIncome){}
    public record Futures(String scope,String status,FuturesAmounts amounts){}
    public record FuturesAmounts(int positionCount,int markCount,String postedVariation,String recordedFees,String postedVariationLessFees,String reservedMargin){}
}
