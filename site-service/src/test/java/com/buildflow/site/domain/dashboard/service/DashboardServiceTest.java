package com.buildflow.site.domain.dashboard.service;

import com.buildflow.site.domain.dashboard.dto.DashboardStatsResponse;
import com.buildflow.site.domain.dashboard.dto.DashboardStatsResponse.SiteProfitSummary;
import com.buildflow.site.domain.dashboard.dto.DashboardSummaryResponse;
import com.buildflow.site.domain.profit.entity.SiteProfit;
import com.buildflow.site.domain.profit.repository.SiteProfitRepository;
import com.buildflow.site.domain.site.entity.Site;
import com.buildflow.site.domain.site.entity.SiteStatus;
import com.buildflow.site.domain.site.repository.SiteRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** 대시보드 전체 손익은 현장별 손익 합계로 계산하고, 손익 기록이 없는 현장은 0으로 보여 준다. */
class DashboardServiceTest {

    private final SiteRepository sites = mock(SiteRepository.class);
    private final SiteProfitRepository profits = mock(SiteProfitRepository.class);
    private final OllamaService ollama = mock(OllamaService.class);
    private final DashboardService service = new DashboardService(sites, profits, ollama);

    private static Site site(long id, String name, SiteStatus status) {
        Site site = Site.builder().siteName(name).build();
        ReflectionTestUtils.setField(site, "id", id);
        site.changeStatus(status);
        return site;
    }

    private static Site archived(long id, String name, SiteStatus status) {
        Site site = site(id, name, status);
        site.archive(LocalDateTime.of(2026, 11, 1, 9, 0));
        return site;
    }

    /** 매출(세금계산서)과 참고용 견적을 같은 금액으로 둔 현장 손익. */
    private static SiteProfit profit(long siteId, String sales, String purchase) {
        SiteProfit profit = SiteProfit.builder().siteId(siteId).build();
        profit.addEstimateAmount(new BigDecimal(sales));
        profit.adjustSalesAmount(new BigDecimal(sales));
        profit.adjustPurchaseAmount(new BigDecimal(purchase));
        return profit;
    }

    private static SiteProfit estimateOnly(long siteId, String estimate, String purchase) {
        SiteProfit profit = SiteProfit.builder().siteId(siteId).build();
        profit.addEstimateAmount(new BigDecimal(estimate));
        profit.adjustPurchaseAmount(new BigDecimal(purchase));
        return profit;
    }

    @Test
    void 매출은_세금계산서_기준이고_계산서_없는_현장은_마진_합계에서_빠진다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(
                site(2, "견적만현장", SiteStatus.IN_PROGRESS),
                site(1, "계산서현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenReturn(List.of(
                estimateOnly(2, "5000", "1000"),
                profit(1, "2000", "1500")));

        DashboardStatsResponse stats = service.getStats();

        assertThat(stats.getTotalSalesAmount()).isEqualByComparingTo("2000");
        assertThat(stats.getInvoicedSiteCount()).isEqualTo(1);
        assertThat(stats.getTotalEstimateAmount()).isEqualByComparingTo("7000");
        assertThat(stats.getTotalPurchaseAmount()).isEqualByComparingTo("2500");
        assertThat(stats.getTotalMargin()).isEqualByComparingTo("500");
        assertThat(stats.getAverageMarginRate()).isEqualByComparingTo("25.00");
        SiteProfitSummary estimateOnlySite = stats.getSiteProfits().get(0);
        assertThat(estimateOnlySite.getSiteName()).isEqualTo("견적만현장");
        assertThat(estimateOnlySite.getSalesAmount()).isEqualByComparingTo("0");
        assertThat(estimateOnlySite.getEstimateAmount()).isEqualByComparingTo("5000");
        assertThat(estimateOnlySite.getMargin()).isEqualByComparingTo("-1000");
        assertThat(estimateOnlySite.getMarginRate()).isEqualByComparingTo("0");
    }

    @Test
    void 매입_0원인_계산서_현장은_매출에는_넣고_마진_합계에서는_뺀다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(
                site(2, "매입미입력", SiteStatus.IN_PROGRESS),
                site(1, "정상현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenReturn(List.of(
                profit(2, "3000", "0"),
                profit(1, "1000", "600")));

        DashboardStatsResponse stats = service.getStats();

        assertThat(stats.getTotalSalesAmount()).isEqualByComparingTo("4000");
        assertThat(stats.getInvoicedSiteCount()).isEqualTo(2);
        assertThat(stats.getTotalMargin()).isEqualByComparingTo("400");
        assertThat(stats.getAverageMarginRate()).isEqualByComparingTo("40.00");
    }

    @Test
    void 현장별_손익을_합산하고_가중_평균_마진율을_낸다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(
                site(3, "C현장", SiteStatus.IN_PROGRESS),
                site(2, "B현장", SiteStatus.SETTLING),
                site(1, "A현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenReturn(List.of(
                profit(3, "1000", "600"),
                profit(1, "3000", "3300")));

        DashboardStatsResponse stats = service.getStats();

        assertThat(stats.getTotalSites()).isEqualTo(3);
        assertThat(stats.getSitesByStatus()).isEqualTo(Map.of("IN_PROGRESS", 2, "SETTLING", 1));
        assertThat(stats.getTotalEstimateAmount()).isEqualByComparingTo("4000");
        assertThat(stats.getTotalPurchaseAmount()).isEqualByComparingTo("3900");
        assertThat(stats.getTotalMargin()).isEqualByComparingTo("100");
        assertThat(stats.getTotalSalesAmount()).isEqualByComparingTo("4000");
        assertThat(stats.getInvoicedSiteCount()).isEqualTo(2);
        // 단순 평균((40 + -10) / 2 = 15)이 아니라 총마진/총매출 = 2.50
        assertThat(stats.getAverageMarginRate()).isEqualByComparingTo("2.50");
        assertThat(stats.getSiteProfits()).extracting(SiteProfitSummary::getSiteName)
                .containsExactly("C현장", "B현장", "A현장");
        SiteProfitSummary noProfit = stats.getSiteProfits().get(1);
        assertThat(noProfit.getEstimateAmount()).isEqualByComparingTo("0");
        assertThat(noProfit.getMargin()).isEqualByComparingTo("0");
        assertThat(noProfit.getMarginRate()).isEqualByComparingTo("0");
        assertThat(stats.getSiteProfits().get(2).getMargin()).isEqualByComparingTo("-300");
    }

    @Test
    void 수주_전_현장의_손익은_전체_합계에서_빼고_목록에는_남긴다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(
                site(2, "입찰현장", SiteStatus.BIDDING),
                site(1, "A현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenReturn(List.of(
                profit(2, "5000", "0"),
                profit(1, "1000", "800")));

        DashboardStatsResponse stats = service.getStats();

        assertThat(stats.getTotalEstimateAmount()).isEqualByComparingTo("1000");
        assertThat(stats.getTotalPurchaseAmount()).isEqualByComparingTo("800");
        assertThat(stats.getTotalMargin()).isEqualByComparingTo("200");
        assertThat(stats.getAverageMarginRate()).isEqualByComparingTo("20.00");
        assertThat(stats.getSitesByStatus()).isEqualTo(Map.of("BIDDING", 1, "IN_PROGRESS", 1));
        assertThat(stats.getSiteProfits().get(0).getEstimateAmount()).isEqualByComparingTo("5000");
    }

    @Test
    void 현장이_없거나_매출_계산서가_없으면_마진_합계와_마진율은_0이다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());
        when(profits.findBySiteIdIn(any())).thenReturn(List.of());

        DashboardStatsResponse empty = service.getStats();

        assertThat(empty.getTotalSites()).isZero();
        assertThat(empty.getSitesByStatus()).isEmpty();
        assertThat(empty.getAverageMarginRate()).isEqualByComparingTo("0");

        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(site(1, "A현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenReturn(List.of(profit(1, "0", "500")));

        DashboardStatsResponse loss = service.getStats();

        // 매출 계산서가 없는 현장의 매입은 손실처럼 보이므로 마진 합계에 넣지 않는다
        assertThat(loss.getTotalMargin()).isEqualByComparingTo("0");
        assertThat(loss.getTotalPurchaseAmount()).isEqualByComparingTo("500");
        assertThat(loss.getAverageMarginRate()).isEqualByComparingTo("0");
    }

    @Test
    void 현장이_없으면_모델을_부르지_않고_결정적_안내를_준다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());
        when(profits.findBySiteIdIn(any())).thenReturn(List.of());

        DashboardSummaryResponse summary = service.getSummary();

        assertThat(summary.getSummary()).isEqualTo(DashboardSummaryFacts.NO_SITE_MESSAGE);
        assertThat(summary.getGeneratedAt()).isNotNull();
        verifyNoInteractions(ollama);
    }

    @Test
    void 매출_계산서_매입이_없는_현장만_있으면_모델을_부르지_않고_손실로_말하지_않는다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(site(1, "[QA] AI 요약 현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenReturn(List.of());

        DashboardSummaryResponse summary = service.getSummary();

        assertThat(summary.getSummary()).startsWith(DashboardSummaryFacts.NO_DATA_MESSAGE_PREFIX).doesNotContain("적자");
        verifyNoInteractions(ollama);
    }

    @Test
    void 데이터가_있으면_서버가_분류한_사실을_모델에_넘기고_생성_시각을_붙인다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(
                site(2, "빈현장", SiteStatus.IN_PROGRESS),
                site(1, "적자현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenReturn(List.of(profit(1, "1000", "1200")));
        when(ollama.generateSummary(any())).thenReturn("요약");

        DashboardSummaryResponse summary = service.getSummary();

        assertThat(summary.getSummary()).isEqualTo("요약");
        assertThat(summary.getGeneratedAt()).isNotNull();
        ArgumentCaptor<DashboardSummaryFacts> captor = ArgumentCaptor.forClass(DashboardSummaryFacts.class);
        verify(ollama).generateSummary(captor.capture());
        DashboardSummaryFacts facts = captor.getValue();
        assertThat(facts.warningSites()).containsExactly("적자현장 (시공 중): 적자 (마진 -200원, 마진율 -20.00%)");
        assertThat(facts.noSalesSites()).containsExactly("빈현장 (시공 중): 매출 계산서·매입 미등록");
    }

    @Test
    void 모델_출력이_검증에_걸리면_서버_결정_문구로_바꾼다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(site(1, "적자현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenReturn(List.of(profit(1, "1000", "1200")));
        when(ollama.generateSummary(any())).thenReturn("적자현장은 마argin율 -20.00%입니다. 지금 따로 조치할 일은 없습니다.");

        DashboardSummaryResponse summary = service.getSummary();

        assertThat(summary.getSummary())
                .startsWith("### 1. 전체 현황")
                .contains("- 적자현장 (시공 중): 적자 (마진 -200원, 마진율 -20.00%)")
                .contains("- 적자현장: 매입 내역과 매출 세금계산서 누락 여부 확인")
                .doesNotContain("argin")
                .doesNotContain("조치할 일은 없습니다");
    }

    @Test
    void 매입_미입력_현장을_매입_0원_마진율_100퍼센트로_쓴_출력은_서버_결정_문구로_바꾼다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(
                site(2, "견적만현장", SiteStatus.COMPLETED),
                site(1, "정상현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenReturn(List.of(profit(2, "3000", "0"), profit(1, "1000", "600")));
        when(ollama.generateSummary(any()))
                .thenReturn("합계 매입 600원, 마진율 70.00%입니다. 견적만현장 (완료)은 매입 0원입니다. 주의할 현장이 없습니다.");

        String summary = service.getSummary().getSummary();

        assertThat(summary)
                .startsWith("### 1. 전체 현황")
                .contains("- 합계(수주 전 제외): 매출(세금계산서) 4,000원, 매입 600원")
                .contains("- 마진(매출 계산서·매입 입력 현장 1개 기준): 매출 1,000원, 매입 600원, 마진 400원, 마진율 40.00%")
                .contains("- 매입 미입력 1개 현장은 마진율 계산에서 제외")
                .contains("- 매입 입력 필요(1개)")
                .doesNotContain("70.00%")
                .doesNotContain("주의할 현장이 없습니다");
    }

    @Test
    void 모델_출력이_검증을_통과하면_그대로_쓴다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(site(1, "Alpha현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenReturn(List.of(profit(1, "1000", "600")));
        String output = "Alpha현장 (시공 중)은 마진 400원, 마진율 40.00%로 정상입니다. 지금 따로 조치할 일은 없습니다.";
        when(ollama.generateSummary(any())).thenReturn(output);

        assertThat(service.getSummary().getSummary()).isEqualTo(output);
    }
    @Test
    void 보관_현장은_기본_대시보드_집계와_현장별_목록에서_빠진다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(
                archived(2, "테스트현장", SiteStatus.COMPLETED),
                site(1, "A현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenAnswer(inv -> {
            Collection<Long> ids = inv.getArgument(0);
            return Stream.of(profit(2, "9000", "1000"), profit(1, "1000", "800"))
                    .filter(p -> ids.contains(p.getSiteId()))
                    .toList();
        });

        DashboardStatsResponse stats = service.getStats();

        assertThat(stats.getTotalSites()).isEqualTo(1);
        assertThat(stats.getSitesByStatus()).isEqualTo(Map.of("IN_PROGRESS", 1));
        assertThat(stats.getTotalEstimateAmount()).isEqualByComparingTo("1000");
        assertThat(stats.getTotalPurchaseAmount()).isEqualByComparingTo("800");
        assertThat(stats.getAverageMarginRate()).isEqualByComparingTo("20.00");
        assertThat(stats.getSiteProfits()).extracting(SiteProfitSummary::getSiteName).containsExactly("A현장");
        assertThat(service.getStats(false).getTotalSites()).isEqualTo(1);
    }

    @Test
    void 보관_포함_파라미터면_보관_현장도_집계한다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(
                archived(2, "테스트현장", SiteStatus.COMPLETED),
                site(1, "A현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenReturn(List.of(profit(2, "9000", "1000"), profit(1, "1000", "800")));

        DashboardStatsResponse stats = service.getStats(true);

        assertThat(stats.getTotalSites()).isEqualTo(2);
        assertThat(stats.getSitesByStatus()).isEqualTo(Map.of("COMPLETED", 1, "IN_PROGRESS", 1));
        assertThat(stats.getTotalEstimateAmount()).isEqualByComparingTo("10000");
        assertThat(stats.getTotalPurchaseAmount()).isEqualByComparingTo("1800");
        assertThat(stats.getSiteProfits()).extracting(SiteProfitSummary::getSiteName).containsExactly("테스트현장", "A현장");
    }

    @Test
    void AI_요약_사실에서_보관_현장을_뺀다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(
                archived(2, "보관적자현장", SiteStatus.IN_PROGRESS),
                site(1, "적자현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenAnswer(inv -> {
            Collection<Long> ids = inv.getArgument(0);
            return Stream.of(profit(2, "1000", "5000"), profit(1, "1000", "1200"))
                    .filter(p -> ids.contains(p.getSiteId()))
                    .toList();
        });
        when(ollama.generateSummary(any())).thenReturn("요약");

        service.getSummary();

        ArgumentCaptor<DashboardSummaryFacts> captor = ArgumentCaptor.forClass(DashboardSummaryFacts.class);
        verify(ollama).generateSummary(captor.capture());
        DashboardSummaryFacts facts = captor.getValue();
        assertThat(facts.warningSites()).containsExactly("적자현장 (시공 중): 적자 (마진 -200원, 마진율 -20.00%)");
        assertThat(facts.toString()).doesNotContain("보관적자현장");
    }

    @Test
    void 보관_현장만_있으면_현장_없음_안내를_주고_모델을_부르지_않는다() {
        when(sites.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(archived(1, "테스트현장", SiteStatus.IN_PROGRESS)));
        when(profits.findBySiteIdIn(any())).thenReturn(List.of());

        assertThat(service.getSummary().getSummary()).isEqualTo(DashboardSummaryFacts.NO_SITE_MESSAGE);
        verifyNoInteractions(ollama);
    }
}
