package com.buildflow.estimate.domain.draft.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 사진 견적 초안의 품목 한 줄. 단가가 어디서 왔는지와 과거 단가 범위를 함께 내려 사람이 확인하게 한다.
 *
 * @param itemName           견적에 쓸 품목명(200자 이하)
 * @param size               사이즈·규격(회사 양식 "사이즈" 칸, 100자 이하, 없으면 null)
 * @param unit               단위(20자 이하, 모르면 "식")
 * @param quantity           수량(소수 2자리, 안 보이면 1)
 * @param unitPrice          단가(원 단위 정수, 근거가 없으면 0)
 * @param amount             수량 × 단가
 * @param priceSource        PHOTO(사진 값) / HISTORY(과거 견적) / NONE(근거 없음, 직접 입력 필요)
 * @param matchType          과거 견적과 맞춘 방식 EXACT / SIMILAR, 맞춘 기록이 없으면 null
 * @param referenceItemName  맞춘 과거 품목의 원래 표기
 * @param referenceEstimateId 참고한 과거 견적 id
 * @param referenceDate      참고한 과거 견적일
 * @param historyMinUnitPrice 과거 최저 단가
 * @param historyMaxUnitPrice 과거 최고 단가
 * @param historyCount       과거 등장 횟수
 */
public record PhotoDraftItemResponse(
        String itemName,
        String size,
        String unit,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal amount,
        PriceSource priceSource,
        String matchType,
        String referenceItemName,
        Long referenceEstimateId,
        LocalDate referenceDate,
        BigDecimal historyMinUnitPrice,
        BigDecimal historyMaxUnitPrice,
        Integer historyCount
) {

    public enum PriceSource {
        PHOTO,
        HISTORY,
        NONE
    }
}
