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
 * Bank of China (BOC) FX rate provider.
 *
 * TODO: Implement real HTTP call once BOC API credentials and contract are available.
 *       Configure via: app.fx.providers.boc.base-url and app.fx.providers.boc.api-key
 *       Enable via: app.fx.providers.boc.enabled=true
 *
 * Expected to provide CNY-related pairs with high accuracy (BOC is the authoritative
 * source for CNY rates in Paytend's policies).
 */
@Service
@ConditionalOnProperty(prefix = "app.fx.providers.boc", name = "enabled", havingValue = "true")
public class BocRateProvider implements FxRateProvider {

    private static final Logger log = LoggerFactory.getLogger(BocRateProvider.class);
    private static final String PROVIDER_NAME = "BOC";

    public BocRateProvider(FxProviderProperties properties) {
        log.info("BocRateProvider enabled — baseUrl: {}", properties.getBoc().getBaseUrl());
        // TODO: initialise RestClient with properties.getBoc().getBaseUrl() and apiKey
    }

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public Optional<FxRawRateQuote> fetchRate(String baseCurrency, String quoteCurrency) {
        // TODO: implement real HTTP call to BOC API
        log.warn("BocRateProvider.fetchRate called but not yet implemented for {}/{}", baseCurrency, quoteCurrency);
        return Optional.empty();
    }
}
