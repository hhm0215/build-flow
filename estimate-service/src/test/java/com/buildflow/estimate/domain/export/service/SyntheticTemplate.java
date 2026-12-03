package com.buildflow.estimate.domain.export.service;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** 회사 견적서 양식과 같은 배치의 합성 양식(실제 회사 정보 없음). 엑셀 행 번호 기준: 12행 머리글, 13~41행 품목, 42행 "비고". */
final class SyntheticTemplate {

    private SyntheticTemplate() {
    }

    static XSSFWorkbook build() {
        XSSFWorkbook wb = new XSSFWorkbook();
        Sheet s = wb.createSheet("견적서 (1)");
        s.createRow(1).createCell(1).setCellValue("견     적    서");
        s.createRow(3).createCell(2).setCellValue("2025년");
        s.createRow(4);
        s.createRow(5);
        Row total = s.createRow(10);
        total.createCell(1).setCellValue("합   계   금   액");
        s.addMergedRegion(new CellRangeAddress(10, 10, 1, 5));
        total.createCell(6).setCellFormula("SUM(M13:O41)");
        Row header = s.createRow(11);
        String[] labels = {"NO.", "품          명", null, null, "사이즈", null, "규격", " 수량", "총수량", "단       가", null, "금      액", null, null, "비 고"};
        for (int i = 0; i < labels.length; i++) {
            if (labels[i] != null) {
                header.createCell(i + 1).setCellValue(labels[i]);
            }
        }
        for (int r = 12; r <= 40; r++) {
            Row row = s.createRow(r);
            row.createCell(1).setCellValue(r - 11);
            row.createCell(12).setCellFormula("I" + (r + 1) + "*K" + (r + 1));
            s.addMergedRegion(new CellRangeAddress(r, r, 2, 4));
            s.addMergedRegion(new CellRangeAddress(r, r, 12, 14));
        }
        s.createRow(41).createCell(1).setCellValue("비고");
        s.createRow(42); // 실제 양식처럼 인쇄 영역 끝 행이 존재해 행 이동 범위에 들어가게 한다
        s.addMergedRegion(new CellRangeAddress(41, 42, 1, 1));
        wb.setPrintArea(0, 1, 15, 1, 42);
        return wb;
    }

    static byte[] bytes() throws IOException {
        try (XSSFWorkbook wb = build(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            wb.write(out);
            return out.toByteArray();
        }
    }
}
