CREATE TABLE fx_rate_evidence (
    id               VARCHAR(64)    NOT NULL,
    quote_id         VARCHAR(64)    NOT NULL,
    provider         VARCHAR(32)    NOT NULL,
    mid_rate         DECIMAL(20,8),
    provider_ts      DATETIME(3),
    is_healthy       BOOLEAN        NOT NULL DEFAULT TRUE,
    unhealthy_reason VARCHAR(128),
    is_outlier       BOOLEAN        NOT NULL DEFAULT FALSE,
    deviation_bps    DECIMAL(10,4),
    weight           DECIMAL(5,4),
    created_at       DATETIME(3)    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_fre_quote FOREIGN KEY (quote_id) REFERENCES fx_quote(id)
);
