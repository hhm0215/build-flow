package com.buildflow.estimate.domain.export.service;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TemplateFillerTest {

    private static ExportData data(int count) {
        List<ExportItem> items = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            items.add(new ExportItem("품목" + i, i == 0 ? "1200*2400" : null, "EA",
                    new BigDecimal("2"), new BigDecimal("1000"), i == 0 ? "현장 실측" : null));
        }
        return new ExportData(7L, LocalDateTime.parse("2026-12-03T10:15:30"), LocalDate.parse("2026-12-03"),
                "합성 거래처", "합성 현장", items);
    }

    private static XSSFWorkbook roundTrip(XSSFWorkbook wb) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        wb.write(out);
        return new XSSFWorkbook(new ByteArrayInputStream(out.toByteArray()));
    }

    @Test
    void 머리글_글자로_칸_위치를_찾는다() {
        try (XSSFWorkbook wb = SyntheticTemplate.build()) {
            TemplateLayout l = TemplateLayout.detect(wb.getSheetAt(0), 0).orElseThrow();

            assertThat(l.headerRow()).isEqualTo(11);
            assertThat(l.firstItemRow()).isEqualTo(12);
            assertThat(l.footerRow()).isEqualTo(41);
            assertThat(l.itemCapacity()).isEqualTo(29);
            assertThat(new int[]{l.noCol(), l.nameCol(), l.sizeCol(), l.unitCol(), l.qtyCol(), l.priceCol(), l.amountCol(), l.noteCol()})
                    .containsExactly(1, 2, 5, 7, 8, 10, 12, 15);
            assertThat(new int[]{l.totalRow(), l.totalCol()}).containsExactly(10, 6);
            assertThat(new int[]{l.recipientRow(), l.recipientCol(), l.siteRow(), l.siteCol(), l.yearRow(), l.yearCol()})
                    .containsExactly(4, 2, 5, 5, 3, 2);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void 머리글이_없으면_양식으로_인정하지_않는다() throws IOException {
        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            wb.createSheet("x").createRow(0).createCell(0).setCellValue("아무 표");
            assertThat(TemplateLayout.detect(wb.getSheetAt(0), 0)).isEmpty();
        }
    }

    @Test
    void 품목_머리_수신처와_수식을_채우고_표식을_남긴다() throws IOException {
        XSSFWorkbook wb = SyntheticTemplate.build();
        TemplateLayout layout = TemplateLayout.detect(wb.getSheetAt(0), 0).orElseThrow();

        TemplateFiller.fill(wb, layout, data(3));
        XSSFWorkbook out = roundTrip(wb);
        Sheet s = out.getSheetAt(0);

        assertThat(s.getRow(4).getCell(2).getStringCellValue()).isEqualTo("합성 거래처");
        assertThat(s.getRow(5).getCell(5).getStringCellValue()).isEqualTo("합성 현장");
        assertThat(s.getRow(3).getCell(2).getStringCellValue()).isEqualTo("2026년");
        Row first = s.getRow(12);
        assertThat(first.getCell(2).getStringCellValue()).isEqualTo("품목0");
        assertThat(first.getCell(5).getStringCellValue()).isEqualTo("1200*2400");
        assertThat(first.getCell(7).getStringCellValue()).isEqualTo("EA");
        assertThat(first.getCell(8).getNumericCellValue()).isEqualTo(2.0);
        assertThat(first.getCell(10).getNumericCellValue()).isEqualTo(1000.0);
        assertThat(first.getCell(12).getCellFormula()).isEqualTo("I13*K13");
        assertThat(first.getCell(12).getNumericCellValue()).isEqualTo(2000.0);
        assertThat(first.getCell(15).getStringCellValue()).isEqualTo("현장 실측");
        assertThat(s.getRow(10).getCell(6).getCellFormula()).isEqualTo("SUM(M13:M41)");
        assertThat(s.getRow(10).getCell(6).getNumericCellValue()).isEqualTo(6000.0);
        assertThat(out.getProperties().getCustomProperties().getProperty(TemplateFiller.PROP_ESTIMATE_ID).getLpwstr()).isEqualTo("7");
        assertThat(out.getProperties().getCustomProperties().getProperty(TemplateFiller.PROP_ESTIMATE_VERSION).getLpwstr())
                .isEqualTo("2026-12-03T10:15:30");
    }

    @Test
    void 지난_견적_파일을_양식으로_써도_예전_품목이_남지_않는다() throws IOException {
        XSSFWorkbook wb = SyntheticTemplate.build();
        wb.getSheetAt(0).getRow(20).createCell(2).setCellValue("예전 품목");
        wb.getSheetAt(0).getRow(20).createCell(10).setCellValue(99999);
        TemplateLayout layout = TemplateLayout.detect(wb.getSheetAt(0), 0).orElseThrow();

        TemplateFiller.fill(wb, layout, data(2));

        assertThat(wb.getSheetAt(0).getRow(20).getCell(2).getCellType()).isEqualTo(org.apache.poi.ss.usermodel.CellType.BLANK);
        assertThat(wb.getSheetAt(0).getRow(10).getCell(6).getNumericCellValue()).isEqualTo(4000.0);
    }

    @Test
    void 품목이_양식_칸보다_많으면_행을_늘리고_합계_범위와_인쇄_영역도_늘린다() throws IOException {
        XSSFWorkbook wb = SyntheticTemplate.build();
        TemplateLayout layout = TemplateLayout.detect(wb.getSheetAt(0), 0).orElseThrow();

        TemplateFiller.fill(wb, layout, data(35));
        XSSFWorkbook out = roundTrip(wb);
        Sheet s = out.getSheetAt(0);

        assertThat(s.getRow(46).getCell(2).getStringCellValue()).isEqualTo("품목34");
        assertThat(s.getRow(46).getCell(12).getCellFormula()).isEqualTo("I47*K47");
        assertThat(s.getRow(47).getCell(1).getStringCellValue()).isEqualTo("비고");
        assertThat(s.getRow(10).getCell(6).getCellFormula()).isEqualTo("SUM(M13:M47)");
        assertThat(s.getRow(10).getCell(6).getNumericCellValue()).isEqualTo(70000.0);
        assertThat(out.getPrintArea(0)).endsWith("$P$49");
        assertThat(TemplateLayout.detect(s, 0).orElseThrow().itemCapacity()).isEqualTo(35);
    }

    @Test
    void 내려받은_파일을_다시_양식으로_써도_표식은_하나로_갱신된다() throws IOException {
        XSSFWorkbook wb = SyntheticTemplate.build();
        TemplateLayout layout = TemplateLayout.detect(wb.getSheetAt(0), 0).orElseThrow();
        TemplateFiller.fill(wb, layout, data(1));
        XSSFWorkbook again = roundTrip(wb);

        TemplateFiller.fill(again, TemplateLayout.detect(again.getSheetAt(0), 0).orElseThrow(),
                new ExportData(8L, null, null, null, null, data(1).items()));
        XSSFWorkbook out = roundTrip(again);

        var props = out.getProperties().getCustomProperties();
        assertThat(props.getProperty(TemplateFiller.PROP_ESTIMATE_ID).getLpwstr()).isEqualTo("8");
        assertThat(props.getUnderlyingProperties().getPropertyList()
                .stream().filter(p -> TemplateFiller.PROP_ESTIMATE_ID.equals(p.getName())).count()).isEqualTo(1);
    }
}
