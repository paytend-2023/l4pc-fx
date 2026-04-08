package com.paytend.l4pc.fx.service.event;

import com.paytend.l4pc.fx.domain.FxQuoteEntity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Emitted after a quote is successfully generated.
 */
public class FxQuoteCreatedEvent extends FxEvent {

    private final String quoteId;
    private final String productLine;
    private final String scenario;
    private final String base;
    private final String quote;
    private final String side;
    private final BigDecimal amount;
    private final String amountCurrency;
    private final BigDecimal midRate;
    private final BigDecimal buyRate;
    private final BigDecimal sellRate;
    private final BigDecimal appliedRate;
    private final OffsetDateTime expiryAt;
    private final String policyId;
    private final int policyVersion;
    private final String tierId;
    private final int buyMarkupBps;
    private final int sellMarkupBps;
    private final int slippageBps;
    private final Boolean guardrailPassed;
    private final String inputsHash;

    public FxQuoteCreatedEvent(FxQuoteEntity q) {
        super("FxQuoteCreated", q.getTraceId(), q.getBaseCurrency() + "/" + q.getQuoteCurrency());
        this.quoteId = q.getId();
        this.productLine = q.getProductLine();
        this.scenario = q.getScenario();
        this.base = q.getBaseCurrency();
        this.quote = q.getQuoteCurrency();
        this.side = q.getSide();
        this.amount = q.getAmount();
        this.amountCurrency = q.getAmountCurrency();
        this.midRate = q.getMidRate();
        this.buyRate = q.getBuyRate();
        this.sellRate = q.getSellRate();
        this.appliedRate = q.getAppliedRate();
        this.expiryAt = q.getTtlExpiresAt();
        this.policyId = q.getPolicyId();
        this.policyVersion = q.getPolicyVersion() != null ? q.getPolicyVersion() : 0;
        this.tierId = q.getTierId();
        this.buyMarkupBps = q.getBuyMarkupBps();
        this.sellMarkupBps = q.getSellMarkupBps();
        this.slippageBps = q.getSlippageBps();
        this.guardrailPassed = q.getGuardrailPassed();
        this.inputsHash = q.getInputsHash();
    }

    public String getQuoteId() { return quoteId; }
    public String getProductLine() { return productLine; }
    public String getScenario() { return scenario; }
    public String getBase() { return base; }
    public String getQuote() { return quote; }
    public String getSide() { return side; }
    public BigDecimal getAmount() { return amount; }
    public String getAmountCurrency() { return amountCurrency; }
    public BigDecimal getMidRate() { return midRate; }
    public BigDecimal getBuyRate() { return buyRate; }
    public BigDecimal getSellRate() { return sellRate; }
    public BigDecimal getAppliedRate() { return appliedRate; }
    public OffsetDateTime getExpiryAt() { return expiryAt; }
    public String getPolicyId() { return policyId; }
    public int getPolicyVersion() { return policyVersion; }
    public String getTierId() { return tierId; }
    public int getBuyMarkupBps() { return buyMarkupBps; }
    public int getSellMarkupBps() { return sellMarkupBps; }
    public int getSlippageBps() { return slippageBps; }
    public Boolean getGuardrailPassed() { return guardrailPassed; }
    public String getInputsHash() { return inputsHash; }
}
