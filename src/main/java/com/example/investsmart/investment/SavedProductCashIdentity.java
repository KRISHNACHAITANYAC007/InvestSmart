package com.example.investsmart.investment;

import org.springframework.jdbc.core.JdbcTemplate;

/** Check the durable identity of explicitly named option and financing cash events.
 * Generic legacy cash receipts are not inferred to belong to a particular trade.
 */
final class SavedProductCashIdentity {
    private SavedProductCashIdentity() {}

    static boolean reconciles(JdbcTemplate db,long owner){
        return java.util.Objects.equals(db.queryForObject("""
            WITH refs AS (
                SELECT CONCAT('PENDING:',source_key) AS ref, amount, 'PENDING_CREDIT' AS action FROM settlement_obligations
                    WHERE user_id=? AND obligation_kind='CASH_CREDIT'
                UNION
                SELECT event_key,amount,action FROM settlement_journal WHERE user_id=?
                    AND action IN ('PENDING_CREDIT','SETTLED_CREDIT','REALIZED_CHARGE')
            )
            SELECT COUNT(*) FROM refs r WHERE
                (r.ref LIKE 'PENDING:OPTION!_SELL:%' ESCAPE '!' AND NOT EXISTS(
                    SELECT 1 FROM option_orders p WHERE p.user_id=? AND p.status='FILLED' AND p.side='SELL'
                        AND CONCAT('PENDING:OPTION_SELL:',p.id)=r.ref
                        AND r.action='PENDING_CREDIT' AND p.units>0 AND p.fill_price>0
                        AND r.amount=p.fill_price*p.units))
                OR (r.ref LIKE 'PENDING:OPTION!_EXPIRY:%' ESCAPE '!' AND NOT EXISTS(
                    SELECT 1 FROM option_orders p WHERE p.user_id=? AND p.status='FILLED'
                        AND p.side='SETTLEMENT' AND p.order_kind='EXPIRY_CLOSE'
                        AND CONCAT('PENDING:OPTION_EXPIRY:',p.id)=r.ref
                        AND r.action='PENDING_CREDIT' AND r.amount>0))
                OR ((r.ref LIKE 'PENDING:MIS!_PROFIT:%' ESCAPE '!'
                    OR r.ref LIKE 'CREDIT:MIS!_RETURN:%' ESCAPE '!'
                    OR r.ref LIKE 'CHARGE:MIS!_LOSS:%' ESCAPE '!'
                    OR r.ref LIKE 'CHARGE:MIS!_FEE:%' ESCAPE '!') AND NOT EXISTS(
                    SELECT 1 FROM paper_intraday_events e
                    JOIN paper_intraday_positions p ON p.user_id=e.user_id AND p.id=e.position_id
                    WHERE e.user_id=? AND e.event_type='CLOSE' AND e.units>0
                    AND e.collateral_delta<=0 AND e.fee>=0 AND r.amount>0 AND (
                        (CONCAT('PENDING:MIS_PROFIT:',e.event_key)=r.ref AND r.action='PENDING_CREDIT'
                            AND r.amount=e.realized_pnl)
                        OR (CONCAT('CREDIT:MIS_RETURN:',e.event_key)=r.ref AND r.action='SETTLED_CREDIT'
                            AND r.amount=-e.collateral_delta+CASE WHEN e.realized_pnl<0 THEN e.realized_pnl ELSE 0 END)
                        OR (CONCAT('CHARGE:MIS_LOSS:',e.event_key)=r.ref AND r.action='REALIZED_CHARGE'
                            AND r.amount=e.collateral_delta-e.realized_pnl)
                        OR (CONCAT('CHARGE:MIS_FEE:',e.event_key)=r.ref AND r.action='REALIZED_CHARGE'
                            AND r.amount=e.fee))))
                OR ((r.ref LIKE 'PENDING:FINANCE!_CLOSE:%' ESCAPE '!'
                    OR r.ref LIKE 'CHARGE:FINANCE!_LOSS:%' ESCAPE '!') AND NOT EXISTS(
                    SELECT 1 FROM paper_finance_events e
                    JOIN paper_financing p ON p.user_id=e.user_id AND p.id=e.position_id
                    WHERE e.user_id=? AND e.event_type='REPAY' AND e.principal_delta<=0 AND e.amount>=0 AND r.amount>0 AND (
                        (CONCAT('PENDING:FINANCE_CLOSE:',e.event_key)=r.ref AND r.action='PENDING_CREDIT')
                        OR (CONCAT('CHARGE:FINANCE_LOSS:',e.event_key)=r.ref AND r.action='REALIZED_CHARGE'))))
            """,Long.class,owner,owner,owner,owner,owner,owner),0L) && linkedRepaymentsReconcile(db,owner) && expectedCashReconciles(db,owner) && expiryCashReconciles(db,owner);
    }

    /** Exact new expiry provenance; legacy rounded unit prices only bound possible cash.
     * Strictly pre-opening legacy rows with no cash evidence are not reconstructed.
     */
    private static boolean expiryCashReconciles(JdbcTemplate db,long owner){
        var rows=db.queryForList("""
            SELECT p.units,p.fill_price,p.strike_price,p.option_type,p.expiry_close_basis,p.expiry_cost_basis,
                p.realized_pnl,p.expiry,p.filled_at,j.event_key AS journal_key,j.amount AS journal_amount,
                j.action,j.reference_kind,j.reference_id,o.id AS obligation_id,o.amount AS obligation_amount,
                o.obligation_kind,o.credit_policy,o.exchange_code,o.segment_code,o.trade_date,
                CASE WHEN p.filled_at<a.initialized_at THEN 1 ELSE 0 END AS before_opening
            FROM option_orders p JOIN settlement_accounts a ON a.user_id=p.user_id
            LEFT JOIN settlement_journal j ON j.user_id=p.user_id AND j.event_key=CONCAT('PENDING:OPTION_EXPIRY:',p.id)
            LEFT JOIN settlement_obligations o ON o.user_id=p.user_id AND o.source_key=CONCAT('OPTION_EXPIRY:',p.id)
            WHERE p.user_id=? AND p.status='FILLED' AND p.side='SETTLEMENT' AND p.order_kind='EXPIRY_CLOSE'
            LIMIT 1001
            """,owner);
        if(rows.size()>1000)return false;
        for(var r:rows){
            String close=(String)r.get("expiry_close_basis");
            var cost=(java.math.BigDecimal)r.get("expiry_cost_basis");
            boolean journal=r.get("journal_key")!=null,obligation=r.get("obligation_id")!=null;
            if(close==null&&cost==null&&!journal&&!obligation&&((Number)r.get("before_opening")).intValue()==1)continue;
            if((close==null)!=(cost==null)||journal!=obligation||r.get("filled_at")==null)return false;
            var cash=journal?(java.math.BigDecimal)r.get("journal_amount"):java.math.BigDecimal.ZERO;
            if(journal&&(cash==null||cash.signum()<=0||!same(cash,r.get("obligation_amount"))
                ||!"PENDING_CREDIT".equals(r.get("action"))||r.get("reference_kind")!=null||r.get("reference_id")!=null
                ||!"CASH_CREDIT".equals(r.get("obligation_kind"))||!"RESTRICTED".equals(r.get("credit_policy"))
                ||!"NSE".equals(r.get("exchange_code"))||!"FNO".equals(r.get("segment_code"))
                ||!java.util.Objects.equals(r.get("expiry"),r.get("trade_date"))))return false;
            int units=((Number)r.get("units")).intValue();
            var unit=(java.math.BigDecimal)r.get("fill_price");
            if(close==null){
                if(!com.example.investsmart.options.OptionExpiryCash.legacyPossible(unit,units,cash))return false;
            }else{
                try{
                    var expected=com.example.investsmart.options.OptionExpiryCash.calculate(close,(java.math.BigDecimal)r.get("strike_price"),(String)r.get("option_type"),units,cost);
                    if(!same(expected.cash(),cash)||!same(expected.unitPrice(),unit)||!same(expected.realized(),r.get("realized_pnl")))return false;
                }catch(IllegalArgumentException invalid){return false;}
            }
        }
        return true;
    }
    private static boolean same(java.math.BigDecimal value,Object other){
        return value!=null&&other instanceof java.math.BigDecimal b&&value.compareTo(b)==0;
    }

    /** Product-to-ledger direction: a deleted receipt must not look like a zero-cash event.
     * Strictly pre-opening events are outside integrated history; timestamp ties are not exempt.
     */
    private static boolean expectedCashReconciles(JdbcTemplate db,long owner){
        return java.util.Objects.equals(db.queryForObject("""
            WITH sales AS (
                SELECT p.id,p.user_id,p.units,p.fill_price
                FROM option_orders p JOIN settlement_accounts a ON a.user_id=p.user_id
                WHERE p.status='FILLED' AND p.side='SELL'
                    AND (p.filled_at IS NULL OR p.filled_at>=a.initialized_at)
            ), closes AS (
                SELECT e.event_key,e.user_id,e.units,e.collateral_delta,e.realized_pnl,e.fee,p.id AS owned_position
                FROM paper_intraday_events e JOIN settlement_accounts a ON a.user_id=e.user_id
                LEFT JOIN paper_intraday_positions p ON p.user_id=e.user_id AND p.id=e.position_id
                WHERE e.event_type='CLOSE' AND e.occurred_at>=a.initialized_at
            ), expected AS (
                SELECT user_id,CONCAT('PENDING:OPTION_SELL:',id) AS journal_key,
                    CONCAT('OPTION_SELL:',id) AS source_key,'PENDING_CREDIT' AS action,
                    fill_price*units AS amount,'FNO' AS segment FROM sales
                UNION ALL
                SELECT user_id,CONCAT('PENDING:MIS_PROFIT:',event_key),CONCAT('MIS_PROFIT:',event_key),
                    'PENDING_CREDIT',CASE WHEN realized_pnl>0 THEN realized_pnl ELSE 0 END,'EQUITY' FROM closes
                UNION ALL
                SELECT user_id,CONCAT('CREDIT:MIS_RETURN:',event_key),NULL,'SETTLED_CREDIT',
                    CASE WHEN -collateral_delta+CASE WHEN realized_pnl<0 THEN realized_pnl ELSE 0 END>0
                        THEN -collateral_delta+CASE WHEN realized_pnl<0 THEN realized_pnl ELSE 0 END ELSE 0 END,NULL FROM closes
                UNION ALL
                SELECT user_id,CONCAT('CHARGE:MIS_LOSS:',event_key),NULL,'REALIZED_CHARGE',
                    CASE WHEN collateral_delta-realized_pnl>0 THEN collateral_delta-realized_pnl ELSE 0 END,NULL FROM closes
                UNION ALL
                SELECT user_id,CONCAT('CHARGE:MIS_FEE:',event_key),NULL,'REALIZED_CHARGE',fee,NULL FROM closes
            )
            SELECT (SELECT COUNT(*) FROM sales WHERE user_id=? AND (units<=0 OR fill_price IS NULL OR fill_price<=0))
                +(SELECT COUNT(*) FROM closes WHERE user_id=? AND (owned_position IS NULL OR units<=0 OR collateral_delta>0 OR fee<0))
                +COUNT(*) FROM expected e
            LEFT JOIN settlement_journal j ON j.user_id=e.user_id AND j.event_key=e.journal_key
            LEFT JOIN settlement_obligations o ON o.user_id=e.user_id AND o.source_key=e.source_key
            WHERE e.user_id=? AND (e.amount IS NULL OR e.amount<0
                OR (e.amount=0 AND (j.event_key IS NOT NULL OR o.id IS NOT NULL))
                OR (e.amount>0 AND (j.event_key IS NULL OR j.action<>e.action OR j.amount<>e.amount
                    OR j.reference_kind IS NOT NULL OR j.reference_id IS NOT NULL
                    OR (e.source_key IS NOT NULL AND (o.id IS NULL OR o.amount<>e.amount
                        OR o.obligation_kind<>'CASH_CREDIT' OR o.credit_policy<>'RESTRICTED' OR o.segment_code<>e.segment)))))
            """,Long.class,owner,owner,owner),0L);
    }

    /** New repayments identify the exact execution fill. Legacy UUID-only events cannot be matched by guesswork. */
    private static boolean linkedRepaymentsReconcile(JdbcTemplate db,long owner){
        return java.util.Objects.equals(db.queryForObject("""
            WITH repayment AS (
                SELECT e.event_key,e.event_type,e.principal_delta,e.amount,e.user_id,
                    p.id AS position_id,f.id AS fill_id,t.id AS ticket_id,
                    f.quantity,f.price,f.fee,t.side,t.product,t.stock_id,t.position_id AS ticket_position,
                    p.stock_id AS position_stock,p.product AS position_product,t.status,t.filled_units,
                    t.filled_legs,t.fill_value,t.fees,f.leg_number,
                    f.price*f.quantity+e.principal_delta-e.amount-f.fee AS net
                FROM paper_finance_events e
                LEFT JOIN paper_financing p ON p.id=e.position_id AND p.user_id=e.user_id
                LEFT JOIN paper_fills f ON f.id=SUBSTRING(e.event_key,6) AND f.user_id=e.user_id
                LEFT JOIN paper_tickets t ON t.id=f.ticket_id AND t.user_id=e.user_id
                WHERE e.user_id=? AND e.event_key LIKE 'FILL:%'
            )
            SELECT COUNT(*) FROM repayment r
            LEFT JOIN settlement_journal gain ON gain.user_id=r.user_id AND gain.event_key=CONCAT('PENDING:FINANCE_CLOSE:',r.event_key)
            LEFT JOIN settlement_journal loss ON loss.user_id=r.user_id AND loss.event_key=CONCAT('CHARGE:FINANCE_LOSS:',r.event_key)
            LEFT JOIN settlement_obligations o ON o.user_id=r.user_id AND o.source_key=CONCAT('FINANCE_CLOSE:',r.event_key)
            WHERE r.event_type<>'REPAY' OR r.principal_delta>0 OR r.amount<0
                OR r.position_id IS NULL OR r.fill_id IS NULL OR r.ticket_id IS NULL
                OR r.ticket_position IS NULL OR r.ticket_position<>r.position_id
                OR r.stock_id IS NULL OR r.stock_id<>r.position_stock OR r.product<>r.position_product
                OR r.product NOT IN ('MTF','COVER') OR r.side<>'SELL' OR r.status<>'FILLED'
                OR r.quantity<=0 OR r.price<=0 OR r.fee<0 OR r.leg_number<>0
                OR r.filled_legs<>1 OR r.filled_units<>r.quantity OR r.fill_value<>r.price*r.quantity OR r.fees<>r.fee
                OR (r.net>0 AND (gain.event_key IS NULL OR gain.action<>'PENDING_CREDIT' OR gain.amount<>r.net
                    OR o.id IS NULL OR o.amount<>r.net OR o.obligation_kind<>'CASH_CREDIT' OR o.credit_policy<>'REUSABLE' OR loss.event_key IS NOT NULL))
                OR (r.net<0 AND (loss.event_key IS NULL OR loss.action<>'REALIZED_CHARGE' OR loss.amount<>-r.net
                    OR gain.event_key IS NOT NULL OR o.id IS NOT NULL))
                OR (r.net=0 AND (gain.event_key IS NOT NULL OR loss.event_key IS NOT NULL OR o.id IS NOT NULL))
            """,Long.class,owner),0L);
    }
}
