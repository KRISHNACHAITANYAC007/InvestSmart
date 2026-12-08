ALTER TABLE paper_listed_pending ADD COLUMN side_code VARCHAR(4) NOT NULL DEFAULT 'BUY';
ALTER TABLE paper_listed_pending DROP CHECK ck_listed_pending_cash;
ALTER TABLE paper_listed_pending ADD CONSTRAINT ck_listed_pending_cash CHECK(price>0 AND price<=10000000 AND fees>=0 AND cash>0 AND ((side_code='BUY' AND cash=price*units+fees) OR (side_code='SELL' AND cash=price*units-fees)));
ALTER TABLE paper_listed_executions DROP CHECK ck_listed_pending_origin;
ALTER TABLE paper_listed_executions ADD CONSTRAINT ck_listed_pending_origin CHECK(pending_id IS NULL OR pending_id=id);
CREATE TABLE IF NOT EXISTS paper_listed_sale_reservations (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,units INT NOT NULL,status VARCHAR(12) NOT NULL,
 CONSTRAINT ck_listed_sale_units CHECK(user_id>0 AND units BETWEEN 1 AND 1000000 AND status IN ('PENDING','POSTED','CANCELLED')),
 INDEX ix_listed_sale_owner(user_id,id)
);
