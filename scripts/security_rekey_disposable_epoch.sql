-- DISPOSABLE MYSQL ONLY. Apply after restoring an approved, verified backup into
-- jdbc:mysql://127.0.0.1:13311/investsmart_rekey_disposable.
-- Never run against the owner's original database. SQL DDL is not transactionally
-- rolled back by MySQL; keep this isolated from the rekey DML transaction.
CREATE TABLE IF NOT EXISTS security_key_epoch (
    id TINYINT PRIMARY KEY,
    key_tag CHAR(64) NULL,
    completed_at TIMESTAMP NULL
) ENGINE=InnoDB;
INSERT INTO security_key_epoch (id, key_tag, completed_at)
SELECT 1, NULL, NULL
WHERE NOT EXISTS (SELECT 1 FROM security_key_epoch WHERE id = 1);
