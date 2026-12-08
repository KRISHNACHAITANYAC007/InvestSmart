ALTER TABLE paper_listed_executions ADD COLUMN pending_id VARCHAR(36) NULL;
UPDATE paper_listed_executions SET pending_id=id
WHERE side_code='BUY' AND EXISTS (
 SELECT 1 FROM paper_listed_pending p WHERE p.id=paper_listed_executions.id
 AND p.user_id=paper_listed_executions.user_id AND p.request_id=paper_listed_executions.request_id
 AND p.execution_id=paper_listed_executions.execution_id AND p.status='POSTED'
);
ALTER TABLE paper_listed_executions ADD CONSTRAINT ck_listed_pending_origin CHECK(pending_id IS NULL OR (pending_id=id AND side_code='BUY'));
