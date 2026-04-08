-- Enforce at most one ACTIVE policy per product_line + scenario.
-- Uses a generated column that is non-null only for ACTIVE rows,
-- combined with a unique constraint on (product_line, scenario, active_guard).
-- Non-ACTIVE rows have NULL active_guard, which MySQL UNIQUE ignores.

ALTER TABLE fx_pricing_policy
    ADD COLUMN active_guard VARCHAR(32) GENERATED ALWAYS AS (
        CASE WHEN status = 'ACTIVE' THEN 'ACTIVE' ELSE NULL END
    ) STORED;

ALTER TABLE fx_pricing_policy
    ADD CONSTRAINT uq_single_active_per_scope
    UNIQUE (product_line, scenario, active_guard);
