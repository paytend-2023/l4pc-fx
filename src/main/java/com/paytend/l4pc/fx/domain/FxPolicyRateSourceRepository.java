package com.paytend.l4pc.fx.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FxPolicyRateSourceRepository extends JpaRepository<FxPolicyRateSourceEntity, String> {

    List<FxPolicyRateSourceEntity> findByPolicyIdOrderByPriorityAscProviderAsc(String policyId);

    List<FxPolicyRateSourceEntity> findByPolicyIdInOrderByPolicyIdAscPriorityAscProviderAsc(java.util.Collection<String> policyIds);

    void deleteByPolicyId(String policyId);
}
