package com.buildflow.estimate.domain.export.dto;

import com.buildflow.estimate.domain.export.entity.EstimateExportTemplate;

import java.time.LocalDateTime;

/** 등록된 회사 견적서 양식 정보. itemCapacity는 늘리지 않고 들어가는 품목 줄 수(넘으면 행을 늘림). */
public record ExportTemplateResponse(String fileName, String sha256, Long fileSize, Integer itemCapacity, LocalDateTime uploadedAt) {

    public static ExportTemplateResponse from(EstimateExportTemplate t) {
        return new ExportTemplateResponse(t.getOriginalFileName(), t.getSha256(), t.getFileSize(), t.getItemCapacity(), t.getCreatedAt());
    }
}
