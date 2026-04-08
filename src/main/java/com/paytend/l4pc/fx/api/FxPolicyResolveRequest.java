package com.paytend.l4pc.fx.api;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class FxPolicyResolveRequest {

    @JsonAlias("base")
    @NotBlank
    @Pattern(regexp = "^[A-Z]{3}$")
    private String baseCurrency;

    @JsonAlias("quote")
    @NotBlank
    @Pattern(regexp = "^[A-Z]{3}$")
    private String quoteCurrency;

    @NotBlank
    private String productLine;

    @NotBlank
    private String scenario;

    @NotNull
    @Positive
    private BigDecimal amount;

    @JsonAlias("amount_currency")
    @NotBlank
    @Pattern(regexp = "^[A-Z]{3}$")
    private String amountCurrency;

    @Pattern(regexp = "BUY|SELL|MID")
    private String side = "MID";

    @JsonAlias("entity_id")
    private String entityId;

    @JsonAlias("channel_id")
    private String channelId;

    private OffsetDateTime asOf;

    private FxQuoteRequest.Trace trace;

    public String getBaseCurrency() { return baseCurrency; }
    public void setBaseCurrency(String baseCurrency) { this.baseCurrency = baseCurrency; }

    public String getQuoteCurrency() { return quoteCurrency; }
    public void setQuoteCurrency(String quoteCurrency) { this.quoteCurrency = quoteCurrency; }

    public String getProductLine() { return productLine; }
    public void setProductLine(String productLine) { this.productLine = productLine; }

    public String getScenario() { return scenario; }
    public void setScenario(String scenario) { this.scenario = scenario; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getAmountCurrency() { return amountCurrency; }
    public void setAmountCurrency(String amountCurrency) { this.amountCurrency = amountCurrency; }

    public String getSide() { return side; }
    public void setSide(String side) { this.side = side; }

    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }

    public String getChannelId() { return channelId; }
    public void setChannelId(String channelId) { this.channelId = channelId; }

    public OffsetDateTime getAsOf() { return asOf; }
    public void setAsOf(OffsetDateTime asOf) { this.asOf = asOf; }

    public FxQuoteRequest.Trace getTrace() { return trace; }
    public void setTrace(FxQuoteRequest.Trace trace) { this.trace = trace; }
}
