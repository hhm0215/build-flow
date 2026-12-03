package com.buildflow.estimate.domain.export.dto;

import com.buildflow.estimate.domain.estimate.dto.EstimateItemResponse;

import java.math.BigDecimal;
import java.util.List;

/**
 * 엑셀 다시 올리기 미리보기. 저장은 하지 않으며, 화면이 확인 후 기존 견적 수정 API로 반영한다.
 *
 * @param editable       작성 중(DRAFT) 견적이라 바로 반영할 수 있는지
 * @param versionChanged 내려받은 뒤 사이트에서 견적이 먼저 바뀌었는지(덮어쓰기 주의)
 * @param errors         있으면 반영 불가(행 번호와 이유)
 * @param warnings       반영은 되지만 확인할 것(빈 단위·금액 불일치 등)
 */
public record XlsxSyncPreviewResponse(
        Long estimateId,
        String title,
        String status,
        boolean editable,
        boolean versionChanged,
        List<Item> items,
        List<EstimateItemResponse> currentItems,
        BigDecimal currentTotal,
        BigDecimal newTotal,
        List<String> errors,
        List<String> warnings
) {
    public record Item(int excelRow, String itemName, String size, String unit, BigDecimal quantity, BigDecimal unitPrice,
                       BigDecimal amount, String note) {
    }
}
