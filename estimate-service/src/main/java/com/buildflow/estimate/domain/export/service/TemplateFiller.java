package com.buildflow.estimate.domain.export.service;

import org.apache.poi.ooxml.POIXMLProperties;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 회사 양식 통합 문서에 견적 내용을 채운다. 금액·합계는 값이 아니라 엑셀 수식으로 넣어 엑셀에서 고쳐도 다시 계산된다.
 * 다시 올리기에서 같은 견적을 찾도록 문서 사용자 속성에 견적 id와 내보낸 시점의 견적 버전을 남긴다.
 */
public final class TemplateFiller {

    public static final String PROP_ESTIMATE_ID = "buildflow.estimateId";
    public static final String PROP_ESTIMATE_VERSION = "buildflow.estimateUpdatedAt";
    public static final String PROP_EXPORTED_AT = "buildflow.exportedAt";

    private TemplateFiller() {
    }

    public static void fill(XSSFWorkbook wb, TemplateLayout layout, ExportData data) {
        Sheet sheet = wb.getSheetAt(layout.sheetIndex());
        List<ExportItem> items = data.items();
        int extra = Math.max(0, items.size() - layout.itemCapacity());
        int footer = layout.footerRow();
        if (extra > 0) {
            growItemRows(wb, sheet, layout, extra);
            footer += extra;
        }

        // 지난 견적 파일을 양식으로 올린 경우를 대비해 품목 칸의 입력값을 먼저 비운다(번호·금액 수식은 다시 쓴다)
        for (int r = layout.firstItemRow(); r < footer; r++) {
            Row row = row(sheet, r);
            for (int c : new int[]{layout.nameCol(), layout.sizeCol(), layout.unitCol(), layout.qtyCol(), layout.priceCol(), layout.noteCol()}) {
                if (c >= 0 && row.getCell(c) != null) {
                    row.getCell(c).setBlank();
                }
            }
        }

        String qty = CellReference.convertNumToColString(layout.qtyCol());
        String price = CellReference.convertNumToColString(layout.priceCol());
        String amount = CellReference.convertNumToColString(layout.amountCol());
        for (int r = layout.firstItemRow(); r < footer; r++) {
            int i = r - layout.firstItemRow();
            Row row = row(sheet, r);
            if (layout.noCol() >= 0) {
                cell(row, layout.noCol()).setCellValue(i + 1);
            }
            cell(row, layout.amountCol()).setCellFormula(qty + (r + 1) + "*" + price + (r + 1));
            if (i >= items.size()) {
                continue;
            }
            ExportItem item = items.get(i);
            cell(row, layout.nameCol()).setCellValue(item.itemName());
            setText(row, layout.sizeCol(), item.size());
            setText(row, layout.unitCol(), item.unit());
            cell(row, layout.qtyCol()).setCellValue(item.quantity().doubleValue());
            cell(row, layout.priceCol()).setCellValue(item.unitPrice().doubleValue());
            setText(row, layout.noteCol(), item.note());
        }
        cell(row(sheet, layout.totalRow()), layout.totalCol())
                .setCellFormula("SUM(" + amount + (layout.firstItemRow() + 1) + ":" + amount + footer + ")");

        setHeader(sheet, layout.recipientRow(), layout.recipientCol(), data.recipient());
        setHeader(sheet, layout.siteRow(), layout.siteCol(), data.siteName());
        if (data.estimateDate() != null) {
            setHeader(sheet, layout.yearRow(), layout.yearCol(), data.estimateDate().getYear() + "년");
        }

        POIXMLProperties.CustomProperties custom = wb.getProperties().getCustomProperties();
        putProperty(custom, PROP_ESTIMATE_ID, String.valueOf(data.estimateId()));
        putProperty(custom, PROP_ESTIMATE_VERSION, data.estimateUpdatedAt() == null ? "" : data.estimateUpdatedAt().toString());
        putProperty(custom, PROP_EXPORTED_AT, LocalDateTime.now().toString());

        wb.setForceFormulaRecalculation(true);
        try {
            wb.getCreationHelper().createFormulaEvaluator().evaluateAll();
        } catch (RuntimeException ignored) {
            // 양식에 POI가 계산하지 못하는 함수가 있어도 엑셀이 열 때 다시 계산한다(강제 재계산 표시)
        }
    }

    /** 품목이 양식 칸보다 많으면 마지막 품목 행 모양(서식·병합)을 복사해 행을 늘리고 아래 내용을 내린다. */
    private static void growItemRows(XSSFWorkbook wb, Sheet sheet, TemplateLayout layout, int extra) {
        int footer = layout.footerRow();
        int lastItem = footer - 1;
        List<CellRangeAddress> rowMerges = new ArrayList<>();
        for (CellRangeAddress m : sheet.getMergedRegions()) {
            if (m.getFirstRow() == lastItem && m.getLastRow() == lastItem) {
                rowMerges.add(m);
            }
        }
        // 행 이동 때 POI가 인쇄 영역 이름도 옮길 수 있어(끝 행이 이동 범위 안일 때) 이동 전 값을 기준으로 다시 정한다
        String area = wb.getPrintArea(layout.sheetIndex());
        if (sheet.getLastRowNum() >= footer) {
            sheet.shiftRows(footer, sheet.getLastRowNum(), extra, true, false);
        }
        Row template = sheet.getRow(lastItem);
        for (int k = 0; k < extra; k++) {
            int r = footer + k;
            Row row = sheet.getRow(r) != null ? sheet.getRow(r) : sheet.createRow(r);
            if (template != null) {
                row.setHeight(template.getHeight());
                for (Cell src : template) {
                    Cell dst = row.createCell(src.getColumnIndex());
                    dst.setCellStyle(src.getCellStyle());
                }
            }
            for (CellRangeAddress m : rowMerges) {
                sheet.addMergedRegion(new CellRangeAddress(r, r, m.getFirstColumn(), m.getLastColumn()));
            }
        }
        if (area != null) {
            String ref = area.substring(area.indexOf('!') + 1).replace("$", "");
            String[] parts = ref.split(":");
            if (parts.length == 2) {
                CellReference start = new CellReference(parts[0]);
                CellReference end = new CellReference(parts[1]);
                if (end.getRow() >= footer) {
                    wb.setPrintArea(layout.sheetIndex(), start.getCol(), end.getCol(), start.getRow(), end.getRow() + extra);
                }
            }
        }
    }

    private static void setHeader(Sheet sheet, int r, int c, String value) {
        if (r < 0 || c < 0 || value == null || value.isBlank()) {
            return;
        }
        Cell target = cell(row(sheet, r), c);
        if (target.getCellType() == CellType.FORMULA) {
            return;
        }
        target.setCellValue(value);
    }

    private static void setText(Row row, int c, String value) {
        if (c < 0 || value == null || value.isBlank()) {
            return;
        }
        cell(row, c).setCellValue(value);
    }

    private static void putProperty(POIXMLProperties.CustomProperties custom, String name, String value) {
        if (custom.contains(name)) {
            custom.getUnderlyingProperties().getPropertyList().removeIf(p -> name.equals(p.getName()));
        }
        custom.addProperty(name, value);
    }

    private static Row row(Sheet sheet, int r) {
        Row row = sheet.getRow(r);
        return row != null ? row : sheet.createRow(r);
    }

    private static Cell cell(Row row, int c) {
        Cell cell = row.getCell(c);
        return cell != null ? cell : row.createCell(c);
    }
}
