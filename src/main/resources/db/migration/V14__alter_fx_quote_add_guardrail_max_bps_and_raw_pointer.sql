-- V14: Add guardrail_max_deviation_bps and raw_pointer to fx_quote for spec compliance.
-- guardrail_max_deviation_bps: persists the policy threshold at time of quote (Gap 5)
-- raw_pointer: pointer to raw provider response for evidence/audit (Gap 12)

ALTER TABLE fx_quote ADD COLUMN guardrail_max_deviation_bps INT NULL;
ALTER TABLE fx_quote ADD COLUMN raw_pointer VARCHAR(512) NULL;
