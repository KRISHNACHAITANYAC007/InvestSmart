-- No backfill: pre-existing marks and closures have unknown review provenance.
CREATE TABLE IF NOT EXISTS paper_futures_decisions (
 position_id VARCHAR(36) NOT NULL,user_id BIGINT NOT NULL,session_date DATE NOT NULL,
 selected_action VARCHAR(5) NOT NULL,review_version VARCHAR(120) NOT NULL,
 reviewed_at TIMESTAMP(6) NOT NULL,published_at TIMESTAMP(6) NOT NULL,applied_at TIMESTAMP(6) NOT NULL,
 evidence_payload VARCHAR(2048) NOT NULL,evidence_sha256 VARCHAR(64) NOT NULL,
 PRIMARY KEY(position_id,session_date),
 CONSTRAINT fk_futures_decision_owner FOREIGN KEY(position_id,user_id) REFERENCES paper_futures_positions(id,user_id) ON DELETE CASCADE,
 CONSTRAINT ck_futures_decision_action CHECK(selected_action IN ('MARK','CLOSE')),
 CONSTRAINT ck_futures_decision_time CHECK(published_at<=reviewed_at AND reviewed_at<=applied_at),
 INDEX ix_futures_decision_owner(user_id,session_date,position_id)
);
