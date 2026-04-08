-- V15: Move aggregation thresholds from hardcoded constants to policy model (Finding #4)
ALTER TABLE fx_pricing_policy ADD COLUMN outlier_threshold_bps INT NULL;
ALTER TABLE fx_pricing_policy ADD COLUMN min_active_sources INT NULL;
ALTER TABLE fx_pricing_policy ADD COLUMN stress_volatility_threshold_bps INT NULL;
ALTER TABLE fx_pricing_policy ADD COLUMN black_swan_threshold_bps INT NULL;
ALTER TABLE fx_pricing_policy ADD COLUMN stress_spread_multiplier DECIMAL(5,2) NULL;
