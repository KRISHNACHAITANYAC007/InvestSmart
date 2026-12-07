CREATE TABLE IF NOT EXISTS paper_futures_closures (
 position_id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,close_date DATE NOT NULL,
 previous_price DECIMAL(19,2) NOT NULL,close_price DECIMAL(19,2) NOT NULL,
 variation DECIMAL(19,2) NOT NULL,margin_before DECIMAL(19,2) NOT NULL,margin_spent DECIMAL(19,2) NOT NULL,
 uncovered_loss DECIMAL(19,2) NOT NULL,margin_released DECIMAL(19,2) NOT NULL,close_fee DECIMAL(19,2) NOT NULL,
 calendar_version VARCHAR(120) NOT NULL,execution_version VARCHAR(120) NOT NULL,
 executed_at TIMESTAMP(6) NOT NULL,published_at TIMESTAMP(6) NOT NULL,applied_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_futures_close_owner FOREIGN KEY(position_id,user_id) REFERENCES paper_futures_positions(id,user_id) ON DELETE CASCADE,
 CONSTRAINT ck_futures_close_price CHECK(previous_price>0 AND close_price>0 AND previous_price<=10000000 AND close_price<=10000000),
 CONSTRAINT ck_futures_close_cash CHECK(margin_before>=0 AND margin_spent>=0 AND uncovered_loss>=0 AND margin_released>=0 AND close_fee>=0 AND margin_before=margin_spent+margin_released AND margin_spent+uncovered_loss=CASE WHEN variation<0 THEN -variation ELSE 0 END),
 CONSTRAINT ck_futures_close_time CHECK(executed_at<=published_at AND published_at<=applied_at),
 INDEX ix_futures_close_owner(user_id,close_date,position_id)
);
