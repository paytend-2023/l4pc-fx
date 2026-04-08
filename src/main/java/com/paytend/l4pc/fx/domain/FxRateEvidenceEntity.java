package com.paytend.l4pc.fx.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "fx_rate_evidence")
public class FxRateEvidenceEntity {

    @Id
    @Column(nullable = false, length = 64)
    private String id;

    @Column(nullable = false, length = 64)
    private String quoteId;

    @Column(nullable = false, length = 32)
    private String provider;

    @Column(precision = 20, scale = 8)
    private BigDecimal midRate;

    @Column
    private OffsetDateTime providerTs;

    @Column(name = "is_healthy", nullable = false)
    private boolean healthy;

    @Column(name = "unhealthy_reason", length = 128)
    private String unhealthyReason;

    @Column(name = "is_outlier", nullable = false)
    private boolean outlier;

    @Column(precision = 10, scale = 4)
    private BigDecimal deviationBps;

    @Column(precision = 5, scale = 4)
    private BigDecimal weight;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getQuoteId() { return quoteId; }
    public void setQuoteId(String quoteId) { this.quoteId = quoteId; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public BigDecimal getMidRate() { return midRate; }
    public void setMidRate(BigDecimal midRate) { this.midRate = midRate; }

    public OffsetDateTime getProviderTs() { return providerTs; }
    public void setProviderTs(OffsetDateTime providerTs) { this.providerTs = providerTs; }

    public boolean isHealthy() { return healthy; }
    public void setHealthy(boolean healthy) { this.healthy = healthy; }

    public String getUnhealthyReason() { return unhealthyReason; }
    public void setUnhealthyReason(String unhealthyReason) { this.unhealthyReason = unhealthyReason; }

    public boolean isOutlier() { return outlier; }
    public void setOutlier(boolean outlier) { this.outlier = outlier; }

    public BigDecimal getDeviationBps() { return deviationBps; }
    public void setDeviationBps(BigDecimal deviationBps) { this.deviationBps = deviationBps; }

    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
