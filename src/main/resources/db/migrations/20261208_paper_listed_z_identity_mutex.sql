CREATE TABLE IF NOT EXISTS paper_listed_identity_mutex (id INT PRIMARY KEY);
INSERT INTO paper_listed_identity_mutex(id) SELECT 1 WHERE NOT EXISTS(SELECT 1 FROM paper_listed_identity_mutex WHERE id=1);
