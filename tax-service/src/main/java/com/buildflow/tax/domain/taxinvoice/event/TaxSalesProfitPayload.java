package com.buildflow.tax.domain.taxinvoice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 현장 매출(손익) 이벤트 payload. site-service가 계산서별 최신 revision만 반영한다.
 *
 * <p>salesAmount는 이 revision 시점에 손익 매출로 잡을 공급가액(부가세 제외)이다. 매입 계산서로 바뀐 경우 0,
 * 삭제 이벤트는 삭제 직전 공급가액을 담되 site-service가 기여분을 0으로 만든다.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxSalesProfitPayload {

    private Long taxInvoiceId;
    private Long siteId;
    private Long revision;
    private BigDecimal salesAmount;
}
