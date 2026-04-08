-- V7: Extend fx_pricing_tier with independent buy/sell markup + slippage (Finding #2)
ALTER TABLE fx_pricing_tier
    ADD COLUMN buy_markup_bps  INT NOT NULL DEFAULT 30 AFTER spread_bps,
    ADD COLUMN sell_markup_bps INT NOT NULL DEFAULT 30 AFTER buy_markup_bps,
    ADD COLUMN slippage_bps    INT NOT NULL DEFAULT 5  AFTER sell_markup_bps,
    ADD COLUMN rounding_scale  INT                     AFTER slippage_bps,
    ADD COLUMN rounding_mode   VARCHAR(16)             AFTER rounding_scale,
    ADD COLUMN enabled         BOOLEAN NOT NULL DEFAULT TRUE AFTER rounding_mode;

-- Back-fill from legacy spread_bps
UPDATE fx_pricing_tier SET buy_markup_bps = spread_bps, sell_markup_bps = spread_bps, slippage_bps = 0;
