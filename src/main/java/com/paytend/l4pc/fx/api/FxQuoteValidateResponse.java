package com.paytend.l4pc.fx.api;

public class FxQuoteValidateResponse {

    private boolean valid;
    private String reasonCode;
    private FxQuoteResponse currentQuote;

    public boolean isValid() { return valid; }
    public void setValid(boolean valid) { this.valid = valid; }

    public String getReasonCode() { return reasonCode; }
    public void setReasonCode(String reasonCode) { this.reasonCode = reasonCode; }

    public FxQuoteResponse getCurrentQuote() { return currentQuote; }
    public void setCurrentQuote(FxQuoteResponse currentQuote) { this.currentQuote = currentQuote; }
}
