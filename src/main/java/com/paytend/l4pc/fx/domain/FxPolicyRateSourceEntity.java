package com.paytend.l4pc.fx.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "fx_policy_rate_source")
public class FxPolicyRateSourceEntity {

    @Id
    @Column(nullable = false, length = 64)
    private String id;

    @Column(nullable = false, length = 64)
    private String policyId;

    @Column(nullable = false, length = 32)
    private String provider;

    @Column(nullable = false, precision = 5, scale = 4)
    private BigDecimal weight;

    @Column(nullable = false)
    private long maxAgeMs;

    @Column(nullable = false)
    private int priority;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getPolicyId() { return policyId; }
    public void setPolicyId(String policyId) { this.policyId = policyId; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }

    public long getMaxAgeMs() { return maxAgeMs; }
    public void setMaxAgeMs(long maxAgeMs) { this.maxAgeMs = maxAgeMs; }

    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }
}
