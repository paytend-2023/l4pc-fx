package com.paytend.l4pc.fx.api;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.math.BigDecimal;

public class FxQuoteValidateRequest {

    @JsonAlias("quote_id")
    private String quoteId;

    @JsonAlias("expected_amount")
    private BigDecimal expectedAmount;

    @JsonAlias("expected_amount_currency")
    private String expectedAmountCurrency;

    private FxQuoteRequest.Trace trace;

    public String getQuoteId() { return quoteId; }
    public void setQuoteId(String quoteId) { this.quoteId = quoteId; }

    public BigDecimal getExpectedAmount() { return expectedAmount; }
    public void setExpectedAmount(BigDecimal expectedAmount) { this.expectedAmount = expectedAmount; }

    public String getExpectedAmountCurrency() { return expectedAmountCurrency; }
    public void setExpectedAmountCurrency(String expectedAmountCurrency) { this.expectedAmountCurrency = expectedAmountCurrency; }

    public FxQuoteRequest.Trace getTrace() { return trace; }
    public void setTrace(FxQuoteRequest.Trace trace) { this.trace = trace; }
}
