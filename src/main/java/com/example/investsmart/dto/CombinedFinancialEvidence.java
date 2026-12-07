package com.example.investsmart.dto;

import java.math.BigDecimal;
import java.util.List;

/** Internal bounded evidence only. Journal changes and product lifecycle amounts overlap;
 * scopes are intentionally separate and cannot be summed into an account total.
 */
public record CombinedFinancialEvidence(JournalPeriodEvidence journal,CombinedTradeEvidence trades,
        FuturesSummary futures,boolean completeAccountFinancialHistory,List<String> limitations){
    public enum FuturesStatus { VERIFIED_SELECTED_LIFECYCLES, POSITION_LIMIT_EXCEEDED, MARK_LIMIT_EXCEEDED, INCOMPLETE_EVIDENCE }
    public record FuturesSummary(FuturesStatus status,Integer positionCount,Integer markCount,
            BigDecimal postedVariation,BigDecimal recordedFees,BigDecimal postedVariationLessFees,BigDecimal reservedMargin){}
    public CombinedFinancialEvidence{limitations=List.copyOf(limitations);}
}
