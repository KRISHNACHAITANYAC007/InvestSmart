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
