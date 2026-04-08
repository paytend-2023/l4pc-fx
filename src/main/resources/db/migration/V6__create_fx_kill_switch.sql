CREATE TABLE fx_kill_switch (
    id                        VARCHAR(64)   NOT NULL,
    product_line              VARCHAR(32)   NOT NULL,
    is_active                 BOOLEAN       NOT NULL DEFAULT FALSE,
    trigger_type              VARCHAR(32),
    triggered_by              VARCHAR(128),
    triggered_at              DATETIME(3),
    reason                    TEXT,
    volatility_bps_at_trigger DECIMAL(10,4),
    restored_by               VARCHAR(128),
    restored_at               DATETIME(3),
    updated_at                DATETIME(3)   NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_fks_product_line (product_line)
);

INSERT INTO fx_kill_switch (id, product_line, is_active, updated_at) VALUES
    ('ks-xpay',   'XPAY',   FALSE, '2025-01-01 00:00:00.000'),
    ('ks-bank',   'BANK',   FALSE, '2025-01-01 00:00:00.000'),
    ('ks-crypto', 'CRYPTO', FALSE, '2025-01-01 00:00:00.000');
