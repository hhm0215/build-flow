package com.buildflow.estimate.domain.draft.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 과거 견적 품목으로 만든 단가 사전. 품목명 정규화 키로 묶고, 같은 품목이라도 단위가 다르면 다른 단가로 본다.
 * 조회는 정확히 같은 키를 먼저 찾고, 없으면 편집 거리 유사도가 기준 이상인 가장 비슷한 품목을 돌려준다.
 */
public final class PriceDictionary {

    /** 유사 품목으로 인정하는 최소 유사도(편집 거리). 8글자에 1글자 오타(0.875)는 잡고, 글자가 붙은 다른 공사는 제외한다. */
    static final double SIMILAR_THRESHOLD = 0.8;

    /** 정규화 키 → (단위 키 → 단가 요약). */
    private final Map<String, Map<String, PriceReference>> byName;

    private PriceDictionary(Map<String, Map<String, PriceReference>> byName) {
        this.byName = byName;
    }

    public static PriceDictionary from(List<ItemPriceRow> rows) {
        Map<String, Map<String, List<ItemPriceRow>>> grouped = new HashMap<>();
        for (ItemPriceRow row : rows) {
            if (row.unitPrice() == null || row.unitPrice().signum() <= 0) {
                continue;
            }
            String nameKey = ItemNameNormalizer.key(row.itemName());
            if (nameKey.isEmpty()) {
                continue;
            }
            grouped.computeIfAbsent(nameKey, k -> new HashMap<>())
                    .computeIfAbsent(ItemNameNormalizer.unitKey(row.unit()), k -> new ArrayList<>())
                    .add(row);
        }
        Map<String, Map<String, PriceReference>> result = new HashMap<>();
        grouped.forEach((nameKey, units) -> {
            Map<String, PriceReference> refs = new HashMap<>();
            units.forEach((unitKey, list) -> refs.put(unitKey, summarize(list)));
            result.put(nameKey, refs);
        });
        return new PriceDictionary(result);
    }

    public boolean isEmpty() {
        return byName.isEmpty();
    }

    /** 사전에 든 서로 다른 품목(정규화 키) 수. */
    public int size() {
        return byName.size();
    }

    /**
     * 품목명·단위로 과거 단가를 찾는다. 단위가 비었거나 같은 단위 기록이 없으면 가장 많이 쓰인 단위의 기록을 쓴다.
     */
    public Optional<Match> lookup(String itemName, String unit) {
        String nameKey = ItemNameNormalizer.key(itemName);
        if (nameKey.isEmpty()) {
            return Optional.empty();
        }
        Map<String, PriceReference> exact = byName.get(nameKey);
        if (exact != null) {
            return Optional.of(new Match(MatchType.EXACT, pickUnit(exact, unit)));
        }
        String bestKey = null;
        double best = 0;
        for (String candidate : byName.keySet()) {
            double score = ItemNameNormalizer.similarity(nameKey, candidate);
            // 같은 점수면 키 사전순으로 골라 실행마다 결과가 같게 한다
            if (score > best || (score == best && bestKey != null && candidate.compareTo(bestKey) < 0)) {
                best = score;
                bestKey = candidate;
            }
        }
        if (bestKey == null || best < SIMILAR_THRESHOLD) {
            return Optional.empty();
        }
        return Optional.of(new Match(MatchType.SIMILAR, pickUnit(byName.get(bestKey), unit)));
    }

    private static PriceReference pickUnit(Map<String, PriceReference> refs, String unit) {
        String unitKey = ItemNameNormalizer.unitKey(unit);
        if (!unitKey.isEmpty() && refs.containsKey(unitKey)) {
            return refs.get(unitKey);
        }
        return refs.values().stream()
                .max(Comparator.comparingInt(PriceReference::count)
                        .thenComparing(PriceReference::latestEstimateDate, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(PriceReference::latestEstimateId))
                .orElseThrow();
    }

    private static PriceReference summarize(List<ItemPriceRow> rows) {
        ItemPriceRow latest = rows.stream()
                .max(Comparator.comparing(ItemPriceRow::estimateDate, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .thenComparing(ItemPriceRow::estimateId))
                .orElseThrow();
        BigDecimal min = rows.stream().map(ItemPriceRow::unitPrice).min(BigDecimal::compareTo).orElseThrow();
        BigDecimal max = rows.stream().map(ItemPriceRow::unitPrice).max(BigDecimal::compareTo).orElseThrow();
        return new PriceReference(latest.itemName(), latest.unit(), latest.unitPrice(), latest.estimateId(),
                latest.estimateDate(), min, max, rows.size());
    }

    public enum MatchType {
        /** 정규화 키가 같은 품목 */
        EXACT,
        /** 표기가 조금 다른 비슷한 품목(사람 확인 필요) */
        SIMILAR
    }

    public record Match(MatchType type, PriceReference reference) {
    }
}
