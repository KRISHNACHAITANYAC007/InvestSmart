-- Preserve original validity of new paper orders; historical values are intentionally unknown.
ALTER TABLE paper_tickets ADD COLUMN original_validity VARCHAR(8) NULL;
