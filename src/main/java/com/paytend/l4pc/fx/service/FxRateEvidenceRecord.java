package com.paytend.l4pc.fx.service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Per-provider evidence captured during rate aggregation — written to fx_rate_evidence. */
public class FxRateEvidenceRecord {

    private final String provider;
    private final BigDecimal midRate;
    private final OffsetDateTime providerTs;
    private final boolean healthy;
    private final String unhealthyReason;
    private final boolean outlier;
    private final BigDecimal deviationBps;
    private final BigDecimal weight;

    public FxRateEvidenceRecord(String provider,
                                BigDecimal midRate,
                                OffsetDateTime providerTs,
                                boolean healthy,
                                String unhealthyReason,
                                boolean outlier,
                                BigDecimal deviationBps,
                                BigDecimal weight) {
        this.provider = provider;
        this.midRate = midRate;
        this.providerTs = providerTs;
        this.healthy = healthy;
        this.unhealthyReason = unhealthyReason;
        this.outlier = outlier;
        this.deviationBps = deviationBps;
        this.weight = weight;
    }

    public String getProvider() { return provider; }
    public BigDecimal getMidRate() { return midRate; }
    public OffsetDateTime getProviderTs() { return providerTs; }
    public boolean isHealthy() { return healthy; }
    public String getUnhealthyReason() { return unhealthyReason; }
    public boolean isOutlier() { return outlier; }
    public BigDecimal getDeviationBps() { return deviationBps; }
    public BigDecimal getWeight() { return weight; }
}
