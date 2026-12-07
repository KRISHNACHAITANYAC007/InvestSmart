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
