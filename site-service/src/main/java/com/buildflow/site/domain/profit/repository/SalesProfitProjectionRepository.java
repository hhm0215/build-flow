package com.buildflow.site.domain.profit.repository;

import com.buildflow.site.domain.profit.entity.SalesProfitProjection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalesProfitProjectionRepository extends JpaRepository<SalesProfitProjection, Long> {
}
