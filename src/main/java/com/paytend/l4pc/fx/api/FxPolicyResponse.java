package com.paytend.l4pc.fx.api;

import com.paytend.l4pc.fx.domain.FxPolicyRateSourceEntity;
import com.paytend.l4pc.fx.domain.FxPricingPolicyEntity;
import com.paytend.l4pc.fx.domain.FxPricingTierEntity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class FxPolicyResponse {

    private String id;
    private String productLine;
    private String name;
    private String scenario;
    private String pairScope;
    private String status;
    private int version;
    private String tieringBasis;
    private String guardrailReferenceProvider;
    private int guardrailMaxDeviationBps;
    private String guardrailAction;
    // Governance
    private String createdBy;
    private OffsetDateTime createdAt;
    private String submittedBy;
    private OffsetDateTime submittedAt;
    private String approvedBy;
    private OffsetDateTime approvedAt;
    private OffsetDateTime effectiveAt;
    private OffsetDateTime expiresAt;
    private String changeReason;
    private String changeRequestId;
    // Rounding
    private Integer defaultRoundingScale;
    private String defaultRoundingMode;
    // Children
    private List<RateSourceItem> rateSources;
    private List<TierItem> tiers;

    public static FxPolicyResponse from(FxPricingPolicyEntity policy,
                                        List<FxPolicyRateSourceEntity> sources,
                                        List<FxPricingTierEntity> tiers) {
        FxPolicyResponse r = new FxPolicyResponse();
        r.id = policy.getId();
        r.productLine = policy.getProductLine();
        r.name = policy.getName();
        r.scenario = policy.getScenario();
        r.pairScope = policy.getPairScope();
        r.status = policy.getStatus();
        r.version = policy.getVersion();
        r.tieringBasis = policy.getTieringBasis();
        r.guardrailReferenceProvider = policy.getGuardrailReferenceProvider();
        r.guardrailMaxDeviationBps = policy.getGuardrailMaxDeviationBps();
        r.guardrailAction = policy.getGuardrailAction();
        r.createdBy = policy.getCreatedBy();
        r.createdAt = policy.getCreatedAt();
        r.submittedBy = policy.getSubmittedBy();
        r.submittedAt = policy.getSubmittedAt();
        r.approvedBy = policy.getApprovedBy();
        r.approvedAt = policy.getApprovedAt();
        r.effectiveAt = policy.getEffectiveAt();
        r.expiresAt = policy.getExpiresAt();
        r.changeReason = policy.getChangeReason();
        r.changeRequestId = policy.getChangeRequestId();
        r.defaultRoundingScale = policy.getDefaultRoundingScale();
        r.defaultRoundingMode = policy.getDefaultRoundingMode();
        r.rateSources = sources.stream().map(RateSourceItem::from).collect(Collectors.toList());
        r.tiers = tiers.stream().map(TierItem::from).collect(Collectors.toList());
        return r;
    }

    public static class RateSourceItem {
        public String provider;
        public BigDecimal weight;
        public long maxAgeMs;
        public int priority;

        static RateSourceItem from(FxPolicyRateSourceEntity s) {
            RateSourceItem i = new RateSourceItem();
            i.provider = s.getProvider();
            i.weight = s.getWeight();
            i.maxAgeMs = s.getMaxAgeMs();
            i.priority = s.getPriority();
            return i;
        }
    }

    public static class TierItem {
        public int tierOrder;
        public BigDecimal minAmount;
        public BigDecimal maxAmount;
        public int buyMarkupBps;
        public int sellMarkupBps;
        public int slippageBps;
        public Integer roundingScale;
        public String roundingMode;
        public boolean enabled;

        public static TierItem from(FxPricingTierEntity t) {
            TierItem i = new TierItem();
            i.tierOrder = t.getTierOrder();
            i.minAmount = t.getMinAmount();
            i.maxAmount = t.getMaxAmount();
            i.buyMarkupBps = t.getBuyMarkupBps();
            i.sellMarkupBps = t.getSellMarkupBps();
            i.slippageBps = t.getSlippageBps();
            i.roundingScale = t.getRoundingScale();
            i.roundingMode = t.getRoundingMode();
            i.enabled = t.isEnabled();
            return i;
        }
    }

    // Getters
    public String getId() { return id; }
    public String getProductLine() { return productLine; }
    public String getName() { return name; }
    public String getScenario() { return scenario; }
    public String getPairScope() { return pairScope; }
    public String getStatus() { return status; }
    public int getVersion() { return version; }
    public String getTieringBasis() { return tieringBasis; }
    public String getGuardrailReferenceProvider() { return guardrailReferenceProvider; }
    public int getGuardrailMaxDeviationBps() { return guardrailMaxDeviationBps; }
    public String getGuardrailAction() { return guardrailAction; }
    public String getCreatedBy() { return createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public String getSubmittedBy() { return submittedBy; }
    public OffsetDateTime getSubmittedAt() { return submittedAt; }
    public String getApprovedBy() { return approvedBy; }
    public OffsetDateTime getApprovedAt() { return approvedAt; }
    public OffsetDateTime getEffectiveAt() { return effectiveAt; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }
    public String getChangeReason() { return changeReason; }
    public String getChangeRequestId() { return changeRequestId; }
    public Integer getDefaultRoundingScale() { return defaultRoundingScale; }
    public String getDefaultRoundingMode() { return defaultRoundingMode; }
    public List<RateSourceItem> getRateSources() { return rateSources; }
    public List<TierItem> getTiers() { return tiers; }
}
