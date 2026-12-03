package com.buildflow.estimate.domain.export.service;

import java.math.BigDecimal;

/** 엑셀에 쓸 품목 한 줄. */
public record ExportItem(String itemName, String size, String unit, BigDecimal quantity, BigDecimal unitPrice, String note) {
}
