package com.buildflow.estimate.domain.draft.service;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 과거 견적 품목 한 줄(단가 사전의 원천). JPQL 생성자 표현식으로 바로 읽는다. */
public record ItemPriceRow(
        Long estimateId,
        LocalDate estimateDate,
        String itemName,
        String unit,
        BigDecimal unitPrice
) {
}
