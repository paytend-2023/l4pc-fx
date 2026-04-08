package com.paytend.l4pc.fx.service.event;

/**
 * Emitted on policy state transitions:
 *   FxPolicySubmitted, FxPolicyApproved, FxPolicyActivated, FxPolicyRetired
 */
public class FxPolicyChangedEvent extends FxEvent {

    private final String policyId;
    private final int version;
    private final String productLine;
    private final String scenario;
    private final String previousStatus;
    private final String newStatus;
    private final String changedBy;

    public FxPolicyChangedEvent(String eventName, String policyId, int version,
                                String productLine, String scenario,
                                String previousStatus, String newStatus,
                                String changedBy, String traceId) {
        super(eventName, traceId, productLine + "/" + scenario);
        this.policyId = policyId;
        this.version = version;
        this.productLine = productLine;
        this.scenario = scenario;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.changedBy = changedBy;
    }

    public String getPolicyId() { return policyId; }
    public int getVersion() { return version; }
    public String getProductLine() { return productLine; }
    public String getScenario() { return scenario; }
    public String getPreviousStatus() { return previousStatus; }
    public String getNewStatus() { return newStatus; }
    public String getChangedBy() { return changedBy; }
}
