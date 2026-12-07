CREATE TABLE IF NOT EXISTS paper_price_alerts (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,
 stock_id BIGINT NOT NULL,instrument_key VARCHAR(120) NOT NULL,condition_code VARCHAR(16) NOT NULL,
 threshold DECIMAL(19,2) NOT NULL,created_at TIMESTAMP(6) NOT NULL,expires_at TIMESTAMP(6) NOT NULL,
 state VARCHAR(12) NOT NULL,revision BIGINT NOT NULL,last_accepted_at TIMESTAMP(6) NULL,updated_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_price_alert_request UNIQUE(user_id,request_id),
 CONSTRAINT uq_price_alert_owner UNIQUE(id,user_id),
 CONSTRAINT ck_price_alert_identity CHECK(user_id>0 AND stock_id>0 AND condition_code IN ('AT_OR_ABOVE','AT_OR_BELOW')),
 CONSTRAINT ck_price_alert_threshold CHECK(threshold>0 AND threshold<=10000000),
 CONSTRAINT ck_price_alert_time CHECK(expires_at>created_at AND updated_at>=created_at AND (last_accepted_at IS NULL OR (last_accepted_at>=created_at AND last_accepted_at<expires_at))),
 CONSTRAINT ck_price_alert_revision CHECK(revision>=0 AND revision<9223372036854775807),
 CONSTRAINT ck_price_alert_state CHECK(state IN ('ACTIVE','TRIGGERED','CANCELLED','EXPIRED') AND (state<>'TRIGGERED' OR last_accepted_at IS NOT NULL)),
 INDEX ix_price_alert_owner(user_id,created_at,id),
 INDEX ix_price_alert_due(state,expires_at,id),
 INDEX ix_price_alert_listing(state,instrument_key,id)
);
CREATE TABLE IF NOT EXISTS paper_price_alert_history (
 alert_id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,trigger_revision BIGINT NOT NULL,
 quote_price DECIMAL(19,2) NOT NULL,observed_at TIMESTAMP(6) NOT NULL,triggered_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_price_alert_history_owner FOREIGN KEY(alert_id,user_id) REFERENCES paper_price_alerts(id,user_id),
 CONSTRAINT ck_price_alert_history_revision CHECK(trigger_revision>0 AND trigger_revision<9223372036854775807),
 CONSTRAINT ck_price_alert_history_price CHECK(quote_price>0 AND quote_price<=10000000),
 CONSTRAINT ck_price_alert_history_time CHECK(observed_at<=triggered_at),
 INDEX ix_price_alert_history_owner(user_id,triggered_at,alert_id)
);
