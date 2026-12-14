package com.example.investsmart.settlement;

import java.math.BigDecimal;

/** Standalone checks; no Spring, JDBC or application execution. */
public class SettlementCreditEvidenceChecks {
    private static int count;
    private static BigDecimal n(String value) { return value == null ? null : new BigDecimal(value); }
    private static void pending(String kind, String policy, String amount, String remaining, boolean valid) {
        check(() -> SettlementCreditEvidence.pending(kind, policy, n(amount), n(remaining)), valid);
    }
    private static void refund(String kind, String policy, String status, String amount, String remaining, String refund, boolean valid) {
        check(() -> SettlementCreditEvidence.requireRefund(kind, policy, status, n(amount), n(remaining), n(refund)), valid);
    }
    private static void check(Runnable action, boolean valid) {
        boolean accepted;
        try { action.run(); accepted = true; }
        catch (IllegalStateException expected) { accepted = false; }
        if (accepted != valid) throw new AssertionError("Check " + (count + 1));
        count++;
    }
    public static void main(String[] args) {
        pending("CASH_CREDIT","REUSABLE","100","100",true);
        pending("CASH_CREDIT","REUSABLE","100","0",true);
        pending("CASH_CREDIT","REUSABLE","100","100.01",false);
        pending("CASH_CREDIT","REUSABLE","100","-0.01",false);
        pending("CASH_CREDIT","REUSABLE","100",null,false);
        pending("CASH_CREDIT","REUSABLE","100","0.001",false);
        pending("CASH_CREDIT","REUSABLE","0","0",false);
        pending("CASH_CREDIT","REUSABLE","100000000000000000.00","0",false);
        pending("CASH_CREDIT","RESTRICTED","100","100",true);
        pending("CASH_CREDIT","RESTRICTED","100","99.99",false);
        pending("EQUITY_DELIVERY","NONE","0","0",true);
        pending("EQUITY_DELIVERY","NONE","1","1",false);
        pending("EQUITY_DELIVERY","REUSABLE","0","0",false);
        pending("OTHER","REUSABLE","100","100",false);
        refund("CASH_CREDIT","REUSABLE","PENDING","100","30","70",true);
        refund("CASH_CREDIT","REUSABLE","PENDING","100","30","70.01",false);
        refund("CASH_CREDIT","RESTRICTED","PENDING","100","100","1",false);
        refund("EQUITY_DELIVERY","NONE","SETTLED","0","0","1",false);
        refund("CASH_CREDIT","REUSABLE","SETTLED","100","0","100",true);
        refund("CASH_CREDIT","REUSABLE","SETTLED","100","1","1",false);
        refund("CASH_CREDIT","REUSABLE","SETTLED","100","0","100.01",false);
        refund("CASH_CREDIT","REUSABLE","CANCELLED","100","0","1",false);
        refund("CASH_CREDIT","REUSABLE","PENDING","100","30","0",false);
        System.out.println(count + "/" + count + " settlement credit evidence checks PASS");
    }
}
