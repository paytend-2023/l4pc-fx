package com.paytend.l4pc.fx.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "fx_quote")
public class FxQuoteEntity {

    @Id
    @Column(nullable = false, length = 64)
    private String id;

    @Column(nullable = false, length = 32)
    private String productLine;

    @Column(nullable = false, length = 64)
    private String scenario;

    @Column(nullable = false, length = 8)
    private String baseCurrency;

    @Column(nullable = false, length = 8)
    private String quoteCurrency;

    @Column(nullable = false, precision = 20, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 8)
    private String amountCurrency;

    /** BUY | SELL — from customer perspective */
    @Column(nullable = false, length = 4)
    private String side;

    @Column(nullable = false, precision = 20, scale = 8)
    private BigDecimal midRate;

    /** mid × (1 + (buyMarkupBps + slippageBps)/10000) */
    @Column(nullable = false, precision = 20, scale = 8)
    private BigDecimal buyRate;

    /** mid × (1 − (sellMarkupBps + slippageBps)/10000) */
    @Column(nullable = false, precision = 20, scale = 8)
    private BigDecimal sellRate;

    /** The rate applied for the requested side (BUY→buyRate, SELL→sellRate) */
    @Column(precision = 20, scale = 8)
    private BigDecimal appliedRate;

    // ── Per-side BPS breakdown (audit replay) ─────────────────────────────────

    @Column
    private int buyMarkupBps;

    @Column
    private int sellMarkupBps;

    @Column
    private int slippageBps;

    // ── Market state ──────────────────────────────────────────────────────────

    /** NORMAL | STRESS | BLACK_SWAN */
    @Column(nullable = false, length = 16)
    private String marketState;

    @Column(nullable = false, precision = 10, scale = 4)
    private BigDecimal volatilityBps;

    // ── Policy / tier reference ───────────────────────────────────────────────

    @Column(length = 64)
    private String policyId;

    @Column
    private Integer policyVersion;

    @Column(length = 64)
    private String tierId;

    // ── Trace & audit ─────────────────────────────────────────────────────────

    @Column(length = 128)
    private String entityId;

    @Column(length = 128)
    private String traceId;

    @Column(length = 128)
    private String requestId;

    /** SHA-256 over normalized inputs for audit consistency check */
    @Column(length = 64)
    private String inputsHash;

    /** Provider timestamp of the primary mid rate source */
    @Column
    private OffsetDateTime providerTimestamp;

    // ── Guardrail outcome ─────────────────────────────────────────────────────

    @Column
    private Boolean guardrailPassed;

    @Column
    private Integer guardrailDeviationBps;

    @Column(length = 32)
    private String guardrailAction;

    /** Max allowed deviation in bps at time of quote (from policy) */
    @Column
    private Integer guardrailMaxDeviationBps;

    /** Pointer to raw provider response for evidence/audit */
    @Column(length = 512)
    private String rawPointer;

    // ── TTL ───────────────────────────────────────────────────────────────────

    @Column(nullable = false)
    private OffsetDateTime ttlExpiresAt;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getProductLine() { return productLine; }
    public void setProductLine(String productLine) { this.productLine = productLine; }

    public String getScenario() { return scenario; }
    public void setScenario(String scenario) { this.scenario = scenario; }

    public String getBaseCurrency() { return baseCurrency; }
    public void setBaseCurrency(String baseCurrency) { this.baseCurrency = baseCurrency; }

    public String getQuoteCurrency() { return quoteCurrency; }
    public void setQuoteCurrency(String quoteCurrency) { this.quoteCurrency = quoteCurrency; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getAmountCurrency() { return amountCurrency; }
    public void setAmountCurrency(String amountCurrency) { this.amountCurrency = amountCurrency; }

    public String getSide() { return side; }
    public void setSide(String side) { this.side = side; }

    public BigDecimal getMidRate() { return midRate; }
    public void setMidRate(BigDecimal midRate) { this.midRate = midRate; }

    public BigDecimal getBuyRate() { return buyRate; }
    public void setBuyRate(BigDecimal buyRate) { this.buyRate = buyRate; }

    public BigDecimal getSellRate() { return sellRate; }
    public void setSellRate(BigDecimal sellRate) { this.sellRate = sellRate; }

    public BigDecimal getAppliedRate() { return appliedRate; }
    public void setAppliedRate(BigDecimal appliedRate) { this.appliedRate = appliedRate; }

    public int getBuyMarkupBps() { return buyMarkupBps; }
    public void setBuyMarkupBps(int buyMarkupBps) { this.buyMarkupBps = buyMarkupBps; }

    public int getSellMarkupBps() { return sellMarkupBps; }
    public void setSellMarkupBps(int sellMarkupBps) { this.sellMarkupBps = sellMarkupBps; }

    public int getSlippageBps() { return slippageBps; }
    public void setSlippageBps(int slippageBps) { this.slippageBps = slippageBps; }

    public String getMarketState() { return marketState; }
    public void setMarketState(String marketState) { this.marketState = marketState; }

    public BigDecimal getVolatilityBps() { return volatilityBps; }
    public void setVolatilityBps(BigDecimal volatilityBps) { this.volatilityBps = volatilityBps; }

    public String getPolicyId() { return policyId; }
    public void setPolicyId(String policyId) { this.policyId = policyId; }

    public Integer getPolicyVersion() { return policyVersion; }
    public void setPolicyVersion(Integer policyVersion) { this.policyVersion = policyVersion; }

    public String getTierId() { return tierId; }
    public void setTierId(String tierId) { this.tierId = tierId; }

    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }

    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getInputsHash() { return inputsHash; }
    public void setInputsHash(String inputsHash) { this.inputsHash = inputsHash; }

    public OffsetDateTime getProviderTimestamp() { return providerTimestamp; }
    public void setProviderTimestamp(OffsetDateTime providerTimestamp) { this.providerTimestamp = providerTimestamp; }

    public Boolean getGuardrailPassed() { return guardrailPassed; }
    public void setGuardrailPassed(Boolean guardrailPassed) { this.guardrailPassed = guardrailPassed; }

    public Integer getGuardrailDeviationBps() { return guardrailDeviationBps; }
    public void setGuardrailDeviationBps(Integer guardrailDeviationBps) { this.guardrailDeviationBps = guardrailDeviationBps; }

    public String getGuardrailAction() { return guardrailAction; }
    public void setGuardrailAction(String guardrailAction) { this.guardrailAction = guardrailAction; }

    public Integer getGuardrailMaxDeviationBps() { return guardrailMaxDeviationBps; }
    public void setGuardrailMaxDeviationBps(Integer guardrailMaxDeviationBps) { this.guardrailMaxDeviationBps = guardrailMaxDeviationBps; }

    public String getRawPointer() { return rawPointer; }
    public void setRawPointer(String rawPointer) { this.rawPointer = rawPointer; }

    public OffsetDateTime getTtlExpiresAt() { return ttlExpiresAt; }
    public void setTtlExpiresAt(OffsetDateTime ttlExpiresAt) { this.ttlExpiresAt = ttlExpiresAt; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
