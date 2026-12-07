-- Apply after the fund and SIP table migrations; inconsistent existing links must stop migration.
ALTER TABLE paper_fund_executions ADD CONSTRAINT uq_fund_sip_identity UNIQUE(id,user_id,request_id);
ALTER TABLE paper_sip_occurrences ADD CONSTRAINT fk_sip_fund_owner FOREIGN KEY(fund_id,user_id,request_id) REFERENCES paper_fund_executions(id,user_id,request_id);
