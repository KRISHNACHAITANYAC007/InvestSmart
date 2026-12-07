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
