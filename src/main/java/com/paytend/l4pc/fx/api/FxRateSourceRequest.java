package com.paytend.l4pc.fx.api;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public class FxRateSourceRequest {

    @NotBlank
    private String provider;

    @JsonAlias("weight")
    @DecimalMin("0.01") @DecimalMax("1.00")
    private BigDecimal weight;

    @JsonAlias("max_age_ms")
    @Positive
    private long maxAgeMs;

    private int priority = 1;

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }

    public long getMaxAgeMs() { return maxAgeMs; }
    public void setMaxAgeMs(long maxAgeMs) { this.maxAgeMs = maxAgeMs; }

    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }
}
