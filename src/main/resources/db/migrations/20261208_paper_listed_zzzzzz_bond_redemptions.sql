CREATE TABLE IF NOT EXISTS paper_bond_redemptions (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,isin VARCHAR(12) NOT NULL,event_id VARCHAR(120) NOT NULL,
 maturity DATE NOT NULL,units BIGINT NOT NULL,rate_per_unit DECIMAL(19,6) NOT NULL,amount DECIMAL(19,2) NOT NULL,
 terms_version VARCHAR(120) NOT NULL,review_version VARCHAR(120) NOT NULL,payment_id VARCHAR(120) NOT NULL,
 coupon_count INT NOT NULL,coupon_fingerprint VARCHAR(64) NOT NULL,
 paid_at TIMESTAMP(6) NOT NULL,posted_at TIMESTAMP(6) NOT NULL,fingerprint VARCHAR(64) NOT NULL,
 CONSTRAINT uq_bond_redemption_owner UNIQUE(user_id,isin),
 CONSTRAINT uq_bond_redemption_payment UNIQUE(user_id,payment_id),
 CONSTRAINT ck_bond_redemption_money CHECK(user_id>0 AND units BETWEEN 1 AND 10000000000 AND rate_per_unit>0 AND amount>0 AND amount=units*rate_per_unit),
 CONSTRAINT ck_bond_redemption_time CHECK(paid_at<=posted_at AND coupon_count BETWEEN 0 AND 100),
 INDEX ix_bond_redemption_identity(isin,event_id)
);
