package com.paytend.l4pc.fx.service.event;

import java.math.BigDecimal;

/**
 * Emitted when a guardrail threshold is breached.
 */
public class FxGuardrailBreachedEvent extends FxEvent {

    private final String base;
    private final String quote;
    private final String midSource;
    private final String referenceSource;
    private final BigDecimal deviationBps;
    private final int maxAllowedBps;
    private final String action;

    public FxGuardrailBreachedEvent(String base, String quote,
                                    String midSource, String referenceSource,
                                    BigDecimal deviationBps, int maxAllowedBps,
                                    String action, String traceId) {
        super("FxGuardrailBreached", traceId, base + "/" + quote);
        this.base = base;
        this.quote = quote;
        this.midSource = midSource;
        this.referenceSource = referenceSource;
        this.deviationBps = deviationBps;
        this.maxAllowedBps = maxAllowedBps;
        this.action = action;
    }

    public String getBase() { return base; }
    public String getQuote() { return quote; }
    public String getMidSource() { return midSource; }
    public String getReferenceSource() { return referenceSource; }
    public BigDecimal getDeviationBps() { return deviationBps; }
    public int getMaxAllowedBps() { return maxAllowedBps; }
    public String getAction() { return action; }
}
