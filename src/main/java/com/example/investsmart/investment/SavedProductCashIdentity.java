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
                        AND CONCAT('PENDING:OPTION_EXPIRY:',p.id)=r.ref))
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
            """,Long.class,owner,owner,owner,owner,owner,owner),0L) && linkedRepaymentsReconcile(db,owner);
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
