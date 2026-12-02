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
