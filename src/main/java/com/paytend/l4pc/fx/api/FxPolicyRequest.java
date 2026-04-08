package com.paytend.l4pc.fx.api;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;

import java.time.OffsetDateTime;
import java.util.List;

public class FxPolicyRequest {

    @JsonAlias("product_line")
    @NotBlank
    private String productLine;

    private String name;

    @JsonAlias("scenario")
    @NotBlank
    private String scenario;

    @JsonAlias("pair_scope")
    private String pairScope = "*";

    @JsonAlias("tiering_basis")
    private String tieringBasis = "AMOUNT_IN_BASE";

    @JsonAlias("guardrail_reference_provider")
    private String guardrailReferenceProvider = "ECB";

    @JsonAlias("guardrail_max_deviation_bps")
    @Positive
    private int guardrailMaxDeviationBps = 100;

    @JsonAlias("guardrail_action")
    private String guardrailAction = "BLOCK";

    @JsonAlias("effective_at")
    private OffsetDateTime effectiveAt;

    @JsonAlias("expires_at")
    private OffsetDateTime expiresAt;

    @JsonAlias("change_reason")
    @NotBlank
    private String changeReason;

    @JsonAlias("change_request_id")
    private String changeRequestId;

    @JsonAlias("default_rounding_scale")
    private Integer defaultRoundingScale;

    @JsonAlias("default_rounding_mode")
    private String defaultRoundingMode;

    @NotEmpty @Valid
    private List<FxRateSourceRequest> rateSources;

    @NotEmpty @Valid
    private List<FxTierRequest> tiers;

    public String getProductLine() { return productLine; }
    public void setProductLine(String productLine) { this.productLine = productLine; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getScenario() { return scenario; }
    public void setScenario(String scenario) { this.scenario = scenario; }

    public String getPairScope() { return pairScope; }
    public void setPairScope(String pairScope) { this.pairScope = pairScope; }

    public String getTieringBasis() { return tieringBasis; }
    public void setTieringBasis(String tieringBasis) { this.tieringBasis = tieringBasis; }

    public String getGuardrailReferenceProvider() { return guardrailReferenceProvider; }
    public void setGuardrailReferenceProvider(String guardrailReferenceProvider) { this.guardrailReferenceProvider = guardrailReferenceProvider; }

    public int getGuardrailMaxDeviationBps() { return guardrailMaxDeviationBps; }
    public void setGuardrailMaxDeviationBps(int guardrailMaxDeviationBps) { this.guardrailMaxDeviationBps = guardrailMaxDeviationBps; }

    public String getGuardrailAction() { return guardrailAction; }
    public void setGuardrailAction(String guardrailAction) { this.guardrailAction = guardrailAction; }

    public OffsetDateTime getEffectiveAt() { return effectiveAt; }
    public void setEffectiveAt(OffsetDateTime effectiveAt) { this.effectiveAt = effectiveAt; }

    public OffsetDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(OffsetDateTime expiresAt) { this.expiresAt = expiresAt; }

    public String getChangeReason() { return changeReason; }
    public void setChangeReason(String changeReason) { this.changeReason = changeReason; }

    public String getChangeRequestId() { return changeRequestId; }
    public void setChangeRequestId(String changeRequestId) { this.changeRequestId = changeRequestId; }

    public Integer getDefaultRoundingScale() { return defaultRoundingScale; }
    public void setDefaultRoundingScale(Integer defaultRoundingScale) { this.defaultRoundingScale = defaultRoundingScale; }

    public String getDefaultRoundingMode() { return defaultRoundingMode; }
    public void setDefaultRoundingMode(String defaultRoundingMode) { this.defaultRoundingMode = defaultRoundingMode; }

    public List<FxRateSourceRequest> getRateSources() { return rateSources; }
    public void setRateSources(List<FxRateSourceRequest> rateSources) { this.rateSources = rateSources; }

    public List<FxTierRequest> getTiers() { return tiers; }
    public void setTiers(List<FxTierRequest> tiers) { this.tiers = tiers; }
}
