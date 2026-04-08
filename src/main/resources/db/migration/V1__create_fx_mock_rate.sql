CREATE TABLE fx_mock_rate (
    id           VARCHAR(64)    NOT NULL,
    provider     VARCHAR(32)    NOT NULL,
    base_currency VARCHAR(8)   NOT NULL,
    quote_currency VARCHAR(8)  NOT NULL,
    mid_rate     DECIMAL(20,8)  NOT NULL,
    updated_at   DATETIME(3)    NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_fx_mock_rate_pair (provider, base_currency, quote_currency)
);

-- ECB (European Central Bank)
INSERT INTO fx_mock_rate VALUES ('mr-ecb-eur-usd', 'ECB', 'EUR', 'USD', 1.08500000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-ecb-eur-gbp', 'ECB', 'EUR', 'GBP', 0.85600000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-ecb-eur-cny', 'ECB', 'EUR', 'CNY', 7.82000000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-ecb-usd-gbp', 'ECB', 'USD', 'GBP', 0.78900000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-ecb-usd-cny', 'ECB', 'USD', 'CNY', 7.21000000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-ecb-gbp-cny', 'ECB', 'GBP', 'CNY', 9.13000000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-ecb-btc-usd', 'ECB', 'BTC', 'USD', 67500.00000000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-ecb-eth-usd', 'ECB', 'ETH', 'USD', 3450.00000000, '2025-01-01 00:00:00.000');

-- XC (commercial FX data)
INSERT INTO fx_mock_rate VALUES ('mr-xc-eur-usd', 'XC', 'EUR', 'USD', 1.08480000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-xc-eur-gbp', 'XC', 'EUR', 'GBP', 0.85580000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-xc-eur-cny', 'XC', 'EUR', 'CNY', 7.81950000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-xc-usd-gbp', 'XC', 'USD', 'GBP', 0.78880000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-xc-usd-cny', 'XC', 'USD', 'CNY', 7.20980000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-xc-gbp-cny', 'XC', 'GBP', 'CNY', 9.12980000, '2025-01-01 00:00:00.000');

-- BOC (Bank of China)
INSERT INTO fx_mock_rate VALUES ('mr-boc-eur-usd', 'BOC', 'EUR', 'USD', 1.08520000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-boc-eur-gbp', 'BOC', 'EUR', 'GBP', 0.85610000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-boc-eur-cny', 'BOC', 'EUR', 'CNY', 7.82050000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-boc-usd-gbp', 'BOC', 'USD', 'GBP', 0.78910000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-boc-usd-cny', 'BOC', 'USD', 'CNY', 7.21050000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-boc-gbp-cny', 'BOC', 'GBP', 'CNY', 9.13050000, '2025-01-01 00:00:00.000');

-- CoinMarketCap (crypto)
INSERT INTO fx_mock_rate VALUES ('mr-cmc-btc-usd', 'COINMARKETCAP', 'BTC', 'USD', 67500.00000000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-cmc-eth-usd', 'COINMARKETCAP', 'ETH', 'USD', 3450.00000000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-cmc-btc-eur', 'COINMARKETCAP', 'BTC', 'EUR', 62211.06000000, '2025-01-01 00:00:00.000');
INSERT INTO fx_mock_rate VALUES ('mr-cmc-eth-eur', 'COINMARKETCAP', 'ETH', 'EUR', 3179.26000000, '2025-01-01 00:00:00.000');
