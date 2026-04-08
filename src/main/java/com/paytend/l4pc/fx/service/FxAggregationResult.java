package com.paytend.l4pc.fx.service;

import java.math.BigDecimal;
import java.util.List;

/** Output of FxAggregationEngine after multi-source weighted-median computation. */
public class FxAggregationResult {

    private final BigDecimal aggregatedMid;
    private final BigDecimal volatilityBps;
    private final FxMarketState marketState;
    private final List<FxRateEvidenceRecord> evidences;

    public FxAggregationResult(BigDecimal aggregatedMid,
                               BigDecimal volatilityBps,
                               FxMarketState marketState,
                               List<FxRateEvidenceRecord> evidences) {
        this.aggregatedMid = aggregatedMid;
        this.volatilityBps = volatilityBps;
        this.marketState = marketState;
        this.evidences = evidences;
    }

    public BigDecimal getAggregatedMid() { return aggregatedMid; }
    public BigDecimal getVolatilityBps() { return volatilityBps; }
    public FxMarketState getMarketState() { return marketState; }
    public List<FxRateEvidenceRecord> getEvidences() { return evidences; }
}
