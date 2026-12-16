CREATE TABLE IF NOT EXISTS paper_local_futures_limits (
 request_id VARCHAR(80) NOT NULL,user_id BIGINT NOT NULL,contract_key VARCHAR(120) NOT NULL,
 side_code VARCHAR(5) NOT NULL,units INT NOT NULL,lot_size INT NOT NULL,limit_price DECIMAL(19,2) NOT NULL,
 session_date DATE NOT NULL,expiry_date DATE NOT NULL,created_at TIMESTAMP(6) NOT NULL,
 expires_at TIMESTAMP(6) NOT NULL,ended_at TIMESTAMP(6) NULL,position_id VARCHAR(36) NULL,status VARCHAR(12) NOT NULL,
 PRIMARY KEY(user_id,request_id),
 CONSTRAINT uq_local_future_limit_position UNIQUE(position_id),
 CONSTRAINT fk_local_future_limit_position FOREIGN KEY(position_id,user_id) REFERENCES paper_futures_positions(id,user_id),
 CONSTRAINT ck_local_future_limit_identity CHECK(user_id>0 AND side_code IN ('LONG','SHORT') AND units BETWEEN 1 AND 1000000 AND lot_size BETWEEN 1 AND 1000000 AND MOD(units,lot_size)=0 AND limit_price>0 AND limit_price<=10000000),
 CONSTRAINT ck_local_future_limit_dates CHECK(session_date<expiry_date AND created_at<expires_at AND (ended_at IS NULL OR ended_at>=created_at)),
 CONSTRAINT ck_local_future_limit_state CHECK((status='PENDING' AND ended_at IS NULL AND position_id IS NULL) OR (status='FILLED' AND ended_at IS NOT NULL AND ended_at<expires_at AND position_id IS NOT NULL) OR (status='CANCELLED' AND ended_at IS NOT NULL AND ended_at<expires_at AND position_id IS NULL) OR (status='EXPIRED' AND ended_at IS NOT NULL AND ended_at>=expires_at AND position_id IS NULL)),
 INDEX ix_local_future_limit_owner(user_id,created_at,request_id)
);
