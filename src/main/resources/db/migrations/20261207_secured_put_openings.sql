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
