package com.buildflow.estimate.domain.export.repository;

import com.buildflow.estimate.domain.export.entity.EstimateExportTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EstimateExportTemplateRepository extends JpaRepository<EstimateExportTemplate, Long> {

    Optional<EstimateExportTemplate> findTopByOrderByIdDesc();
}
