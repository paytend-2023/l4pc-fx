package com.paytend.l4pc.fx.api;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

/**
 * Request DTO for POST /l4pc/fx/v1/quote:validate
 */
public class FxValidateRequest {

    @NotBlank
    private String quoteId;

    private BigDecimal expectedAmount;
    private String expectedAmountCurrency;
    private String traceId;

    public String getQuoteId() { return quoteId; }
    public void setQuoteId(String quoteId) { this.quoteId = quoteId; }

    public BigDecimal getExpectedAmount() { return expectedAmount; }
    public void setExpectedAmount(BigDecimal expectedAmount) { this.expectedAmount = expectedAmount; }

    public String getExpectedAmountCurrency() { return expectedAmountCurrency; }
    public void setExpectedAmountCurrency(String expectedAmountCurrency) { this.expectedAmountCurrency = expectedAmountCurrency; }

    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }
}
