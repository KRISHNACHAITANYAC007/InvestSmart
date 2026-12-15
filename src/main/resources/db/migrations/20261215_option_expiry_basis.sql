-- Exact new expiry provenance; old rows remain unknown, without backfill.
ALTER TABLE option_orders ADD COLUMN expiry_close_basis VARCHAR(128) NULL;
ALTER TABLE option_orders ADD COLUMN expiry_cost_basis DECIMAL(19,2) NULL;
