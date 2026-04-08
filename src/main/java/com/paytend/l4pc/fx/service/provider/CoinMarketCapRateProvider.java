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
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

/**
 * CoinMarketCap Pro API provider for crypto/fiat rates.
 *
 * Supports pairs where the base currency is a supported crypto (BTC, ETH, etc.)
 * and the quote currency is a fiat currency (USD, EUR, GBP, etc.).
 *
 * API: GET {baseUrl}/v1/cryptocurrency/quotes/latest?symbol={CRYPTO}&convert={FIAT}
 * Header: X-CMC_PRO_API_KEY: {apiKey}
 *
 * Requires CMC_API_KEY to be set. Disabled by default.
 */
@Service
@ConditionalOnProperty(prefix = "app.fx.providers.coinmarketcap", name = "enabled", havingValue = "true")
public class CoinMarketCapRateProvider implements FxRateProvider {

    private static final Logger log = LoggerFactory.getLogger(CoinMarketCapRateProvider.class);
    private static final String PROVIDER_NAME = "COINMARKETCAP";
    private static final Set<String> SUPPORTED_CRYPTO = Set.of("BTC", "ETH", "USDT", "BNB", "XRP", "SOL", "USDC");

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public CoinMarketCapRateProvider(FxProviderProperties properties, ObjectMapper objectMapper) {
        FxProviderProperties.ProviderConfig config = properties.getCoinmarketcap();
        this.restClient = RestClient.builder()
                .baseUrl(config.getBaseUrl())
                .defaultHeader("X-CMC_PRO_API_KEY", config.getApiKey() != null ? config.getApiKey() : "")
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
        if (!SUPPORTED_CRYPTO.contains(baseCurrency.toUpperCase())) {
            return Optional.empty(); // CMC only handles crypto base
        }

        try {
            String responseBody = restClient.get()
                    .uri("/v1/cryptocurrency/quotes/latest?symbol={symbol}&convert={convert}",
                            baseCurrency.toUpperCase(), quoteCurrency.toUpperCase())
                    .retrieve()
                    .body(String.class);

            return parseCmcResponse(responseBody, baseCurrency, quoteCurrency);
        } catch (Exception e) {
            log.warn("CoinMarketCap fetch failed for {}/{}: {}", baseCurrency, quoteCurrency, e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Parses CMC response.
     * Rate is at: data.{SYMBOL}.quote.{FIAT}.price
     * Timestamp at: data.{SYMBOL}.quote.{FIAT}.last_updated
     */
    private Optional<FxRawRateQuote> parseCmcResponse(String json, String baseCurrency, String quoteCurrency) {
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode priceNode = root
                    .path("data")
                    .path(baseCurrency.toUpperCase())
                    .path("quote")
                    .path(quoteCurrency.toUpperCase())
                    .path("price");

            if (priceNode.isMissingNode() || priceNode.isNull()) {
                return Optional.empty();
            }

            JsonNode tsNode = root
                    .path("data")
                    .path(baseCurrency.toUpperCase())
                    .path("quote")
                    .path(quoteCurrency.toUpperCase())
                    .path("last_updated");

            OffsetDateTime providerTs = tsNode.isMissingNode()
                    ? OffsetDateTime.now()
                    : OffsetDateTime.parse(tsNode.asText());

            return Optional.of(new FxRawRateQuote(
                    PROVIDER_NAME,
                    new BigDecimal(priceNode.asText()),
                    providerTs));
        } catch (Exception e) {
            log.warn("Failed to parse CoinMarketCap response: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
