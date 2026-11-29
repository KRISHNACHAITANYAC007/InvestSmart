CREATE TABLE IF NOT EXISTS paper_amo_queue (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,
 payload_sha256 VARCHAR(64) NOT NULL,stock_id BIGINT NOT NULL,instrument_key VARCHAR(120) NOT NULL,
 quantity INT NOT NULL,limit_price DECIMAL(19,2) NOT NULL,
 fee_rate DECIMAL(9,6) NOT NULL,fee_cap DECIMAL(19,2) NOT NULL,policy_version VARCHAR(120) NOT NULL,
 session_version VARCHAR(120) NOT NULL,session_open TIMESTAMP NOT NULL,session_close TIMESTAMP NOT NULL,
 reserved_cash DECIMAL(19,2) NOT NULL,status VARCHAR(24) NOT NULL,
 execution_ticket_id VARCHAR(36),last_reason VARCHAR(80),created_at TIMESTAMP NOT NULL,updated_at TIMESTAMP NOT NULL,
 CONSTRAINT uq_amo_request UNIQUE(user_id,request_id),
 CONSTRAINT uq_amo_execution UNIQUE(execution_ticket_id),
 CONSTRAINT ck_amo_quantity CHECK(quantity BETWEEN 1 AND 1000000),
 CONSTRAINT ck_amo_limit CHECK(limit_price>0),
 CONSTRAINT ck_amo_fee CHECK(fee_rate>=0 AND fee_rate<=0.1 AND fee_cap>=0),
 CONSTRAINT ck_amo_window CHECK(session_close>session_open),
 CONSTRAINT ck_amo_state CHECK(status='QUEUED' OR status='CANCELLED' OR status='FILLED' OR status='REJECTED' OR status='EXPIRED'),
 CONSTRAINT ck_amo_reserved CHECK((status='QUEUED' AND reserved_cash>0) OR (status<>'QUEUED' AND reserved_cash=0)),
 CONSTRAINT ck_amo_execution CHECK((status='FILLED' AND execution_ticket_id IS NOT NULL) OR (status<>'FILLED' AND execution_ticket_id IS NULL)),
 INDEX ix_amo_dispatch(status,session_open,id),INDEX ix_amo_owner(user_id,created_at,id)
);
