package com.paytend.l4pc.fx.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FxPricingTierRepository extends JpaRepository<FxPricingTierEntity, String> {

    List<FxPricingTierEntity> findByPolicyIdOrderByTierOrderAsc(String policyId);

    List<FxPricingTierEntity> findByPolicyIdInOrderByPolicyIdAscTierOrderAsc(java.util.Collection<String> policyIds);

    void deleteByPolicyId(String policyId);
}
