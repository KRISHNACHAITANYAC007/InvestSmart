-- Preserve old queue rows with unknown contract terms; never infer historical authorization.
ALTER TABLE paper_amo_queue
 ADD COLUMN contract_version VARCHAR(80) NULL,
 ADD COLUMN tick_unit VARCHAR(8) NULL,
 ADD COLUMN price_tick DECIMAL(19,2) NULL,
 ADD COLUMN quantity_step INT NULL,
 ADD COLUMN maximum_quantity INT NULL,
 ADD CONSTRAINT ck_amo_contract CHECK((contract_version IS NULL AND tick_unit IS NULL AND price_tick IS NULL AND quantity_step IS NULL AND maximum_quantity IS NULL) OR (contract_version IS NOT NULL AND CHAR_LENGTH(contract_version)=80 AND eligibility_version IS NOT NULL AND CHAR_LENGTH(eligibility_version)=79 AND tick_unit IS NOT NULL AND tick_unit IN ('PAISE','RUPEES') AND price_tick IS NOT NULL AND price_tick>0 AND price_tick<=10000000 AND quantity_step IS NOT NULL AND quantity_step>=1 AND maximum_quantity IS NOT NULL AND maximum_quantity>=quantity_step AND maximum_quantity<=1000000));
