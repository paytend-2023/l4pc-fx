package com.paytend.l4pc.fx.service;

import java.util.Optional;

/**
 * Contract for a single FX rate data source.
 * Each implementation corresponds to one external provider (ECB, COINMARKETCAP, XC, BOC).
 */
public interface FxRateProvider {
    /** Provider name matching fx_policy_rate_source.provider (e.g. "ECB", "COINMARKETCAP"). */
    String getProviderName();
    /** Fetch mid rate for baseCurrency/quoteCurrency. Returns empty if unavailable. */
    Optional<FxRawRateQuote> fetchRate(String baseCurrency, String quoteCurrency);
}
