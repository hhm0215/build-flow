package com.buildflow.estimate.domain.export.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 양식에 채울 견적 내용과 다시 올리기용 표식(견적 id·버전). */
public record ExportData(
        Long estimateId,
        LocalDateTime estimateUpdatedAt,
        LocalDate estimateDate,
        String recipient,
        String siteName,
        List<ExportItem> items
) {
}
