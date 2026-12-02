package com.buildflow.estimate.domain.draft.service;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 같은 품목(정규화 키 기준)의 과거 단가 요약. 최근 단가와 그 출처 견적, 전체 범위·건수를 함께 둔다.
 *
 * @param itemName          가장 최근 견적의 원래 품목 표기
 * @param unit              가장 최근 견적의 단위 표기
 * @param latestUnitPrice   가장 최근(견적일 → id 순) 단가
 * @param latestEstimateId  그 단가가 나온 견적 id
 * @param latestEstimateDate 그 견적의 견적일
 * @param minUnitPrice      과거 최저 단가
 * @param maxUnitPrice      과거 최고 단가
 * @param count             과거 등장 횟수(품목 줄 수)
 */
public record PriceReference(
        String itemName,
        String unit,
        BigDecimal latestUnitPrice,
        Long latestEstimateId,
        LocalDate latestEstimateDate,
        BigDecimal minUnitPrice,
        BigDecimal maxUnitPrice,
        int count
) {
}
