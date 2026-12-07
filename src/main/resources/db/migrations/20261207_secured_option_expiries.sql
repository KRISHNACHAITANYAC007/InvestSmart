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
