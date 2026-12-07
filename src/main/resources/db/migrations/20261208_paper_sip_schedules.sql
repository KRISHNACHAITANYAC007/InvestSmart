CREATE TABLE IF NOT EXISTS paper_sip_schedules (
 id VARCHAR(36) PRIMARY KEY,user_id BIGINT NOT NULL,scheme VARCHAR(100) NOT NULL,amount DECIMAL(19,2) NOT NULL,
 revision BIGINT NOT NULL,active BOOLEAN NOT NULL,next_due DATE NULL,
 created_at TIMESTAMP(6) NOT NULL,updated_at TIMESTAMP(6) NOT NULL,
 CONSTRAINT uq_sip_owner UNIQUE(id,user_id),
 CONSTRAINT ck_sip_schedule CHECK(user_id>0 AND amount>0 AND revision>=0 AND ((active=TRUE AND next_due IS NOT NULL) OR (active=FALSE AND next_due IS NULL)) AND updated_at>=created_at),
 INDEX ix_sip_due(active,next_due,id),INDEX ix_sip_owner(user_id,id)
);
CREATE TABLE IF NOT EXISTS paper_sip_occurrences (
 schedule_id VARCHAR(36) NOT NULL,user_id BIGINT NOT NULL,due_date DATE NOT NULL,
 revision BIGINT NOT NULL,scheme VARCHAR(100) NOT NULL,amount DECIMAL(19,2) NOT NULL,
 request_id VARCHAR(80) NOT NULL,nav_date DATE NOT NULL,next_due DATE NULL,review_version VARCHAR(120) NOT NULL,
 status VARCHAR(12) NOT NULL,fund_id VARCHAR(36) NULL,last_failure INT NULL,
 created_at TIMESTAMP(6) NOT NULL,updated_at TIMESTAMP(6) NOT NULL,
 PRIMARY KEY(schedule_id,due_date),CONSTRAINT uq_sip_request UNIQUE(user_id,request_id),
 CONSTRAINT uq_sip_fund UNIQUE(fund_id),
 CONSTRAINT fk_sip_schedule_owner FOREIGN KEY(schedule_id,user_id) REFERENCES paper_sip_schedules(id,user_id),
 CONSTRAINT ck_sip_occurrence CHECK(revision>=0 AND amount>0 AND nav_date>=due_date AND (next_due IS NULL OR next_due>due_date) AND updated_at>=created_at AND ((status='POSTED' AND fund_id IS NOT NULL AND last_failure IS NULL) OR (status IN ('PENDING','CANCELLED') AND fund_id IS NULL)) AND (last_failure IS NULL OR last_failure IN (400,409,503))),
 INDEX ix_sip_occ_owner(user_id,due_date,schedule_id)
);
