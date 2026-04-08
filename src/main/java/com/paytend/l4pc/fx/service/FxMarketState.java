package com.paytend.l4pc.fx.service;

public enum FxMarketState {
    /** Normal market conditions */
    NORMAL,
    /** Elevated volatility — pricing uses the service-level stress multiplier */
    STRESS,
    /** Extreme volatility — auto-trigger Kill-Switch, reject quote */
    BLACK_SWAN
}
