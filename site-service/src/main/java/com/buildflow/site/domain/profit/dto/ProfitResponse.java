package com.buildflow.site.domain.profit.dto;

import com.buildflow.site.domain.profit.entity.SiteProfit;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class ProfitResponse {

    private Long siteId;
    /** 참고값: 확정 견적 합계. 손익 매출은 totalSalesAmount(매출 세금계산서 공급가액 합계)다. */
    private BigDecimal totalEstimateAmount;
    private BigDecimal totalSalesAmount;
    private BigDecimal totalPurchaseAmount;
    private BigDecimal margin;
    private BigDecimal marginRate;

    public static ProfitResponse from(SiteProfit profit) {
        return ProfitResponse.builder()
                .siteId(profit.getSiteId())
                .totalEstimateAmount(profit.getTotalEstimateAmount())
                .totalSalesAmount(profit.getTotalSalesAmount())
                .totalPurchaseAmount(profit.getTotalPurchaseAmount())
                .margin(profit.getMargin())
                .marginRate(profit.getMarginRate())
                .build();
    }

    public static ProfitResponse empty(Long siteId) {
        return ProfitResponse.builder()
                .siteId(siteId)
                .totalEstimateAmount(BigDecimal.ZERO)
                .totalSalesAmount(BigDecimal.ZERO)
                .totalPurchaseAmount(BigDecimal.ZERO)
                .margin(BigDecimal.ZERO)
                .marginRate(BigDecimal.ZERO)
                .build();
    }
}
