package com.paytend.l4pc.fx.service;

import com.paytend.l4pc.fx.domain.ApiException;
import com.paytend.l4pc.fx.domain.FxPricingPolicyEntity;
import com.paytend.l4pc.fx.domain.FxPolicyRateSourceEntity;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * L6 Multi-Rate-Source Aggregation Engine.
 *
 * Pipeline (order is immutable):
 *   1. Health filter   — drop stale / invalid rates
 *   2. Outlier removal — drop sources deviating > outlierThresholdBps from initial median
 *   3. Min-source check
 *   4. Volatility calculation — (max−min)/median × 10000
 *   5. Market state    — NORMAL / STRESS / BLACK_SWAN
 *   6. Weighted Median — manipulation-resistant aggregation
 *
 * Supports WEIGHTED_MEDIAN aggregation method only (bank-grade recommendation).
 */
@Service
public class FxAggregationEngine {

    private static final int SCALE = 8;
    private static final BigDecimal BPS_FACTOR = BigDecimal.valueOf(10_000);

    // Fallback defaults — used when policy does not specify thresholds
    static final int FALLBACK_OUTLIER_THRESHOLD_BPS = 100;
    static final int FALLBACK_MIN_ACTIVE_SOURCES = 1;
    static final int FALLBACK_STRESS_VOLATILITY_THRESHOLD_BPS = 80;
    static final int FALLBACK_BLACK_SWAN_THRESHOLD_BPS = 200;

    private final FxRateProviderRegistry rateProviderService;
    private final FxMetrics metrics;

    public FxAggregationEngine(FxRateProviderRegistry rateProviderService, FxMetrics metrics) {
        this.rateProviderService = rateProviderService;
        this.metrics = metrics;
    }

    public FxAggregationResult aggregate(List<FxPolicyRateSourceEntity> rateSources,
                                         FxPricingPolicyEntity policy,
                                         String baseCurrency,
                                         String quoteCurrency) {
        // ── Step 1: Fetch raw rates from all providers ──────────────────────
        List<FxRawRateQuote> rawQuotes = new ArrayList<>();
        for (FxPolicyRateSourceEntity source : rateSources) {
            Optional<FxRawRateQuote> quote = rateProviderService.fetchRate(
                    source.getProvider(), baseCurrency, quoteCurrency);
            quote.ifPresent(rawQuotes::add);
        }

        // Build a weight map: provider → weight
        Map<String, BigDecimal> weightMap = rateSources.stream()
                .collect(Collectors.toMap(
                        FxPolicyRateSourceEntity::getProvider,
                        FxPolicyRateSourceEntity::getWeight,
                        (a, b) -> a));

        Map<String, Long> maxAgeMap = rateSources.stream()
                .collect(Collectors.toMap(
                        FxPolicyRateSourceEntity::getProvider,
                        FxPolicyRateSourceEntity::getMaxAgeMs,
                        (a, b) -> a));

        // ── Step 2: Health filter ────────────────────────────────────────────
        List<FxRateEvidenceRecord> evidences = new ArrayList<>();
        List<FxRawRateQuote> healthy = new ArrayList<>();

        for (FxRawRateQuote raw : rawQuotes) {
            String unhealthyReason = healthCheck(raw, maxAgeMap.getOrDefault(raw.getProvider(), 30_000L));
            if (unhealthyReason != null) {
                evidences.add(evidence(raw, weightMap, false, unhealthyReason, false, null));
                metrics.incrementProviderError(raw.getProvider(), unhealthyReason);
                if ("STALE_RATE".equals(unhealthyReason)) {
                    metrics.incrementStalenessHit(raw.getProvider());
                }
            } else {
                healthy.add(raw);
            }
        }

        // Also record providers that returned no data at all
        for (FxPolicyRateSourceEntity source : rateSources) {
            boolean fetched = rawQuotes.stream().anyMatch(q -> q.getProvider().equals(source.getProvider()));
            if (!fetched) {
                evidences.add(new FxRateEvidenceRecord(
                        source.getProvider(), null, null,
                        false, "NO_DATA", false, null, source.getWeight()));
                metrics.incrementProviderError(source.getProvider(), "NO_DATA");
            }
        }

        // ── Step 3: Outlier detection ────────────────────────────────────────
        List<BigDecimal> healthyMids = healthy.stream()
                .map(FxRawRateQuote::getMidRate)
                .sorted()
                .collect(Collectors.toList());

        if (healthyMids.isEmpty()) {
            throw new ApiException("FX_INSUFFICIENT_RATE_SOURCES",
                    "no healthy rate sources available for " + baseCurrency + "/" + quoteCurrency);
        }

        BigDecimal initialMedian = calcSimpleMedian(healthyMids);
        BigDecimal outlierThreshold = BigDecimal.valueOf(
                policy.getOutlierThresholdBps() != null ? policy.getOutlierThresholdBps() : FALLBACK_OUTLIER_THRESHOLD_BPS);

        List<FxRawRateQuote> filtered = new ArrayList<>();
        for (FxRawRateQuote raw : healthy) {
            BigDecimal deviationBps = raw.getMidRate()
                    .subtract(initialMedian).abs()
                    .divide(initialMedian, 10, RoundingMode.HALF_UP)
                    .multiply(BPS_FACTOR)
                    .setScale(4, RoundingMode.HALF_UP);

            boolean isOutlier = deviationBps.compareTo(outlierThreshold) > 0;
            evidences.add(evidence(raw, weightMap, true, null, isOutlier, deviationBps));
            if (!isOutlier) {
                filtered.add(raw);
            }
        }

        // ── Step 4: Min-source check ─────────────────────────────────────────
        int minActiveSources = policy.getMinActiveSources() != null
                ? policy.getMinActiveSources() : FALLBACK_MIN_ACTIVE_SOURCES;
        if (filtered.size() < minActiveSources) {
            if (filtered.isEmpty()) {
                throw new ApiException("FX_ALL_SOURCES_OUTLIER",
                        "all healthy sources were flagged as outliers for " + baseCurrency + "/" + quoteCurrency);
            }
            throw new ApiException("FX_INSUFFICIENT_RATE_SOURCES",
                    "only " + filtered.size() + " valid source(s) after outlier removal, minimum required: "
                            + minActiveSources);
        }

        // ── Step 5: Volatility calculation ───────────────────────────────────
        BigDecimal maxMid = filtered.stream().map(FxRawRateQuote::getMidRate)
                .max(Comparator.naturalOrder()).orElseThrow();
        BigDecimal minMid = filtered.stream().map(FxRawRateQuote::getMidRate)
                .min(Comparator.naturalOrder()).orElseThrow();
        BigDecimal weightedMid = calcWeightedMedian(filtered, weightMap);

        BigDecimal volatilityBps = maxMid.subtract(minMid)
                .divide(weightedMid, 10, RoundingMode.HALF_UP)
                .multiply(BPS_FACTOR)
                .setScale(4, RoundingMode.HALF_UP);

        // ── Step 6: Market state ─────────────────────────────────────────────
        BigDecimal blackSwanThreshold = BigDecimal.valueOf(
                policy.getBlackSwanThresholdBps() != null ? policy.getBlackSwanThresholdBps() : FALLBACK_BLACK_SWAN_THRESHOLD_BPS);
        BigDecimal stressThreshold = BigDecimal.valueOf(
                policy.getStressVolatilityThresholdBps() != null ? policy.getStressVolatilityThresholdBps() : FALLBACK_STRESS_VOLATILITY_THRESHOLD_BPS);

        FxMarketState marketState;
        if (volatilityBps.compareTo(blackSwanThreshold) >= 0) {
            marketState = FxMarketState.BLACK_SWAN;
        } else if (volatilityBps.compareTo(stressThreshold) >= 0) {
            marketState = FxMarketState.STRESS;
        } else {
            marketState = FxMarketState.NORMAL;
        }

        return new FxAggregationResult(weightedMid, volatilityBps, marketState, evidences);
    }

    // ── Weighted Median ───────────────────────────────────────────────────────
    // Sort by mid rate, accumulate weights, return value where cumulative weight ≥ 50%.
    // More manipulation-resistant than weighted mean — a single outlier source cannot
    // shift the result beyond the weight threshold.
    private BigDecimal calcWeightedMedian(List<FxRawRateQuote> quotes,
                                          Map<String, BigDecimal> weightMap) {
        List<FxRawRateQuote> sorted = quotes.stream()
                .sorted(Comparator.comparing(FxRawRateQuote::getMidRate))
                .collect(Collectors.toList());

        BigDecimal totalWeight = sorted.stream()
                .map(q -> weightMap.getOrDefault(q.getProvider(), BigDecimal.ONE))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal halfWeight = totalWeight.divide(BigDecimal.valueOf(2), 10, RoundingMode.HALF_UP);
        BigDecimal cumWeight = BigDecimal.ZERO;

        for (FxRawRateQuote q : sorted) {
            cumWeight = cumWeight.add(weightMap.getOrDefault(q.getProvider(), BigDecimal.ONE));
            if (cumWeight.compareTo(halfWeight) >= 0) {
                return q.getMidRate().setScale(SCALE, RoundingMode.HALF_UP);
            }
        }
        return sorted.get(sorted.size() - 1).getMidRate().setScale(SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal calcSimpleMedian(List<BigDecimal> sorted) {
        int n = sorted.size();
        if (n % 2 == 1) return sorted.get(n / 2);
        return sorted.get(n / 2 - 1).add(sorted.get(n / 2))
                .divide(BigDecimal.valueOf(2), SCALE, RoundingMode.HALF_UP);
    }

    /** Returns null if healthy, or a reason string if unhealthy. */
    private String healthCheck(FxRawRateQuote raw, long maxAgeMs) {
        if (raw.getMidRate() == null || raw.getMidRate().compareTo(BigDecimal.ZERO) <= 0) {
            return "INVALID_RATE";
        }
        if (raw.getProviderTs() == null) {
            return "MISSING_TIMESTAMP";
        }
        long ageMs = Duration.between(raw.getProviderTs(), OffsetDateTime.now()).toMillis();
        if (ageMs > maxAgeMs) {
            return "STALE_RATE";
        }
        return null;
    }

    private FxRateEvidenceRecord evidence(FxRawRateQuote raw,
                                          Map<String, BigDecimal> weightMap,
                                          boolean healthy,
                                          String unhealthyReason,
                                          boolean outlier,
                                          BigDecimal deviationBps) {
        return new FxRateEvidenceRecord(
                raw.getProvider(),
                raw.getMidRate(),
                raw.getProviderTs(),
                healthy,
                unhealthyReason,
                outlier,
                deviationBps,
                weightMap.get(raw.getProvider()));
    }
}
