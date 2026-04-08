-- V9: Add scope dimensions to fx_kill_switch (Finding #8)
ALTER TABLE fx_kill_switch
    ADD COLUMN scope_type  VARCHAR(16) NOT NULL DEFAULT 'PRODUCT_LINE' AFTER product_line,
    ADD COLUMN scenario    VARCHAR(64)                                  AFTER scope_type,
    ADD COLUMN pair        VARCHAR(16)                                  AFTER scenario;

-- Back-fill existing rows
UPDATE fx_kill_switch SET scope_type = 'PRODUCT_LINE' WHERE scope_type = 'PRODUCT_LINE';

-- Drop the unique key on product_line only — replaced by composite below
ALTER TABLE fx_kill_switch DROP INDEX uq_fks_product_line;
ALTER TABLE fx_kill_switch ADD UNIQUE KEY uq_fks_scope (product_line, scope_type, scenario, pair);

-- Seed global kill switch
INSERT INTO fx_kill_switch (id, product_line, scope_type, is_active, updated_at)
VALUES ('ks-global', 'ALL', 'GLOBAL', FALSE, '2025-01-01 00:00:00.000');
