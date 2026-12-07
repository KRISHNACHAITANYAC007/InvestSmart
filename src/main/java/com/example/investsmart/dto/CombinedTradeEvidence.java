package com.example.investsmart.dto;

import java.math.BigDecimal;
import java.util.List;

/** Bounded identity evidence and optional selected assignment amounts; never a complete account/period statement. */
public record CombinedTradeEvidence(Status status,List<Group> groups,List<String> limitations,AssignmentFinancialSummary assignmentSummary) {
    public CombinedTradeEvidence(Status status,List<Group> groups,List<String> limitations){this(status,groups,limitations,null);}
    /** Historical verified assignment amounts, not current balances or total economic P&L.
     * Notional, cash receipt and collateral/payment measures overlap economically; never add these columns together.
     */
    public record AssignmentFinancialSummary(int assignments,BigDecimal grossPremium,BigDecimal openingFees,
        BigDecimal assignmentFees,BigDecimal netPremium,BigDecimal equityPurchaseNotional,BigDecimal equitySaleNotional,
        BigDecimal originalCashCollateral,BigDecimal collateralSpent,BigDecimal collateralReleased,
        BigDecimal additionalCashPaid,BigDecimal assignmentCashReceived) {}
    public enum Status { COMBINED_SUPPLIED_RECORDS, INCOMPLETE }
    public enum Source { PAPER_FILL, EQUITY_ORDER, OPTION_ORDER, SECURED_OPTION_ASSIGNMENT }
    public record Key(Source source,String id) {}
    public record Group(Key representative,List<Key> records) {
        public Group { records=List.copyOf(records); }
    }
    public CombinedTradeEvidence { groups=List.copyOf(groups);limitations=List.copyOf(limitations); }
}
