package com.buildflow.estimate.domain.draft.service;

import com.buildflow.estimate.domain.draft.dto.PhotoDraftItemResponse;
import com.buildflow.estimate.domain.draft.dto.PhotoDraftItemResponse.PriceSource;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PhotoDraftAssemblerTest {

    private final PriceDictionary dict = PriceDictionary.from(List.of(
            new ItemPriceRow(11L, LocalDate.parse("2026-03-02"), "강화유리 12T", "㎡", new BigDecimal("150000")),
            new ItemPriceRow(12L, LocalDate.parse("2026-05-20"), "강화유리 12T", "㎡", new BigDecimal("160000")),
            new ItemPriceRow(13L, LocalDate.parse("2026-05-20"), "실리콘 코킹", "m", new BigDecimal("3500"))));

    private static PhotoReadItem read(String name, String spec, String unit, String qty, String price) {
        return new PhotoReadItem(name, spec, unit,
                qty == null ? null : new BigDecimal(qty), price == null ? null : new BigDecimal(price));
    }

    @Test
    void 사진에_단가가_없으면_과거_견적_단가로_채우고_출처를_남긴다() {
        List<PhotoDraftItemResponse> items = PhotoDraftAssembler.assemble(
                List.of(read("강화유리 12T", null, "㎡", "12.5", null)), dict);

        PhotoDraftItemResponse item = items.get(0);
        assertThat(item.priceSource()).isEqualTo(PriceSource.HISTORY);
        assertThat(item.unitPrice()).isEqualByComparingTo("160000");
        assertThat(item.amount()).isEqualByComparingTo("2000000");
        assertThat(item.referenceEstimateId()).isEqualTo(12L);
        assertThat(item.referenceDate()).isEqualTo(LocalDate.parse("2026-05-20"));
        assertThat(item.historyMinUnitPrice()).isEqualByComparingTo("150000");
        assertThat(item.historyCount()).isEqualTo(2);
    }

    @Test
    void 사진에_단가가_있으면_사진_값을_쓰고_과거_범위는_비교용으로만_붙인다() {
        PhotoDraftItemResponse item = PhotoDraftAssembler.assemble(
                List.of(read("강화유리 12T", null, "㎡", "2", "170000")), dict).get(0);

        assertThat(item.priceSource()).isEqualTo(PriceSource.PHOTO);
        assertThat(item.unitPrice()).isEqualByComparingTo("170000");
        assertThat(item.historyMaxUnitPrice()).isEqualByComparingTo("160000");
    }

    @Test
    void 과거_기록이_없으면_단가_0과_직접_입력_표시() {
        PhotoDraftItemResponse item = PhotoDraftAssembler.assemble(
                List.of(read("방수 시트", null, null, null, null)), dict).get(0);

        assertThat(item.priceSource()).isEqualTo(PriceSource.NONE);
        assertThat(item.unitPrice()).isEqualByComparingTo("0");
        assertThat(item.unit()).isEqualTo("식");
        assertThat(item.quantity()).isEqualByComparingTo("1");
        assertThat(item.matchType()).isNull();
    }

    @Test
    void 규격은_사이즈_칸으로_보내고_단위가_없으면_과거_단위를_쓴다() {
        PhotoDraftItemResponse item = PhotoDraftAssembler.assemble(
                List.of(read("실리콘 코킹", "투명", null, "40", null)), dict).get(0);

        assertThat(item.itemName()).isEqualTo("실리콘 코킹");
        assertThat(item.size()).isEqualTo("투명");
        assertThat(item.unit()).isEqualTo("m");
        assertThat(item.unitPrice()).isEqualByComparingTo("3500");
        assertThat(item.amount()).isEqualByComparingTo("140000");
    }

    @Test
    void 저장_규칙에_맞게_수량_소수2자리_단가_원단위로_맞추고_금액은_수량곱단가와_같다() {
        PhotoDraftItemResponse item = PhotoDraftAssembler.assemble(
                List.of(read("도장", null, "㎡", "3.456", "12345.6")), dict).get(0);

        assertThat(item.quantity()).isEqualByComparingTo("3.46");
        assertThat(item.unitPrice()).isEqualByComparingTo("12346");
        assertThat(item.amount()).isEqualByComparingTo(
                item.quantity().multiply(item.unitPrice()).setScale(2, RoundingMode.UNNECESSARY));
        assertThat(item.quantity().scale()).isLessThanOrEqualTo(2);
    }

    @Test
    void 이름이_비거나_범위를_넘는_값은_버리거나_기본값으로_둔다() {
        List<PhotoDraftItemResponse> items = PhotoDraftAssembler.assemble(List.of(
                read(" ", null, "식", "1", "1000"),
                read("과대 수량", null, "식", "1000000000", "-5")), dict);

        assertThat(items).hasSize(1);
        assertThat(items.get(0).quantity()).isEqualByComparingTo("1");
        assertThat(items.get(0).priceSource()).isEqualTo(PriceSource.NONE);
    }

    @Test
    void 긴_이름과_단위는_저장_한도로_자른다() {
        String longName = "가".repeat(250);
        PhotoDraftItemResponse item = PhotoDraftAssembler.assemble(
                List.of(read(longName, null, "단위가아주긴표기입니다단위가아주긴표기", "1", "1000")), dict).get(0);

        assertThat(item.itemName()).hasSize(200);
        assertThat(item.unit().length()).isLessThanOrEqualTo(20);
    }
}
