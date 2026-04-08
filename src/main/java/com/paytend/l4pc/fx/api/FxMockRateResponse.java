package com.paytend.l4pc.fx.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class FxMockRateResponse {

    private String provider;
    private String baseCurrency;
    private String quoteCurrency;
    private BigDecimal midRate;
    private OffsetDateTime updatedAt;

    public static FxMockRateResponse from(String provider, String baseCurrency,
                                          String quoteCurrency, BigDecimal midRate,
                                          OffsetDateTime updatedAt) {
        FxMockRateResponse r = new FxMockRateResponse();
        r.provider = provider;
        r.baseCurrency = baseCurrency;
        r.quoteCurrency = quoteCurrency;
        r.midRate = midRate;
        r.updatedAt = updatedAt;
        return r;
    }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getBaseCurrency() { return baseCurrency; }
    public void setBaseCurrency(String baseCurrency) { this.baseCurrency = baseCurrency; }

    public String getQuoteCurrency() { return quoteCurrency; }
    public void setQuoteCurrency(String quoteCurrency) { this.quoteCurrency = quoteCurrency; }

    public BigDecimal getMidRate() { return midRate; }
    public void setMidRate(BigDecimal midRate) { this.midRate = midRate; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
