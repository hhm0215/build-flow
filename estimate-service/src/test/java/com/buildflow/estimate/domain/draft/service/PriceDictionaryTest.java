package com.buildflow.estimate.domain.draft.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PriceDictionaryTest {

    private static ItemPriceRow row(long id, String date, String name, String unit, String price) {
        return new ItemPriceRow(id, LocalDate.parse(date), name, unit, new BigDecimal(price));
    }

    @Test
    void 표기_차이를_흡수해_같은_품목으로_묶고_가장_최근_단가를_쓴다() {
        PriceDictionary dict = PriceDictionary.from(List.of(
                row(1, "2025-03-01", "SUS 304 헤어라인", "㎡", "85000"),
                row(2, "2026-01-10", "SUS304헤어라인", "M2", "90000"),
                row(3, "2025-12-31", "sus 304 헤어라인", "m2", "88000")));

        PriceDictionary.Match match = dict.lookup("ＳＵＳ３０４ 헤어 라인", "m²").orElseThrow();

        assertThat(match.type()).isEqualTo(PriceDictionary.MatchType.EXACT);
        assertThat(match.reference().latestUnitPrice()).isEqualByComparingTo("90000");
        assertThat(match.reference().latestEstimateId()).isEqualTo(2L);
        assertThat(match.reference().minUnitPrice()).isEqualByComparingTo("85000");
        assertThat(match.reference().maxUnitPrice()).isEqualByComparingTo("90000");
        assertThat(match.reference().count()).isEqualTo(3);
    }

    @Test
    void 같은_날짜면_id가_큰_견적이_최근이다() {
        PriceDictionary dict = PriceDictionary.from(List.of(
                row(7, "2026-02-01", "도장", "식", "100000"),
                row(9, "2026-02-01", "도장", "식", "120000")));

        assertThat(dict.lookup("도장", "식").orElseThrow().reference().latestUnitPrice())
                .isEqualByComparingTo("120000");
    }

    @Test
    void 단위가_다르면_다른_단가로_보고_같은_단위를_우선한다() {
        PriceDictionary dict = PriceDictionary.from(List.of(
                row(1, "2026-01-01", "철거", "식", "500000"),
                row(2, "2026-01-02", "철거", "㎡", "15000"),
                row(3, "2026-01-03", "철거", "㎡", "16000")));

        assertThat(dict.lookup("철거", "식").orElseThrow().reference().latestUnitPrice())
                .isEqualByComparingTo("500000");
        // 단위가 없으면 가장 많이 쓰인 단위(㎡ 2건)
        assertThat(dict.lookup("철거", null).orElseThrow().reference().latestUnitPrice())
                .isEqualByComparingTo("16000");
    }

    @Test
    void 오타_정도는_비슷한_품목으로_찾고_다른_품목은_찾지_않는다() {
        PriceDictionary dict = PriceDictionary.from(List.of(
                row(1, "2026-01-01", "블루메쯔 간판 제작", "식", "1200000"),
                row(2, "2026-01-01", "유리 파티션", "㎡", "180000")));

        PriceDictionary.Match similar = dict.lookup("블루메츠 간판 제작", "식").orElseThrow();
        assertThat(similar.type()).isEqualTo(PriceDictionary.MatchType.SIMILAR);
        assertThat(similar.reference().latestUnitPrice()).isEqualByComparingTo("1200000");

        assertThat(dict.lookup("전기 배선", "식")).isEmpty();
        // 글자가 덧붙은 다른 공사는 같은 품목으로 보지 않는다
        assertThat(dict.lookup("유리 파티션 철거", "㎡")).isEmpty();
    }

    @Test
    void 단가가_0이하이거나_이름이_비면_사전에서_뺀다() {
        PriceDictionary dict = PriceDictionary.from(List.of(
                row(1, "2026-01-01", "무상 보수", "식", "0"),
                row(2, "2026-01-01", "  ", "식", "1000")));

        assertThat(dict.isEmpty()).isTrue();
        assertThat(dict.lookup("무상 보수", "식")).isEmpty();
    }
}
