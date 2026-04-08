package com.paytend.l4pc.fx.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "fx_pricing_tier")
public class FxPricingTierEntity {

    @Id
    @Column(nullable = false, length = 64)
    private String id;

    @Column(nullable = false, length = 64)
    private String policyId;

    @Column(nullable = false)
    private int tierOrder;

    @Column(nullable = false, precision = 20, scale = 4)
    private BigDecimal minAmount;

    /** NULL means unbounded upper limit */
    @Column(precision = 20, scale = 4)
    private BigDecimal maxAmount;

    @Column(nullable = false)
    private int buyMarkupBps;

    @Column(nullable = false)
    private int sellMarkupBps;

    @Column(nullable = false)
    private int slippageBps;

    /** Nullable — if null, inherit from policy default rounding */
    @Column
    private Integer roundingScale;

    /** HALF_UP | HALF_EVEN | DOWN | UP — nullable, inherit from policy */
    @Column(length = 16)
    private String roundingMode;

    @Column(nullable = false)
    private boolean enabled = true;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getPolicyId() { return policyId; }
    public void setPolicyId(String policyId) { this.policyId = policyId; }

    public int getTierOrder() { return tierOrder; }
    public void setTierOrder(int tierOrder) { this.tierOrder = tierOrder; }

    public BigDecimal getMinAmount() { return minAmount; }
    public void setMinAmount(BigDecimal minAmount) { this.minAmount = minAmount; }

    public BigDecimal getMaxAmount() { return maxAmount; }
    public void setMaxAmount(BigDecimal maxAmount) { this.maxAmount = maxAmount; }

    public int getBuyMarkupBps() { return buyMarkupBps; }
    public void setBuyMarkupBps(int buyMarkupBps) { this.buyMarkupBps = buyMarkupBps; }

    public int getSellMarkupBps() { return sellMarkupBps; }
    public void setSellMarkupBps(int sellMarkupBps) { this.sellMarkupBps = sellMarkupBps; }

    public int getSlippageBps() { return slippageBps; }
    public void setSlippageBps(int slippageBps) { this.slippageBps = slippageBps; }

    public Integer getRoundingScale() { return roundingScale; }
    public void setRoundingScale(Integer roundingScale) { this.roundingScale = roundingScale; }

    public String getRoundingMode() { return roundingMode; }
    public void setRoundingMode(String roundingMode) { this.roundingMode = roundingMode; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
