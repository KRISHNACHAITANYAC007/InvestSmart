package com.example.investsmart.investment;

import java.math.BigDecimal;
import org.springframework.jdbc.core.JdbcTemplate;

/** Saved balance projection with wallet and row-shape checks, not full journal reconciliation. */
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
            wallet.compareTo(settled.add(credits.reusable()))!=0)return unavailable("INCOMPLETE_EVIDENCE");
        BigDecimal zero=new BigDecimal("0.00");
        try{
            return new SavedCashPortfolioEvidence("SAVED_BALANCE_PROJECTION",false,new Amounts(
                money(settled),money(credits.reusable()),money(credits.restricted()),money(allocations.reserved()),
                money(settled.negate().max(zero)),money(settled.signum()<0?zero:settled.add(credits.reusable())),
                money(settled.max(zero)),credits.cashCount(),credits.deliveryCount()));
        }catch(ArithmeticException invalid){return unavailable("INCOMPLETE_EVIDENCE");}
    }
    private static String money(BigDecimal value){
        var exact=value.setScale(2);
        if(exact.precision()>27)throw new ArithmeticException("Unsupported saved amount range");
        return exact.toPlainString();
    }
}
