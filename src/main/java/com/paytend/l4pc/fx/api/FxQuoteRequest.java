package com.paytend.l4pc.fx.api;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public class FxQuoteRequest {

    @NotBlank
    private String productLine;

    @NotBlank
    private String scenario;

    @JsonAlias("base")
    @NotBlank @Pattern(regexp = "^[A-Z]{3}$")
    private String baseCurrency;

    @JsonAlias("quote")
    @NotBlank @Pattern(regexp = "^[A-Z]{3}$")
    private String quoteCurrency;

    @NotNull @Positive
    private BigDecimal amount;

    @JsonAlias("amount_currency")
    @NotBlank @Pattern(regexp = "^[A-Z]{3}$")
    private String amountCurrency;

    @NotBlank @Pattern(regexp = "BUY|SELL")
    private String side;

    @JsonAlias("entity_id")
    private String entityId;

    @JsonAlias("channel_id")
    private String channelId;

    /** Trace ID for distributed tracing — strongly recommended */
    private String traceId;

    /** Request ID for idempotency */
    private String requestId;

    @JsonAlias("quote_ttl_ms")
    /** Custom quote TTL in ms (default 10000, max 600000) */
    private Integer quoteTtlMs;

    private Trace trace;

    // ── Getters / Setters ─────────────────────────────────────────────────────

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

    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }

    public String getChannelId() { return channelId; }
    public void setChannelId(String channelId) { this.channelId = channelId; }

    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public Integer getQuoteTtlMs() { return quoteTtlMs; }
    public void setQuoteTtlMs(Integer quoteTtlMs) { this.quoteTtlMs = quoteTtlMs; }

    public Trace getTrace() { return trace; }
    public void setTrace(Trace trace) {
        this.trace = trace;
        if (trace != null && trace.getTraceId() != null && !trace.getTraceId().isBlank()) {
            this.traceId = trace.getTraceId();
        }
    }

    public static class Trace {
        @NotBlank
        private String traceId;

        public String getTraceId() { return traceId; }
        public void setTraceId(String traceId) { this.traceId = traceId; }
    }
}
