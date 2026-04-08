package com.paytend.l4pc.fx.api;

import com.paytend.l4pc.fx.domain.FxKillSwitchEntity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class FxKillSwitchResponse {

    private String id;
    private String productLine;
    private String scopeType;
    private String scenario;
    private String pair;
    private boolean active;
    private String triggerType;
    private String triggeredBy;
    private OffsetDateTime triggeredAt;
    private String reason;
    private BigDecimal volatilityBpsAtTrigger;
    private String restoredBy;
    private OffsetDateTime restoredAt;
    private OffsetDateTime updatedAt;

    public static FxKillSwitchResponse from(FxKillSwitchEntity e) {
        FxKillSwitchResponse r = new FxKillSwitchResponse();
        r.id = e.getId();
        r.productLine = e.getProductLine();
        r.scopeType = e.getScopeType();
        r.scenario = e.getScenario();
        r.pair = e.getPair();
        r.active = e.isActive();
        r.triggerType = e.getTriggerType();
        r.triggeredBy = e.getTriggeredBy();
        r.triggeredAt = e.getTriggeredAt();
        r.reason = e.getReason();
        r.volatilityBpsAtTrigger = e.getVolatilityBpsAtTrigger();
        r.restoredBy = e.getRestoredBy();
        r.restoredAt = e.getRestoredAt();
        r.updatedAt = e.getUpdatedAt();
        return r;
    }

    public String getId() { return id; }
    public String getProductLine() { return productLine; }
    public String getScopeType() { return scopeType; }
    public String getScenario() { return scenario; }
    public String getPair() { return pair; }
    public boolean isActive() { return active; }
    public String getTriggerType() { return triggerType; }
    public String getTriggeredBy() { return triggeredBy; }
    public OffsetDateTime getTriggeredAt() { return triggeredAt; }
    public String getReason() { return reason; }
    public BigDecimal getVolatilityBpsAtTrigger() { return volatilityBpsAtTrigger; }
    public String getRestoredBy() { return restoredBy; }
    public OffsetDateTime getRestoredAt() { return restoredAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
