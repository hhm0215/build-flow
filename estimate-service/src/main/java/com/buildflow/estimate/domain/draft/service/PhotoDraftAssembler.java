package com.buildflow.estimate.domain.draft.service;

import com.buildflow.estimate.domain.draft.dto.PhotoDraftItemResponse;
import com.buildflow.estimate.domain.draft.dto.PhotoDraftItemResponse.PriceSource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 사진에서 읽은 품목을 견적 저장 규칙(이름 200자·단위 20자·수량 소수 2자리·단가 원 단위)에 맞추고,
 * 단가가 비면 과거 견적 단가 사전으로 채운다. 금액은 서버 저장 규칙과 같은 수량 × 단가로만 계산한다.
 */
public final class PhotoDraftAssembler {

    static final int MAX_NAME = 200;
    static final int MAX_UNIT = 20;
    static final int MAX_SIZE = 100;
    static final String DEFAULT_UNIT = "식";
    /** 저장 가능 범위(EstimateItemRequest: 수량 정수 8자리, 단가 정수 13자리). 넘으면 읽기 오류로 보고 버린다. */
    static final BigDecimal MAX_QUANTITY = new BigDecimal("99999999.99");
    static final BigDecimal MAX_UNIT_PRICE = new BigDecimal("9999999999999");

    private PhotoDraftAssembler() {
    }

    public static List<PhotoDraftItemResponse> assemble(List<PhotoReadItem> readItems, PriceDictionary dictionary) {
        List<PhotoDraftItemResponse> result = new ArrayList<>();
        for (PhotoReadItem read : readItems) {
            String baseName = trimToNull(read.itemName());
            if (baseName == null) {
                continue;
            }
            String spec = trimToNull(read.spec());
            // 사이즈·규격은 품목명에 섞지 않고 견적 품목의 사이즈 칸으로 보낸다(회사 양식의 "사이즈" 열)
            String itemName = truncate(baseName, MAX_NAME);
            String size = spec == null ? null : truncate(spec, MAX_SIZE);
            // 과거 적재분은 사이즈를 품목명 괄호로 붙인 표기가 있어 사전 조회에만 결합 이름을 쓴다
            String combinedName = spec == null ? baseName : baseName + " (" + spec + ")";
            BigDecimal quantity = normalizeQuantity(read.quantity());
            BigDecimal photoPrice = normalizePrice(read.unitPrice());

            // 품목명만으로 먼저 찾고, 규격까지 붙인 이름이 과거에 그대로 있으면 그쪽을 우선한다
            Optional<PriceDictionary.Match> match = spec == null
                    ? dictionary.lookup(baseName, read.unit())
                    : dictionary.lookup(combinedName, read.unit())
                            .filter(m -> m.type() == PriceDictionary.MatchType.EXACT)
                            .or(() -> dictionary.lookup(baseName, read.unit()));

            String unit = trimToNull(read.unit());
            if (unit == null) {
                unit = match.map(m -> m.reference().unit()).map(PhotoDraftAssembler::trimToNull).orElse(DEFAULT_UNIT);
            }
            unit = truncate(unit, MAX_UNIT);

            PriceSource source;
            BigDecimal unitPrice;
            if (photoPrice != null && photoPrice.signum() > 0) {
                source = PriceSource.PHOTO;
                unitPrice = photoPrice;
            } else if (match.isPresent()) {
                source = PriceSource.HISTORY;
                unitPrice = normalizePrice(match.get().reference().latestUnitPrice());
            } else {
                source = PriceSource.NONE;
                unitPrice = BigDecimal.ZERO;
            }
            BigDecimal amount = quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);

            PriceReference ref = match.map(PriceDictionary.Match::reference).orElse(null);
            result.add(new PhotoDraftItemResponse(
                    itemName, size, unit, quantity, unitPrice, amount, source,
                    match.map(m -> m.type().name()).orElse(null),
                    ref == null ? null : ref.itemName(),
                    ref == null ? null : ref.latestEstimateId(),
                    ref == null ? null : ref.latestEstimateDate(),
                    ref == null ? null : ref.minUnitPrice(),
                    ref == null ? null : ref.maxUnitPrice(),
                    ref == null ? null : ref.count()));
        }
        return result;
    }

    /** 수량은 소수 2자리, 0 이하·없음·범위 초과는 1로 둔다(사람이 확인). */
    private static BigDecimal normalizeQuantity(BigDecimal raw) {
        if (raw == null || raw.signum() <= 0 || raw.compareTo(MAX_QUANTITY) > 0) {
            return BigDecimal.ONE.setScale(2);
        }
        BigDecimal scaled = raw.setScale(2, RoundingMode.HALF_UP);
        return scaled.signum() <= 0 ? BigDecimal.ONE.setScale(2) : scaled;
    }

    /** 단가는 원 단위 정수. 음수·범위 초과는 읽기 오류로 보고 null. */
    private static BigDecimal normalizePrice(BigDecimal raw) {
        if (raw == null || raw.signum() < 0) {
            return null;
        }
        BigDecimal scaled = raw.setScale(0, RoundingMode.HALF_UP);
        return scaled.compareTo(MAX_UNIT_PRICE) > 0 ? null : scaled;
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.strip();
        return t.isEmpty() ? null : t;
    }

    private static String truncate(String s, int max) {
        if (s.codePointCount(0, s.length()) <= max) {
            return s;
        }
        return s.substring(0, s.offsetByCodePoints(0, max));
    }
}
