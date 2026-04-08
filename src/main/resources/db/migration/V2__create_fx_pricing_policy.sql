CREATE TABLE fx_pricing_policy (
    id                              VARCHAR(64)    NOT NULL,
    product_line                    VARCHAR(32)    NOT NULL,
    scenario                        VARCHAR(64)    NOT NULL,
    pair_scope                      TEXT           NOT NULL,
    status                          VARCHAR(32)    NOT NULL DEFAULT 'DRAFT',
    version                         INT            NOT NULL DEFAULT 1,
    aggregation_method              VARCHAR(32)    NOT NULL DEFAULT 'WEIGHTED_MEDIAN',
    outlier_threshold_bps           INT            NOT NULL DEFAULT 50,
    min_active_sources              INT            NOT NULL DEFAULT 2,
    fallback_strategy               VARCHAR(32)    NOT NULL DEFAULT 'STRICT_FAIL',
    stress_volatility_threshold_bps INT            NOT NULL DEFAULT 80,
    stress_spread_multiplier        DECIMAL(10,4)  NOT NULL DEFAULT 1.5000,
    black_swan_threshold_bps        INT            NOT NULL DEFAULT 200,
    guardrail_reference_provider    VARCHAR(32)    NOT NULL DEFAULT 'ECB',
    guardrail_max_deviation_bps     INT            NOT NULL DEFAULT 100,
    guardrail_action                VARCHAR(16)    NOT NULL DEFAULT 'BLOCK',
    created_by                      VARCHAR(128),
    created_at                      DATETIME(3)    NOT NULL,
    approved_by                     VARCHAR(128),
    approved_at                     DATETIME(3),
    PRIMARY KEY (id)
);

CREATE TABLE fx_policy_rate_source (
    id          VARCHAR(64)   NOT NULL,
    policy_id   VARCHAR(64)   NOT NULL,
    provider    VARCHAR(32)   NOT NULL,
    weight      DECIMAL(5,4)  NOT NULL,
    max_age_ms  BIGINT        NOT NULL,
    priority    INT           NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    CONSTRAINT fk_fprs_policy FOREIGN KEY (policy_id) REFERENCES fx_pricing_policy(id)
);

-- Default ACTIVE policy: XPAY / CARD_AUTH
INSERT INTO fx_pricing_policy (id, product_line, scenario, pair_scope, status, version,
    aggregation_method, outlier_threshold_bps, min_active_sources, fallback_strategy,
    stress_volatility_threshold_bps, stress_spread_multiplier, black_swan_threshold_bps,
    guardrail_reference_provider, guardrail_max_deviation_bps, guardrail_action,
    created_by, created_at, approved_by, approved_at)
VALUES ('pol-xpay-card-auth-default', 'XPAY', 'CARD_AUTH', '*', 'ACTIVE', 1,
    'WEIGHTED_MEDIAN', 50, 2, 'STRICT_FAIL', 80, 1.5000, 200,
    'ECB', 100, 'BLOCK', 'system', '2025-01-01 00:00:00.000', 'system', '2025-01-01 00:00:00.000');

INSERT INTO fx_policy_rate_source VALUES ('rs-xpay-ecb', 'pol-xpay-card-auth-default', 'ECB', 0.3500, 30000, 1);
INSERT INTO fx_policy_rate_source VALUES ('rs-xpay-xc',  'pol-xpay-card-auth-default', 'XC',  0.3500,  5000, 1);
INSERT INTO fx_policy_rate_source VALUES ('rs-xpay-boc', 'pol-xpay-card-auth-default', 'BOC', 0.3000, 10000, 2);

-- Default ACTIVE policy: BANK / FX_CONVERT
INSERT INTO fx_pricing_policy (id, product_line, scenario, pair_scope, status, version,
    aggregation_method, outlier_threshold_bps, min_active_sources, fallback_strategy,
    stress_volatility_threshold_bps, stress_spread_multiplier, black_swan_threshold_bps,
    guardrail_reference_provider, guardrail_max_deviation_bps, guardrail_action,
    created_by, created_at, approved_by, approved_at)
VALUES ('pol-bank-fx-convert-default', 'BANK', 'FX_CONVERT', '*', 'ACTIVE', 1,
    'WEIGHTED_MEDIAN', 50, 2, 'STRICT_FAIL', 80, 1.5000, 200,
    'ECB', 100, 'BLOCK', 'system', '2025-01-01 00:00:00.000', 'system', '2025-01-01 00:00:00.000');

INSERT INTO fx_policy_rate_source VALUES ('rs-bank-ecb', 'pol-bank-fx-convert-default', 'ECB', 0.3500, 30000, 1);
INSERT INTO fx_policy_rate_source VALUES ('rs-bank-xc',  'pol-bank-fx-convert-default', 'XC',  0.3500,  5000, 1);
INSERT INTO fx_policy_rate_source VALUES ('rs-bank-boc', 'pol-bank-fx-convert-default', 'BOC', 0.3000, 10000, 2);

-- Default ACTIVE policy: CRYPTO / OFFRAMP
INSERT INTO fx_pricing_policy (id, product_line, scenario, pair_scope, status, version,
    aggregation_method, outlier_threshold_bps, min_active_sources, fallback_strategy,
    stress_volatility_threshold_bps, stress_spread_multiplier, black_swan_threshold_bps,
    guardrail_reference_provider, guardrail_max_deviation_bps, guardrail_action,
    created_by, created_at, approved_by, approved_at)
VALUES ('pol-crypto-offramp-default', 'CRYPTO', 'OFFRAMP', '*', 'ACTIVE', 1,
    'WEIGHTED_MEDIAN', 50, 1, 'STRICT_FAIL', 80, 1.5000, 200,
    'COINMARKETCAP', 100, 'BLOCK', 'system', '2025-01-01 00:00:00.000', 'system', '2025-01-01 00:00:00.000');

INSERT INTO fx_policy_rate_source VALUES ('rs-crypto-cmc', 'pol-crypto-offramp-default', 'COINMARKETCAP', 0.6000, 2000,  1);
INSERT INTO fx_policy_rate_source VALUES ('rs-crypto-ecb', 'pol-crypto-offramp-default', 'ECB',           0.4000, 30000, 2);
