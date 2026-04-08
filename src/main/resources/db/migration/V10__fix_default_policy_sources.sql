-- V10: Fix default policy sources so the app starts with only ECB enabled (Finding #11)
-- Remove XC and BOC sources from default policies (they are stubs, not implemented)
DELETE FROM fx_policy_rate_source WHERE provider IN ('XC', 'BOC')
    AND policy_id IN ('pol-xpay-card-auth-default', 'pol-bank-fx-convert-default');

-- Lower min_active_sources to 1 so ECB alone is sufficient
UPDATE fx_pricing_policy SET min_active_sources = 1
    WHERE id IN ('pol-xpay-card-auth-default', 'pol-bank-fx-convert-default');

-- Set ECB weight to 1.0 for these policies (sole source)
UPDATE fx_policy_rate_source SET weight = 1.0000
    WHERE policy_id IN ('pol-xpay-card-auth-default', 'pol-bank-fx-convert-default')
      AND provider = 'ECB';

-- Seed a GLOBAL/DEFAULT fallback policy (Finding #4)
INSERT INTO fx_pricing_policy (id, product_line, scenario, pair_scope, status, version,
    aggregation_method, outlier_threshold_bps, min_active_sources, fallback_strategy,
    stress_volatility_threshold_bps, stress_spread_multiplier, black_swan_threshold_bps,
    guardrail_reference_provider, guardrail_max_deviation_bps, guardrail_action,
    created_by, created_at, approved_by, approved_at, effective_at,
    change_reason, default_rounding_scale, default_rounding_mode)
VALUES ('pol-global-default', 'GLOBAL', 'DEFAULT', '*', 'ACTIVE', 1,
    'WEIGHTED_MEDIAN', 50, 1, 'STRICT_FAIL', 80, 1.5000, 200,
    'ECB', 150, 'BLOCK', 'system', '2025-01-01 00:00:00.000', 'system', '2025-01-01 00:00:00.000',
    '2025-01-01 00:00:00.000', 'Global fallback policy', 6, 'HALF_UP');

INSERT INTO fx_policy_rate_source VALUES ('rs-global-ecb', 'pol-global-default', 'ECB', 1.0000, 30000, 1);

INSERT INTO fx_pricing_tier VALUES ('tier-global-1', 'pol-global-default', 1, 0.0000, 10000.0000, 50, 50, 50, 10, NULL, NULL, TRUE);
INSERT INTO fx_pricing_tier VALUES ('tier-global-2', 'pol-global-default', 2, 10000.0000, NULL, 30, 30, 30, 5, NULL, NULL, TRUE);
