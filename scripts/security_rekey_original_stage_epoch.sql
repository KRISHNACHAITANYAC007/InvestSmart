-- ORIGINAL-DATA STAGING COPY ONLY, newly isolated 127.0.0.1:13313 MySQL.
-- Never run against original, private-market, or prior disposable MySQL.
CREATE TABLE IF NOT EXISTS investsmart_original_rekey_stage.security_key_epoch (
    id TINYINT PRIMARY KEY,
    key_tag CHAR(64) NULL,
    completed_at TIMESTAMP NULL
) ENGINE=InnoDB;
INSERT INTO investsmart_original_rekey_stage.security_key_epoch (id,key_tag,completed_at)
SELECT 1,NULL,NULL WHERE NOT EXISTS (SELECT 1 FROM investsmart_original_rekey_stage.security_key_epoch WHERE id=1);
