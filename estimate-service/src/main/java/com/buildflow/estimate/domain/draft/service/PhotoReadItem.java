package com.buildflow.estimate.domain.draft.service;

import java.math.BigDecimal;

/**
 * 사진에서 읽은 품목 한 줄(모델 출력 그대로). 값이 안 보이면 null이다.
 *
 * @param itemName  품목명
 * @param spec      규격·사이즈(없으면 null)
 * @param unit      단위
 * @param quantity  수량
 * @param unitPrice 사진에 적힌 단가(공내역서처럼 비어 있으면 null)
 */
public record PhotoReadItem(
        String itemName,
        String spec,
        String unit,
        BigDecimal quantity,
        BigDecimal unitPrice
) {
}
