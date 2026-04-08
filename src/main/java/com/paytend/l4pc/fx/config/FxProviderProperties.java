package com.paytend.l4pc.fx.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for each FX rate provider.
 * Populated from application.yml under app.fx.providers.*
 */
@ConfigurationProperties(prefix = "app.fx.providers")
public class FxProviderProperties {

    private ProviderConfig ecb = new ProviderConfig("https://data-api.ecb.europa.eu", null, true);
    private ProviderConfig coinmarketcap = new ProviderConfig("https://pro-api.coinmarketcap.com", null, false);
    private ProviderConfig xc = new ProviderConfig(null, null, false);
    private ProviderConfig boc = new ProviderConfig(null, null, false);

    public ProviderConfig getEcb() { return ecb; }
    public void setEcb(ProviderConfig ecb) { this.ecb = ecb; }
    public ProviderConfig getCoinmarketcap() { return coinmarketcap; }
    public void setCoinmarketcap(ProviderConfig coinmarketcap) { this.coinmarketcap = coinmarketcap; }
    public ProviderConfig getXc() { return xc; }
    public void setXc(ProviderConfig xc) { this.xc = xc; }
    public ProviderConfig getBoc() { return boc; }
    public void setBoc(ProviderConfig boc) { this.boc = boc; }

    public static class ProviderConfig {
        private String baseUrl;
        private String apiKey;
        private boolean enabled;

        public ProviderConfig() {}

        public ProviderConfig(String baseUrl, String apiKey, boolean enabled) {
            this.baseUrl = baseUrl;
            this.apiKey = apiKey;
            this.enabled = enabled;
        }

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }
}
