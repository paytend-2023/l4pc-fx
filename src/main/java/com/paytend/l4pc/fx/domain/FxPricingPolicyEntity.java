package com.paytend.l4pc.fx.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "fx_pricing_policy")
public class FxPricingPolicyEntity {

    @Id
    @Column(nullable = false, length = 64)
    private String id;

    @Column(nullable = false, length = 32)
    private String productLine;

    @Column(length = 120)
    private String name;

    @Column(nullable = false, length = 64)
    private String scenario;

    /** '*' means all pairs; otherwise comma-separated list e.g. 'EUR/USD,EUR/GBP' */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String pairScope;

    /** DRAFT | SUBMITTED | APPROVED | ACTIVE | RETIRED */
    @Column(nullable = false, length = 32)
    private String status;

    @Column(nullable = false)
    private int version;

    @Column(nullable = false, length = 32)
    private String tieringBasis = "AMOUNT_IN_BASE";

    @Column(nullable = false, length = 32)
    private String guardrailReferenceProvider;

    @Column(nullable = false)
    private int guardrailMaxDeviationBps;

    /** BLOCK | DEGRADE_SOURCE | ALLOW_WITH_FLAG */
    @Column(nullable = false, length = 32)
    private String guardrailAction;

    // ── Governance fields ─────────────────────────────────────────────────────

    @Column(length = 128)
    private String createdBy;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    @Column(length = 128)
    private String submittedBy;

    @Column
    private OffsetDateTime submittedAt;

    @Column(length = 128)
    private String approvedBy;

    @Column
    private OffsetDateTime approvedAt;

    /** When the policy becomes effective (APPROVED→ACTIVE transition time) */
    @Column
    private OffsetDateTime effectiveAt;

    /** Optional expiry; null = no expiration */
    @Column
    private OffsetDateTime expiresAt;

    /** Mandatory reason for any policy change (min 3 chars) */
    @Column(length = 500)
    private String changeReason;

    /** Optional link to external change request / ticket */
    @Column(length = 128)
    private String changeRequestId;

    // ── Aggregation thresholds (nullable = use engine defaults) ─────────────

    /** Outlier detection threshold in bps (default 100) */
    @Column
    private Integer outlierThresholdBps;

    /** Minimum active rate sources after filtering (default 1) */
    @Column
    private Integer minActiveSources;

    /** Volatility threshold for STRESS state in bps (default 80) */
    @Column
    private Integer stressVolatilityThresholdBps;

    /** Volatility threshold for BLACK_SWAN state in bps (default 200) */
    @Column
    private Integer blackSwanThresholdBps;

    /** Stress spread multiplier (default 1.5) */
    @Column(precision = 5, scale = 2)
    private java.math.BigDecimal stressSpreadMultiplier;

    // ── Default rounding ──────────────────────────────────────────────────────

    @Column
    private Integer defaultRoundingScale;

    @Column(length = 16)
    private String defaultRoundingMode;

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getProductLine() { return productLine; }
    public void setProductLine(String productLine) { this.productLine = productLine; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getScenario() { return scenario; }
    public void setScenario(String scenario) { this.scenario = scenario; }

    public String getPairScope() { return pairScope; }
    public void setPairScope(String pairScope) { this.pairScope = pairScope; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    public String getTieringBasis() { return tieringBasis; }
    public void setTieringBasis(String tieringBasis) { this.tieringBasis = tieringBasis; }

    public String getGuardrailReferenceProvider() { return guardrailReferenceProvider; }
    public void setGuardrailReferenceProvider(String guardrailReferenceProvider) { this.guardrailReferenceProvider = guardrailReferenceProvider; }

    public int getGuardrailMaxDeviationBps() { return guardrailMaxDeviationBps; }
    public void setGuardrailMaxDeviationBps(int guardrailMaxDeviationBps) { this.guardrailMaxDeviationBps = guardrailMaxDeviationBps; }

    public String getGuardrailAction() { return guardrailAction; }
    public void setGuardrailAction(String guardrailAction) { this.guardrailAction = guardrailAction; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public String getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(String submittedBy) { this.submittedBy = submittedBy; }

    public OffsetDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(OffsetDateTime submittedAt) { this.submittedAt = submittedAt; }

    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }

    public OffsetDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(OffsetDateTime approvedAt) { this.approvedAt = approvedAt; }

    public OffsetDateTime getEffectiveAt() { return effectiveAt; }
    public void setEffectiveAt(OffsetDateTime effectiveAt) { this.effectiveAt = effectiveAt; }

    public OffsetDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(OffsetDateTime expiresAt) { this.expiresAt = expiresAt; }

    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String changeReason) { this.changeReason = changeReason; }

    public String getChangeRequestId() { return changeRequestId; }
    public void setChangeRequestId(String changeRequestId) { this.changeRequestId = changeRequestId; }

    public Integer getOutlierThresholdBps() { return outlierThresholdBps; }
    public void setOutlierThresholdBps(Integer outlierThresholdBps) { this.outlierThresholdBps = outlierThresholdBps; }

    public Integer getMinActiveSources() { return minActiveSources; }
    public void setMinActiveSources(Integer minActiveSources) { this.minActiveSources = minActiveSources; }

    public Integer getStressVolatilityThresholdBps() { return stressVolatilityThresholdBps; }
    public void setStressVolatilityThresholdBps(Integer stressVolatilityThresholdBps) { this.stressVolatilityThresholdBps = stressVolatilityThresholdBps; }

    public Integer getBlackSwanThresholdBps() { return blackSwanThresholdBps; }
    public void setBlackSwanThresholdBps(Integer blackSwanThresholdBps) { this.blackSwanThresholdBps = blackSwanThresholdBps; }

    public java.math.BigDecimal getStressSpreadMultiplier() { return stressSpreadMultiplier; }
    public void setStressSpreadMultiplier(java.math.BigDecimal stressSpreadMultiplier) { this.stressSpreadMultiplier = stressSpreadMultiplier; }

    public Integer getDefaultRoundingScale() { return defaultRoundingScale; }
    public void setDefaultRoundingScale(Integer defaultRoundingScale) { this.defaultRoundingScale = defaultRoundingScale; }

    public String getDefaultRoundingMode() { return defaultRoundingMode; }
    public void setDefaultRoundingMode(String defaultRoundingMode) { this.defaultRoundingMode = defaultRoundingMode; }
}
