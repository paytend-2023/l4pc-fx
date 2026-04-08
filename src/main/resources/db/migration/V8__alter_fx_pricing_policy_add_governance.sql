-- V8: Add governance fields to fx_pricing_policy (Finding #7)
ALTER TABLE fx_pricing_policy
    ADD COLUMN effective_at        DATETIME(3)  AFTER approved_at,
    ADD COLUMN expires_at          DATETIME(3)  AFTER effective_at,
    ADD COLUMN change_reason       VARCHAR(500) AFTER expires_at,
    ADD COLUMN submitted_by        VARCHAR(128) AFTER change_reason,
    ADD COLUMN submitted_at        DATETIME(3)  AFTER submitted_by,
    ADD COLUMN change_request_id   VARCHAR(128) AFTER submitted_at,
    ADD COLUMN default_rounding_scale INT       AFTER change_request_id,
    ADD COLUMN default_rounding_mode  VARCHAR(16) AFTER default_rounding_scale;

-- Back-fill effective_at for existing ACTIVE policies
UPDATE fx_pricing_policy SET effective_at = created_at WHERE effective_at IS NULL AND status = 'ACTIVE';

-- Rename PENDING_APPROVAL → SUBMITTED for consistency with spec state machine
UPDATE fx_pricing_policy SET status = 'SUBMITTED' WHERE status = 'PENDING_APPROVAL';
