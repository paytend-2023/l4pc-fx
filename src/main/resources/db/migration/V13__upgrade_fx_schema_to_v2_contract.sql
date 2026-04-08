ALTER TABLE fx_pricing_policy
    MODIFY COLUMN status VARCHAR(32) NOT NULL COMMENT 'DRAFT | SUBMITTED | APPROVED | ACTIVE | RETIRED';

UPDATE fx_pricing_policy
SET status = 'SUBMITTED'
WHERE status = 'PENDING_APPROVAL';

UPDATE fx_pricing_policy
SET status = 'RETIRED'
WHERE status IN ('SUPERSEDED', 'REJECTED');

ALTER TABLE fx_pricing_policy
    DROP COLUMN aggregation_method,
    DROP COLUMN outlier_threshold_bps,
    DROP COLUMN min_active_sources,
    DROP COLUMN fallback_strategy,
    DROP COLUMN stress_volatility_threshold_bps,
    DROP COLUMN stress_spread_multiplier,
    DROP COLUMN black_swan_threshold_bps;

ALTER TABLE fx_pricing_tier
    DROP COLUMN spread_bps;

ALTER TABLE fx_quote
    DROP COLUMN base_spread_bps,
    DROP COLUMN applied_spread_bps;
