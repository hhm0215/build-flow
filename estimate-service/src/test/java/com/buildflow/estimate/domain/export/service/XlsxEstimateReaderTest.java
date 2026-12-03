package com.buildflow.estimate.domain.export.service;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class XlsxEstimateReaderTest {

    /** 사이트에서 내려받은 파일을 흉내 낸다(품목 2줄, 표식 포함). */
    private static XSSFWorkbook exported() throws IOException {
        XSSFWorkbook wb = SyntheticTemplate.build();
        TemplateFiller.fill(wb, TemplateLayout.detect(wb.getSheetAt(0), 0).orElseThrow(), new ExportData(
                7L, LocalDateTime.parse("2026-12-03T10:15:30"), LocalDate.parse("2026-12-03"), null, null, List.of(
                new ExportItem("강화유리", "1200*2400", "EA", new BigDecimal("2"), new BigDecimal("150000"), "실측"),
                new ExportItem("실리콘", null, "M", new BigDecimal("10"), new BigDecimal("3500"), null))));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        wb.write(out);
        return new XSSFWorkbook(new ByteArrayInputStream(out.toByteArray()));
    }

    @Test
    void 표식과_엑셀에서_고친_품목을_읽는다() throws IOException {
        XSSFWorkbook wb = exported();
        Row r2 = wb.getSheetAt(0).getRow(13);
        r2.getCell(10).setCellValue(4000);              // 단가 수정
        Row r3 = wb.getSheetAt(0).getRow(14);
        r3.createCell(2).setCellValue("코너 몰딩");       // 새 줄 추가
        r3.createCell(7).setCellValue("EA");
        r3.createCell(8).setCellValue("3");              // 글자로 적은 수량
        r3.createCell(10).setCellValue("12,000원");

        XlsxEstimateReader.Result res = XlsxEstimateReader.read(wb).orElseThrow();

        assertThat(res.estimateId()).isEqualTo(7L);
        assertThat(res.exportedVersion()).isEqualTo("2026-12-03T10:15:30");
        assertThat(res.errors()).isEmpty();
        assertThat(res.items()).extracting(XlsxEstimateReader.ReadItem::itemName).containsExactly("강화유리", "실리콘", "코너 몰딩");
        assertThat(res.items().get(0).size()).isEqualTo("1200*2400");
        assertThat(res.items().get(0).note()).isEqualTo("실측");
        assertThat(res.items().get(1).unitPrice()).isEqualByComparingTo("4000");
        assertThat(res.items().get(2).quantity()).isEqualByComparingTo("3");
        assertThat(res.items().get(2).unitPrice()).isEqualByComparingTo("12000");
        assertThat(res.items().get(2).excelRow()).isEqualTo(15);
    }

    @Test
    void 표식이_없는_엑셀은_읽지_않는다() {
        assertThat(XlsxEstimateReader.read(SyntheticTemplate.build())).isEmpty();
    }

    @Test
    void 저장_규칙을_넘는_값은_고치지_않고_행_번호와_함께_오류로_알린다() throws IOException {
        XSSFWorkbook wb = exported();
        wb.getSheetAt(0).getRow(12).getCell(8).setCellValue(1.234);     // 소수 3자리 수량
        wb.getSheetAt(0).getRow(13).getCell(10).setCellValue("문의");     // 숫자가 아닌 단가
        Row blankName = wb.getSheetAt(0).getRow(15);
        blankName.createCell(8).setCellValue(5);                          // 품명 없이 수량만

        XlsxEstimateReader.Result res = XlsxEstimateReader.read(wb).orElseThrow();

        assertThat(res.errors()).containsExactly(
                "13행: 수량은 0보다 크고 소수 2자리까지만 됩니다.",
                "14행: 단가를 숫자로 읽을 수 없습니다.",
                "16행: 품명이 비어 있는데 수량·단가가 있습니다.");
    }

    @Test
    void 빈_단위와_다른_금액은_경고로_알리고_수량곱단가로_저장한다() throws IOException {
        XSSFWorkbook wb = exported();
        Row r = wb.getSheetAt(0).getRow(12);
        r.getCell(7).setBlank();
        r.getCell(12).removeFormula();     // 엑셀에서 금액 수식을 값으로 덮어쓴 상황
        r.getCell(12).setCellValue(999);

        XlsxEstimateReader.Result res = XlsxEstimateReader.read(wb).orElseThrow();

        assertThat(res.errors()).isEmpty();
        assertThat(res.items().get(0).unit()).isEqualTo("식");
        assertThat(res.warnings()).containsExactly(
                "13행: 규격(단위)이 비어 있어 '식'로 둡니다.",
                "13행: 엑셀 금액(999)이 수량×단가와 달라 수량×단가로 저장합니다.");
    }
}
