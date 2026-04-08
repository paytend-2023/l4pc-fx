package com.paytend.l4pc.fx.service;

import com.paytend.l4pc.fx.domain.ApiException;
import com.paytend.l4pc.fx.domain.FxKillSwitchEntity;
import com.paytend.l4pc.fx.domain.FxKillSwitchRepository;
import com.paytend.l4pc.fx.service.event.FxEventPublisher;
import com.paytend.l4pc.fx.service.event.FxKillSwitchChangedEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class FxKillSwitchService {

    private final FxKillSwitchRepository repository;
    private final FxEventPublisher eventPublisher;
    private final FxMetrics metrics;

    public FxKillSwitchService(FxKillSwitchRepository repository,
                               FxEventPublisher eventPublisher,
                               FxMetrics metrics) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.metrics = metrics;
    }

    public List<FxKillSwitchEntity> listAll() {
        return repository.findAllByOrderByProductLineAsc();
    }

    public FxKillSwitchEntity getByProductLine(String productLine) {
        return repository.findByProductLine(productLine)
                .orElseThrow(() -> new ApiException("FX_KILL_SWITCH_NOT_FOUND",
                        "no kill-switch record for product line: " + productLine));
    }

    public FxKillSwitchEntity getByScope(String productLine, String scopeType, String scenario, String pair) {
        return findByScope(productLine, scopeType, scenario, pair)
                .orElseThrow(() -> new ApiException("FX_KILL_SWITCH_NOT_FOUND",
                        "no kill-switch record for scope: " + productLine + "/" + scopeType
                                + "/" + scenario + "/" + pair));
    }

    /**
     * Multi-scope kill switch check (Finding #8).
     * Returns true if ANY active kill switch matches the given context:
     *   GLOBAL > PRODUCT_LINE > SCENARIO > PAIR
     */
    public boolean isActive(String productLine, String scenario, String baseCurrency, String quoteCurrency) {
        String pair = baseCurrency + "/" + quoteCurrency;
        List<FxKillSwitchEntity> active = repository.findActiveByScope(productLine, scenario, pair);
        return !active.isEmpty();
    }

    /** Legacy overload for backward compatibility — checks GLOBAL + PRODUCT_LINE only */
    public boolean isActive(String productLine) {
        return isActive(productLine, null, "", "");
    }

    @Transactional
    public FxKillSwitchEntity activate(String productLine, String scopeType,
                                       String scenario, String pair,
                                       String triggeredBy, String reason) {
        // Try find existing, or create new
        FxKillSwitchEntity ks = findByScope(productLine, scopeType, scenario, pair).orElseGet(() -> {
            FxKillSwitchEntity newKs = new FxKillSwitchEntity();
            newKs.setId(UUID.randomUUID().toString());
            newKs.setProductLine(productLine);
            newKs.setScopeType(scopeType);
            newKs.setScenario(scenario);
            newKs.setPair(pair);
            return newKs;
        });
        ks.setActive(true);
        ks.setTriggerType("MANUAL");
        ks.setTriggeredBy(triggeredBy);
        ks.setTriggeredAt(OffsetDateTime.now());
        ks.setReason(reason);
        ks.setRestoredBy(null);
        ks.setRestoredAt(null);
        ks.setUpdatedAt(OffsetDateTime.now());
        FxKillSwitchEntity saved = repository.save(ks);
        metrics.incrementKillSwitchActivation(scopeType, productLine);
        eventPublisher.publish(new FxKillSwitchChangedEvent(
                productLine, scopeType, scenario, pair,
                true, reason, triggeredBy, null));
        return saved;
    }

    /** Legacy overload — PRODUCT_LINE scope */
    @Transactional
    public FxKillSwitchEntity activate(String productLine, String triggeredBy, String reason) {
        return activate(productLine, "PRODUCT_LINE", null, null, triggeredBy, reason);
    }

    /** Called automatically by FxQuoteService when BLACK_SWAN is detected. */
    @Transactional
    public FxKillSwitchEntity activateByBlackSwan(String productLine, BigDecimal volatilityBps) {
        FxKillSwitchEntity ks = getByProductLine(productLine);
        ks.setActive(true);
        ks.setTriggerType("AUTO_BLACK_SWAN");
        ks.setTriggeredBy("system");
        ks.setTriggeredAt(OffsetDateTime.now());
        ks.setReason("Black Swan auto-trigger: volatility_bps=" + volatilityBps);
        ks.setVolatilityBpsAtTrigger(volatilityBps);
        ks.setRestoredBy(null);
        ks.setRestoredAt(null);
        ks.setUpdatedAt(OffsetDateTime.now());
        FxKillSwitchEntity saved = repository.save(ks);
        metrics.incrementKillSwitchActivation("AUTO_BLACK_SWAN", productLine);
        return saved;
    }

    @Transactional
    public FxKillSwitchEntity restore(String productLine, String restoredBy) {
        FxKillSwitchEntity ks = getByProductLine(productLine);
        return restoreInternal(ks, restoredBy);
    }

    @Transactional
    public FxKillSwitchEntity restore(String productLine, String scopeType,
                                      String scenario, String pair, String restoredBy) {
        FxKillSwitchEntity ks = getByScope(productLine, scopeType, scenario, pair);
        return restoreInternal(ks, restoredBy);
    }

    private FxKillSwitchEntity restoreInternal(FxKillSwitchEntity ks, String restoredBy) {
        if (!ks.isActive()) {
            throw new ApiException("FX_KILL_SWITCH_NOT_ACTIVE",
                    "kill-switch for " + ks.getProductLine() + " is already inactive");
        }
        ks.setActive(false);
        ks.setRestoredBy(restoredBy);
        ks.setRestoredAt(OffsetDateTime.now());
        ks.setUpdatedAt(OffsetDateTime.now());
        FxKillSwitchEntity saved = repository.save(ks);
        eventPublisher.publish(new FxKillSwitchChangedEvent(
                ks.getProductLine(), ks.getScopeType(), ks.getScenario(), ks.getPair(),
                false, "restored", restoredBy, null));
        return saved;
    }

    private java.util.Optional<FxKillSwitchEntity> findByScope(String productLine, String scopeType,
                                                               String scenario, String pair) {
        String normalizedScope = scopeType != null ? scopeType.toUpperCase() : "PRODUCT_LINE";
        if ("GLOBAL".equals(normalizedScope) || "PRODUCT_LINE".equals(normalizedScope)) {
            return repository.findByProductLineAndScopeTypeAndScenarioIsNullAndPairIsNull(productLine, normalizedScope);
        }
        return repository.findByProductLineAndScopeTypeAndScenarioAndPair(
                productLine, normalizedScope, scenario, pair);
    }
}
