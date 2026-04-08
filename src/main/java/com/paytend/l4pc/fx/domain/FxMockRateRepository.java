package com.paytend.l4pc.fx.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FxMockRateRepository extends JpaRepository<FxMockRateEntity, String> {

    Optional<FxMockRateEntity> findByProviderAndBaseCurrencyAndQuoteCurrency(
            String provider, String baseCurrency, String quoteCurrency);

    List<FxMockRateEntity> findByProvider(String provider);
}
