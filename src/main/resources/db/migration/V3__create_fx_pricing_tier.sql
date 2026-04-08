CREATE TABLE fx_pricing_tier (
    id          VARCHAR(64)   NOT NULL,
    policy_id   VARCHAR(64)   NOT NULL,
    tier_order  INT           NOT NULL,
    min_amount  DECIMAL(20,4) NOT NULL,
    max_amount  DECIMAL(20,4),
    spread_bps  INT           NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_fpt_policy FOREIGN KEY (policy_id) REFERENCES fx_pricing_policy(id)
);

INSERT INTO fx_pricing_tier VALUES ('tier-xpay-1', 'pol-xpay-card-auth-default',   1,      0.0000,  10000.0000, 150);
INSERT INTO fx_pricing_tier VALUES ('tier-xpay-2', 'pol-xpay-card-auth-default',   2,  10000.0000, 100000.0000,  80);
INSERT INTO fx_pricing_tier VALUES ('tier-xpay-3', 'pol-xpay-card-auth-default',   3, 100000.0000,        NULL,  30);
INSERT INTO fx_pricing_tier VALUES ('tier-bank-1', 'pol-bank-fx-convert-default',  1,      0.0000,  10000.0000, 150);
INSERT INTO fx_pricing_tier VALUES ('tier-bank-2', 'pol-bank-fx-convert-default',  2,  10000.0000, 100000.0000,  80);
INSERT INTO fx_pricing_tier VALUES ('tier-bank-3', 'pol-bank-fx-convert-default',  3, 100000.0000,        NULL,  30);
INSERT INTO fx_pricing_tier VALUES ('tier-crypto-1','pol-crypto-offramp-default',  1,      0.0000,  10000.0000, 150);
INSERT INTO fx_pricing_tier VALUES ('tier-crypto-2','pol-crypto-offramp-default',  2,  10000.0000, 100000.0000,  80);
INSERT INTO fx_pricing_tier VALUES ('tier-crypto-3','pol-crypto-offramp-default',  3, 100000.0000,        NULL,  30);
