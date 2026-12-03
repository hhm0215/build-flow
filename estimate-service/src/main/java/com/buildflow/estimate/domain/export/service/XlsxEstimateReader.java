package com.buildflow.estimate.domain.export.service;

import org.apache.poi.ooxml.POIXMLProperties;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.openxmlformats.schemas.officeDocument.x2006.customProperties.CTProperty;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 사이트에서 내려받아 엑셀에서 고친 견적서 파일을 다시 읽는다.
 * 문서 사용자 속성의 견적 id·버전을 읽고, 내려받기와 같은 칸 찾기로 품목을 읽는다. 값은 저장 규칙을 넘으면 고치지 않고 오류로 알린다.
 */
public final class XlsxEstimateReader {

    static final int MAX_NAME = 200;
    static final int MAX_SIZE = 100;
    static final int MAX_UNIT = 20;
    static final int MAX_NOTE = 200;
    static final String DEFAULT_UNIT = "식";
    static final BigDecimal MAX_QUANTITY = new BigDecimal("99999999.99");
    static final BigDecimal MAX_UNIT_PRICE = new BigDecimal("9999999999999.99");

    private XlsxEstimateReader() {
    }

    public record ReadItem(int excelRow, String itemName, String size, String unit, BigDecimal quantity, BigDecimal unitPrice, String note) {
    }

    public record Result(Long estimateId, String exportedVersion, List<ReadItem> items, List<String> errors, List<String> warnings) {
    }

    /** 견적 표식이 없거나 양식 칸을 못 찾으면 빈 값. */
    public static Optional<Result> read(XSSFWorkbook wb) {
        Long estimateId = marker(wb, TemplateFiller.PROP_ESTIMATE_ID).map(XlsxEstimateReader::parseLong).orElse(null);
        if (estimateId == null) {
            return Optional.empty();
        }
        String version = marker(wb, TemplateFiller.PROP_ESTIMATE_VERSION).orElse(null);
        TemplateLayout layout = null;
        for (int i = 0; i < Math.min(wb.getNumberOfSheets(), 5) && layout == null; i++) {
            layout = TemplateLayout.detect(wb.getSheetAt(i), i).orElse(null);
        }
        if (layout == null) {
            return Optional.empty();
        }
        FormulaEvaluator evaluator = wb.getCreationHelper().createFormulaEvaluator();
        Sheet sheet = wb.getSheetAt(layout.sheetIndex());
        List<ReadItem> items = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        for (int r = layout.firstItemRow(); r < layout.footerRow(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) {
                continue;
            }
            int excelRow = r + 1;
            String name = text(row, layout.nameCol(), evaluator);
            BigDecimal qty = number(row, layout.qtyCol(), evaluator);
            BigDecimal price = number(row, layout.priceCol(), evaluator);
            if (name == null) {
                if ((qty != null && qty.signum() != 0) || (price != null && price.signum() != 0)) {
                    errors.add(excelRow + "행: 품명이 비어 있는데 수량·단가가 있습니다.");
                }
                continue;
            }
            String size = text(row, layout.sizeCol(), evaluator);
            String unit = text(row, layout.unitCol(), evaluator);
            String note = text(row, layout.noteCol(), evaluator);
            if (unit == null) {
                unit = DEFAULT_UNIT;
                warnings.add(excelRow + "행: 규격(단위)이 비어 있어 '" + DEFAULT_UNIT + "'로 둡니다.");
            }
            if (qty == null && text(row, layout.qtyCol(), evaluator) != null) {
                errors.add(excelRow + "행: 수량을 숫자로 읽을 수 없습니다.");
                continue;
            }
            if (price == null && text(row, layout.priceCol(), evaluator) != null) {
                errors.add(excelRow + "행: 단가를 숫자로 읽을 수 없습니다.");
                continue;
            }
            if (qty == null) {
                qty = BigDecimal.ONE;
                warnings.add(excelRow + "행: 수량이 비어 있어 1로 둡니다.");
            }
            if (price == null) {
                price = BigDecimal.ZERO;
                warnings.add(excelRow + "행: 단가가 비어 있어 0원으로 둡니다.");
            }
            checkLength(errors, excelRow, "품명", name, MAX_NAME);
            checkLength(errors, excelRow, "사이즈", size, MAX_SIZE);
            checkLength(errors, excelRow, "규격(단위)", unit, MAX_UNIT);
            checkLength(errors, excelRow, "비고", note, MAX_NOTE);
            if (qty.signum() <= 0 || qty.compareTo(MAX_QUANTITY) > 0 || qty.stripTrailingZeros().scale() > 2) {
                errors.add(excelRow + "행: 수량은 0보다 크고 소수 2자리까지만 됩니다.");
            }
            if (price.signum() < 0 || price.compareTo(MAX_UNIT_PRICE) > 0 || price.stripTrailingZeros().scale() > 2) {
                errors.add(excelRow + "행: 단가는 0 이상이고 소수 2자리까지만 됩니다.");
            }
            BigDecimal amount = number(row, layout.amountCol(), evaluator);
            if (amount != null && amount.setScale(0, RoundingMode.HALF_UP)
                    .compareTo(qty.multiply(price).setScale(0, RoundingMode.HALF_UP)) != 0) {
                warnings.add(excelRow + "행: 엑셀 금액(" + amount.toPlainString() + ")이 수량×단가와 달라 수량×단가로 저장합니다.");
            }
            items.add(new ReadItem(excelRow, name, size, unit, qty, price, note));
        }
        if (items.isEmpty()) {
            errors.add("품목이 한 줄도 없습니다.");
        }
        return Optional.of(new Result(estimateId, version, items, errors, warnings));
    }

    private static void checkLength(List<String> errors, int excelRow, String label, String value, int max) {
        if (value != null && value.codePointCount(0, value.length()) > max) {
            errors.add(excelRow + "행: " + label + "은(는) " + max + "자 이하여야 합니다.");
        }
    }

    private static Optional<String> marker(XSSFWorkbook wb, String name) {
        POIXMLProperties.CustomProperties custom = wb.getProperties().getCustomProperties();
        CTProperty p = custom.getProperty(name);
        if (p == null || !p.isSetLpwstr()) {
            return Optional.empty();
        }
        String v = p.getLpwstr().strip();
        return v.isEmpty() ? Optional.empty() : Optional.of(v);
    }

    private static Long parseLong(String s) {
        try {
            return Long.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String text(Row row, int col, FormulaEvaluator evaluator) {
        if (col < 0) {
            return null;
        }
        Cell cell = row.getCell(col);
        if (cell == null) {
            return null;
        }
        CellType type = cell.getCellType() == CellType.FORMULA ? evaluator.evaluateFormulaCell(cell) : cell.getCellType();
        String v = switch (type) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
        if (v == null) {
            return null;
        }
        v = v.strip();
        return v.isEmpty() ? null : v;
    }

    private static BigDecimal number(Row row, int col, FormulaEvaluator evaluator) {
        if (col < 0) {
            return null;
        }
        Cell cell = row.getCell(col);
        if (cell == null) {
            return null;
        }
        try {
            CellType type = cell.getCellType() == CellType.FORMULA ? evaluator.evaluateFormulaCell(cell) : cell.getCellType();
            if (type == CellType.NUMERIC) {
                // 엑셀 double 오차(예: 0.1+0.2)를 저장 단위 소수 2자리 근처로 정리
                return BigDecimal.valueOf(cell.getNumericCellValue()).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros();
            }
            if (type == CellType.STRING) {
                String s = cell.getStringCellValue().replaceAll("[,\\s원]", "");
                return s.isEmpty() ? null : new BigDecimal(s);
            }
        } catch (RuntimeException e) {
            return null;
        }
        return null;
    }
}
