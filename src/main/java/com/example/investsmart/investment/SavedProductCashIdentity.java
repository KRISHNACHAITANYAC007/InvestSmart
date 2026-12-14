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
                SELECT CONCAT('PENDING:',source_key) AS ref FROM settlement_obligations
                    WHERE user_id=? AND obligation_kind='CASH_CREDIT'
                UNION
                SELECT event_key FROM settlement_journal WHERE user_id=?
                    AND action IN ('PENDING_CREDIT','SETTLED_CREDIT','REALIZED_CHARGE')
            )
            SELECT COUNT(*) FROM refs r WHERE
                (r.ref LIKE 'PENDING:OPTION!_SELL:%' ESCAPE '!' AND NOT EXISTS(
                    SELECT 1 FROM option_orders p WHERE p.user_id=? AND p.status='FILLED' AND p.side='SELL'
                        AND CONCAT('PENDING:OPTION_SELL:',p.id)=r.ref))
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
                    WHERE e.user_id=? AND e.event_type='CLOSE' AND (
                        CONCAT('PENDING:MIS_PROFIT:',e.event_key)=r.ref
                        OR CONCAT('CREDIT:MIS_RETURN:',e.event_key)=r.ref
                        OR CONCAT('CHARGE:MIS_LOSS:',e.event_key)=r.ref
                        OR CONCAT('CHARGE:MIS_FEE:',e.event_key)=r.ref)))
                OR ((r.ref LIKE 'PENDING:FINANCE!_CLOSE:%' ESCAPE '!'
                    OR r.ref LIKE 'CHARGE:FINANCE!_LOSS:%' ESCAPE '!') AND NOT EXISTS(
                    SELECT 1 FROM paper_finance_events e
                    JOIN paper_financing p ON p.user_id=e.user_id AND p.id=e.position_id
                    WHERE e.user_id=? AND e.event_type='REPAY' AND (
                        CONCAT('PENDING:FINANCE_CLOSE:',e.event_key)=r.ref
                        OR CONCAT('CHARGE:FINANCE_LOSS:',e.event_key)=r.ref)))
            """,Long.class,owner,owner,owner,owner,owner,owner),0L);
    }
}
