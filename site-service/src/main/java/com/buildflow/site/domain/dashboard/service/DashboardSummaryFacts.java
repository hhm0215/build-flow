package com.buildflow.site.domain.dashboard.service;

import com.buildflow.site.domain.dashboard.dto.DashboardStatsResponse;
import com.buildflow.site.domain.dashboard.dto.DashboardStatsResponse.SiteProfitSummary;
import com.buildflow.site.domain.site.entity.SiteStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * 대시보드 AI 요약에 넘길 사실을 서버가 결정적으로 분류한다. 모델은 이 사실을 문장으로 옮기기만 한다.
 *
 * <ul>
 *   <li>매출은 매출 세금계산서 공급가액 합계다(2026-12-04 사용자 결정, 견적은 매출로 보지 않는다).</li>
 *   <li>수주 전(BIDDING) → 계약 전. 손익 평가에서 뺀다.</li>
 *   <li>매출 합계 0 → 매출 계산서 미발행(데이터 없음). 손익·마진율 평가와 주의 판정에서 뺀다.</li>
 *   <li>매입 합계 0 → 매입 미입력. "매입 0원, 마진율 100%"로 보이지 않게 손익·마진율 평가와 주의 판정에서 뺀다.</li>
 *   <li>그 외 → 마진 &lt; 0이면 적자, 마진율 &lt; 10%면 저마진, 나머지는 정상.</li>
 *   <li>마진·마진율 합계는 손익 평가 대상(매입이 입력된 현장)만으로 서버가 계산한다.</li>
 *   <li>다음 할 일도 적자 → 저마진 → 매입 입력 → 매출 계산서 연결 순으로 서버가 정한다.</li>
 * </ul>
 * 금액·비율은 실행 환경 로케일과 무관하게 Locale.ROOT로 미리 문자열화한다.
 */
public record DashboardSummaryFacts(
        int totalSites,
        String statusCounts,
        List<String> evaluatedSites,
        List<String> warningSites,
        List<String> noSalesSites,
        List<String> noPurchaseSites,
        List<String> biddingSites,
        List<String> nextActions,
        String totalSales,
        String totalPurchase,
        String evaluatedSales,
        String evaluatedPurchase,
        String totalMargin,
        String averageMarginRate,
        boolean hasData,
        List<String> siteNames,
        PromptSections promptSections
) {

    /**
     * 프롬프트 섹션당 개별 나열 상한. 현장이 늘어도 모델 컨텍스트·지연이 커지지 않게 상위 N개만 적고 나머지는 서버가
     * "외 N개(합계 X원)" 한 줄로 줄인다. 적자·저마진 주의 현장과 그 할 일은 자르지 않는다.
     */
    static final int PROMPT_LIST_LIMIT = 10;

    /** 모델 프롬프트용으로 우선순위 정렬·상한 적용을 끝낸 섹션. 레코드의 전체 목록은 결정 문구·검증에 그대로 쓴다. */
    public record PromptSections(
            List<String> evaluatedSites,
            List<String> noPurchaseSites,
            List<String> noSalesSites,
            List<String> biddingSites,
            List<String> nextActions
    ) {
    }

    /** 정렬 기준 금액과 "외 N개" 합계 금액을 함께 든 한 줄. */
    private record Ranked(String line, BigDecimal key, BigDecimal first, BigDecimal second) {
    }

    static final BigDecimal LOW_MARGIN_RATE = BigDecimal.TEN;

    static final String NO_EVALUATED_RATE = "평가 대상 없음";
    static final String NO_PURCHASE_RATE = "매입이 입력된 현장이 없어 마진율을 계산하지 않음";

    static final String NO_SITE_MESSAGE =
            "아직 등록된 현장이 없습니다. 현장을 만들고 매출 세금계산서·매입을 등록하면 손익 요약을 볼 수 있습니다.";
    static final String NO_DATA_MESSAGE_PREFIX = "아직 매출 세금계산서·매입이 등록된 현장이 없습니다.";

    public static DashboardSummaryFacts from(DashboardStatsResponse stats) {
        List<SiteProfitSummary> sites = stats.getSiteProfits() == null ? List.of() : stats.getSiteProfits();
        List<String> evaluated = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        List<String> noSales = new ArrayList<>();
        List<String> noPurchase = new ArrayList<>();
        List<String> bidding = new ArrayList<>();
        List<String> lossActions = new ArrayList<>();
        List<String> lowMarginActions = new ArrayList<>();
        List<String> salesActions = new ArrayList<>();
        List<String> names = new ArrayList<>();
        List<Ranked> rankedEvaluated = new ArrayList<>();
        List<Ranked> rankedNoSales = new ArrayList<>();
        List<Ranked> rankedNoPurchase = new ArrayList<>();
        List<Ranked> rankedBidding = new ArrayList<>();
        List<Ranked> rankedSalesActions = new ArrayList<>();
        boolean hasData = false;
        BigDecimal evaluatedSales = BigDecimal.ZERO;
        BigDecimal evaluatedPurchase = BigDecimal.ZERO;

        for (SiteProfitSummary site : sites) {
            BigDecimal sales = orZero(site.getSalesAmount());
            BigDecimal estimate = orZero(site.getEstimateAmount());
            BigDecimal purchase = orZero(site.getPurchaseAmount());
            BigDecimal margin = orZero(site.getMargin());
            BigDecimal rate = orZero(site.getMarginRate());
            if (sales.signum() != 0 || purchase.signum() != 0) {
                hasData = true;
            }
            if (site.getSiteName() != null && !site.getSiteName().isBlank()) {
                names.add(site.getSiteName());
            }
            String label = site.getSiteName() + " (" + SiteStatus.labelOf(site.getStatus()) + ")";

            if (SiteStatus.BIDDING.name().equals(site.getStatus())) {
                String line = estimate.signum() > 0
                        ? label + ": 계약 전 견적 " + won(estimate)
                        : label + ": 계약 전, 견적 미등록";
                bidding.add(line);
                rankedBidding.add(new Ranked(line, estimate, estimate, BigDecimal.ZERO));
                continue;
            }
            if (sales.signum() <= 0) {
                String line = purchase.signum() == 0
                        ? label + ": 매출 계산서·매입 미등록"
                        : label + ": 매출 계산서 미발행, 매입 " + won(purchase) + " 등록됨";
                String action = site.getSiteName() + ": 매출 세금계산서 연결";
                noSales.add(line);
                salesActions.add(action);
                rankedNoSales.add(new Ranked(line, purchase, purchase, BigDecimal.ZERO));
                rankedSalesActions.add(new Ranked(action, purchase, BigDecimal.ZERO, BigDecimal.ZERO));
                continue;
            }
            if (purchase.signum() == 0) {
                // 매출 계산서만 있고 매입을 아직 넣지 않은 현장. 마진율 100%로 합산하면 손익을 부풀린다.
                String line = label + ": 매출 " + won(sales) + ", 매입 미입력";
                noPurchase.add(line);
                rankedNoPurchase.add(new Ranked(line, sales, sales, BigDecimal.ZERO));
                continue;
            }
            evaluatedSales = evaluatedSales.add(sales);
            evaluatedPurchase = evaluatedPurchase.add(purchase);
            String line = label + ": 매출 " + won(sales) + ", 매입 " + won(purchase)
                    + ", 마진 " + won(margin) + ", 마진율 " + percent(rate);
            evaluated.add(line);
            rankedEvaluated.add(new Ranked(line, sales, sales, purchase));
            if (margin.signum() < 0) {
                warnings.add(label + ": 적자 (마진 " + won(margin) + ", 마진율 " + percent(rate) + ")");
                lossActions.add(site.getSiteName() + ": 매입 내역과 매출 세금계산서 누락 여부 확인");
            } else if (rate.compareTo(LOW_MARGIN_RATE) < 0) {
                warnings.add(label + ": 저마진 (마진율 " + percent(rate) + ", 기준 10% 미만)");
                lowMarginActions.add(site.getSiteName() + ": 남은 매입 계획과 마진 확인");
            }
        }

        boolean anyEvaluated = !evaluated.isEmpty();
        BigDecimal evaluatedMargin = evaluatedSales.subtract(evaluatedPurchase);
        String rate;
        if (anyEvaluated) {
            rate = percent(evaluatedMargin.multiply(BigDecimal.valueOf(100))
                    .divide(evaluatedSales, 2, RoundingMode.HALF_UP));
        } else {
            rate = noPurchase.isEmpty() ? NO_EVALUATED_RATE : NO_PURCHASE_RATE;
        }
        // 우선순위: 적자 → 저마진 → 매입 입력 → 매출 계산서 연결. 모델이 할 일을 새로 만들지 않도록 서버가 정한다.
        List<String> actions = new ArrayList<>(lossActions);
        actions.addAll(lowMarginActions);
        if (!noPurchase.isEmpty()) {
            actions.add("매입 입력 필요(" + noPurchase.size() + "개)");
        }
        actions.addAll(salesActions);

        List<String> promptActions = new ArrayList<>(lossActions);
        promptActions.addAll(lowMarginActions);
        if (!noPurchase.isEmpty()) {
            promptActions.add("매입 입력 필요(" + noPurchase.size() + "개)");
        }
        promptActions.addAll(capped(rankedSalesActions,
                (count, rest) -> "외 " + count + "개 현장 매출 세금계산서 연결"));
        PromptSections promptSections = new PromptSections(
                capped(rankedEvaluated, (count, rest) -> "외 " + count + "개 (매출 합계 " + won(sum(rest, Ranked::first))
                        + ", 매입 합계 " + won(sum(rest, Ranked::second)) + ")"),
                capped(rankedNoPurchase, (count, rest) -> "외 " + count + "개 (매출 합계 " + won(sum(rest, Ranked::first))
                        + ", 매입 미입력)"),
                capped(rankedNoSales, (count, rest) -> {
                    BigDecimal purchaseSum = sum(rest, Ranked::first);
                    return purchaseSum.signum() == 0
                            ? "외 " + count + "개 (매출 계산서·매입 미등록)"
                            : "외 " + count + "개 (매출 계산서 미발행, 등록된 매입 합계 " + won(purchaseSum) + ")";
                }),
                capped(rankedBidding, (count, rest) -> "외 " + count + "개 (계약 전 견적 합계 "
                        + won(sum(rest, Ranked::first)) + ")"),
                List.copyOf(promptActions));
        return new DashboardSummaryFacts(
                stats.getTotalSites(),
                statusCounts(stats.getSitesByStatus()),
                List.copyOf(evaluated),
                List.copyOf(warnings),
                List.copyOf(noSales),
                List.copyOf(noPurchase),
                List.copyOf(bidding),
                List.copyOf(actions),
                won(orZero(stats.getTotalSalesAmount())),
                // 매입 미입력 현장만 있어 매입 합계가 0이면 "매입 0원" 대신 미입력으로 적는다.
                orZero(stats.getTotalPurchaseAmount()).signum() == 0 && !noPurchase.isEmpty()
                        ? "미입력" : won(orZero(stats.getTotalPurchaseAmount())),
                won(evaluatedSales),
                won(evaluatedPurchase),
                won(evaluatedMargin),
                rate,
                hasData,
                List.copyOf(names),
                promptSections);
    }

    /**
     * 상한 이하면 입력 순서 그대로(기존 프롬프트와 동일) 둔다. 넘치면 기준 금액 큰 순(같으면 입력 순)으로 상위
     * {@link #PROMPT_LIST_LIMIT}개만 남기고, 나머지는 서버가 계산한 요약 한 줄로 바꾼다.
     */
    private static List<String> capped(List<Ranked> items, BiFunction<Integer, List<Ranked>, String> overflowLine) {
        if (items.size() <= PROMPT_LIST_LIMIT) {
            return items.stream().map(Ranked::line).toList();
        }
        List<Ranked> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(Ranked::key).reversed());
        List<String> lines = new ArrayList<>(PROMPT_LIST_LIMIT + 1);
        sorted.subList(0, PROMPT_LIST_LIMIT).forEach(r -> lines.add(r.line()));
        List<Ranked> rest = sorted.subList(PROMPT_LIST_LIMIT, sorted.size());
        lines.add(overflowLine.apply(rest.size(), rest));
        return List.copyOf(lines);
    }

    private static BigDecimal sum(List<Ranked> items, Function<Ranked, BigDecimal> amount) {
        return items.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** 매출 계산서·매입이 하나도 없을 때 모델 대신 돌려줄 결정적 안내. */
    public String noDataMessage() {
        if (totalSites == 0) {
            return NO_SITE_MESSAGE;
        }
        return NO_DATA_MESSAGE_PREFIX + " 등록된 현장 " + totalSites + "개는 손실이 아니라 아직 데이터가 없는 상태입니다."
                + " 매출 세금계산서를 현장에 연결하면 손익 요약을 볼 수 있습니다.";
    }

    /**
     * 모델 출력이 사후 검증에 걸렸을 때 대신 돌려줄 결정적 요약. 사실 목록을 템플릿 문장으로만 옮긴다.
     * 구성은 시스템 프롬프트와 같은 1. 전체 현황 2. 손익 3. 주의 현장 4. 다음 할 일.
     */
    public String deterministicSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("### 1. 전체 현황\n\n");
        sb.append("- 전체 현장 ").append(totalSites).append("개 (").append(statusCounts).append(")\n");
        sb.append("- 손익 평가 대상 ").append(evaluatedSites.size()).append("개, 매입 미입력 ")
                .append(noPurchaseSites.size()).append("개, 매출 계산서 미발행 ")
                .append(noSalesSites.size()).append("개, 수주 전 ").append(biddingSites.size()).append("개\n\n");
        sb.append("### 2. 손익\n\n");
        sb.append("- 합계(수주 전 제외): 매출(세금계산서) ").append(totalSales).append(", 매입 ").append(totalPurchase).append('\n');
        sb.append("- ").append(marginLine()).append('\n');
        if (!noPurchaseSites.isEmpty()) {
            sb.append("- ").append(noPurchaseExclusion()).append('\n');
        }
        if (!noSalesSites.isEmpty()) {
            sb.append("- 매출 계산서 미발행 현장은 손실이 아니라 아직 매출이 잡히지 않은 상태라 손익 평가에서 뺐습니다.\n");
        }
        if (!biddingSites.isEmpty()) {
            sb.append("- 수주 전 현장은 계약 전이라 손익 평가에서 뺐습니다.\n");
        }
        sb.append('\n');
        sb.append("### 3. 주의 현장\n\n");
        bullets(sb, warningSites, noPurchaseSites.isEmpty()
                ? "주의할 현장이 없습니다."
                : "적자·저마진으로 판정된 현장은 없습니다. 매입 미입력 " + noPurchaseSites.size()
                        + "개 현장은 매입을 입력해야 손익을 판단할 수 있습니다.");
        sb.append("### 4. 다음 할 일\n\n");
        bullets(sb, nextActions, "지금 따로 조치할 일은 없습니다.");
        return sb.toString().strip();
    }

    /** 마진·마진율 문장. 손익 평가 대상(매출 계산서·매입 입력 현장)이 없으면 계산하지 않았다는 사실만 적는다. */
    private String marginLine() {
        if (evaluatedSites.isEmpty()) {
            return "마진율: " + averageMarginRate;
        }
        return "마진(매출 계산서·매입 입력 현장 " + evaluatedSites.size() + "개 기준): 매출 " + evaluatedSales
                + ", 매입 " + evaluatedPurchase + ", 마진 " + totalMargin + ", 마진율 " + averageMarginRate;
    }

    private String noPurchaseExclusion() {
        return "매입 미입력 " + noPurchaseSites.size() + "개 현장은 마진율 계산에서 제외";
    }

    private static void bullets(StringBuilder sb, List<String> lines, String emptyLine) {
        if (lines.isEmpty()) {
            sb.append("- ").append(emptyLine).append("\n\n");
            return;
        }
        for (String line : lines) {
            sb.append("- ").append(line).append('\n');
        }
        sb.append('\n');
    }

    /** 모델에 넘길 사실 목록. 판단은 모두 여기서 끝나 있다. */
    public String toPrompt() {
        StringBuilder sb = new StringBuilder();
        sb.append("## 확정 사실 (서버 계산)\n\n");
        sb.append("- 전체 현장 수: ").append(totalSites).append("개\n");
        sb.append("- 상태별: ").append(statusCounts).append('\n');
        sb.append("- 손익 평가 대상 현장: ").append(evaluatedSites.size()).append("개")
                .append(" (매입 미입력 ").append(noPurchaseSites.size()).append("개, 매출 계산서 미발행 ")
                .append(noSalesSites.size()).append("개, 수주 전 ")
                .append(biddingSites.size()).append("개는 평가 제외)\n");
        sb.append("- 합계(수주 전 제외, 매출 계산서 미발행 현장의 매입 포함): 매출(세금계산서) ").append(totalSales).append(", 매입 ").append(totalPurchase)
                .append('\n');
        sb.append("- ").append(marginLine()).append('\n');
        if (!noPurchaseSites.isEmpty()) {
            sb.append("- ").append(noPurchaseExclusion()).append('\n');
        }
        sb.append('\n');

        // 주의 현장은 전부, 나머지 목록은 금액 큰 순 상위 N개 + "외 N개(합계)" 한 줄.
        section(sb, "손익 평가 대상 현장", promptSections.evaluatedSites());
        section(sb, "주의 현장 (서버 판정: 적자 또는 마진율 10% 미만)", warningSites);
        section(sb, "매입 미입력 현장 (매출 계산서만 있음, 마진율 계산 제외)", promptSections.noPurchaseSites());
        section(sb, "매출 계산서 미발행 현장 (손실 아님, 매출 데이터 없음)", promptSections.noSalesSites());
        section(sb, "수주 전 현장 (계약 전, 손익 평가 제외)", promptSections.biddingSites());
        section(sb, "다음 할 일 (서버 판정, 이 목록만 옮길 것)", promptSections.nextActions());

        sb.append("위 사실만 사용해 요약을 작성하세요.");
        return sb.toString();
    }

    /** 상태별 건수를 enum 순서(수주 전→완료)의 한국어 라벨로 적는다. */
    static String statusCounts(Map<String, Integer> byStatus) {
        if (byStatus == null || byStatus.isEmpty()) {
            return "없음";
        }
        List<String> parts = new ArrayList<>();
        for (SiteStatus status : SiteStatus.values()) {
            Integer count = byStatus.get(status.name());
            if (count != null) {
                parts.add(status.getLabel() + " " + count + "개");
            }
        }
        byStatus.keySet().stream()
                .filter(name -> Arrays.stream(SiteStatus.values()).noneMatch(s -> s.name().equals(name)))
                .sorted()
                .forEach(name -> parts.add(name + " " + byStatus.get(name) + "개"));
        return String.join(", ", parts);
    }

    private static void section(StringBuilder sb, String title, List<String> lines) {
        sb.append("## ").append(title).append("\n\n");
        if (lines.isEmpty()) {
            sb.append("- 없음\n\n");
            return;
        }
        for (String line : lines) {
            sb.append("- ").append(line).append('\n');
        }
        sb.append('\n');
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    static String won(BigDecimal amount) {
        BigDecimal plain = amount.stripTrailingZeros();
        String pattern = plain.scale() > 0 ? "#,##0.##" : "#,##0";
        return new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.ROOT)).format(plain) + "원";
    }

    static String percent(BigDecimal rate) {
        return rate.setScale(2, RoundingMode.HALF_UP).toPlainString() + "%";
    }
}
