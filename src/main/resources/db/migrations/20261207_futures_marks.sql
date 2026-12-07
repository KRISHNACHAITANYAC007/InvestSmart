CREATE TABLE IF NOT EXISTS paper_futures_marks (
 position_id VARCHAR(36) NOT NULL,user_id BIGINT NOT NULL,mark_date DATE NOT NULL,
 previous_price DECIMAL(19,2) NOT NULL,mark_price DECIMAL(19,2) NOT NULL,
 variation DECIMAL(19,2) NOT NULL,margin_before DECIMAL(19,2) NOT NULL,margin_spent DECIMAL(19,2) NOT NULL,
 uncovered_loss DECIMAL(19,2) NOT NULL,margin_added DECIMAL(19,2) NOT NULL,margin_released DECIMAL(19,2) NOT NULL,
 margin_after DECIMAL(19,2) NOT NULL,required_margin DECIMAL(19,2) NOT NULL,mark_fee DECIMAL(19,2) NOT NULL,
 final_settlement BOOLEAN NOT NULL,position_status VARCHAR(16) NOT NULL,
 calendar_version VARCHAR(120) NOT NULL,mark_version VARCHAR(120) NOT NULL,margin_version VARCHAR(120) NOT NULL,
 published_at TIMESTAMP(6) NOT NULL,applied_at TIMESTAMP(6) NOT NULL,
 PRIMARY KEY(position_id,mark_date),
 CONSTRAINT fk_futures_mark_owner FOREIGN KEY(position_id,user_id) REFERENCES paper_futures_positions(id,user_id),
 CONSTRAINT ck_futures_mark_price CHECK(previous_price>0 AND mark_price>0 AND previous_price<=10000000 AND mark_price<=10000000),
 CONSTRAINT ck_futures_mark_cash CHECK(margin_before>=0 AND margin_spent>=0 AND uncovered_loss>=0 AND margin_added>=0 AND margin_released>=0 AND margin_after>=0 AND required_margin>=0 AND mark_fee>=0 AND margin_spent<=margin_before AND margin_after=margin_before-margin_spent+margin_added-margin_released AND margin_spent+uncovered_loss=CASE WHEN variation<0 THEN -variation ELSE 0 END),
 CONSTRAINT ck_futures_mark_status CHECK(position_status IN ('OPEN','MARGIN_DEFICIT','SETTLED') AND ((final_settlement=TRUE AND position_status='SETTLED' AND margin_after=0 AND required_margin=0 AND margin_added=0) OR (final_settlement=FALSE AND position_status<>'SETTLED' AND required_margin>0 AND margin_released=0))),
 CONSTRAINT ck_futures_mark_time CHECK(published_at<=applied_at),
 INDEX ix_futures_mark_owner(user_id,mark_date,position_id)
);
