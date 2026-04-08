package com.paytend.l4pc.fx.service;

import com.paytend.l4pc.fx.domain.FxMockRateRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Mock implementation of rate fetching.
 * Reads mid rates from fx_mock_rate table and stamps provider_ts = now(),
 * so all mock rates are always "fresh" regardless of the stored updated_at.
 * Replace this class with a real HTTP client per provider in production.
 */
@Service
public class FxMockRateProviderService {

    private final FxMockRateRepository repository;

    public FxMockRateProviderService(FxMockRateRepository repository) {
        this.repository = repository;
    }

    public Optional<FxRawRateQuote> fetchRate(String provider, String baseCurrency, String quoteCurrency) {
        return repository.findByProviderAndBaseCurrencyAndQuoteCurrency(provider, baseCurrency, quoteCurrency)
                .map(entity -> new FxRawRateQuote(
                        entity.getProvider(),
                        entity.getMidRate(),
                        OffsetDateTime.now()   // Mock: always fresh
                ));
    }
}
