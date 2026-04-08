package com.paytend.l4pc.fx.service;

import com.paytend.l4pc.fx.api.FxPolicyResolveResponse;
import com.paytend.l4pc.fx.domain.ApiException;
import com.paytend.l4pc.fx.domain.FxPolicyRateSourceEntity;
import com.paytend.l4pc.fx.domain.FxPricingPolicyEntity;
import com.paytend.l4pc.fx.domain.FxPricingTierEntity;
import com.paytend.l4pc.fx.domain.FxQuoteEntity;
import com.paytend.l4pc.fx.domain.FxQuoteRepository;
import com.paytend.l4pc.fx.domain.FxRateEvidenceEntity;
import com.paytend.l4pc.fx.domain.FxRateEvidenceRepository;
import com.paytend.l4pc.fx.service.event.FxEventPublisher;
import com.paytend.l4pc.fx.service.event.FxGuardrailBreachedEvent;
import com.paytend.l4pc.fx.service.event.FxQuoteCreatedEvent;
import com.paytend.l4pc.fx.service.event.FxQuoteValidatedEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Orchestrates the full FX quote resolve pipeline (v2 — aligned with spec):
 *
 *  1. Kill-Switch check (multi-scope: GLOBAL / PRODUCT_LINE / SCENARIO / PAIR)
 *  2. Resolve Policy (4-level fallback)
 *  3. Multi-source aggregation → aggregatedMid, volatilityBps, marketState
 *  4. Tier selection — by amount_in_base (converted via real mid, NOT hardcoded)
 *  5. Stress multiplier (if STRESS)
 *  6. BLACK_SWAN → auto-trigger Kill-Switch, reject quote
 *  7. BUY/SELL rate calculation (independent buy_markup_bps + sell_markup_bps + slippage_bps)
 *  8. Guardrail validation (BLOCK / DEGRADE_SOURCE / ALLOW_WITH_FLAG)
 *  9. Persist FxQuote + FxRateEvidence
 * 10. Return
 */
@Service
public class FxQuoteService {

    private static final int RATE_SCALE = 8;
    private static final BigDecimal BPS_DIVISOR = BigDecimal.valueOf(10_000);
    private static final int DEFAULT_QUOTE_TTL_MS = 10_000;
    private static final BigDecimal FALLBACK_STRESS_SPREAD_MULTIPLIER = new BigDecimal("1.5");

    private final FxPolicyService policyService;
    private final FxAggregationEngine aggregationEngine;
    private final FxKillSwitchService killSwitchService;
    private final FxRateProviderRegistry rateProviderService;
    private final FxQuoteRepository quoteRepository;
    private final FxRateEvidenceRepository evidenceRepository;
    private final FxEventPublisher eventPublisher;
    private final FxMetrics metrics;

    public FxQuoteService(FxPolicyService policyService,
                          FxAggregationEngine aggregationEngine,
                          FxKillSwitchService killSwitchService,
                          FxRateProviderRegistry rateProviderService,
                          FxQuoteRepository quoteRepository,
                          FxRateEvidenceRepository evidenceRepository,
                          FxEventPublisher eventPublisher,
                          FxMetrics metrics) {
        this.policyService = policyService;
        this.aggregationEngine = aggregationEngine;
        this.killSwitchService = killSwitchService;
        this.rateProviderService = rateProviderService;
        this.quoteRepository = quoteRepository;
        this.evidenceRepository = evidenceRepository;
        this.eventPublisher = eventPublisher;
        this.metrics = metrics;
    }

    /**
     * Main quote entry point.
     * Phase 1 (no transaction): resolve policy, fetch remote rates, aggregate, calculate.
     * Phase 2 (short transaction): persist quote + evidence + events.
     */
    public FxQuoteEntity quote(String productLine, String scenario,
                               String baseCurrency, String quoteCurrency,
                               BigDecimal amount, String amountCurrency,
                               String side, String entityId,
                               String traceId, String requestId,
                               Integer quoteTtlMs) {

        OffsetDateTime requestedAt = OffsetDateTime.now();
        int ttlMs = quoteTtlMs != null && quoteTtlMs > 0 ? quoteTtlMs : DEFAULT_QUOTE_TTL_MS;
        String pair = baseCurrency + "/" + quoteCurrency;
        var timerSample = metrics.startQuoteTimer();

        // ── Phase 1: External I/O + calculation (no transaction) ──────────────
        ResolvedQuoteContext ctx = resolveQuoteContext(
                productLine, scenario, baseCurrency, quoteCurrency, amount, amountCurrency);
        FxPricingPolicyEntity policy = ctx.policy();
        FxAggregationResult aggResult = ctx.aggregationResult();
        FxPricingTierEntity tier = ctx.tier();
        FxMarketState marketState = aggResult.getMarketState();
        BigDecimal aggregatedMid = ctx.aggregatedMid();

        if (marketState == FxMarketState.BLACK_SWAN) {
            killSwitchService.activateByBlackSwan(productLine, aggResult.getVolatilityBps());
            throw new ApiException("FX_KILL_SWITCH_ON",
                    "extreme market volatility detected (" + aggResult.getVolatilityBps()
                            + " bps); kill-switch auto-activated for " + productLine);
        }

        int[] effectiveBps = applyStressMultiplier(tier, policy, marketState);
        RateCalculation rates = calcRates(aggregatedMid, effectiveBps[0], effectiveBps[1], side, tier, policy);

        // Guardrail validation (may trigger external fetch)
        GuardrailOutcome guardrail = validateGuardrail(policy, aggResult, baseCurrency, quoteCurrency, ctx.rateSources());
        if (guardrail.degradedMid() != null) {
            aggregatedMid = guardrail.degradedMid();
            rates = calcRates(aggregatedMid, effectiveBps[0], effectiveBps[1], side, tier, policy);
        }

        OffsetDateTime providerTs = aggResult.getEvidences().stream()
                .filter(e -> e.isHealthy() && !e.isOutlier() && e.getProviderTs() != null)
                .map(FxRateEvidenceRecord::getProviderTs)
                .findFirst().orElse(requestedAt);

        String inputsHash = computeInputsHash(productLine, scenario, baseCurrency, quoteCurrency,
                amount, amountCurrency, side);

        // ── Phase 2: Short transaction — persist + events ─────────────────────
        var snapshot = new QuoteSnapshot(
                productLine, scenario, baseCurrency, quoteCurrency, amount, amountCurrency,
                side, entityId, traceId, requestId, aggregatedMid, rates,
                tier, policy, marketState, aggResult, guardrail, providerTs, inputsHash,
                requestedAt, ttlMs);
        FxQuoteEntity saved = persistQuote(snapshot);

        // ── Metrics (outside transaction) ─────────────────────────────────────
        metrics.recordQuoteLatency(timerSample, productLine, scenario, pair, "success");
        metrics.incrementQuoteCount(productLine, scenario, pair, "success");
        metrics.incrementTierHit(tier.getId(), productLine);
        if (!guardrail.passed() && guardrail.deviationBps() != null) {
            metrics.incrementGuardrailBreach(pair, policy.getGuardrailAction());
        }

        return saved;
    }

    @Transactional
    FxQuoteEntity persistQuote(QuoteSnapshot s) {
        FxQuoteEntity q = new FxQuoteEntity();
        q.setId(UUID.randomUUID().toString());
        q.setProductLine(s.productLine());
        q.setScenario(s.scenario());
        q.setBaseCurrency(s.baseCurrency());
        q.setQuoteCurrency(s.quoteCurrency());
        q.setAmount(s.amount());
        q.setAmountCurrency(s.amountCurrency());
        q.setSide(s.side());
        q.setMidRate(s.aggregatedMid());
        q.setBuyRate(s.rates().buyRate());
        q.setSellRate(s.rates().sellRate());
        q.setAppliedRate(s.rates().appliedRate());
        q.setBuyMarkupBps(s.tier().getBuyMarkupBps());
        q.setSellMarkupBps(s.tier().getSellMarkupBps());
        q.setSlippageBps(s.tier().getSlippageBps());
        q.setMarketState(s.marketState().name());
        q.setVolatilityBps(s.aggResult().getVolatilityBps());
        q.setPolicyId(s.policy().getId());
        q.setPolicyVersion(s.policy().getVersion());
        q.setTierId(s.tier().getId());
        q.setEntityId(s.entityId());
        q.setTraceId(s.traceId());
        q.setRequestId(s.requestId());
        q.setInputsHash(s.inputsHash());
        q.setProviderTimestamp(s.providerTs());
        q.setGuardrailPassed(s.guardrail().passed());
        q.setGuardrailDeviationBps(s.guardrail().deviationBps() != null
                ? s.guardrail().deviationBps().intValue() : null);
        q.setGuardrailAction(s.policy().getGuardrailAction());
        q.setGuardrailMaxDeviationBps(s.policy().getGuardrailMaxDeviationBps());
        q.setRawPointer(buildRawPointer(s.aggResult()));
        q.setTtlExpiresAt(s.requestedAt().plusNanos((long) s.ttlMs() * 1_000_000));
        q.setCreatedAt(s.requestedAt());
        FxQuoteEntity saved = quoteRepository.save(q);

        // Batch persist evidence
        List<FxRateEvidenceEntity> evidenceEntities = s.aggResult().getEvidences().stream().map(ev -> {
            FxRateEvidenceEntity e = new FxRateEvidenceEntity();
            e.setId(UUID.randomUUID().toString());
            e.setQuoteId(saved.getId());
            e.setProvider(ev.getProvider());
            e.setMidRate(ev.getMidRate());
            e.setProviderTs(ev.getProviderTs());
            e.setHealthy(ev.isHealthy());
            e.setUnhealthyReason(ev.getUnhealthyReason());
            e.setOutlier(ev.isOutlier());
            e.setDeviationBps(ev.getDeviationBps());
            e.setWeight(ev.getWeight());
            e.setCreatedAt(s.requestedAt());
            return e;
        }).toList();
        evidenceRepository.saveAll(evidenceEntities);

        eventPublisher.publish(new FxQuoteCreatedEvent(saved));
        if (!s.guardrail().passed() && s.guardrail().deviationBps() != null) {
            eventPublisher.publish(new FxGuardrailBreachedEvent(
                    s.baseCurrency(), s.quoteCurrency(),
                    "aggregated", s.policy().getGuardrailReferenceProvider(),
                    s.guardrail().deviationBps(),
                    s.policy().getGuardrailMaxDeviationBps(),
                    s.policy().getGuardrailAction(),
                    saved.getTraceId()));
        }

        return saved;
    }

    public FxPolicyResolveResponse resolvePolicy(String productLine, String scenario,
                                                 String baseCurrency, String quoteCurrency,
                                                 BigDecimal amount, String amountCurrency,
                                                 String side) {
        ResolvedQuoteContext ctx = resolveQuoteContext(
                productLine, scenario, baseCurrency, quoteCurrency, amount, amountCurrency);
        FxPricingPolicyEntity policy = ctx.policy();
        FxPricingTierEntity tier = ctx.tier();

        FxPolicyResolveResponse response = new FxPolicyResolveResponse();
        response.setResolved(true);
        response.setResolutionId(UUID.randomUUID().toString());
        response.setResolvedAt(OffsetDateTime.now());
        response.setInputsHash(computeInputsHash(productLine, scenario, baseCurrency, quoteCurrency,
                amount, amountCurrency, side != null ? side : "MID"));

        int scale = tier.getRoundingScale() != null ? tier.getRoundingScale()
                : policy.getDefaultRoundingScale() != null ? policy.getDefaultRoundingScale() : RATE_SCALE;
        String mode = tier.getRoundingMode() != null ? tier.getRoundingMode()
                : policy.getDefaultRoundingMode() != null ? policy.getDefaultRoundingMode() : RoundingMode.HALF_UP.name();

        FxPolicyResolveResponse.Applied applied = new FxPolicyResolveResponse.Applied();
        applied.setBuyMarkupBps(tier.getBuyMarkupBps());
        applied.setSellMarkupBps(tier.getSellMarkupBps());
        applied.setSlippageBps(tier.getSlippageBps());
        applied.setRounding(FxPolicyResolveResponse.Rounding.of(scale, mode));

        FxPolicyResolveResponse.Guardrails guardrails = new FxPolicyResolveResponse.Guardrails();
        guardrails.setKillSwitch(false);
        guardrails.setMaxDeviationBpsVsReference(policy.getGuardrailMaxDeviationBps());

        FxPolicyResolveResponse.Match match = new FxPolicyResolveResponse.Match();
        match.setPolicyId(policy.getId());
        match.setVersion(policy.getVersion());
        match.setProductLine(policy.getProductLine());
        match.setScenario(policy.getScenario());
        match.setPair(FxPolicyResolveResponse.Pair.of(baseCurrency, quoteCurrency));
        match.setTierId(tier.getId());
        match.setMatchStrategy(ctx.matchStrategy());
        match.setAmountInBase(ctx.amountInBase());
        match.setApplied(applied);
        match.setGuardrails(guardrails);

        response.setMatch(match);
        return response;
    }

    /** Legacy overload for backward compatibility */
    public FxQuoteEntity quote(String productLine, String scenario,
                               String baseCurrency, String quoteCurrency,
                               BigDecimal amount, String amountCurrency,
                               String side, String entityId) {
        return quote(productLine, scenario, baseCurrency, quoteCurrency,
                amount, amountCurrency, side, entityId, null, null, null);
    }

    public FxQuoteEntity getById(String id) {
        return quoteRepository.findById(id)
                .orElseThrow(() -> new ApiException("FX_QUOTE_NOT_FOUND",
                        "fx quote not found: " + id));
    }

    /**
     * Full quote validation (Finding #6).
     * Checks: existence, TTL, policy not retired, amount consistency.
     */
    public ValidateResult validate(String quoteId, BigDecimal expectedAmount,
                                   String expectedAmountCurrency, String traceId) {
        ValidateResult result = doValidate(quoteId, expectedAmount, expectedAmountCurrency);
        // Emit FxQuoteValidated event
        eventPublisher.publish(new FxQuoteValidatedEvent(
                quoteId, result.isValid(), result.getReasonCode(),
                expectedAmount, expectedAmountCurrency, traceId));
        return result;
    }

    /** Overload without traceId — backward compatible */
    public ValidateResult validate(String quoteId, BigDecimal expectedAmount, String expectedAmountCurrency) {
        return validate(quoteId, expectedAmount, expectedAmountCurrency, null);
    }

    private ValidateResult doValidate(String quoteId, BigDecimal expectedAmount, String expectedAmountCurrency) {
        // 1. Existence
        Optional<FxQuoteEntity> opt = quoteRepository.findById(quoteId);
        if (opt.isEmpty()) {
            return new ValidateResult(false, "FX_QUOTE_NOT_FOUND", null);
        }
        FxQuoteEntity q = opt.get();

        // 2. TTL
        if (q.getTtlExpiresAt().isBefore(OffsetDateTime.now())) {
            return new ValidateResult(false, "FX_QUOTE_EXPIRED", null);
        }

        // 3. Policy not retired
        if (q.getPolicyId() != null) {
            try {
                FxPricingPolicyEntity policy = policyService.getById(q.getPolicyId());
                if ("RETIRED".equals(policy.getStatus())) {
                    return new ValidateResult(false, "FX_QUOTE_REVOKED", null);
                }
            } catch (ApiException e) {
                return new ValidateResult(false, "FX_QUOTE_REVOKED", null);
            }
        }

        // 4. Amount consistency
        if (expectedAmount != null && expectedAmountCurrency != null) {
            if (expectedAmount.compareTo(q.getAmount()) != 0
                    || !expectedAmountCurrency.equalsIgnoreCase(q.getAmountCurrency())) {
                return new ValidateResult(false, "FX_QUOTE_AMOUNT_MISMATCH", null);
            }
        }

        return new ValidateResult(true, null, null);
    }

    /** Legacy overload — TTL only */
    public boolean validate(String quoteId) {
        return quoteRepository.findById(quoteId)
                .map(q -> q.getTtlExpiresAt().isAfter(OffsetDateTime.now()))
                .orElse(false);
    }

    public Page<FxQuoteEntity> listQuotes(String productLine, Pageable pageable) {
        if (productLine != null && !productLine.isBlank()) {
            return quoteRepository.findByProductLineOrderByCreatedAtDesc(productLine, pageable);
        }
        return quoteRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private ResolvedQuoteContext resolveQuoteContext(String productLine, String scenario,
                                                     String baseCurrency, String quoteCurrency,
                                                     BigDecimal amount, String amountCurrency) {
        if (killSwitchService.isActive(productLine, scenario, baseCurrency, quoteCurrency)) {
            throw new ApiException("FX_KILL_SWITCH_ON",
                    "FX quoting is disabled for " + productLine + "/" + scenario + " " + baseCurrency + "/" + quoteCurrency);
        }

        FxPolicyService.ResolvedPolicyMatch policyMatch = policyService.resolvePolicyMatch(
                productLine, scenario, baseCurrency, quoteCurrency);
        FxPricingPolicyEntity policy = policyMatch.policy();
        List<FxPolicyRateSourceEntity> rateSources = policyService.getSourcesByPolicyId(policy.getId());
        List<FxPricingTierEntity> tiers = policyService.getTiersByPolicyId(policy.getId());
        FxAggregationResult aggResult = aggregationEngine.aggregate(rateSources, policy, baseCurrency, quoteCurrency);
        BigDecimal aggregatedMid = aggResult.getAggregatedMid();
        BigDecimal amountInBase = amountCurrency.equalsIgnoreCase(baseCurrency)
                ? amount
                : amount.divide(aggregatedMid, RATE_SCALE, RoundingMode.HALF_UP);
        FxPricingTierEntity tier = resolveTier(tiers, amountInBase, policy.getId());
        return new ResolvedQuoteContext(policy, aggResult, aggregatedMid, amountInBase, tier, rateSources, policyMatch.matchStrategy());
    }

    private FxPricingTierEntity resolveTier(List<FxPricingTierEntity> tiers, BigDecimal amountInBase, String policyId) {
        return tiers.stream()
                .filter(FxPricingTierEntity::isEnabled)
                .filter(t -> amountInBase.compareTo(t.getMinAmount()) >= 0
                        && (t.getMaxAmount() == null || amountInBase.compareTo(t.getMaxAmount()) < 0))
                .findFirst()
                .orElseThrow(() -> new ApiException("FX_TIER_NOT_COVERED",
                        "amount " + amountInBase + " not covered by any tier in policy " + policyId));
    }

    /**
     * Guardrail validation with BLOCK / DEGRADE_SOURCE / ALLOW_WITH_FLAG (Finding #9).
     */
    private GuardrailOutcome validateGuardrail(FxPricingPolicyEntity policy,
                                               FxAggregationResult aggResult,
                                               String baseCurrency, String quoteCurrency,
                                               List<FxPolicyRateSourceEntity> rateSources) {
        String refProvider = policy.getGuardrailReferenceProvider();
        Optional<FxRawRateQuote> refOpt = rateProviderService.fetchRate(refProvider, baseCurrency, quoteCurrency);

        if (refOpt.isEmpty()) {
            // No reference available — pass with flag
            return new GuardrailOutcome(true, null, null);
        }

        BigDecimal refMid = refOpt.get().getMidRate();
        BigDecimal aggregatedMid = aggResult.getAggregatedMid();
        BigDecimal deviationBps = aggregatedMid.subtract(refMid).abs()
                .divide(refMid, 10, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(10_000))
                .setScale(2, RoundingMode.HALF_UP);

        if (deviationBps.compareTo(BigDecimal.valueOf(policy.getGuardrailMaxDeviationBps())) <= 0) {
            return new GuardrailOutcome(true, deviationBps, null);
        }

        // Threshold breached — action depends on guardrailAction
        String action = policy.getGuardrailAction();
        switch (action) {
            case "BLOCK":
                throw new ApiException("FX_GUARDRAIL_BLOCKED",
                        "aggregated mid deviates " + deviationBps + " bps from reference provider "
                                + refProvider + "; max allowed: " + policy.getGuardrailMaxDeviationBps());

            case "DEGRADE_SOURCE":
                // Remove the reference provider from sources and re-aggregate
                List<FxPolicyRateSourceEntity> degraded = new ArrayList<>(rateSources);
                degraded.removeIf(s -> s.getProvider().equalsIgnoreCase(refProvider));
                if (degraded.isEmpty()) {
                    throw new ApiException("FX_RATE_SOURCE_UNAVAILABLE",
                            "DEGRADE_SOURCE failed — no remaining sources after removing " + refProvider);
                }
                try {
                    FxAggregationResult retryResult = aggregationEngine.aggregate(
                            degraded, policy, baseCurrency, quoteCurrency);
                    return new GuardrailOutcome(true, deviationBps, retryResult.getAggregatedMid());
                } catch (ApiException e) {
                    throw new ApiException("FX_RATE_SOURCE_UNAVAILABLE",
                            "DEGRADE_SOURCE re-aggregation failed: " + e.getMessage());
                }

            case "ALLOW_WITH_FLAG":
            default:
                // Pass with warning
                return new GuardrailOutcome(false, deviationBps, null);
        }
    }

    /**
     * Apply stress multiplier to markup BPS when market is in STRESS state.
     * Returns {buyTotalBps, sellTotalBps} with slippage already included.
     */
    private int[] applyStressMultiplier(FxPricingTierEntity tier,
                                        FxPricingPolicyEntity policy,
                                        FxMarketState marketState) {
        int buyBps = tier.getBuyMarkupBps() + tier.getSlippageBps();
        int sellBps = tier.getSellMarkupBps() + tier.getSlippageBps();
        if (marketState == FxMarketState.STRESS) {
            BigDecimal multiplier = policy.getStressSpreadMultiplier() != null
                    ? policy.getStressSpreadMultiplier()
                    : FALLBACK_STRESS_SPREAD_MULTIPLIER;
            buyBps = multiplier.multiply(BigDecimal.valueOf(buyBps))
                    .setScale(0, RoundingMode.CEILING).intValue();
            sellBps = multiplier.multiply(BigDecimal.valueOf(sellBps))
                    .setScale(0, RoundingMode.CEILING).intValue();
        }
        return new int[]{buyBps, sellBps};
    }

    /**
     * Calculate BUY and SELL rates from mid + effective BPS.
     * BUY  = mid × (1 + buyBps/10000)    — cost to client buying base currency
     * SELL = mid × (1 - sellBps/10000)    — rate client gets selling base currency
     * Applied rate is chosen by side.
     */
    private RateCalculation calcRates(BigDecimal mid, int buyBps, int sellBps,
                                      String side, FxPricingTierEntity tier,
                                      FxPricingPolicyEntity policy) {
        int scale = tier.getRoundingScale() != null ? tier.getRoundingScale()
                : policy.getDefaultRoundingScale() != null ? policy.getDefaultRoundingScale()
                : RATE_SCALE;
        RoundingMode rm = resolveRoundingMode(
                tier.getRoundingMode() != null ? tier.getRoundingMode()
                        : policy.getDefaultRoundingMode());

        BigDecimal buyRate = mid.multiply(BigDecimal.ONE.add(
                BigDecimal.valueOf(buyBps).divide(BPS_DIVISOR, 10, RoundingMode.HALF_UP)))
                .setScale(scale, rm);
        BigDecimal sellRate = mid.multiply(BigDecimal.ONE.subtract(
                BigDecimal.valueOf(sellBps).divide(BPS_DIVISOR, 10, RoundingMode.HALF_UP)))
                .setScale(scale, rm);
        BigDecimal appliedRate = "BUY".equalsIgnoreCase(side) ? buyRate : sellRate;

        return new RateCalculation(buyRate, sellRate, appliedRate);
    }

    private RoundingMode resolveRoundingMode(String mode) {
        if (mode == null) return RoundingMode.HALF_UP;
        return switch (mode.toUpperCase()) {
            case "HALF_EVEN" -> RoundingMode.HALF_EVEN;
            case "DOWN" -> RoundingMode.DOWN;
            case "UP" -> RoundingMode.UP;
            default -> RoundingMode.HALF_UP;
        };
    }

    private String computeInputsHash(String productLine, String scenario,
                                     String baseCurrency, String quoteCurrency,
                                     BigDecimal amount, String amountCurrency, String side) {
        try {
            String input = String.join("|", productLine, scenario, baseCurrency, quoteCurrency,
                    amount.toPlainString(), amountCurrency, side);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            return null;
        }
    }

    private String buildRawPointer(FxAggregationResult aggResult) {
        return aggResult.getEvidences().stream()
                .filter(e -> e.isHealthy() && !e.isOutlier())
                .map(e -> e.getProvider() + ":" + e.getMidRate()
                        + (e.getProviderTs() != null ? "@" + e.getProviderTs() : ""))
                .collect(java.util.stream.Collectors.joining(";"));
    }

    // ── Inner types ───────────────────────────────────────────────────────────

    record GuardrailOutcome(boolean passed, BigDecimal deviationBps, BigDecimal degradedMid) {}

    public record ValidateResult(boolean valid, String reasonCode, FxQuoteEntity currentQuote) {
        public boolean isValid() { return valid; }
        public String getReasonCode() { return reasonCode; }
    }

    /** Computed rates for a single quote — eliminates duplication in rate recalculation. */
    record RateCalculation(BigDecimal buyRate, BigDecimal sellRate, BigDecimal appliedRate) {}

    /** All data needed to persist a quote — replaces a 23-parameter method. */
    record QuoteSnapshot(
            String productLine, String scenario, String baseCurrency, String quoteCurrency,
            BigDecimal amount, String amountCurrency, String side,
            String entityId, String traceId, String requestId,
            BigDecimal aggregatedMid, RateCalculation rates,
            FxPricingTierEntity tier, FxPricingPolicyEntity policy,
            FxMarketState marketState, FxAggregationResult aggResult,
            GuardrailOutcome guardrail, OffsetDateTime providerTs,
            String inputsHash, OffsetDateTime requestedAt, int ttlMs) {}

    private record ResolvedQuoteContext(
            FxPricingPolicyEntity policy,
            FxAggregationResult aggregationResult,
            BigDecimal aggregatedMid,
            BigDecimal amountInBase,
            FxPricingTierEntity tier,
            List<FxPolicyRateSourceEntity> rateSources,
            String matchStrategy) {
    }
}
