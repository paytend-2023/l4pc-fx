package com.paytend.l4pc.fx.service.event;

import java.math.BigDecimal;

/**
 * Emitted after a quote validation is performed (successful or failed).
 */
public class FxQuoteValidatedEvent extends FxEvent {

    private final String quoteId;
    private final boolean valid;
    private final String reasonCode;
    private final BigDecimal expectedAmount;
    private final String expectedAmountCurrency;

    public FxQuoteValidatedEvent(String quoteId, boolean valid, String reasonCode,
                                  BigDecimal expectedAmount, String expectedAmountCurrency,
                                  String traceId) {
        super("FxQuoteValidated", traceId, quoteId);
        this.quoteId = quoteId;
        this.valid = valid;
        this.reasonCode = reasonCode;
        this.expectedAmount = expectedAmount;
        this.expectedAmountCurrency = expectedAmountCurrency;
    }

    public String getQuoteId() { return quoteId; }
    public boolean isValid() { return valid; }
    public String getReasonCode() { return reasonCode; }
    public BigDecimal getExpectedAmount() { return expectedAmount; }
    public String getExpectedAmountCurrency() { return expectedAmountCurrency; }
}
