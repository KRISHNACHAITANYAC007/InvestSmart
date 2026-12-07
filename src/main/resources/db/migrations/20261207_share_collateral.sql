CREATE TABLE IF NOT EXISTS paper_share_collateral (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,stock_id BIGINT NOT NULL,
 reference_id VARCHAR(80) NOT NULL,units INT NOT NULL,created_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_share_collateral_reference UNIQUE(user_id,reference_id),
 CONSTRAINT ck_share_collateral_units CHECK(user_id>0 AND stock_id>0 AND units BETWEEN 1 AND 1000000),
 INDEX ix_share_collateral_listing(user_id,stock_id,id)
);
