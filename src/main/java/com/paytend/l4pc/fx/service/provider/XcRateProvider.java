package com.paytend.l4pc.fx.service.provider;

import com.paytend.l4pc.fx.config.FxProviderProperties;
import com.paytend.l4pc.fx.service.FxRateProvider;
import com.paytend.l4pc.fx.service.FxRawRateQuote;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * XC commercial FX data provider.
 *
 * TODO: Implement real HTTP call once XC API credentials and contract are available.
 *       Configure via: app.fx.providers.xc.base-url and app.fx.providers.xc.api-key
 *       Enable via: app.fx.providers.xc.enabled=true
 *
 * Expected to support: EUR/USD, EUR/GBP, EUR/CNY, USD/GBP, USD/CNY, GBP/CNY fiat pairs.
 */
@Service
@ConditionalOnProperty(prefix = "app.fx.providers.xc", name = "enabled", havingValue = "true")
public class XcRateProvider implements FxRateProvider {

    private static final Logger log = LoggerFactory.getLogger(XcRateProvider.class);
    private static final String PROVIDER_NAME = "XC";

    public XcRateProvider(FxProviderProperties properties) {
        log.info("XcRateProvider enabled — baseUrl: {}", properties.getXc().getBaseUrl());
        // TODO: initialise RestClient with properties.getXc().getBaseUrl() and apiKey
    }

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public Optional<FxRawRateQuote> fetchRate(String baseCurrency, String quoteCurrency) {
        // TODO: implement real HTTP call to XC API
        log.warn("XcRateProvider.fetchRate called but not yet implemented for {}/{}", baseCurrency, quoteCurrency);
        return Optional.empty();
    }
}
