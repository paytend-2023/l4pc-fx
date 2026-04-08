package com.paytend.l4pc.fx.service.event;

/**
 * Emitted when a kill switch is activated or restored.
 */
public class FxKillSwitchChangedEvent extends FxEvent {

    private final String productLine;
    private final String scopeType;
    private final String scenario;
    private final String pair;
    private final boolean enabled;
    private final String reason;
    private final String changedBy;

    public FxKillSwitchChangedEvent(String productLine, String scopeType,
                                    String scenario, String pair,
                                    boolean enabled, String reason,
                                    String changedBy, String traceId) {
        super("FxKillSwitchChanged", traceId, productLine);
        this.productLine = productLine;
        this.scopeType = scopeType;
        this.scenario = scenario;
        this.pair = pair;
        this.enabled = enabled;
        this.reason = reason;
        this.changedBy = changedBy;
    }

    public String getProductLine() { return productLine; }
    public String getScopeType() { return scopeType; }
    public String getScenario() { return scenario; }
    public String getPair() { return pair; }
    public boolean isEnabled() { return enabled; }
    public String getReason() { return reason; }
    public String getChangedBy() { return changedBy; }
}
