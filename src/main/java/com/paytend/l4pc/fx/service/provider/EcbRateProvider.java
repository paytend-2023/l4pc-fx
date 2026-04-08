package com.paytend.l4pc.fx.service.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paytend.l4pc.fx.config.FxProviderProperties;
import com.paytend.l4pc.fx.service.FxRateProvider;
import com.paytend.l4pc.fx.service.FxRawRateQuote;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

/**
 * ECB SDMX Data API provider.
 *
 * ECB rates are always expressed as units of foreign currency per 1 EUR.
 * Example: D.USD.EUR.SP00.A → 1 EUR = X USD.
 *
 * For EUR/X pairs: fetch directly.
 * For X/Y cross rates: fetch EUR/X and EUR/Y, compute X/Y = (EUR/Y) / (EUR/X).
 * For crypto pairs (BTC, ETH, etc.): returns empty — ECB has no crypto data.
 *
 * API URL: GET {baseUrl}/service/data/EXR/D.{QUOTE}.{BASE}.SP00.A?lastNObservations=1&format=jsondata
 */
@Service
@ConditionalOnProperty(prefix = "app.fx.providers.ecb", name = "enabled", havingValue = "true", matchIfMissing = true)
public class EcbRateProvider implements FxRateProvider {

    private static final Logger log = LoggerFactory.getLogger(EcbRateProvider.class);
    private static final String PROVIDER_NAME = "ECB";
    private static final Set<String> CRYPTO_CURRENCIES = Set.of("BTC", "ETH", "USDT", "BNB", "XRP");

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public EcbRateProvider(FxProviderProperties properties, ObjectMapper objectMapper) {
        String baseUrl = properties.getEcb().getBaseUrl();
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("Accept", "application/json")
                .build();
        this.objectMapper = objectMapper;
    }

    @Override
    public String getProviderName() {
        return PROVIDER_NAME;
    }

    @Override
    public Optional<FxRawRateQuote> fetchRate(String baseCurrency, String quoteCurrency) {
        if (isCrypto(baseCurrency) || isCrypto(quoteCurrency)) {
            return Optional.empty();
        }

        try {
            if ("EUR".equalsIgnoreCase(baseCurrency)) {
                // Direct: 1 EUR = X quoteCurrency
                return fetchEurBasedRate(quoteCurrency)
                        .map(rate -> new FxRawRateQuote(PROVIDER_NAME, rate, OffsetDateTime.now()));
            }
            if ("EUR".equalsIgnoreCase(quoteCurrency)) {
                // Inverse: fetchRate(EUR, base) → invert
                return fetchEurBasedRate(baseCurrency)
                        .map(eurPerBase -> BigDecimal.ONE.divide(eurPerBase, 8, RoundingMode.HALF_UP))
                        .map(rate -> new FxRawRateQuote(PROVIDER_NAME, rate, OffsetDateTime.now()));
            }
            // Cross rate: base/quote = (EUR/quote) / (EUR/base)
            Optional<BigDecimal> eurBase = fetchEurBasedRate(baseCurrency);
            Optional<BigDecimal> eurQuote = fetchEurBasedRate(quoteCurrency);
            if (eurBase.isPresent() && eurQuote.isPresent()) {
                BigDecimal crossRate = eurQuote.get().divide(eurBase.get(), 8, RoundingMode.HALF_UP);
                return Optional.of(new FxRawRateQuote(PROVIDER_NAME, crossRate, OffsetDateTime.now()));
            }
            return Optional.empty();
        } catch (Exception e) {
            log.warn("ECB fetch failed for {}/{}: {}", baseCurrency, quoteCurrency, e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Fetches 1 EUR = X foreignCurrency from ECB.
     * URL: /service/data/EXR/D.{FOREIGN}.EUR.SP00.A?lastNObservations=1&format=jsondata
     */
    private Optional<BigDecimal> fetchEurBasedRate(String foreignCurrency) {
        try {
            String path = "/service/data/EXR/D." + foreignCurrency.toUpperCase() + ".EUR.SP00.A"
                    + "?lastNObservations=1&format=jsondata";
            String responseBody = restClient.get()
                    .uri(path)
                    .retrieve()
                    .body(String.class);

            return parseEcbResponse(responseBody);
        } catch (Exception e) {
            log.debug("ECB rate not available for EUR/{}: {}", foreignCurrency, e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Parses ECB SDMX-JSON response.
     * Rate is at: dataSets[0].series["0:0:0:0:0"].observations["0"][0]
     */
    private Optional<BigDecimal> parseEcbResponse(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode obs = root
                    .path("dataSets").get(0)
                    .path("series").path("0:0:0:0:0")
                    .path("observations").path("0");
            if (obs.isArray() && obs.size() > 0 && !obs.get(0).isNull()) {
                return Optional.of(new BigDecimal(obs.get(0).asText()));
            }
            return Optional.empty();
        } catch (Exception e) {
            log.warn("Failed to parse ECB response: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private boolean isCrypto(String currency) {
        return CRYPTO_CURRENCIES.contains(currency.toUpperCase());
    }
}
