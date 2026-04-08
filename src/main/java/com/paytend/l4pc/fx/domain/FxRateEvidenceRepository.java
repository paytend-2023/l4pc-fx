package com.paytend.l4pc.fx.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FxRateEvidenceRepository extends JpaRepository<FxRateEvidenceEntity, String> {

    List<FxRateEvidenceEntity> findByQuoteIdOrderByProviderAsc(String quoteId);

    List<FxRateEvidenceEntity> findByQuoteIdInOrderByQuoteIdAscProviderAsc(java.util.Collection<String> quoteIds);
}
