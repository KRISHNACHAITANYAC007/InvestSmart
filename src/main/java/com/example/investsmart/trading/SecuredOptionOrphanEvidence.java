package com.example.investsmart.trading;

import org.springframework.jdbc.core.JdbcTemplate;

/** Owner-wide, read-only existence check for secured-option evidence whose product record is missing.
 *  A surviving opening is necessary, not sufficient: each selected lifecycle still needs its own receipt reader.
 */
public final class SecuredOptionOrphanEvidence {
    private SecuredOptionOrphanEvidence() {}

    public static boolean exists(JdbcTemplate db,long owner) {
        return Boolean.TRUE.equals(db.queryForObject("""
            WITH openings AS (
                SELECT id,'COVERED_CALL' AS kind FROM paper_covered_call_openings WHERE user_id=?
                UNION ALL SELECT id,'SECURED_PUT' FROM paper_secured_put_openings WHERE user_id=?
            ), terminals AS (
                SELECT position_id AS id,kind,'SECURED_CLOSE:' AS prefix FROM paper_secured_option_closures WHERE user_id=?
                UNION ALL SELECT position_id,kind,'SECURED_EXPIRY:' FROM paper_secured_option_expiries WHERE user_id=?
                UNION ALL SELECT position_id,kind,'SECURED_ASSIGN:' FROM paper_secured_option_assignments WHERE user_id=?
            ), expected_refs AS (
                SELECT kind,id AS ref FROM openings
                UNION ALL SELECT 'PAYMENT',CONCAT(kind,'_OPEN:',id) FROM openings
                UNION ALL SELECT 'PAYMENT',CONCAT(t.prefix,t.id) FROM terminals t
                    JOIN openings o ON o.id=t.id AND o.kind=t.kind
            ), refs AS (
                SELECT reference_kind AS kind,reference_id AS ref FROM settlement_allocations WHERE user_id=?
                UNION ALL SELECT reference_kind,reference_id FROM settlement_journal WHERE user_id=?
            )
            SELECT CASE WHEN
                EXISTS(SELECT 1 FROM terminals t WHERE NOT EXISTS(
                    SELECT 1 FROM openings o WHERE o.id=t.id AND o.kind=t.kind))
                OR EXISTS(SELECT 1 FROM refs r WHERE
                    (r.kind IN ('COVERED_CALL','SECURED_PUT') OR
                        (r.kind='PAYMENT' AND (r.ref LIKE 'COVERED!_CALL!_OPEN:%' ESCAPE '!'
                          OR r.ref LIKE 'SECURED!_PUT!_OPEN:%' ESCAPE '!'
                          OR r.ref LIKE 'SECURED!_CLOSE:%' ESCAPE '!'
                          OR r.ref LIKE 'SECURED!_EXPIRY:%' ESCAPE '!'
                          OR r.ref LIKE 'SECURED!_ASSIGN:%' ESCAPE '!')))
                    AND NOT EXISTS(SELECT 1 FROM expected_refs e WHERE e.kind=r.kind AND e.ref=r.ref))
                OR EXISTS(SELECT 1 FROM settlement_obligations s WHERE s.user_id=?
                    AND (s.source_key LIKE 'COVERED!_CALL!_PREMIUM:%' ESCAPE '!'
                         OR s.source_key LIKE 'SECURED!_PUT!_PREMIUM:%' ESCAPE '!')
                    AND NOT EXISTS(SELECT 1 FROM openings o WHERE s.source_key=CONCAT(o.kind,'_PREMIUM:',o.id)))
                OR EXISTS(SELECT 1 FROM paper_share_collateral s WHERE s.user_id=?
                    AND NOT EXISTS(SELECT 1 FROM openings o WHERE o.kind='COVERED_CALL' AND o.id=s.reference_id))
                OR EXISTS(SELECT 1 FROM settlement_lots l WHERE l.user_id=?
                    AND l.source_key LIKE 'SECURED!_ASSIGN!_DELIVERY:%' ESCAPE '!'
                    AND NOT EXISTS(SELECT 1 FROM terminals t JOIN openings o ON o.id=t.id AND o.kind=t.kind
                        WHERE t.prefix='SECURED_ASSIGN:' AND t.kind='SECURED_PUT'
                          AND l.source_key=CONCAT('SECURED_ASSIGN_DELIVERY:',t.id)))
                OR EXISTS(SELECT 1 FROM settlement_journal j WHERE j.user_id=? AND (
                    ((j.event_key LIKE 'PENDING:COVERED!_CALL!_PREMIUM:%' ESCAPE '!'
                        OR j.event_key LIKE 'PENDING:SECURED!_PUT!_PREMIUM:%' ESCAPE '!')
                        AND NOT EXISTS(SELECT 1 FROM openings o WHERE j.event_key=CONCAT('PENDING:',o.kind,'_PREMIUM:',o.id)))
                    OR ((j.event_key LIKE 'CREDIT:SECURED!_ASSIGN!_RECEIPT:%' ESCAPE '!'
                         OR j.event_key LIKE 'ASSIGNED!_LOTS:%' ESCAPE '!')
                        AND NOT EXISTS(SELECT 1 FROM terminals t JOIN openings o ON o.id=t.id AND o.kind=t.kind
                            WHERE t.prefix='SECURED_ASSIGN:' AND t.kind='COVERED_CALL'
                              AND (j.event_key=CONCAT('CREDIT:SECURED_ASSIGN_RECEIPT:',t.id)
                                   OR j.event_key=CONCAT('ASSIGNED_LOTS:',t.id))))
                    OR (j.event_key LIKE 'DELIVER:SECURED!_ASSIGN!_DELIVERY:%' ESCAPE '!'
                        AND NOT EXISTS(SELECT 1 FROM terminals t JOIN openings o ON o.id=t.id AND o.kind=t.kind
                            WHERE t.prefix='SECURED_ASSIGN:' AND t.kind='SECURED_PUT'
                              AND j.event_key=CONCAT('DELIVER:SECURED_ASSIGN_DELIVERY:',t.id)))
                ))
            THEN TRUE ELSE FALSE END
            """,Boolean.class,owner,owner,owner,owner,owner,owner,owner,owner,owner,owner,owner));
    }
}
