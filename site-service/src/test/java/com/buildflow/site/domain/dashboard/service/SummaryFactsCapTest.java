package com.buildflow.site.domain.dashboard.service;

import com.buildflow.site.domain.dashboard.dto.DashboardStatsResponse;
import com.buildflow.site.domain.dashboard.dto.DashboardStatsResponse.SiteProfitSummary;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 현장이 많을 때 프롬프트 사실 목록 상한: 주의 현장은 전부, 그 외 목록은 금액 큰 순 상위 N개 + 서버 계산 "외 N개(합계)".
 * 값은 모두 합성이다.
 */
class SummaryFactsCapTest {

    private static final int COUNT = 200;

    /**
     * i % 5 == 0, 1 → 손익 평가(견적 (i+1)백만 원). 그중 i % 20 == 0 적자(매입 = 견적 + 10만), i % 20 == 5 저마진(5%), 나머지 30%.
     * i % 5 == 2 → 매입 미입력, 3 → 견적 미등록(홀수 i만 매입 i만 원), 4 → 수주 전.
     */
    private static BigDecimal estimate(int i) {
        return i % 5 == 3 ? BigDecimal.ZERO : BigDecimal.valueOf(1_000_000L * (i + 1));
    }

    private static BigDecimal purchase(int i) {
        BigDecimal e = estimate(i);
        return switch (i % 5) {
            case 0, 1 -> i % 20 == 0 ? e.add(BigDecimal.valueOf(100_000))
                    : i % 20 == 5 ? e.multiply(new BigDecimal("0.95")) : e.multiply(new BigDecimal("0.7"));
            case 3 -> i % 2 == 1 ? BigDecimal.valueOf(10_000L * i) : BigDecimal.ZERO;
            default -> BigDecimal.ZERO;
        };
    }

    private static DashboardSummaryFacts synthetic() {
        List<SiteProfitSummary> sites = new ArrayList<>();
        for (int i = 0; i < COUNT; i++) {
            BigDecimal e = estimate(i);
            BigDecimal p = purchase(i);
            BigDecimal m = e.subtract(p);
            BigDecimal r = e.signum() == 0 ? BigDecimal.ZERO
                    : m.multiply(BigDecimal.valueOf(100)).divide(e, 2, RoundingMode.HALF_UP);
            sites.add(SiteProfitSummary.builder().siteName("합성현장" + i)
                    .status(i % 5 == 4 ? "BIDDING" : "IN_PROGRESS")
                    .estimateAmount(e).salesAmount(e).purchaseAmount(p).margin(m).marginRate(r).build());
        }
        BigDecimal totalEstimate = sum(i -> i % 5 != 4, false);
        BigDecimal totalPurchase = sum(i -> i % 5 != 4, true);
        return DashboardSummaryFacts.from(DashboardStatsResponse.builder()
                .totalSites(COUNT)
                .sitesByStatus(Map.of("BIDDING", 40, "IN_PROGRESS", 160))
                .totalEstimateAmount(totalEstimate).totalSalesAmount(totalEstimate).totalPurchaseAmount(totalPurchase)
                .totalMargin(totalEstimate.subtract(totalPurchase))
                .siteProfits(sites)
                .build());
    }

    private static BigDecimal sum(IntPredicate filter, boolean purchase) {
        return IntStream.range(0, COUNT).filter(filter)
                .mapToObj(i -> purchase ? purchase(i) : estimate(i))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** 기준 금액 큰 순 상위 10개를 뺀 나머지 현장 번호. */
    private static List<Integer> overflow(IntPredicate filter, Comparator<Integer> byAmountDesc) {
        return IntStream.range(0, COUNT).filter(filter).boxed()
                .sorted(byAmountDesc)
                .skip(DashboardSummaryFacts.PROMPT_LIST_LIMIT)
                .toList();
    }

    private static BigDecimal total(List<Integer> ids, boolean purchase) {
        return ids.stream().map(i -> purchase ? purchase(i) : estimate(i)).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String won(BigDecimal amount) {
        return DashboardSummaryFacts.won(amount);
    }

    @Test
    void 현장_200개여도_프롬프트는_상한_이내이고_섹션당_상위_10개와_외_N개_한_줄만_적는다() {
        DashboardSummaryFacts facts = synthetic();
        String prompt = facts.toPrompt();

        // 상한 적용 전 같은 입력의 프롬프트는 13,353자였다.
        assertThat(prompt.length()).isLessThan(5_000);
        assertThat(facts.evaluatedSites()).hasSize(80);
        assertThat(facts.noPurchaseSites()).hasSize(40);
        assertThat(facts.noSalesSites()).hasSize(40);
        assertThat(facts.biddingSites()).hasSize(40);
        assertThat(facts.promptSections().evaluatedSites()).hasSize(11);
        assertThat(facts.promptSections().noPurchaseSites()).hasSize(11);
        assertThat(facts.promptSections().noSalesSites()).hasSize(11);
        assertThat(facts.promptSections().biddingSites()).hasSize(11);
        // 금액 큰 순: 견적이 가장 큰 평가 현장(196)이 먼저, 가장 작은 현장(0)은 잘린다.
        assertThat(facts.promptSections().evaluatedSites().get(0)).startsWith("합성현장196 (시공 중)");
        assertThat(prompt).doesNotContain("합성현장1 (시공 중): 매출");
        // 개수·합계 문장은 기존 서버 문구 그대로 전체 기준이다.
        assertThat(prompt)
                .contains("- 손익 평가 대상 현장: 80개 (매입 미입력 40개, 매출 계산서 미발행 40개, 수주 전 40개는 평가 제외)")
                .contains("- 매입 미입력 40개 현장은 마진율 계산에서 제외");
    }

    @Test
    void 적자_저마진_주의_현장과_그_할_일은_잘리지_않는다() {
        DashboardSummaryFacts facts = synthetic();
        String prompt = facts.toPrompt();

        assertThat(facts.warningSites()).hasSize(20);
        for (int i = 0; i < COUNT; i += 20) {
            assertThat(prompt)
                    .contains("- 합성현장" + i + " (시공 중): 적자 (마진 -100,000원")
                    .contains("- 합성현장" + i + ": 매입 내역과 매출 세금계산서 누락 여부 확인");
            assertThat(prompt)
                    .contains("- 합성현장" + (i + 5) + " (시공 중): 저마진 (마진율 5.00%")
                    .contains("- 합성현장" + (i + 5) + ": 남은 매입 계획과 마진 확인");
        }
        assertThat(facts.promptSections().nextActions())
                .hasSize(20 + 1 + 10 + 1)
                .contains("매입 입력 필요(40개)")
                .endsWith("외 30개 현장 매출 세금계산서 연결");
        // 결정 문구용 전체 할 일은 줄이지 않는다.
        assertThat(facts.nextActions()).hasSize(20 + 1 + 40);
    }

    @Test
    void 외_N개_한_줄의_개수와_합계는_잘린_현장만으로_서버가_계산한다() {
        String prompt = synthetic().toPrompt();

        List<Integer> evaluated = overflow(i -> i % 5 <= 1, Comparator.comparing(SummaryFactsCapTest::estimate).reversed());
        List<Integer> noPurchase = overflow(i -> i % 5 == 2, Comparator.comparing(SummaryFactsCapTest::estimate).reversed());
        List<Integer> noEstimate = overflow(i -> i % 5 == 3, Comparator.comparing(SummaryFactsCapTest::purchase).reversed());
        List<Integer> bidding = overflow(i -> i % 5 == 4, Comparator.comparing(SummaryFactsCapTest::estimate).reversed());

        assertThat(evaluated).hasSize(70);
        assertThat(prompt)
                .contains("- 외 70개 (매출 합계 " + won(total(evaluated, false))
                        + ", 매입 합계 " + won(total(evaluated, true)) + ")\n")
                .contains("- 외 30개 (매출 합계 " + won(total(noPurchase, false)) + ", 매입 미입력)\n")
                .contains("- 외 30개 (매출 계산서 미발행, 등록된 매입 합계 " + won(total(noEstimate, true)) + ")\n")
                .contains("- 외 30개 (계약 전 견적 합계 " + won(total(bidding, false)) + ")\n");
        // 손으로 계산한 값과 대조: 매입 미입력 i = 2, 7, ..., 147 → Σ(i+1)백만 = 30×(3+148)/2 = 2,265백만.
        assertThat(won(total(noPurchase, false))).isEqualTo("2,265,000,000원");
        assertThat(prompt).contains("- 외 30개 (매출 합계 2,265,000,000원, 매입 미입력)");
    }

    @Test
    void 가드는_외_N개_합계를_허용하고_잘린_현장의_개별_금액은_새_숫자로_막는다() {
        DashboardSummaryFacts facts = synthetic();
        String good = """
                ### 1. 전체 현황
                전체 현장 200개 중 손익 평가 대상은 80개입니다.

                ### 2. 손익
                매입 미입력 현장은 합성현장197 (시공 중) 외 30개 (매출 합계 2,265,000,000원)입니다.

                ### 3. 주의 현장
                - 합성현장0 (시공 중): 적자 (마진 -100,000원, 마진율 -10.00%)

                ### 4. 다음 할 일
                - 합성현장0: 매입 내역과 매출 세금계산서 누락 여부 확인
                - 외 30개 현장 매출 세금계산서 연결
                """;

        assertThat(SummaryOutputGuard.violations(good, facts)).isEmpty();
        // 잘린 매입 미입력 현장 합성현장2의 견적(3,000,000원)은 프롬프트에 없어 모델이 알 수 없는 숫자다.
        assertThat(facts.toPrompt()).doesNotContain(" 3,000,000원");
        assertThat(SummaryOutputGuard.violations(good + "\n합성현장2 (시공 중)은 견적 3,000,000원입니다.", facts))
                .containsExactly(SummaryOutputGuard.NEW_NUMBER);
        // 합계를 바꿔 옮기면 걸린다.
        assertThat(SummaryOutputGuard.violations(good.replace("2,265,000,000원", "2,266,000,000원"), facts))
                .containsExactly(SummaryOutputGuard.NEW_NUMBER);
        // 전체 목록을 쓰는 서버 결정 문구도 스스로 검증을 통과한다.
        assertThat(SummaryOutputGuard.violations(facts.deterministicSummary(), facts)).isEmpty();
    }

    @Test
    void 잘린_현장명의_영문도_알려진_현장명이라_외국_문자로_막지_않는다() {
        List<SiteProfitSummary> sites = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            sites.add(SiteProfitSummary.builder().siteName("Block" + (char) ('A' + i) + " 현장").status("IN_PROGRESS")
                    .estimateAmount(BigDecimal.ZERO).salesAmount(BigDecimal.ZERO).purchaseAmount(BigDecimal.ZERO)
                    .margin(BigDecimal.ZERO).marginRate(BigDecimal.ZERO).build());
        }
        DashboardSummaryFacts facts = DashboardSummaryFacts.from(DashboardStatsResponse.builder()
                .totalSites(12).sitesByStatus(Map.of("IN_PROGRESS", 12)).siteProfits(sites).build());

        // 같은 금액(0)은 입력 순서를 지켜 마지막 두 현장(BlockK·BlockL)이 잘린다.
        assertThat(facts.toPrompt()).doesNotContain("BlockK").contains("- 외 2개 (매출 계산서·매입 미등록)");
        assertThat(SummaryOutputGuard.violations(facts.deterministicSummary(), facts)).isEmpty();
        assertThat(SummaryOutputGuard.violations("- BlockK 현장: 매출 세금계산서 연결", facts)).isEmpty();
    }
}
