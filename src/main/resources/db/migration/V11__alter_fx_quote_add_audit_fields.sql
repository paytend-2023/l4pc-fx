-- V11: Add audit / trace / guardrail columns to fx_quote (Finding #5, #15)
ALTER TABLE fx_quote
    ADD COLUMN applied_rate          DECIMAL(20,8)  AFTER sell_rate,
    ADD COLUMN buy_markup_bps        INT NOT NULL DEFAULT 0 AFTER applied_rate,
    ADD COLUMN sell_markup_bps       INT NOT NULL DEFAULT 0 AFTER buy_markup_bps,
    ADD COLUMN slippage_bps          INT NOT NULL DEFAULT 0 AFTER sell_markup_bps,
    ADD COLUMN trace_id              VARCHAR(128)   AFTER entity_id,
    ADD COLUMN request_id            VARCHAR(128)   AFTER trace_id,
    ADD COLUMN inputs_hash           VARCHAR(64)    AFTER request_id,
    ADD COLUMN provider_timestamp    DATETIME(3)    AFTER inputs_hash,
    ADD COLUMN guardrail_passed      BOOLEAN        AFTER provider_timestamp,
    ADD COLUMN guardrail_deviation_bps INT          AFTER guardrail_passed,
    ADD COLUMN guardrail_action      VARCHAR(32)    AFTER guardrail_deviation_bps;
