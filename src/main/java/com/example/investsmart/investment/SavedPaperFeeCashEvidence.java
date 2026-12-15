package com.example.investsmart.investment;

import org.springframework.jdbc.core.JdbcTemplate;

/** Owned CASH ticket receipts: regular fees are charges; AMO/basket fees are embedded in spend.
 * Caller supplies an initialized, bounded, read-only account snapshot; this is not a full expense report.
 */
public final class SavedPaperFeeCashEvidence {
    private SavedPaperFeeCashEvidence(){}
    public static boolean reconciles(JdbcTemplate db,long owner){
        return java.util.Objects.equals(db.queryForObject("""
            WITH tickets AS (
                SELECT t.*,a.initialized_at,
                    CASE WHEN t.variety='AMO' THEN 'PAPER_AMO'
                         WHEN t.request_id LIKE 'BASKET:%' THEN 'PAPER_BASKET' ELSE 'DIRECT' END AS route
                FROM paper_tickets t JOIN settlement_accounts a ON a.user_id=t.user_id
                WHERE t.user_id=? AND t.product='CASH'
            ), details AS (
                SELECT t.id AS ticket_id,t.user_id,t.route,t.initialized_at AS filled_at_boundary,
                    f.id AS fill_id,f.user_id AS fill_owner,f.leg_number,f.quantity,f.price,f.fee,f.created_at
                FROM tickets t
                JOIN paper_fills f ON f.ticket_id=t.id
            ), totals AS (
                SELECT ticket_id,COUNT(*) AS fill_count,COUNT(DISTINCT leg_number) AS leg_count,
                    MIN(leg_number) AS first_leg,MAX(leg_number) AS last_leg,
                    SUM(quantity) AS units,SUM(price*quantity) AS gross,SUM(fee) AS fees,
                    SUM(CASE WHEN fill_owner<>user_id OR quantity<=0 OR price<=0 OR fee<0 THEN 1 ELSE 0 END) AS invalid
                FROM details GROUP BY ticket_id
            ), direct_fees AS (
                SELECT user_id,CONCAT('CHARGE:PAPER_FEE:',ticket_id,':',leg_number) AS journal_key,fee,
                    created_at,filled_at_boundary FROM details WHERE route='DIRECT'
            ), deferred AS (
                SELECT t.id,t.user_id,t.route,t.stock_id,t.instrument_key,t.quantity,t.fill_value,t.fees,t.side,t.status,
                    t.request_id,t.variety,t.filled_legs,t.filled_units,t.legs,t.policy_version,t.limit_price,
                    q.id AS linked_id,q.quantity AS linked_quantity,q.stock_id AS linked_stock,q.instrument_key AS linked_listing,
                    q.fee_rate,q.fee_cap,q.policy_version AS linked_policy,q.limit_price AS linked_limit,
                    q.status AS linked_status,q.execution_ticket_id
                FROM tickets t LEFT JOIN paper_amo_queue q ON q.id=t.id AND q.user_id=t.user_id WHERE t.route='PAPER_AMO'
                UNION ALL
                SELECT t.id,t.user_id,t.route,t.stock_id,t.instrument_key,t.quantity,t.fill_value,t.fees,t.side,t.status,
                    t.request_id,t.variety,t.filled_legs,t.filled_units,t.legs,t.policy_version,t.limit_price,
                    b.id,b.quantity,b.stock_id,b.instrument_key,b.fee_rate,b.fee_cap,b.policy_version,b.limit_price,b.status,b.execution_ticket_id
                FROM tickets t LEFT JOIN paper_basket_legs b ON b.id=t.id AND b.user_id=t.user_id WHERE t.route='PAPER_BASKET'
            )
            SELECT
                (SELECT COUNT(*) FROM tickets t LEFT JOIN totals d ON d.ticket_id=t.id
                    WHERE t.quantity<=0 OR t.legs<1 OR t.legs>10 OR t.filled_units<0 OR t.filled_units>t.quantity
                        OR t.filled_legs<0 OR t.filled_legs>t.legs OR t.fill_value<0 OR t.fees<0
                        OR t.lot_size<=0 OR MOD(t.quantity,NULLIF(t.lot_size,0))<>0 OR t.quantity<CAST(t.lot_size AS DECIMAL(19,0))*t.legs
                        OR t.filled_legs<>COALESCE(d.fill_count,0) OR t.filled_legs<>COALESCE(d.leg_count,0)
                        OR t.filled_units<>COALESCE(d.units,0) OR t.fill_value<>COALESCE(d.gross,0) OR t.fees<>COALESCE(d.fees,0)
                        OR COALESCE(d.invalid,0)<>0 OR (d.fill_count>0 AND (d.first_leg<>0 OR d.last_leg<>t.filled_legs-1))
                        OR (t.status='FILLED' AND (t.filled_units<>t.quantity OR t.filled_legs<>t.legs))
                        OR (t.status IN ('PENDING','TRIGGERED','REPLACED') AND (t.filled_units<>0 OR t.filled_legs<>0))
                        OR (t.status='PART_FILLED' AND (t.filled_units<=0 OR t.filled_units>=t.quantity OR t.filled_legs<=0 OR t.filled_legs>=t.legs))
                        OR (t.status IN ('CANCELLED','EXPIRED','OCO_CANCELLED','POLICY_CHANGED') AND NOT
                            ((t.filled_units=0 AND t.filled_legs=0) OR
                             (t.filled_units>0 AND t.filled_units<t.quantity AND t.filled_legs>0 AND t.filled_legs<t.legs)))
                        OR t.status NOT IN ('FILLED','PENDING','TRIGGERED','REPLACED','PART_FILLED','CANCELLED','EXPIRED','OCO_CANCELLED','POLICY_CHANGED'))
                +(SELECT COUNT(*) FROM details d JOIN tickets t ON t.id=d.ticket_id
                    WHERE d.quantity<>(t.quantity-MOD(t.quantity,NULLIF(CAST(t.lot_size AS DECIMAL(19,0))*t.legs,0)))/NULLIF(t.legs,0)
                        +CASE WHEN CAST(d.leg_number AS DECIMAL(19,0))*t.lot_size<MOD(t.quantity,NULLIF(CAST(t.lot_size AS DECIMAL(19,0))*t.legs,0)) THEN t.lot_size ELSE 0 END)
                +(SELECT COUNT(*) FROM paper_fills f WHERE f.user_id=?
                    AND NOT EXISTS(SELECT 1 FROM paper_tickets t WHERE t.id=f.ticket_id AND t.user_id=f.user_id))
                +(SELECT COUNT(*) FROM direct_fees d LEFT JOIN settlement_journal j ON j.user_id=d.user_id AND j.event_key=d.journal_key
                    WHERE (j.event_key IS NOT NULL AND (d.fee<=0 OR j.amount<>d.fee OR j.action<>'REALIZED_CHARGE' OR j.reference_kind IS NOT NULL OR j.reference_id IS NOT NULL))
                        OR (d.created_at>=d.filled_at_boundary AND d.fee>0 AND j.event_key IS NULL))
                +(SELECT COUNT(*) FROM settlement_journal j WHERE j.user_id=? AND j.event_key LIKE 'CHARGE:PAPER!_FEE:%' ESCAPE '!'
                    AND NOT EXISTS(SELECT 1 FROM direct_fees d WHERE d.user_id=j.user_id AND d.journal_key=j.event_key))
                +(SELECT COUNT(*) FROM deferred d LEFT JOIN settlement_journal j ON j.user_id=d.user_id AND j.event_key=CONCAT('SPEND:',d.route,':',d.id,':FILL')
                    WHERE d.linked_id IS NULL OR d.execution_ticket_id IS NULL OR d.execution_ticket_id<>d.id OR d.linked_status<>'FILLED'
                        OR d.side<>'BUY' OR d.status<>'FILLED' OR d.filled_legs<>1 OR d.legs<>1 OR d.filled_units<>d.quantity
                        OR d.stock_id IS NULL OR d.stock_id<>d.linked_stock OR d.instrument_key IS NULL OR d.instrument_key<>d.linked_listing
                        OR d.quantity<>d.linked_quantity OR d.policy_version<>d.linked_policy OR d.limit_price IS NULL OR d.limit_price<>d.linked_limit
                        OR d.fill_value>d.quantity*d.linked_limit OR d.fees<>ROUND(LEAST(d.fill_value*d.fee_rate,d.fee_cap),2)
                        OR (d.route='PAPER_AMO' AND d.request_id<>CONCAT('AMO-',d.id))
                        OR (d.route='PAPER_BASKET' AND (d.request_id<>CONCAT('BASKET:',d.id) OR d.variety<>'REGULAR'))
                        OR j.event_key IS NULL OR j.action<>'SPEND' OR j.amount<>d.fill_value+d.fees
                        OR j.reference_kind IS NULL OR j.reference_kind<>d.route OR j.reference_id IS NULL OR j.reference_id<>d.id)
                +(SELECT COUNT(*) FROM paper_amo_queue q WHERE q.user_id=? AND q.status='FILLED'
                    AND NOT EXISTS(SELECT 1 FROM deferred d WHERE d.route='PAPER_AMO' AND d.id=q.id AND d.user_id=q.user_id AND d.id=q.execution_ticket_id))
                +(SELECT COUNT(*) FROM paper_basket_legs b WHERE b.user_id=? AND b.status='FILLED'
                    AND NOT EXISTS(SELECT 1 FROM deferred d WHERE d.route='PAPER_BASKET' AND d.id=b.id AND d.user_id=b.user_id AND d.id=b.execution_ticket_id))
            """,Long.class,owner,owner,owner,owner,owner),0L);
    }
}
