CREATE TABLE IF NOT EXISTS paper_bond_coupons (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,isin VARCHAR(12) NOT NULL,event_id VARCHAR(120) NOT NULL,
 record_cutoff TIMESTAMP(6) NOT NULL,payment_date DATE NOT NULL,maturity DATE NOT NULL,units BIGINT NOT NULL,
 rate_per_unit DECIMAL(19,6) NOT NULL,amount DECIMAL(19,2) NOT NULL,
 terms_version VARCHAR(120) NOT NULL,record_version VARCHAR(120) NOT NULL,entitlement_fingerprint VARCHAR(64) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL,status VARCHAR(12) NOT NULL,
 payment_id VARCHAR(120) NULL,payment_version VARCHAR(120) NULL,paid_at TIMESTAMP(6) NULL,posted_at TIMESTAMP(6) NULL,
 payment_fingerprint VARCHAR(64) NULL,
 CONSTRAINT uq_bond_coupon_event UNIQUE(user_id,isin,event_id),
 CONSTRAINT uq_bond_coupon_cutoff UNIQUE(user_id,isin,record_cutoff),
 CONSTRAINT uq_bond_coupon_payment UNIQUE(user_id,payment_id),
 CONSTRAINT ck_bond_coupon_amount CHECK(user_id>0 AND units BETWEEN 1 AND 10000000000 AND rate_per_unit>0 AND amount>0 AND amount=units*rate_per_unit),
 CONSTRAINT ck_bond_coupon_time CHECK(record_cutoff<=created_at AND payment_date<=maturity),
 CONSTRAINT ck_bond_coupon_state CHECK((status='ENTITLED' AND payment_id IS NULL AND payment_version IS NULL AND paid_at IS NULL AND posted_at IS NULL AND payment_fingerprint IS NULL) OR
 (status='PAID' AND payment_id IS NOT NULL AND payment_version IS NOT NULL AND paid_at IS NOT NULL AND posted_at IS NOT NULL AND payment_fingerprint IS NOT NULL AND paid_at>=record_cutoff AND posted_at>=paid_at AND posted_at>=created_at)),
 INDEX ix_bond_coupon_global(isin,event_id,record_cutoff),
 INDEX ix_bond_coupon_owner(user_id,isin,record_cutoff)
);
