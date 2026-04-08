package com.paytend.l4pc.fx.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FxPricingPolicyRepository extends JpaRepository<FxPricingPolicyEntity, String> {

    @Query("SELECT COALESCE(MAX(p.version), 0) FROM FxPricingPolicyEntity p " +
           "WHERE p.productLine = :productLine AND p.scenario = :scenario")
    int findMaxVersion(@Param("productLine") String productLine, @Param("scenario") String scenario);

    List<FxPricingPolicyEntity> findByProductLineAndScenarioAndStatus(
            String productLine, String scenario, String status);

    List<FxPricingPolicyEntity> findByProductLineAndStatus(String productLine, String status);

    List<FxPricingPolicyEntity> findAllByOrderByProductLineAscScenarioAscVersionDesc();

    Optional<FxPricingPolicyEntity> findByProductLineAndScenarioAndVersion(
            String productLine, String scenario, int version);

    int countByProductLineAndScenarioAndStatus(String productLine, String scenario, String status);
}
