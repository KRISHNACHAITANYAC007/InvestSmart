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
