package com.buildflow.estimate.domain.export.service;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 회사 견적서 양식에서 칸 위치를 찾는다(행·열 0부터).
 * 머리글 행은 "품명·수량·단가·금액" 글자로 찾고, 열 위치도 머리글 글자로 정해 거래처별 사본처럼 칸이 조금 달라도 동작한다.
 * 수신처·현장명·연도 칸은 회사 양식 배치(머리글 기준 위쪽 고정 위치)를 따른다.
 */
public record TemplateLayout(
        int sheetIndex,
        int headerRow,
        int firstItemRow,
        /** 품목 칸 다음 첫 행(예: "비고" 줄). 품목이 이 행 앞까지 들어간다 */
        int footerRow,
        int noCol,
        int nameCol,
        int sizeCol,
        int unitCol,
        int qtyCol,
        int priceCol,
        int amountCol,
        int noteCol,
        int totalRow,
        int totalCol,
        int recipientRow,
        int recipientCol,
        int siteRow,
        int siteCol,
        int yearRow,
        int yearCol
) {
    static final int SCAN_ROWS = 60;

    public int itemCapacity() {
        return footerRow - firstItemRow;
    }

    public static Optional<TemplateLayout> detect(Sheet sheet, int sheetIndex) {
        for (int r = 0; r < SCAN_ROWS; r++) {
            Row row = sheet.getRow(r);
            if (row == null) {
                continue;
            }
            Map<String, Integer> cols = new HashMap<>();
            for (Cell cell : row) {
                String label = norm(text(cell));
                String key = switch (label) {
                    case "NO", "NO.", "번호" -> "no";
                    case "품명", "품목" -> "name";
                    case "사이즈" -> "size";
                    case "규격", "단위" -> "unit";
                    case "수량" -> "qty";
                    case "단가" -> "price";
                    case "금액" -> "amount";
                    case "비고" -> "note";
                    default -> null;
                };
                if (key != null) {
                    cols.putIfAbsent(key, cell.getColumnIndex());
                }
            }
            if (!(cols.containsKey("name") && cols.containsKey("qty") && cols.containsKey("price") && cols.containsKey("amount"))) {
                continue;
            }
            int first = r + 1;
            int footer = findFooter(sheet, first, cols.getOrDefault("no", cols.get("name")), cols.get("amount"));
            int[] total = findTotal(sheet, r);
            if (footer <= first || total == null) {
                return Optional.empty();
            }
            int nameCol = cols.get("name");
            int sizeCol = cols.getOrDefault("size", -1);
            return Optional.of(new TemplateLayout(sheetIndex, r, first, footer,
                    cols.getOrDefault("no", -1), nameCol, sizeCol, cols.getOrDefault("unit", -1),
                    cols.get("qty"), cols.get("price"), cols.get("amount"), cols.getOrDefault("note", -1),
                    total[0], total[1],
                    r - 7, nameCol, r - 6, sizeCol >= 0 ? sizeCol : nameCol, r - 8, nameCol));
        }
        return Optional.empty();
    }

    /** 품목 칸이 끝나는 행: 번호 칸에 숫자·수식이 아닌 글자(예: "비고")가 처음 나오거나, 금액 칸 수식이 끊기는 행. */
    private static int findFooter(Sheet sheet, int first, int noCol, int amountCol) {
        int last = Math.max(sheet.getLastRowNum(), first);
        for (int r = first; r <= last + 1; r++) {
            Row row = sheet.getRow(r);
            Cell no = row == null ? null : row.getCell(noCol);
            if (no != null && no.getCellType() == CellType.STRING && !norm(no.getStringCellValue()).isEmpty()) {
                return r;
            }
            Cell amount = row == null ? null : row.getCell(amountCol);
            boolean amountFormula = amount != null && amount.getCellType() == CellType.FORMULA;
            boolean numbered = no != null && (no.getCellType() == CellType.NUMERIC || no.getCellType() == CellType.FORMULA);
            if (!amountFormula && !numbered) {
                return r;
            }
        }
        return last + 1;
    }

    /** 머리글 위에서 "합계" 글자 칸을 찾고, 그 글자의 병합 범위 바로 오른쪽 칸을 합계 값 칸으로 본다. */
    private static int[] findTotal(Sheet sheet, int headerRow) {
        for (int r = headerRow - 1; r >= Math.max(0, headerRow - 6); r--) {
            Row row = sheet.getRow(r);
            if (row == null) {
                continue;
            }
            for (Cell cell : row) {
                if (norm(text(cell)).startsWith("합계")) {
                    int end = cell.getColumnIndex();
                    for (CellRangeAddress range : sheet.getMergedRegions()) {
                        if (range.isInRange(r, cell.getColumnIndex())) {
                            end = range.getLastColumn();
                        }
                    }
                    return new int[]{r, end + 1};
                }
            }
        }
        return null;
    }

    static String text(Cell cell) {
        return cell != null && cell.getCellType() == CellType.STRING ? cell.getStringCellValue() : "";
    }

    static String norm(String s) {
        return s == null ? "" : s.replaceAll("\\s+", "").toUpperCase();
    }
}
