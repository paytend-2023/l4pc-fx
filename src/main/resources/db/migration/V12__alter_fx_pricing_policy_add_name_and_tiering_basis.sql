ALTER TABLE fx_pricing_policy
    ADD COLUMN name VARCHAR(120) NULL AFTER product_line,
    ADD COLUMN tiering_basis VARCHAR(32) NOT NULL DEFAULT 'AMOUNT_IN_BASE' AFTER version;

UPDATE fx_pricing_policy
SET name = CONCAT(product_line, '-', scenario, '-v', version)
WHERE name IS NULL OR name = '';
