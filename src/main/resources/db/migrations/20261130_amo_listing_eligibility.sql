-- Forward-only provenance field. Existing queue rows deliberately remain unknown (NULL).
-- Apply through the managed ledger with backup confirmed and writes stopped.
ALTER TABLE paper_amo_queue ADD COLUMN eligibility_version VARCHAR(120) NULL;
