package com.paytend.l4pc.fx.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface FxKillSwitchRepository extends JpaRepository<FxKillSwitchEntity, String> {

    Optional<FxKillSwitchEntity> findByProductLine(String productLine);

    Optional<FxKillSwitchEntity> findByProductLineAndScopeTypeAndScenarioAndPair(
            String productLine, String scopeType, String scenario, String pair);

    Optional<FxKillSwitchEntity> findByProductLineAndScopeTypeAndScenarioIsNullAndPairIsNull(
            String productLine, String scopeType);

    List<FxKillSwitchEntity> findAllByOrderByProductLineAsc();

    /** Find all active kill switches that could apply to the given context */
    @Query("SELECT k FROM FxKillSwitchEntity k WHERE k.active = true AND ("
            + "k.scopeType = 'GLOBAL' "
            + "OR (k.scopeType = 'PRODUCT_LINE' AND k.productLine = :productLine) "
            + "OR (k.scopeType = 'SCENARIO' AND k.productLine = :productLine AND k.scenario = :scenario) "
            + "OR (k.scopeType = 'PAIR' AND k.productLine = :productLine AND k.pair = :pair))")
    List<FxKillSwitchEntity> findActiveByScope(String productLine, String scenario, String pair);
}
