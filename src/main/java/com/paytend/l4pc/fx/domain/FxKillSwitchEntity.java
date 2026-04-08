package com.paytend.l4pc.fx.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "fx_kill_switch")
public class FxKillSwitchEntity {

    @Id
    @Column(nullable = false, length = 64)
    private String id;

    @Column(nullable = false, length = 32)
    private String productLine;

    /** GLOBAL | PRODUCT_LINE | SCENARIO | PAIR */
    @Column(nullable = false, length = 16)
    private String scopeType = "PRODUCT_LINE";

    /** Nullable — only when scopeType = SCENARIO or PAIR */
    @Column(length = 64)
    private String scenario;

    /** Nullable — only when scopeType = PAIR, e.g. 'EUR/USD' */
    @Column(length = 16)
    private String pair;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    /** MANUAL | AUTO_BLACK_SWAN */
    @Column(length = 32)
    private String triggerType;

    @Column(length = 128)
    private String triggeredBy;

    @Column
    private OffsetDateTime triggeredAt;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(precision = 10, scale = 4)
    private BigDecimal volatilityBpsAtTrigger;

    @Column(length = 128)
    private String restoredBy;

    @Column
    private OffsetDateTime restoredAt;

    @Column(nullable = false)
    private OffsetDateTime updatedAt;

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getProductLine() { return productLine; }
    public void setProductLine(String productLine) { this.productLine = productLine; }

    public String getScopeType() { return scopeType; }
    public void setScopeType(String scopeType) { this.scopeType = scopeType; }

    public String getScenario() { return scenario; }
    public void setScenario(String scenario) { this.scenario = scenario; }

    public String getPair() { return pair; }
    public void setPair(String pair) { this.pair = pair; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getTriggerType() { return triggerType; }
    public void setTriggerType(String triggerType) { this.triggerType = triggerType; }

    public String getTriggeredBy() { return triggeredBy; }
    public void setTriggeredBy(String triggeredBy) { this.triggeredBy = triggeredBy; }

    public OffsetDateTime getTriggeredAt() { return triggeredAt; }
    public void setTriggeredAt(OffsetDateTime triggeredAt) { this.triggeredAt = triggeredAt; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public BigDecimal getVolatilityBpsAtTrigger() { return volatilityBpsAtTrigger; }
    public void setVolatilityBpsAtTrigger(BigDecimal v) { this.volatilityBpsAtTrigger = v; }

    public String getRestoredBy() { return restoredBy; }
    public void setRestoredBy(String restoredBy) { this.restoredBy = restoredBy; }

    public OffsetDateTime getRestoredAt() { return restoredAt; }
    public void setRestoredAt(OffsetDateTime restoredAt) { this.restoredAt = restoredAt; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
