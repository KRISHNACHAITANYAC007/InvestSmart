-- Forward-only index for bounded internal expiry catch-up; no financial rows change.
-- Apply through the managed ledger with backup confirmed and writes stopped.
CREATE INDEX ix_amo_expiry ON paper_amo_queue(status,session_close,id);
