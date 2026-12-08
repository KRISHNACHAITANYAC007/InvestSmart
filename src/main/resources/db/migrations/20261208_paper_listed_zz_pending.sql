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
 CONSTRAINT ck_listed_pending_cash CHECK(price>0 AND price<=10000000 AND fees>=0 AND cash=price*units+fees AND cash>0),
 CONSTRAINT ck_listed_pending_dates CHECK(trade_date<settlement_date AND executed_at<=created_at AND created_at<=updated_at),
 CONSTRAINT ck_listed_pending_state CHECK((status IN ('PENDING','POSTED') AND cancel_version IS NULL AND cancelled_at IS NULL) OR (status='CANCELLED' AND cancel_version IS NOT NULL AND cancelled_at IS NOT NULL AND cancelled_at>=executed_at AND cancelled_at<=updated_at)),
 INDEX ix_listed_pending_due(status,settlement_date,id),
 INDEX ix_listed_pending_identity(isin,product)
);
