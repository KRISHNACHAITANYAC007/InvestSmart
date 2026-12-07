CREATE TABLE IF NOT EXISTS paper_listed_executions (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,execution_id VARCHAR(120) NOT NULL,
 product VARCHAR(8) NOT NULL,instrument_key VARCHAR(40) NOT NULL,isin VARCHAR(12) NOT NULL,side_code VARCHAR(4) NOT NULL,
 units INT NOT NULL,lot_size INT NOT NULL,max_units INT NOT NULL,basis VARCHAR(24) NOT NULL,
 price DECIMAL(19,2) NOT NULL,gross DECIMAL(19,2) NOT NULL,fees DECIMAL(19,2) NOT NULL,cash DECIMAL(19,2) NOT NULL,
 trade_date DATE NOT NULL,settlement_date DATE NOT NULL,maturity DATE NULL,
 terms_version VARCHAR(120) NOT NULL,execution_version VARCHAR(120) NOT NULL,calendar_version VARCHAR(120) NOT NULL,
 executed_at TIMESTAMP(6) NOT NULL,settled_at TIMESTAMP(6) NOT NULL,applied_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_listed_request UNIQUE(user_id,request_id),CONSTRAINT uq_listed_execution UNIQUE(user_id,execution_id),
 CONSTRAINT ck_listed_units CHECK(user_id>0 AND units BETWEEN 1 AND 1000000 AND lot_size>0 AND max_units>=units AND max_units>=lot_size AND MOD(units,lot_size)=0),
 CONSTRAINT ck_listed_product CHECK((product='ETF' AND basis='INR_PER_UNIT' AND maturity IS NULL) OR (product='BOND' AND basis='DIRTY_INR_PER_UNIT' AND maturity>settlement_date AND maturity IS NOT NULL)),
 CONSTRAINT ck_listed_cash CHECK(price>0 AND price<=10000000 AND gross=price*units AND fees>=0 AND cash>0 AND ((side_code='BUY' AND cash=gross+fees) OR (side_code='SELL' AND cash=gross-fees))),
 CONSTRAINT ck_listed_dates CHECK(trade_date<settlement_date AND executed_at<=settled_at AND settled_at<=applied_at),
 INDEX ix_listed_owner_holding(user_id,product,isin,settled_at,id)
);
