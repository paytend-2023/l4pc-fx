package com.paytend.l4pc.fx.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

/**
 * FX observability metrics — spec v2.0 §9 minimum set.
 * All metrics sliced by product_line / scenario / pair where applicable.
 */
@Component
public class FxMetrics {

    private final MeterRegistry registry;

    public FxMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public Timer.Sample startQuoteTimer() {
        return Timer.start(registry);
    }

    public void recordQuoteLatency(Timer.Sample sample, String productLine, String scenario, String pair, String outcome) {
        sample.stop(Timer.builder("fx.quote.latency")
                .tag("product_line", productLine)
                .tag("scenario", scenario)
                .tag("pair", pair)
                .tag("outcome", outcome)
                .register(registry));
    }

    public void incrementQuoteCount(String productLine, String scenario, String pair, String outcome) {
        Counter.builder("fx.quote.requests")
                .tag("product_line", productLine)
                .tag("scenario", scenario)
                .tag("pair", pair)
                .tag("outcome", outcome)
                .register(registry).increment();
    }

    public void incrementProviderError(String provider, String reason) {
        Counter.builder("fx.provider.errors")
                .tag("provider", provider)
                .tag("reason", reason)
                .register(registry).increment();
    }

    public void incrementStalenessHit(String provider) {
        Counter.builder("fx.staleness.hits")
                .tag("provider", provider)
                .register(registry).increment();
    }

    public void incrementGuardrailBreach(String pair, String action) {
        Counter.builder("fx.guardrail.breaches")
                .tag("pair", pair)
                .tag("action", action)
                .register(registry).increment();
    }

    public void incrementKillSwitchActivation(String scopeType, String productLine) {
        Counter.builder("fx.killswitch.activations")
                .tag("scope_type", scopeType)
                .tag("product_line", productLine)
                .register(registry).increment();
    }

    public void incrementTierHit(String tierId, String productLine) {
        Counter.builder("fx.tier.distribution")
                .tag("tier_id", tierId)
                .tag("product_line", productLine)
                .register(registry).increment();
    }
}
