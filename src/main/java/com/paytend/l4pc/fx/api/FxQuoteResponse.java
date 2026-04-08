package com.paytend.l4pc.fx.api;

import com.paytend.l4pc.fx.domain.FxQuoteEntity;
import com.paytend.l4pc.fx.domain.FxRateEvidenceEntity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * FXQuoteResponseForDomain.v2 — aligned with spec contract.
 */
public class FxQuoteResponse {

    private String quoteId;
    private OffsetDateTime requestedAt;
    private OffsetDateTime expiryAt;

    private String base;
    private String quote;
    private String side;

    private BigDecimal amount;
    private String amountCurrency;

    private BigDecimal midRate;
    private OffsetDateTime providerTimestamp;

    private BigDecimal buyRate;
    private BigDecimal sellRate;
    private BigDecimal appliedRate;

    private PolicyRef policy;
    private GuardrailResult guardrail;
    private TraceRef trace;

    private MidSource midSource;
    private Calculation calculation;
    private String inputsHash;

    private List<String> reasonCodes;
    private List<EvidenceItem> rateEvidence;

    // ── Factory ───────────────────────────────────────────────────────────────

    public static FxQuoteResponse from(FxQuoteEntity q, List<FxRateEvidenceEntity> evidences) {
        FxQuoteResponse r = new FxQuoteResponse();
        r.quoteId = q.getId();
        r.requestedAt = q.getCreatedAt();
        r.expiryAt = q.getTtlExpiresAt();

        r.base = q.getBaseCurrency();
        r.quote = q.getQuoteCurrency();
        r.side = q.getSide();

        r.amount = q.getAmount();
        r.amountCurrency = q.getAmountCurrency();

        r.midRate = q.getMidRate();
        r.providerTimestamp = q.getProviderTimestamp();

        r.buyRate = q.getBuyRate();
        r.sellRate = q.getSellRate();
        r.appliedRate = q.getAppliedRate() != null ? q.getAppliedRate()
                : ("BUY".equalsIgnoreCase(q.getSide()) ? q.getBuyRate() : q.getSellRate());

        // Structured policy ref
        PolicyRef p = new PolicyRef();
        p.policyId = q.getPolicyId();
        p.version = q.getPolicyVersion() != null ? q.getPolicyVersion() : 0;
        p.tierId = q.getTierId();
        p.buyMarkupBps = q.getBuyMarkupBps();
        p.sellMarkupBps = q.getSellMarkupBps();
        p.slippageBps = q.getSlippageBps();
        r.policy = p;

        // Structured guardrail
        GuardrailResult g = new GuardrailResult();
        g.passed = q.getGuardrailPassed() != null ? q.getGuardrailPassed() : true;
        g.deviationBpsVsReference = q.getGuardrailDeviationBps();
        g.maxAllowedBps = q.getGuardrailMaxDeviationBps();
        g.action = q.getGuardrailAction();
        r.guardrail = g;

        // Trace
        TraceRef t = new TraceRef();
        t.traceId = q.getTraceId();
        t.entityId = q.getEntityId();
        r.trace = t;

        // Mid source (from evidence)
        MidSource ms = new MidSource();
        ms.type = "AGGREGATED";
        ms.provider = evidences.stream()
                .filter(e -> e.isHealthy() && !e.isOutlier())
                .map(FxRateEvidenceEntity::getProvider)
                .findFirst().orElse(null);
        r.midSource = ms;

        // Calculation breakdown
        Calculation calc = new Calculation();
        calc.buyMarkupBps = q.getBuyMarkupBps();
        calc.sellMarkupBps = q.getSellMarkupBps();
        calc.slippageBps = q.getSlippageBps();
        calc.marketState = q.getMarketState();
        r.calculation = calc;

        // Inputs hash
        r.inputsHash = q.getInputsHash();

        // Reason codes (empty if all OK)
        r.reasonCodes = List.of();
        if (g.passed != null && !g.passed) {
            r.reasonCodes = List.of("FX_REFERENCE_MISMATCH");
        }

        r.rateEvidence = evidences.stream().map(EvidenceItem::from).collect(Collectors.toList());
        return r;
    }

    // ── Nested types ──────────────────────────────────────────────────────────

    public static class PolicyRef {
        public String policyId;
        public int version;
        public String tierId;
        public int buyMarkupBps;
        public int sellMarkupBps;
        public int slippageBps;
    }

    public static class GuardrailResult {
        public Boolean passed;
        public Integer deviationBpsVsReference;
        public Integer maxAllowedBps;
        public String action;
    }

    public static class MidSource {
        public String type;
        public String provider;
        public String reference;
    }

    public static class Calculation {
        public int buyMarkupBps;
        public int sellMarkupBps;
        public int slippageBps;
        public String marketState;
    }

    public static class TraceRef {
        public String traceId;
        public String entityId;
    }

    public static class EvidenceItem {
        public String provider;
        public BigDecimal midRate;
        public boolean healthy;
        public String unhealthyReason;
        public boolean outlier;
        public BigDecimal deviationBps;
        public BigDecimal weight;

        static EvidenceItem from(FxRateEvidenceEntity e) {
            EvidenceItem i = new EvidenceItem();
            i.provider = e.getProvider();
            i.midRate = e.getMidRate();
            i.healthy = e.isHealthy();
            i.unhealthyReason = e.getUnhealthyReason();
            i.outlier = e.isOutlier();
            i.deviationBps = e.getDeviationBps();
            i.weight = e.getWeight();
            return i;
        }
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public String getQuoteId() { return quoteId; }
    public OffsetDateTime getRequestedAt() { return requestedAt; }
    public OffsetDateTime getExpiryAt() { return expiryAt; }
    public String getBase() { return base; }
    public String getQuote() { return quote; }
    public String getSide() { return side; }
    public BigDecimal getAmount() { return amount; }
    public String getAmountCurrency() { return amountCurrency; }
    public BigDecimal getMidRate() { return midRate; }
    public OffsetDateTime getProviderTimestamp() { return providerTimestamp; }
    public BigDecimal getBuyRate() { return buyRate; }
    public BigDecimal getSellRate() { return sellRate; }
    public BigDecimal getAppliedRate() { return appliedRate; }
    public PolicyRef getPolicy() { return policy; }
    public GuardrailResult getGuardrail() { return guardrail; }
    public TraceRef getTrace() { return trace; }
    public MidSource getMidSource() { return midSource; }
    public Calculation getCalculation() { return calculation; }
    public String getInputsHash() { return inputsHash; }
    public List<String> getReasonCodes() { return reasonCodes; }
    public List<EvidenceItem> getRateEvidence() { return rateEvidence; }
}
