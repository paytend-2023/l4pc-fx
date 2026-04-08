package com.paytend.l4pc.fx.service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Raw rate returned by a single rate provider before any aggregation. */
public class FxRawRateQuote {

    private final String provider;
    private final BigDecimal midRate;
    private final OffsetDateTime providerTs;

    public FxRawRateQuote(String provider, BigDecimal midRate, OffsetDateTime providerTs) {
        this.provider = provider;
        this.midRate = midRate;
        this.providerTs = providerTs;
    }

    public String getProvider() { return provider; }
    public BigDecimal getMidRate() { return midRate; }
    public OffsetDateTime getProviderTs() { return providerTs; }
}
