package com.paytend.l4pc.fx.api;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public class FxTierRequest {

    @JsonAlias("min_amount_in_base")
    @NotNull
    private BigDecimal minAmount;

    @JsonAlias("max_amount_in_base")
    private BigDecimal maxAmount; // null = unbounded

    @JsonAlias("buy_markup_bps")
    @Min(0)
    private int buyMarkupBps;

    @JsonAlias("sell_markup_bps")
    @Min(0)
    private int sellMarkupBps;

    @JsonAlias("slippage_bps")
    @Min(0)
    private int slippageBps;

    @JsonAlias("tier_id")
    private String tierId;

    @Positive
    private int tierOrder;

    @JsonAlias("rounding_scale")
    private Integer roundingScale;
    @JsonAlias("rounding_mode")
    private String roundingMode;
    private boolean enabled = true;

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

    public String getTierId() { return tierId; }
    public void setTierId(String tierId) { this.tierId = tierId; }

    public int getTierOrder() { return tierOrder; }
    public void setTierOrder(int tierOrder) { this.tierOrder = tierOrder; }

    public Integer getRoundingScale() { return roundingScale; }
    public void setRoundingScale(Integer roundingScale) { this.roundingScale = roundingScale; }

    public String getRoundingMode() { return roundingMode; }
    public void setRoundingMode(String roundingMode) { this.roundingMode = roundingMode; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
