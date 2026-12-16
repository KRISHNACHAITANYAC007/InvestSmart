CREATE TABLE IF NOT EXISTS auth_sessions (
 factor_completed BOOLEAN NOT NULL DEFAULT FALSE,
 id VARCHAR(64) PRIMARY KEY,user_id BIGINT NOT NULL,expires_at TIMESTAMP NOT NULL,created_at TIMESTAMP NOT NULL,last_activity_at TIMESTAMP NOT NULL,
 revoked BOOLEAN NOT NULL DEFAULT FALSE,reauth_at TIMESTAMP NULL,source_label VARCHAR(100),device_label VARCHAR(160),INDEX ix_auth_sessions_user(user_id)
);
CREATE TABLE IF NOT EXISTS auth_actions (
 token_hash VARCHAR(64) PRIMARY KEY,user_id BIGINT NOT NULL,purpose VARCHAR(20) NOT NULL,
 expires_at TIMESTAMP NOT NULL,payload VARCHAR(2000),used BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE IF NOT EXISTS passkey_credentials (
 credential_hash VARCHAR(64) PRIMARY KEY,credential_id TEXT NOT NULL,user_id BIGINT NOT NULL,
 user_handle VARCHAR(100) NOT NULL,public_key_cose TEXT NOT NULL,signature_count BIGINT NOT NULL DEFAULT 0,
 created_at TIMESTAMP NOT NULL,last_used_at TIMESTAMP NULL,INDEX ix_passkey_user(user_id)
);
CREATE TABLE IF NOT EXISTS passkey_challenges (
 challenge_hash VARCHAR(64) PRIMARY KEY,user_id BIGINT NOT NULL,session_id VARCHAR(64) NOT NULL,
 purpose VARCHAR(30) NOT NULL,request_cipher TEXT NOT NULL,expires_at TIMESTAMP NOT NULL,
 used BOOLEAN NOT NULL DEFAULT FALSE,INDEX ix_passkey_challenge_user(user_id,expires_at)
);
CREATE TABLE IF NOT EXISTS trusted_device_locks (
 session_id VARCHAR(64) PRIMARY KEY,locked_at TIMESTAMP NOT NULL
);
CREATE TABLE IF NOT EXISTS admin_credentials (
 user_id BIGINT PRIMARY KEY,secret_cipher VARCHAR(1000) NOT NULL,last_step BIGINT NOT NULL DEFAULT -1,recovery_hashes VARCHAR(2000) NOT NULL
);
CREATE TABLE IF NOT EXISTS owner_admin (singleton_id INT PRIMARY KEY,user_id BIGINT NOT NULL UNIQUE);
CREATE TABLE IF NOT EXISTS security_events (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,occurred_at TIMESTAMP NOT NULL,event_type VARCHAR(60) NOT NULL,
 user_id BIGINT,subject_key VARCHAR(64) NOT NULL,source_key VARCHAR(64) NOT NULL,source_label VARCHAR(100),route VARCHAR(160),details VARCHAR(300),
 INDEX ix_security_event_subject(event_type,subject_key,occurred_at),INDEX ix_security_event_source(event_type,source_key,occurred_at)
);
CREATE TABLE IF NOT EXISTS security_alerts (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,rule_name VARCHAR(60) NOT NULL,subject_key VARCHAR(64) NOT NULL,user_id BIGINT,
 severity VARCHAR(10) NOT NULL,status VARCHAR(20) NOT NULL,occurrences INT NOT NULL,
 first_at TIMESTAMP NOT NULL,last_at TIMESTAMP NOT NULL,reviewed_by BIGINT,notes VARCHAR(1200),seen BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE IF NOT EXISTS admin_audit (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,occurred_at TIMESTAMP NOT NULL,actor_id BIGINT NOT NULL,
 target_id BIGINT,action_name VARCHAR(60) NOT NULL,reason VARCHAR(1200) NOT NULL
);
CREATE TABLE IF NOT EXISTS security_mutex (id INT PRIMARY KEY);
INSERT INTO security_mutex(id) SELECT 1 WHERE NOT EXISTS(SELECT 1 FROM security_mutex WHERE id=1);
CREATE TABLE IF NOT EXISTS mail_outbox (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,recipient VARCHAR(255) NOT NULL,subject_line VARCHAR(150) NOT NULL,
 body_cipher VARCHAR(4000) NOT NULL,created_at TIMESTAMP NOT NULL,attempts INT NOT NULL DEFAULT 0,sent BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE IF NOT EXISTS mail_action_links (
 mail_id BIGINT PRIMARY KEY,token_hash VARCHAR(64) NOT NULL,purpose VARCHAR(20) NOT NULL,
 CONSTRAINT fk_mail_action_outbox FOREIGN KEY(mail_id) REFERENCES mail_outbox(id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS mail_delivery_failures (
 mail_id BIGINT PRIMARY KEY,error_code VARCHAR(40) NOT NULL,recorded_at TIMESTAMP NOT NULL
);
CREATE TABLE IF NOT EXISTS admin_balance_adjustments (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,occurred_at TIMESTAMP NOT NULL,actor_id BIGINT NOT NULL,user_id BIGINT,
 amount DECIMAL(19,2) NOT NULL,balance_after DECIMAL(19,2) NOT NULL,reason VARCHAR(1000) NOT NULL
);
CREATE TABLE IF NOT EXISTS admin_listing_overrides (
 asset_type VARCHAR(8) NOT NULL,reference_id VARCHAR(180) NOT NULL,available BOOLEAN NOT NULL,
 open_date DATE,close_date DATE,allotment_date DATE,listing_date DATE,
 reason VARCHAR(1000) NOT NULL,actor_id BIGINT NOT NULL,updated_at TIMESTAMP NOT NULL,
 PRIMARY KEY(asset_type,reference_id)
);
CREATE TABLE IF NOT EXISTS admin_runtime_health (
 service_name VARCHAR(40) PRIMARY KEY,last_started_at TIMESTAMP,last_completed_at TIMESTAMP,
 last_success_at TIMESTAMP,last_failure_at TIMESTAMP,last_failure VARCHAR(200),
 failure_count BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS option_positions (
 user_id BIGINT NOT NULL,instrument_key VARCHAR(100) NOT NULL,symbol VARCHAR(180) NOT NULL,
 expiry DATE NOT NULL,strike_price DECIMAL(19,2) NOT NULL,option_type VARCHAR(2) NOT NULL,
 lot_size INT NOT NULL,units INT NOT NULL,cost_amount DECIMAL(19,2) NOT NULL,
 last_price DECIMAL(19,2),mark_at TIMESTAMP,PRIMARY KEY(user_id,instrument_key,expiry)
);
CREATE TABLE IF NOT EXISTS option_orders (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,
 instrument_key VARCHAR(100) NOT NULL,symbol VARCHAR(180) NOT NULL,expiry DATE NOT NULL,
 strike_price DECIMAL(19,2) NOT NULL,option_type VARCHAR(2) NOT NULL,lot_size INT NOT NULL,
 units INT NOT NULL,side VARCHAR(12) NOT NULL,order_kind VARCHAR(20) NOT NULL,
 trigger_price DECIMAL(19,2),reserved_cash DECIMAL(19,2) NOT NULL,status VARCHAR(20) NOT NULL,
 fill_price DECIMAL(19,2),realized_pnl DECIMAL(19,2),created_at TIMESTAMP NOT NULL,filled_at TIMESTAMP,last_checked_at TIMESTAMP,
 expiry_close_basis VARCHAR(128),expiry_cost_basis DECIMAL(19,2),
 CONSTRAINT uq_option_request UNIQUE(user_id,request_id)
);

CREATE TABLE IF NOT EXISTS equity_pending_orders (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,
 stock_id BIGINT NOT NULL,units INT NOT NULL,side VARCHAR(4) NOT NULL,order_kind VARCHAR(20) NOT NULL,
 trigger_price DECIMAL(19,2) NOT NULL,reserved_cash DECIMAL(19,2) NOT NULL,status VARCHAR(20) NOT NULL,
 order_id BIGINT,created_at TIMESTAMP NOT NULL,valid_date DATE NOT NULL,last_checked_at TIMESTAMP,
 CONSTRAINT uq_equity_pending_request UNIQUE(user_id,request_id)
);
CREATE TABLE IF NOT EXISTS phone_credentials (
 user_id BIGINT PRIMARY KEY,
 credential_hash VARCHAR(64) NOT NULL UNIQUE,
 credential_id TEXT NOT NULL,
 user_handle VARCHAR(100) NOT NULL,
 public_key_cose TEXT NOT NULL,
 signature_count BIGINT NOT NULL DEFAULT 0,
 secret_cipher TEXT NOT NULL,
 last_step BIGINT NOT NULL DEFAULT -1,
 recovery_hashes TEXT NOT NULL,
 ready BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMP NOT NULL,
 last_used_at TIMESTAMP NULL
);
CREATE TABLE IF NOT EXISTS phone_actions (
 token_hash VARCHAR(64) PRIMARY KEY,
 user_id BIGINT NOT NULL,
 purpose VARCHAR(30) NOT NULL,
 parent_hash VARCHAR(64) NULL,
 binding_hash VARCHAR(64) NULL,
 payload TEXT NULL,
 used BOOLEAN NOT NULL DEFAULT FALSE,
 expires_at TIMESTAMP NOT NULL,
 INDEX idx_phone_actions_user(user_id)
);
CREATE TABLE IF NOT EXISTS phone_sessions (
 id_hash VARCHAR(64) PRIMARY KEY,
 user_id BIGINT NOT NULL,
 credential_hash VARCHAR(64) NOT NULL,
 expires_at TIMESTAMP NOT NULL,
 INDEX idx_phone_sessions_user(user_id)
);

CREATE TABLE IF NOT EXISTS paper_tickets (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(100) NOT NULL,
 stock_id BIGINT,instrument_key VARCHAR(100),expiry DATE,position_id VARCHAR(36),
 side VARCHAR(4) NOT NULL,product VARCHAR(12) NOT NULL,variety VARCHAR(12) NOT NULL,
 order_kind VARCHAR(20) NOT NULL,validity VARCHAR(8) NOT NULL,quantity INT NOT NULL,filled_units INT NOT NULL DEFAULT 0,
 legs INT NOT NULL,filled_legs INT NOT NULL DEFAULT 0,lot_size INT NOT NULL,
 limit_price DECIMAL(19,2),trigger_price DECIMAL(19,2),ceiling_price DECIMAL(19,2) NOT NULL,
 stop_percent DECIMAL(10,4),target_percent DECIMAL(10,4),stop_price DECIMAL(19,2),target_price DECIMAL(19,2),group_id VARCHAR(36),parent_id VARCHAR(36),
 reserved_cash DECIMAL(19,2) NOT NULL,reserved_units INT NOT NULL DEFAULT 0,
 status VARCHAR(24) NOT NULL,triggered BOOLEAN NOT NULL DEFAULT FALSE,
 fill_value DECIMAL(19,2) NOT NULL DEFAULT 0,fees DECIMAL(19,2) NOT NULL DEFAULT 0,
 policy_version VARCHAR(40) NOT NULL,last_error VARCHAR(300),expires_at TIMESTAMP NOT NULL,
 created_at TIMESTAMP NOT NULL,last_checked_at TIMESTAMP,original_validity VARCHAR(8) NULL,
 CONSTRAINT uq_paper_request UNIQUE(user_id,request_id),INDEX ix_paper_pending(status,last_checked_at)
);
CREATE TABLE IF NOT EXISTS paper_fills (
 id VARCHAR(36) PRIMARY KEY,ticket_id VARCHAR(36) NOT NULL,user_id BIGINT NOT NULL,leg_number INT NOT NULL,
 quantity INT NOT NULL,price DECIMAL(19,2) NOT NULL,fee DECIMAL(19,2) NOT NULL,
 legacy_order_id VARCHAR(40),created_at TIMESTAMP NOT NULL,CONSTRAINT uq_paper_leg UNIQUE(ticket_id,leg_number),
 INDEX ix_paper_fill_user_time(user_id,created_at,id)
);
CREATE TABLE IF NOT EXISTS paper_financing (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,stock_id BIGINT NOT NULL,product VARCHAR(12) NOT NULL,
 quantity INT NOT NULL,cost_amount DECIMAL(19,2) NOT NULL,principal DECIMAL(19,2) NOT NULL,
 interest DECIMAL(19,2) NOT NULL DEFAULT 0,interest_rate DECIMAL(10,6) NOT NULL,
 realized_pnl DECIMAL(19,2) NOT NULL DEFAULT 0,last_price DECIMAL(19,2),mark_at TIMESTAMP,
 stop_price DECIMAL(19,2),close_requested BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMP NOT NULL,last_accrued_date DATE NOT NULL,last_checked_at TIMESTAMP,last_error VARCHAR(300)
);
CREATE TABLE IF NOT EXISTS paper_finance_events (
 event_key VARCHAR(140) PRIMARY KEY,position_id VARCHAR(36) NOT NULL,user_id BIGINT NOT NULL,
 event_type VARCHAR(24) NOT NULL,principal_delta DECIMAL(19,2) NOT NULL,
 amount DECIMAL(19,2) NOT NULL,occurred_at TIMESTAMP NOT NULL,INDEX ix_paper_finance_history(position_id,occurred_at),
 INDEX ix_finance_event_user_time(user_id,occurred_at,event_key)
);

CREATE TABLE IF NOT EXISTS settlement_calendar_versions (
 id VARCHAR(36) PRIMARY KEY,exchange_code VARCHAR(12) NOT NULL,segment_code VARCHAR(24) NOT NULL,
 first_date DATE NOT NULL,last_date DATE NOT NULL,source_url VARCHAR(1000) NOT NULL,
 content_sha256 VARCHAR(64) NOT NULL,imported_at TIMESTAMP NOT NULL,
 CONSTRAINT uq_settlement_calendar_content UNIQUE(exchange_code,segment_code,content_sha256)
);
CREATE TABLE IF NOT EXISTS settlement_calendar_days (
 version_id VARCHAR(36) NOT NULL,calendar_date DATE NOT NULL,
 trading_open BOOLEAN NOT NULL,settlement_open BOOLEAN NOT NULL,note VARCHAR(300),
 PRIMARY KEY(version_id,calendar_date),
 CONSTRAINT fk_settlement_calendar_version FOREIGN KEY(version_id) REFERENCES settlement_calendar_versions(id)
);
CREATE TABLE IF NOT EXISTS settlement_calendar_active (
 exchange_code VARCHAR(12) NOT NULL,segment_code VARCHAR(24) NOT NULL,version_id VARCHAR(36) NOT NULL,
 PRIMARY KEY(exchange_code,segment_code),
 CONSTRAINT fk_settlement_calendar_active FOREIGN KEY(version_id) REFERENCES settlement_calendar_versions(id)
);
CREATE TABLE IF NOT EXISTS settlement_calendar_audit (
 id VARCHAR(36) PRIMARY KEY,version_id VARCHAR(36) NOT NULL,activated_at TIMESTAMP NOT NULL,
 operator_label VARCHAR(100) NOT NULL,reason VARCHAR(300) NOT NULL,
 CONSTRAINT fk_settlement_calendar_audit FOREIGN KEY(version_id) REFERENCES settlement_calendar_versions(id)
);
CREATE TABLE IF NOT EXISTS settlement_calendar_mutex (id INT PRIMARY KEY);
INSERT INTO settlement_calendar_mutex(id) SELECT 1 WHERE NOT EXISTS (SELECT 1 FROM settlement_calendar_mutex WHERE id=1);
CREATE TABLE IF NOT EXISTS settlement_accounts (
 user_id BIGINT PRIMARY KEY,opening_cash DECIMAL(19,2) NOT NULL,
 settled_cash DECIMAL(19,2) NOT NULL,initialized_at TIMESTAMP NOT NULL
);
CREATE TABLE IF NOT EXISTS settlement_obligations (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,source_key VARCHAR(160) NOT NULL,
 exchange_code VARCHAR(12) NOT NULL,segment_code VARCHAR(24) NOT NULL,trade_date DATE NOT NULL,
 obligation_kind VARCHAR(24) NOT NULL,credit_policy VARCHAR(24) NOT NULL,
 amount DECIMAL(19,2) NOT NULL,remaining_credit DECIMAL(19,2) NOT NULL,
 status VARCHAR(24) NOT NULL,calendar_version VARCHAR(36),expected_date DATE,cutoff_at TIMESTAMP NULL,
 created_at TIMESTAMP NOT NULL,settled_at TIMESTAMP NULL,
 CONSTRAINT uq_settlement_obligation UNIQUE(user_id,source_key),
 INDEX ix_settlement_due(status,cutoff_at),INDEX ix_settlement_user(user_id,status)
);
CREATE TABLE IF NOT EXISTS settlement_lots (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,stock_id BIGINT NOT NULL,source_key VARCHAR(160) NOT NULL,
 obligation_id VARCHAR(36),initial_units INT NOT NULL,remaining_units INT NOT NULL,
 settled BOOLEAN NOT NULL,cost_amount DECIMAL(30,12),created_at TIMESTAMP NOT NULL,
 CONSTRAINT uq_settlement_lot UNIQUE(user_id,source_key),INDEX ix_settlement_lot_user(user_id,stock_id)
);
CREATE TABLE IF NOT EXISTS settlement_allocations (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,reference_kind VARCHAR(24) NOT NULL,
 reference_id VARCHAR(100) NOT NULL,source_key VARCHAR(160) NOT NULL,
 amount DECIMAL(19,2) NOT NULL,remaining_amount DECIMAL(19,2) NOT NULL,
 status VARCHAR(24) NOT NULL,created_at TIMESTAMP NOT NULL,
 CONSTRAINT uq_settlement_allocation UNIQUE(user_id,reference_kind,reference_id,source_key),
 INDEX ix_settlement_allocation_user(user_id,status)
);

CREATE TABLE IF NOT EXISTS settlement_journal (
 user_id BIGINT NOT NULL,event_key VARCHAR(160) NOT NULL,action VARCHAR(24) NOT NULL,
 fingerprint VARCHAR(64) NOT NULL,amount DECIMAL(19,2) NOT NULL,
 reference_kind VARCHAR(24),reference_id VARCHAR(100),occurred_at TIMESTAMP NOT NULL,
 PRIMARY KEY(user_id,event_key),INDEX ix_settlement_journal_user(user_id,occurred_at)
);
CREATE TABLE IF NOT EXISTS settlement_allocation_events (
 user_id BIGINT NOT NULL,event_key VARCHAR(160) NOT NULL,allocation_id VARCHAR(36) NOT NULL,
 action VARCHAR(24) NOT NULL,amount DECIMAL(19,2) NOT NULL,
 PRIMARY KEY(user_id,event_key,allocation_id)
);
CREATE TABLE IF NOT EXISTS settlement_lot_events (
 user_id BIGINT NOT NULL,event_key VARCHAR(160) NOT NULL,lot_id VARCHAR(36) NOT NULL,
 action VARCHAR(24) NOT NULL,units INT NOT NULL,settled_at_event BOOLEAN NOT NULL,
 PRIMARY KEY(user_id,event_key,lot_id)
);
CREATE TABLE IF NOT EXISTS settlement_dependencies (
 user_id BIGINT NOT NULL,credit_obligation_id VARCHAR(36) NOT NULL,delivery_obligation_id VARCHAR(36) NOT NULL,
 PRIMARY KEY(user_id,credit_obligation_id,delivery_obligation_id)
);


CREATE TABLE IF NOT EXISTS settlement_checks (
 obligation_id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,last_checked_at TIMESTAMP NOT NULL,
 INDEX ix_settlement_checks_user(user_id)
);


CREATE TABLE IF NOT EXISTS paper_intraday_positions (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,stock_id BIGINT NOT NULL,direction VARCHAR(5) NOT NULL,
 quantity INT NOT NULL,entry_price DECIMAL(19,2) NOT NULL,collateral DECIMAL(19,2) NOT NULL,
 realized_pnl DECIMAL(19,2) NOT NULL DEFAULT 0,last_price DECIMAL(19,2),mark_at TIMESTAMP NULL,
 trade_date DATE NOT NULL,close_requested BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMP NOT NULL,last_checked_at TIMESTAMP NULL,last_error VARCHAR(300),
 INDEX ix_intraday_user(user_id,quantity)
);
CREATE TABLE IF NOT EXISTS paper_intraday_events (
 event_key VARCHAR(100) PRIMARY KEY,user_id BIGINT NOT NULL,position_id VARCHAR(36) NOT NULL,
 event_type VARCHAR(16) NOT NULL,units INT NOT NULL,collateral_delta DECIMAL(19,2) NOT NULL,
 realized_pnl DECIMAL(19,2) NOT NULL,fee DECIMAL(19,2) NOT NULL,occurred_at TIMESTAMP NOT NULL,
 INDEX ix_intraday_events(user_id,occurred_at)
);


CREATE TABLE IF NOT EXISTS paper_amo_queue (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,
 payload_sha256 VARCHAR(64) NOT NULL,stock_id BIGINT NOT NULL,instrument_key VARCHAR(120) NOT NULL,
 quantity INT NOT NULL,limit_price DECIMAL(19,2) NOT NULL,
 fee_rate DECIMAL(9,6) NOT NULL,fee_cap DECIMAL(19,2) NOT NULL,policy_version VARCHAR(120) NOT NULL,eligibility_version VARCHAR(120) NULL,contract_version VARCHAR(80) NULL,tick_unit VARCHAR(8) NULL,price_tick DECIMAL(19,2) NULL,quantity_step INT NULL,maximum_quantity INT NULL,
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
 CONSTRAINT ck_amo_contract CHECK((contract_version IS NULL AND tick_unit IS NULL AND price_tick IS NULL AND quantity_step IS NULL AND maximum_quantity IS NULL) OR (contract_version IS NOT NULL AND CHAR_LENGTH(contract_version)=80 AND eligibility_version IS NOT NULL AND CHAR_LENGTH(eligibility_version)=79 AND tick_unit IS NOT NULL AND tick_unit IN ('PAISE','RUPEES') AND price_tick IS NOT NULL AND price_tick>0 AND price_tick<=10000000 AND quantity_step IS NOT NULL AND quantity_step>=1 AND maximum_quantity IS NOT NULL AND maximum_quantity>=quantity_step AND maximum_quantity<=1000000)),
 INDEX ix_amo_dispatch(status,session_open,id),INDEX ix_amo_owner(user_id,created_at,id),
 INDEX ix_amo_expiry(status,session_close,id)
);

-- Immutable public market observations only; existing accounts/queue rows are untouched.
CREATE TABLE IF NOT EXISTS paper_amo_listing_observations (
 version_id VARCHAR(80) PRIMARY KEY,exchange_code VARCHAR(3) NOT NULL,
 instrument_key VARCHAR(120) NOT NULL,isin VARCHAR(12) NOT NULL,
 segment_code VARCHAR(16) NOT NULL,instrument_type VARCHAR(16) NOT NULL,security_type VARCHAR(24) NOT NULL,
 lot_size INT NOT NULL,quantity_multiplier INT NOT NULL,freeze_quantity INT NOT NULL,
 raw_tick_size VARCHAR(48) NOT NULL,classification_sha256 CHAR(64) NOT NULL,suspension_sha256 CHAR(64) NOT NULL,
 classification_at TIMESTAMP NOT NULL,suspension_at TIMESTAMP NOT NULL,suspended BOOLEAN NOT NULL,
 CONSTRAINT ck_amo_observation_exchange CHECK(exchange_code='NSE' OR exchange_code='BSE'),
 CONSTRAINT ck_amo_observation_lot CHECK(lot_size BETWEEN 1 AND 1000000000),
 CONSTRAINT ck_amo_observation_multiplier CHECK(quantity_multiplier BETWEEN 1 AND 1000000000),
 CONSTRAINT ck_amo_observation_freeze CHECK(freeze_quantity BETWEEN 1 AND 1000000000)
);

CREATE TABLE IF NOT EXISTS paper_baskets (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,
 payload_sha256 VARCHAR(64) NOT NULL,leg_count INT NOT NULL,created_at TIMESTAMP NOT NULL,
 CONSTRAINT uq_basket_request UNIQUE(user_id,request_id),
 CONSTRAINT uq_basket_owner UNIQUE(id,user_id),
 CONSTRAINT ck_basket_count CHECK(leg_count BETWEEN 1 AND 10),
 INDEX ix_basket_owner(user_id,created_at,id)
);
CREATE TABLE IF NOT EXISTS paper_basket_legs (
 id VARCHAR(36) PRIMARY KEY,basket_id VARCHAR(36) NOT NULL,user_id BIGINT NOT NULL,leg_number INT NOT NULL,
 stock_id BIGINT NOT NULL,instrument_key VARCHAR(120) NOT NULL,quantity INT NOT NULL,limit_price DECIMAL(19,2) NOT NULL,
 fee_rate DECIMAL(9,6) NOT NULL,fee_cap DECIMAL(19,2) NOT NULL,policy_version VARCHAR(120) NOT NULL,
 eligibility_version VARCHAR(120) NOT NULL,contract_version VARCHAR(80) NOT NULL,tick_unit VARCHAR(8) NOT NULL,
 price_tick DECIMAL(19,2) NOT NULL,quantity_step INT NOT NULL,maximum_quantity INT NOT NULL,
 session_version VARCHAR(120) NOT NULL,session_open TIMESTAMP NOT NULL,session_close TIMESTAMP NOT NULL,
 initial_cash DECIMAL(19,2) NOT NULL,reserved_cash DECIMAL(19,2) NOT NULL,status VARCHAR(24) NOT NULL,
 execution_ticket_id VARCHAR(36),updated_at TIMESTAMP NOT NULL,
 CONSTRAINT fk_basket_leg_owner FOREIGN KEY(basket_id,user_id) REFERENCES paper_baskets(id,user_id),
 CONSTRAINT uq_basket_leg_number UNIQUE(basket_id,leg_number),
 CONSTRAINT uq_basket_leg_stock UNIQUE(basket_id,stock_id),
 CONSTRAINT uq_basket_leg_listing UNIQUE(basket_id,instrument_key),
 CONSTRAINT uq_basket_execution UNIQUE(execution_ticket_id),
 CONSTRAINT ck_basket_leg_number CHECK(leg_number BETWEEN 0 AND 9),
 CONSTRAINT ck_basket_leg_qty CHECK(stock_id>0 AND quantity BETWEEN 1 AND 1000000 AND quantity_step>=1 AND maximum_quantity BETWEEN quantity_step AND 1000000 AND quantity<=maximum_quantity AND MOD(quantity,quantity_step)=0),
 CONSTRAINT ck_basket_leg_price CHECK(limit_price>0 AND limit_price<=10000000 AND price_tick>0 AND price_tick<=10000000 AND MOD(limit_price,price_tick)=0),
 CONSTRAINT ck_basket_leg_terms CHECK(tick_unit IN ('PAISE','RUPEES') AND CHAR_LENGTH(contract_version)=80 AND CHAR_LENGTH(eligibility_version)=79 AND fee_rate BETWEEN 0 AND 0.1 AND fee_cap>=0 AND session_close>session_open),
 CONSTRAINT ck_basket_leg_state CHECK(status IN ('RESERVED','FILLED','CANCELLED','EXPIRED','REJECTED')),
 CONSTRAINT ck_basket_leg_cash CHECK(initial_cash=limit_price*quantity+ROUND(LEAST(limit_price*quantity*fee_rate,fee_cap),2) AND ((status='RESERVED' AND reserved_cash=initial_cash) OR (status<>'RESERVED' AND reserved_cash=0))),
 CONSTRAINT ck_basket_leg_fill CHECK((status='FILLED' AND execution_ticket_id IS NOT NULL AND execution_ticket_id=id) OR (status<>'FILLED' AND execution_ticket_id IS NULL)),
 INDEX ix_basket_leg_owner(user_id,basket_id,leg_number),
 INDEX ix_basket_leg_expiry(status,session_close,id)
);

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

CREATE TABLE IF NOT EXISTS paper_futures_positions (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,
 contract_key VARCHAR(120) NOT NULL,side_code VARCHAR(5) NOT NULL,units INT NOT NULL,lot_size INT NOT NULL,
 expiry_date DATE NOT NULL,opened_date DATE NOT NULL,last_mark_date DATE NOT NULL,
 entry_price DECIMAL(19,2) NOT NULL,last_price DECIMAL(19,2) NOT NULL,price_tick DECIMAL(19,2) NOT NULL,
 initial_margin DECIMAL(19,2) NOT NULL,reserved_margin DECIMAL(19,2) NOT NULL,opening_fee DECIMAL(19,2) NOT NULL,
 contract_version VARCHAR(120) NOT NULL,session_version VARCHAR(120) NOT NULL,margin_version VARCHAR(120) NOT NULL,
 observed_at TIMESTAMP(6) NOT NULL,opened_at TIMESTAMP(6) NOT NULL,updated_at TIMESTAMP(6) NOT NULL,
 status VARCHAR(16) NOT NULL,
 CONSTRAINT uq_futures_request UNIQUE(user_id,request_id),
 CONSTRAINT uq_futures_owner UNIQUE(id,user_id),
 CONSTRAINT ck_futures_identity CHECK(user_id>0 AND side_code IN ('LONG','SHORT') AND units BETWEEN 1 AND 1000000 AND lot_size BETWEEN 1 AND 1000000 AND MOD(units,lot_size)=0),
 CONSTRAINT ck_futures_dates CHECK(opened_date<expiry_date AND last_mark_date>=opened_date AND last_mark_date<=expiry_date AND observed_at<=opened_at AND updated_at>=opened_at),
 CONSTRAINT ck_futures_price CHECK(entry_price>0 AND entry_price<=10000000 AND last_price>0 AND last_price<=10000000 AND price_tick>0 AND price_tick<=10000000 AND MOD(entry_price,price_tick)=0 AND MOD(last_price,price_tick)=0),
 CONSTRAINT ck_futures_margin CHECK(initial_margin>0 AND reserved_margin>=0 AND opening_fee>=0),
 CONSTRAINT ck_futures_status CHECK(status IN ('OPEN','MARGIN_DEFICIT','SETTLED') AND (status<>'SETTLED' OR (reserved_margin=0 AND last_mark_date=expiry_date))),
 INDEX ix_futures_owner(user_id,opened_at,id),
 INDEX ix_futures_due(status,last_mark_date,id)
);

CREATE TABLE IF NOT EXISTS paper_futures_marks (
 position_id VARCHAR(36) NOT NULL,user_id BIGINT NOT NULL,mark_date DATE NOT NULL,
 previous_price DECIMAL(19,2) NOT NULL,mark_price DECIMAL(19,2) NOT NULL,
 variation DECIMAL(19,2) NOT NULL,margin_before DECIMAL(19,2) NOT NULL,margin_spent DECIMAL(19,2) NOT NULL,
 uncovered_loss DECIMAL(19,2) NOT NULL,margin_added DECIMAL(19,2) NOT NULL,margin_released DECIMAL(19,2) NOT NULL,
 margin_after DECIMAL(19,2) NOT NULL,required_margin DECIMAL(19,2) NOT NULL,mark_fee DECIMAL(19,2) NOT NULL,
 final_settlement BOOLEAN NOT NULL,position_status VARCHAR(16) NOT NULL,
 calendar_version VARCHAR(120) NOT NULL,mark_version VARCHAR(120) NOT NULL,margin_version VARCHAR(120) NOT NULL,
 published_at TIMESTAMP(6) NOT NULL,applied_at TIMESTAMP(6) NOT NULL,
 decision_sha256 VARCHAR(64) NULL,
 PRIMARY KEY(position_id,mark_date),
 CONSTRAINT fk_futures_mark_owner FOREIGN KEY(position_id,user_id) REFERENCES paper_futures_positions(id,user_id),
 CONSTRAINT ck_futures_mark_price CHECK(previous_price>0 AND mark_price>0 AND previous_price<=10000000 AND mark_price<=10000000),
 CONSTRAINT ck_futures_mark_cash CHECK(margin_before>=0 AND margin_spent>=0 AND uncovered_loss>=0 AND margin_added>=0 AND margin_released>=0 AND margin_after>=0 AND required_margin>=0 AND mark_fee>=0 AND margin_spent<=margin_before AND margin_after=margin_before-margin_spent+margin_added-margin_released AND margin_spent+uncovered_loss=CASE WHEN variation<0 THEN -variation ELSE 0 END),
 CONSTRAINT ck_futures_mark_status CHECK(position_status IN ('OPEN','MARGIN_DEFICIT','SETTLED') AND ((final_settlement=TRUE AND position_status='SETTLED' AND margin_after=0 AND required_margin=0 AND margin_added=0) OR (final_settlement=FALSE AND position_status<>'SETTLED' AND required_margin>0 AND margin_released=0))),
 CONSTRAINT ck_futures_mark_time CHECK(published_at<=applied_at),
 INDEX ix_futures_mark_owner(user_id,mark_date,position_id)
);

CREATE TABLE IF NOT EXISTS paper_futures_closures (
 position_id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,close_date DATE NOT NULL,
 previous_price DECIMAL(19,2) NOT NULL,close_price DECIMAL(19,2) NOT NULL,
 variation DECIMAL(19,2) NOT NULL,margin_before DECIMAL(19,2) NOT NULL,margin_spent DECIMAL(19,2) NOT NULL,
 uncovered_loss DECIMAL(19,2) NOT NULL,margin_released DECIMAL(19,2) NOT NULL,close_fee DECIMAL(19,2) NOT NULL,
 calendar_version VARCHAR(120) NOT NULL,execution_version VARCHAR(120) NOT NULL,
 executed_at TIMESTAMP(6) NOT NULL,published_at TIMESTAMP(6) NOT NULL,applied_at TIMESTAMP(6) NOT NULL,
 decision_sha256 VARCHAR(64) NULL,
 CONSTRAINT fk_futures_close_owner FOREIGN KEY(position_id,user_id) REFERENCES paper_futures_positions(id,user_id) ON DELETE CASCADE,
 CONSTRAINT ck_futures_close_price CHECK(previous_price>0 AND close_price>0 AND previous_price<=10000000 AND close_price<=10000000),
 CONSTRAINT ck_futures_close_cash CHECK(margin_before>=0 AND margin_spent>=0 AND uncovered_loss>=0 AND margin_released>=0 AND close_fee>=0 AND margin_before=margin_spent+margin_released AND margin_spent+uncovered_loss=CASE WHEN variation<0 THEN -variation ELSE 0 END),
 CONSTRAINT ck_futures_close_time CHECK(executed_at<=published_at AND published_at<=applied_at),
 INDEX ix_futures_close_owner(user_id,close_date,position_id)
);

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

CREATE TABLE IF NOT EXISTS paper_secured_put_openings (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,
 contract_key VARCHAR(120) NOT NULL,deliverable_key VARCHAR(120) NOT NULL,
 units INT NOT NULL,lot_size INT NOT NULL,freeze_quantity INT NOT NULL,
 expiry_date DATE NOT NULL,opened_date DATE NOT NULL,
 strike_price DECIMAL(19,2) NOT NULL,premium_price DECIMAL(19,2) NOT NULL,price_tick DECIMAL(19,2) NOT NULL,
 collateral_cash DECIMAL(19,2) NOT NULL,opening_fee DECIMAL(19,2) NOT NULL,
 contract_version VARCHAR(120) NOT NULL,session_version VARCHAR(120) NOT NULL,
 collateral_version VARCHAR(120) NOT NULL,execution_version VARCHAR(120) NOT NULL,calendar_version VARCHAR(120) NOT NULL,
 observed_at TIMESTAMP(6) NOT NULL,opened_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_secured_put_request UNIQUE(user_id,request_id),
 CONSTRAINT uq_secured_put_owner UNIQUE(id,user_id),
 CONSTRAINT uq_secured_put_execution UNIQUE(user_id,execution_version),
 CONSTRAINT ck_secured_put_units CHECK(user_id>0 AND units BETWEEN 1 AND 1000000 AND lot_size>0 AND units<=freeze_quantity AND MOD(units,lot_size)=0),
 CONSTRAINT ck_secured_put_price CHECK(strike_price>0 AND strike_price<=10000000 AND premium_price>0 AND premium_price<=10000000 AND price_tick>0 AND MOD(premium_price,price_tick)=0),
 CONSTRAINT ck_secured_put_cash CHECK(collateral_cash>=strike_price*units AND opening_fee>=0),
 CONSTRAINT ck_secured_put_dates CHECK(opened_date<expiry_date AND observed_at<=opened_at),
 INDEX ix_secured_put_owner(user_id,opened_at,id)
);

CREATE TABLE IF NOT EXISTS paper_share_collateral (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,stock_id BIGINT NOT NULL,
 reference_id VARCHAR(80) NOT NULL,units INT NOT NULL,created_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_share_collateral_reference UNIQUE(user_id,reference_id),
 CONSTRAINT ck_share_collateral_units CHECK(user_id>0 AND stock_id>0 AND units BETWEEN 1 AND 1000000),
 INDEX ix_share_collateral_listing(user_id,stock_id,id)
);

CREATE TABLE IF NOT EXISTS paper_covered_call_openings (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,
 contract_key VARCHAR(120) NOT NULL,deliverable_key VARCHAR(120) NOT NULL,
 stock_id BIGINT NOT NULL,share_collateral_id VARCHAR(36) NOT NULL,collateral_units INT NOT NULL,
 units INT NOT NULL,lot_size INT NOT NULL,freeze_quantity INT NOT NULL,
 expiry_date DATE NOT NULL,opened_date DATE NOT NULL,
 strike_price DECIMAL(19,2) NOT NULL,premium_price DECIMAL(19,2) NOT NULL,price_tick DECIMAL(19,2) NOT NULL,
 collateral_cash DECIMAL(19,2) NOT NULL,opening_fee DECIMAL(19,2) NOT NULL,
 contract_version VARCHAR(120) NOT NULL,session_version VARCHAR(120) NOT NULL,
 collateral_version VARCHAR(120) NOT NULL,execution_version VARCHAR(120) NOT NULL,calendar_version VARCHAR(120) NOT NULL,
 observed_at TIMESTAMP(6) NOT NULL,opened_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_covered_call_request UNIQUE(user_id,request_id),
 CONSTRAINT uq_covered_call_owner UNIQUE(id,user_id),
 CONSTRAINT uq_covered_call_share UNIQUE(share_collateral_id),
 CONSTRAINT uq_covered_call_execution UNIQUE(user_id,execution_version),
 CONSTRAINT ck_covered_call_units CHECK(user_id>0 AND stock_id>0 AND collateral_units=units AND units BETWEEN 1 AND 1000000 AND lot_size>0 AND units<=freeze_quantity AND MOD(units,lot_size)=0),
 CONSTRAINT ck_covered_call_price CHECK(strike_price>0 AND strike_price<=10000000 AND premium_price>0 AND premium_price<=10000000 AND price_tick>0 AND MOD(premium_price,price_tick)=0),
 CONSTRAINT ck_covered_call_cash CHECK(collateral_cash>=0 AND opening_fee>=0),
 CONSTRAINT ck_covered_call_dates CHECK(opened_date<expiry_date AND observed_at<=opened_at),
 INDEX ix_covered_call_owner(user_id,opened_at,id)
);

CREATE TABLE IF NOT EXISTS paper_secured_option_closures (
 position_id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,kind VARCHAR(20) NOT NULL,
 close_date DATE NOT NULL,units INT NOT NULL,close_price DECIMAL(19,2) NOT NULL,
 price_tick DECIMAL(19,2) NOT NULL,buyback_cost DECIMAL(19,2) NOT NULL,close_fee DECIMAL(19,2) NOT NULL,
 cash_before DECIMAL(19,2) NOT NULL,cash_spent DECIMAL(19,2) NOT NULL,cash_released DECIMAL(19,2) NOT NULL,
 additional_paid DECIMAL(19,2) NOT NULL,net_option_pnl DECIMAL(19,2) NOT NULL,
 share_collateral_id VARCHAR(36),shares_released INT NOT NULL,
 contract_version VARCHAR(120) NOT NULL,calendar_version VARCHAR(120) NOT NULL,execution_version VARCHAR(120) NOT NULL,fee_version VARCHAR(120) NOT NULL,
 executed_at TIMESTAMP(6) NOT NULL,published_at TIMESTAMP(6) NOT NULL,applied_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_secured_close_execution UNIQUE(user_id,execution_version),
 CONSTRAINT uq_secured_close_share UNIQUE(share_collateral_id),
 CONSTRAINT ck_secured_close_kind CHECK(user_id>0 AND ((kind='COVERED_CALL' AND share_collateral_id IS NOT NULL AND shares_released=units) OR (kind='SECURED_PUT' AND share_collateral_id IS NULL AND shares_released=0))),
 CONSTRAINT ck_secured_close_cost CHECK(units BETWEEN 1 AND 1000000 AND close_price>0 AND price_tick>0 AND MOD(close_price,price_tick)=0 AND buyback_cost=close_price*units AND close_fee>=0),
 CONSTRAINT ck_secured_close_cash CHECK(cash_before>=0 AND cash_spent>=0 AND cash_released>=0 AND additional_paid>=0 AND cash_before=cash_spent+cash_released AND cash_spent+additional_paid=buyback_cost+close_fee),
 CONSTRAINT ck_secured_close_time CHECK(executed_at<=published_at AND published_at<=applied_at),
 INDEX ix_secured_close_owner(user_id,close_date,position_id)
);

CREATE TABLE IF NOT EXISTS paper_secured_option_expiries (
 position_id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,kind VARCHAR(20) NOT NULL,
 expiry_date DATE NOT NULL,units INT NOT NULL,
 cash_before DECIMAL(19,2) NOT NULL,cash_spent DECIMAL(19,2) NOT NULL,cash_released DECIMAL(19,2) NOT NULL,
 additional_paid DECIMAL(19,2) NOT NULL,expiry_fee DECIMAL(19,2) NOT NULL,net_option_pnl DECIMAL(19,2) NOT NULL,
 share_collateral_id VARCHAR(36),shares_released INT NOT NULL,
 contract_version VARCHAR(120) NOT NULL,calendar_version VARCHAR(120) NOT NULL,execution_version VARCHAR(120) NOT NULL,fee_version VARCHAR(120) NOT NULL,
 expiry_cutoff TIMESTAMP(6) NOT NULL,finalized_at TIMESTAMP(6) NOT NULL,published_at TIMESTAMP(6) NOT NULL,applied_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_secured_expiry_execution UNIQUE(user_id,execution_version),
 CONSTRAINT uq_secured_expiry_share UNIQUE(share_collateral_id),
 CONSTRAINT ck_secured_expiry_kind CHECK(user_id>0 AND units BETWEEN 1 AND 1000000 AND ((kind='COVERED_CALL' AND share_collateral_id IS NOT NULL AND shares_released=units) OR (kind='SECURED_PUT' AND share_collateral_id IS NULL AND shares_released=0))),
 CONSTRAINT ck_secured_expiry_cash CHECK(cash_before>=0 AND cash_spent>=0 AND cash_released>=0 AND additional_paid>=0 AND expiry_fee>=0 AND cash_before=cash_spent+cash_released AND cash_spent+additional_paid=expiry_fee),
 CONSTRAINT ck_secured_expiry_time CHECK(expiry_cutoff<=finalized_at AND finalized_at<=published_at AND published_at<=applied_at),
 INDEX ix_secured_expiry_owner(user_id,expiry_date,position_id)
);

CREATE TABLE IF NOT EXISTS paper_secured_option_assignments (
 position_id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,kind VARCHAR(20) NOT NULL,
 stock_id BIGINT NOT NULL,units INT NOT NULL,expiry_date DATE NOT NULL,settlement_date DATE NOT NULL,
 strike_price DECIMAL(19,2) NOT NULL,notional DECIMAL(19,2) NOT NULL,
 cash_before DECIMAL(19,2) NOT NULL,cash_spent DECIMAL(19,2) NOT NULL,cash_released DECIMAL(19,2) NOT NULL,
 additional_paid DECIMAL(19,2) NOT NULL,cash_received DECIMAL(19,2) NOT NULL,assignment_fee DECIMAL(19,2) NOT NULL,
 net_premium DECIMAL(19,2) NOT NULL,share_collateral_id VARCHAR(36),shares_delivered INT NOT NULL,shares_received INT NOT NULL,
 equity_order_id BIGINT NOT NULL,contract_version VARCHAR(120) NOT NULL,calendar_version VARCHAR(120) NOT NULL,
 execution_version VARCHAR(120) NOT NULL,fee_version VARCHAR(120) NOT NULL,transfer_version VARCHAR(120) NOT NULL,
 expiry_cutoff TIMESTAMP(6) NOT NULL,finalized_at TIMESTAMP(6) NOT NULL,posted_at TIMESTAMP(6) NOT NULL,published_at TIMESTAMP(6) NOT NULL,applied_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_secured_assign_execution UNIQUE(user_id,execution_version),
 CONSTRAINT uq_secured_assign_transfer UNIQUE(user_id,transfer_version),
 CONSTRAINT uq_secured_assign_share UNIQUE(share_collateral_id),
 CONSTRAINT uq_secured_assign_order UNIQUE(equity_order_id),
 CONSTRAINT ck_secured_assign_kind CHECK(user_id>0 AND stock_id>0 AND equity_order_id>0 AND units BETWEEN 1 AND 1000000 AND ((kind='COVERED_CALL' AND share_collateral_id IS NOT NULL AND shares_delivered=units AND shares_received=0 AND cash_received=notional AND cash_spent+additional_paid=assignment_fee) OR (kind='SECURED_PUT' AND share_collateral_id IS NULL AND shares_delivered=0 AND shares_received=units AND cash_received=0 AND cash_before>=notional AND cash_spent+additional_paid=notional+assignment_fee))),
 CONSTRAINT ck_secured_assign_cash CHECK(strike_price>0 AND notional=strike_price*units AND cash_before>=0 AND cash_spent>=0 AND cash_released>=0 AND additional_paid>=0 AND assignment_fee>=0 AND cash_before=cash_spent+cash_released),
 CONSTRAINT ck_secured_assign_time CHECK(expiry_date<=settlement_date AND expiry_cutoff<=finalized_at AND finalized_at<=posted_at AND posted_at<=published_at AND published_at<=applied_at),
 INDEX ix_secured_assign_owner(user_id,settlement_date,position_id)
);

CREATE TABLE IF NOT EXISTS paper_fund_executions (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,
 execution_id VARCHAR(120) NOT NULL,scheme VARCHAR(100) NOT NULL,action_code VARCHAR(10) NOT NULL,
 requested_amount DECIMAL(25,6) NOT NULL,units DECIMAL(25,6) NOT NULL,unit_scale INT NOT NULL,
 nav_price DECIMAL(19,6) NOT NULL,gross DECIMAL(19,2) NOT NULL,fees DECIMAL(19,2) NOT NULL,
 cash DECIMAL(19,2) NOT NULL,unused_budget DECIMAL(19,2) NOT NULL,
 nav_date DATE NOT NULL,settlement_date DATE NOT NULL,nav_version VARCHAR(120) NOT NULL,
 terms_version VARCHAR(120) NOT NULL,execution_version VARCHAR(120) NOT NULL,cash_rounding VARCHAR(16) NOT NULL,
 nav_published_at TIMESTAMP(6) NOT NULL,posted_at TIMESTAMP(6) NOT NULL,applied_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_fund_request UNIQUE(user_id,request_id),
 CONSTRAINT uq_fund_execution UNIQUE(user_id,execution_id),
 CONSTRAINT uq_fund_sip_identity UNIQUE(id,user_id,request_id),
 CONSTRAINT ck_fund_identity CHECK(user_id>0 AND action_code IN ('PURCHASE','REDEMPTION') AND unit_scale BETWEEN 0 AND 6 AND units>0 AND units=ROUND(units,unit_scale)),
 CONSTRAINT ck_fund_money CHECK(requested_amount>0 AND nav_price>0 AND nav_price<=10000000 AND gross>0 AND fees>=0 AND cash>0 AND unused_budget>=0 AND ((action_code='PURCHASE' AND cash=gross+fees AND requested_amount=cash+unused_budget) OR (action_code='REDEMPTION' AND requested_amount=units AND cash=gross-fees AND unused_budget=0))),
 CONSTRAINT ck_fund_time CHECK(nav_date<=settlement_date AND nav_published_at<=posted_at AND posted_at<=applied_at),
 INDEX ix_fund_owner_scheme(user_id,scheme,posted_at,id),
 INDEX ix_fund_owner_history(user_id,applied_at,id)
);

CREATE TABLE IF NOT EXISTS paper_sip_schedules (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,scheme VARCHAR(100) NOT NULL,amount DECIMAL(19,2) NOT NULL,
 revision BIGINT NOT NULL,active BOOLEAN NOT NULL,next_due DATE NULL,
 created_at TIMESTAMP(6) NOT NULL,updated_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_sip_owner UNIQUE(id,user_id),
 CONSTRAINT ck_sip_schedule CHECK(user_id>0 AND amount>0 AND revision>=0 AND ((active=TRUE AND next_due IS NOT NULL) OR (active=FALSE AND next_due IS NULL)) AND updated_at>=created_at),
 INDEX ix_sip_due(active,next_due,id),INDEX ix_sip_owner(user_id,id)
);
CREATE TABLE IF NOT EXISTS paper_sip_occurrences (
 schedule_id VARCHAR(36) NOT NULL,user_id BIGINT NOT NULL,due_date DATE NOT NULL,
 revision BIGINT NOT NULL,scheme VARCHAR(100) NOT NULL,amount DECIMAL(19,2) NOT NULL,
 request_id VARCHAR(80) NOT NULL,nav_date DATE NOT NULL,next_due DATE NULL,review_version VARCHAR(120) NOT NULL,
 status VARCHAR(12) NOT NULL,fund_id VARCHAR(36) NULL,last_failure INT NULL,
 created_at TIMESTAMP(6) NOT NULL,updated_at TIMESTAMP(6) NOT NULL,
 PRIMARY KEY(schedule_id,due_date),CONSTRAINT uq_sip_request UNIQUE(user_id,request_id),
 CONSTRAINT uq_sip_fund UNIQUE(fund_id),
 CONSTRAINT fk_sip_schedule_owner FOREIGN KEY(schedule_id,user_id) REFERENCES paper_sip_schedules(id,user_id),
 CONSTRAINT fk_sip_fund_owner FOREIGN KEY(fund_id,user_id,request_id) REFERENCES paper_fund_executions(id,user_id,request_id),
 CONSTRAINT ck_sip_occurrence CHECK(revision>=0 AND amount>0 AND nav_date>=due_date AND (next_due IS NULL OR next_due>due_date) AND updated_at>=created_at AND ((status='POSTED' AND fund_id IS NOT NULL AND last_failure IS NULL) OR (status IN ('PENDING','CANCELLED') AND fund_id IS NULL)) AND (last_failure IS NULL OR last_failure IN (400,409,503))),
 INDEX ix_sip_occ_owner(user_id,due_date,schedule_id)
);

CREATE TABLE IF NOT EXISTS paper_listed_executions (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,execution_id VARCHAR(120) NOT NULL,
 product VARCHAR(8) NOT NULL,instrument_key VARCHAR(40) NOT NULL,isin VARCHAR(12) NOT NULL,side_code VARCHAR(4) NOT NULL,
 units INT NOT NULL,lot_size INT NOT NULL,max_units INT NOT NULL,basis VARCHAR(24) NOT NULL,
 price DECIMAL(19,2) NOT NULL,gross DECIMAL(19,2) NOT NULL,fees DECIMAL(19,2) NOT NULL,cash DECIMAL(19,2) NOT NULL,
 trade_date DATE NOT NULL,settlement_date DATE NOT NULL,maturity DATE NULL,
 terms_version VARCHAR(120) NOT NULL,execution_version VARCHAR(120) NOT NULL,calendar_version VARCHAR(120) NOT NULL,
 executed_at TIMESTAMP(6) NOT NULL,settled_at TIMESTAMP(6) NOT NULL,applied_at TIMESTAMP(6) NOT NULL,
 pending_id VARCHAR(36) NULL,
 CONSTRAINT ck_listed_pending_origin CHECK(pending_id IS NULL OR pending_id=id),
 CONSTRAINT uq_listed_request UNIQUE(user_id,request_id),CONSTRAINT uq_listed_execution UNIQUE(user_id,execution_id),
 CONSTRAINT ck_listed_units CHECK(user_id>0 AND units BETWEEN 1 AND 1000000 AND lot_size>0 AND max_units>=units AND max_units>=lot_size AND MOD(units,lot_size)=0),
 CONSTRAINT ck_listed_product CHECK((product='ETF' AND basis='INR_PER_UNIT' AND maturity IS NULL) OR (product='BOND' AND basis='DIRTY_INR_PER_UNIT' AND maturity>settlement_date AND maturity IS NOT NULL)),
 CONSTRAINT ck_listed_cash CHECK(price>0 AND price<=10000000 AND gross=price*units AND fees>=0 AND cash>0 AND ((side_code='BUY' AND cash=gross+fees) OR (side_code='SELL' AND cash=gross-fees))),
 CONSTRAINT ck_listed_dates CHECK(trade_date<settlement_date AND executed_at<=settled_at AND settled_at<=applied_at),
 INDEX ix_listed_owner_holding(user_id,product,isin,settled_at,id)
);

CREATE TABLE IF NOT EXISTS paper_listed_identity_mutex (id INT PRIMARY KEY);
INSERT INTO paper_listed_identity_mutex(id) SELECT 1 WHERE NOT EXISTS(SELECT 1 FROM paper_listed_identity_mutex WHERE id=1);

CREATE TABLE IF NOT EXISTS paper_listed_pending (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,execution_id VARCHAR(120) NOT NULL,
 product VARCHAR(8) NOT NULL,instrument_key VARCHAR(40) NOT NULL,isin VARCHAR(12) NOT NULL,
 units INT NOT NULL,lot_size INT NOT NULL,max_units INT NOT NULL,basis VARCHAR(24) NOT NULL,
 price DECIMAL(19,2) NOT NULL,fees DECIMAL(19,2) NOT NULL,cash DECIMAL(19,2) NOT NULL,
 trade_date DATE NOT NULL,settlement_date DATE NOT NULL,maturity DATE NULL,
 terms_version VARCHAR(120) NOT NULL,execution_version VARCHAR(120) NOT NULL,calendar_version VARCHAR(120) NOT NULL,
 executed_at TIMESTAMP(6) NOT NULL,created_at TIMESTAMP(6) NOT NULL,updated_at TIMESTAMP(6) NOT NULL,
 status VARCHAR(12) NOT NULL,cancel_version VARCHAR(120) NULL,cancelled_at TIMESTAMP(6) NULL,
 CONSTRAINT uq_listed_pending_request UNIQUE(user_id,request_id),
 CONSTRAINT uq_listed_pending_execution UNIQUE(user_id,execution_id),
 CONSTRAINT ck_listed_pending_units CHECK(user_id>0 AND units BETWEEN 1 AND 1000000 AND lot_size>0 AND max_units>=units AND max_units>=lot_size AND MOD(units,lot_size)=0),
 CONSTRAINT ck_listed_pending_product CHECK((product='ETF' AND basis='INR_PER_UNIT' AND maturity IS NULL) OR (product='BOND' AND basis='DIRTY_INR_PER_UNIT' AND maturity IS NOT NULL AND maturity>settlement_date)),
 side_code VARCHAR(4) NOT NULL DEFAULT 'BUY',
 CONSTRAINT ck_listed_pending_cash CHECK(price>0 AND price<=10000000 AND fees>=0 AND cash>0 AND ((side_code='BUY' AND cash=price*units+fees) OR (side_code='SELL' AND cash=price*units-fees))),
 CONSTRAINT ck_listed_pending_dates CHECK(trade_date<settlement_date AND executed_at<=created_at AND created_at<=updated_at),
 CONSTRAINT ck_listed_pending_state CHECK((status IN ('PENDING','POSTED') AND cancel_version IS NULL AND cancelled_at IS NULL) OR (status='CANCELLED' AND cancel_version IS NOT NULL AND cancelled_at IS NOT NULL AND cancelled_at>=executed_at AND cancelled_at<=updated_at)),
 INDEX ix_listed_pending_due(status,settlement_date,id),
 INDEX ix_listed_pending_identity(isin,product)
);

CREATE TABLE IF NOT EXISTS paper_listed_sale_reservations (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,units INT NOT NULL,status VARCHAR(12) NOT NULL,
 CONSTRAINT ck_listed_sale_units CHECK(user_id>0 AND units BETWEEN 1 AND 1000000 AND status IN ('PENDING','POSTED','CANCELLED')),
 INDEX ix_listed_sale_owner(user_id,id)
);

CREATE TABLE IF NOT EXISTS paper_bond_coupons (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,isin VARCHAR(12) NOT NULL,event_id VARCHAR(120) NOT NULL,
 record_cutoff TIMESTAMP(6) NOT NULL,payment_date DATE NOT NULL,maturity DATE NOT NULL,units BIGINT NOT NULL,
 rate_per_unit DECIMAL(19,6) NOT NULL,amount DECIMAL(19,2) NOT NULL,
 terms_version VARCHAR(120) NOT NULL,record_version VARCHAR(120) NOT NULL,entitlement_fingerprint VARCHAR(64) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL,status VARCHAR(12) NOT NULL,
 payment_id VARCHAR(120) NULL,payment_version VARCHAR(120) NULL,paid_at TIMESTAMP(6) NULL,posted_at TIMESTAMP(6) NULL,
 payment_fingerprint VARCHAR(64) NULL,
 CONSTRAINT uq_bond_coupon_event UNIQUE(user_id,isin,event_id),
 CONSTRAINT uq_bond_coupon_cutoff UNIQUE(user_id,isin,record_cutoff),
 CONSTRAINT uq_bond_coupon_payment UNIQUE(user_id,payment_id),
 CONSTRAINT ck_bond_coupon_amount CHECK(user_id>0 AND units BETWEEN 1 AND 10000000000 AND rate_per_unit>0 AND amount>0 AND amount=units*rate_per_unit),
 CONSTRAINT ck_bond_coupon_time CHECK(record_cutoff<=created_at AND payment_date<=maturity),
 CONSTRAINT ck_bond_coupon_state CHECK((status='ENTITLED' AND payment_id IS NULL AND payment_version IS NULL AND paid_at IS NULL AND posted_at IS NULL AND payment_fingerprint IS NULL) OR
 (status='PAID' AND payment_id IS NOT NULL AND payment_version IS NOT NULL AND paid_at IS NOT NULL AND posted_at IS NOT NULL AND payment_fingerprint IS NOT NULL AND paid_at>=record_cutoff AND posted_at>=paid_at AND posted_at>=created_at)),
 INDEX ix_bond_coupon_global(isin,event_id,record_cutoff),
 INDEX ix_bond_coupon_owner(user_id,isin,record_cutoff)
);

CREATE TABLE IF NOT EXISTS paper_bond_redemptions (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,isin VARCHAR(12) NOT NULL,event_id VARCHAR(120) NOT NULL,
 maturity DATE NOT NULL,units BIGINT NOT NULL,rate_per_unit DECIMAL(19,6) NOT NULL,amount DECIMAL(19,2) NOT NULL,
 terms_version VARCHAR(120) NOT NULL,review_version VARCHAR(120) NOT NULL,payment_id VARCHAR(120) NOT NULL,
 coupon_count INT NOT NULL,coupon_fingerprint VARCHAR(64) NOT NULL,
 paid_at TIMESTAMP(6) NOT NULL,posted_at TIMESTAMP(6) NOT NULL,fingerprint VARCHAR(64) NOT NULL,
 CONSTRAINT uq_bond_redemption_owner UNIQUE(user_id,isin),
 CONSTRAINT uq_bond_redemption_payment UNIQUE(user_id,payment_id),
 CONSTRAINT ck_bond_redemption_money CHECK(user_id>0 AND units BETWEEN 1 AND 10000000000 AND rate_per_unit>0 AND amount>0 AND amount=units*rate_per_unit),
 CONSTRAINT ck_bond_redemption_time CHECK(paid_at<=posted_at AND coupon_count BETWEEN 0 AND 100),
 INDEX ix_bond_redemption_identity(isin,event_id)
);

CREATE TABLE IF NOT EXISTS paper_local_futures_limits (
 request_id VARCHAR(80) NOT NULL,user_id BIGINT NOT NULL,contract_key VARCHAR(120) NOT NULL,
 side_code VARCHAR(5) NOT NULL,units INT NOT NULL,lot_size INT NOT NULL,limit_price DECIMAL(19,2) NOT NULL,
 session_date DATE NOT NULL,expiry_date DATE NOT NULL,created_at TIMESTAMP(6) NOT NULL,
 expires_at TIMESTAMP(6) NOT NULL,ended_at TIMESTAMP(6) NULL,position_id VARCHAR(36) NULL,status VARCHAR(12) NOT NULL,
 PRIMARY KEY(user_id,request_id),
 CONSTRAINT uq_local_future_limit_position UNIQUE(position_id),
 CONSTRAINT fk_local_future_limit_position FOREIGN KEY(position_id,user_id) REFERENCES paper_futures_positions(id,user_id),
 CONSTRAINT ck_local_future_limit_identity CHECK(user_id>0 AND side_code IN ('LONG','SHORT') AND units BETWEEN 1 AND 1000000 AND lot_size BETWEEN 1 AND 1000000 AND MOD(units,lot_size)=0 AND limit_price>0 AND limit_price<=10000000),
 CONSTRAINT ck_local_future_limit_dates CHECK(session_date<expiry_date AND created_at<expires_at AND (ended_at IS NULL OR ended_at>=created_at)),
 CONSTRAINT ck_local_future_limit_state CHECK((status='PENDING' AND ended_at IS NULL AND position_id IS NULL) OR (status='FILLED' AND ended_at IS NOT NULL AND ended_at<expires_at AND position_id IS NOT NULL) OR (status='CANCELLED' AND ended_at IS NOT NULL AND ended_at<expires_at AND position_id IS NULL) OR (status='EXPIRED' AND ended_at IS NOT NULL AND ended_at>=expires_at AND position_id IS NULL)),
 INDEX ix_local_future_limit_owner(user_id,created_at,request_id)
);
