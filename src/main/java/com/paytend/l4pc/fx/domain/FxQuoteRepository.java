package com.paytend.l4pc.fx.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface FxQuoteRepository extends JpaRepository<FxQuoteEntity, String>,
        JpaSpecificationExecutor<FxQuoteEntity> {

    Page<FxQuoteEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<FxQuoteEntity> findByProductLineOrderByCreatedAtDesc(String productLine, Pageable pageable);
}
