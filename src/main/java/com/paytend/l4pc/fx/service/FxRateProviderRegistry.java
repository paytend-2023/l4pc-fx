package com.paytend.l4pc.fx.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Dispatches fetchRate calls to the correct FxRateProvider implementation by provider name.
 * Provider failures are swallowed and treated as NO_DATA — the aggregation engine
 * handles missing sources via health filtering.
 */
@Service
public class FxRateProviderRegistry {

    private static final Logger log = LoggerFactory.getLogger(FxRateProviderRegistry.class);

    private final Map<String, FxRateProvider> providers;

    public FxRateProviderRegistry(List<FxRateProvider> providerList) {
        this.providers = providerList.stream()
                .collect(Collectors.toMap(FxRateProvider::getProviderName, Function.identity()));
        log.info("FxRateProviderRegistry initialised with providers: {}", providers.keySet());
    }

    /** Returns the list of registered provider names (for health/metadata endpoints). */
    public List<String> getRegisteredProviders() {
        return List.copyOf(providers.keySet());
    }

    public Optional<FxRawRateQuote> fetchRate(String provider, String baseCurrency, String quoteCurrency) {
        FxRateProvider p = providers.get(provider);
        if (p == null) {
            log.warn("No FxRateProvider registered for provider '{}' — skipping", provider);
            return Optional.empty();
        }
        try {
            return p.fetchRate(baseCurrency, quoteCurrency);
        } catch (Exception e) {
            log.warn("Provider '{}' failed to fetch {}/{}: {}", provider, baseCurrency, quoteCurrency, e.getMessage());
            return Optional.empty();
        }
    }
}
