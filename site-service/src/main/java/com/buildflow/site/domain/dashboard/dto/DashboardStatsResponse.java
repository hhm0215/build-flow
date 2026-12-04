package com.buildflow.site.domain.dashboard.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Builder
public class DashboardStatsResponse {

    private int totalSites;
    private Map<String, Integer> sitesByStatus;
    /** 참고값: 수주 전 제외 확정 견적 합계. */
    private BigDecimal totalEstimateAmount;
    /** 매출 = 수주 전 제외 현장의 매출 세금계산서 공급가액 합계. */
    private BigDecimal totalSalesAmount;
    /** 수주 전 제외 현장 중 매출 세금계산서가 있는 현장 수. 마진 합계·평균 마진율의 기준이다. */
    private int invoicedSiteCount;
    private BigDecimal totalPurchaseAmount;
    /**
     * 매출 계산서·매입이 모두 있는 현장만의 Σ(매출 − 매입). 계산서 없는 현장의 매입은 손실처럼, 매입 0원 현장은
     * 마진율 100%처럼 보이므로 뺀다(화면 evaluateMargin·AI 요약과 같은 기준).
     */
    private BigDecimal totalMargin;
    private BigDecimal averageMarginRate;
    private List<SiteProfitSummary> siteProfits;

    @Getter
    @Builder
    public static class SiteProfitSummary {
        private Long siteId;
        private String siteName;
        private String status;
        private BigDecimal estimateAmount;
        private BigDecimal salesAmount;
        private BigDecimal purchaseAmount;
        private BigDecimal margin;
        private BigDecimal marginRate;
    }
}
