CREATE TABLE IF NOT EXISTS paper_fund_executions (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,request_id VARCHAR(80) NOT NULL,
 execution_id VARCHAR(120) NOT NULL,scheme VARCHAR(100) NOT NULL,action_code VARCHAR(10) NOT NULL,
 requested_amount DECIMAL(25,6) NOT NULL,units DECIMAL(25,6) NOT NULL,unit_scale INT NOT NULL,
 nav_price DECIMAL(19,6) NOT NULL,gross DECIMAL(19,2) NOT NULL,fees DECIMAL(19,2) NOT NULL,
 cash DECIMAL(19,2) NOT NULL,unused_budget DECIMAL(19,2) NOT NULL,
 nav_date DATE NOT NULL,settlement_date DATE NOT NULL,nav_version VARCHAR(120) NOT NULL,
 terms_version VARCHAR(120) NOT NULL,execution_version VARCHAR(120) NOT NULL,cash_rounding VARCHAR(16) NOT NULL,
 nav_published_at TIMESTAMP(6) NOT NULL,posted_at TIMESTAMP(6) NOT NULL,applied_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_fund_request UNIQUE(user_id,request_id),
 CONSTRAINT uq_fund_execution UNIQUE(user_id,execution_id),
 CONSTRAINT ck_fund_identity CHECK(user_id>0 AND action_code IN ('PURCHASE','REDEMPTION') AND unit_scale BETWEEN 0 AND 6 AND units>0 AND units=ROUND(units,unit_scale)),
 CONSTRAINT ck_fund_money CHECK(requested_amount>0 AND nav_price>0 AND nav_price<=10000000 AND gross>0 AND fees>=0 AND cash>0 AND unused_budget>=0 AND ((action_code='PURCHASE' AND cash=gross+fees AND requested_amount=cash+unused_budget) OR (action_code='REDEMPTION' AND requested_amount=units AND cash=gross-fees AND unused_budget=0))),
 CONSTRAINT ck_fund_time CHECK(nav_date<=settlement_date AND nav_published_at<=posted_at AND posted_at<=applied_at),
 INDEX ix_fund_owner_scheme(user_id,scheme,posted_at,id),
 INDEX ix_fund_owner_history(user_id,applied_at,id)
);
