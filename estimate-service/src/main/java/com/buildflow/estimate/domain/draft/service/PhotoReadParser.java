package com.buildflow.estimate.domain.draft.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 사진 판독 모델에 줄 지시문과, 모델 응답에서 품목 JSON을 꺼내는 해석기. 모델 종류와 무관하게 같은 형식을 쓴다.
 * 모델이 설명·코드블록을 섞어도 각 '{' 위치부터 마지막 '}'까지 순서대로 시도해 처음 성공한 객체를 쓴다.
 */
public final class PhotoReadParser {

    public static final String PROMPT = """
            이 사진은 한국 건설·인테리어 공사의 견적서 또는 공내역서(물량 내역)입니다.
            표의 품목 줄만 위에서 아래 순서로 빠짐없이 읽으세요. 제목·소계·합계·부가세·날짜·회사 정보 줄은 품목이 아닙니다.
            각 품목은 품명(itemName), 규격·사이즈(spec), 단위(unit), 수량(quantity), 단가(unitPrice)로 적습니다.
            - 보이지 않거나 비어 있는 값은 null로 둡니다. 추측해서 채우지 마세요.
            - 숫자는 쉼표·원 표시 없이 숫자만 적습니다(예: 1,250,000원 → 1250000).
            - 글자는 사진에 적힌 그대로 옮깁니다(맞춤법을 고치지 마세요).
            문서 제목이나 현장명이 보이면 title에, 없으면 null로 둡니다.
            설명 없이 아래 JSON 객체 하나만 출력하세요.
            {"title": null, "items": [{"itemName": "", "spec": null, "unit": null, "quantity": null, "unitPrice": null}]}
            """;

    private PhotoReadParser() {
    }

    /** 해석 결과. title은 없을 수 있다. */
    public record Parsed(String title, List<PhotoReadItem> items) {
    }

    /** 품목 배열을 찾지 못하면 빈 Optional. 품목이 0개인 객체는 성공(빈 목록)으로 본다. */
    public static Optional<Parsed> parse(String text, ObjectMapper mapper) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        int end = text.lastIndexOf('}');
        for (int start = text.indexOf('{'); start != -1 && start < end; start = text.indexOf('{', start + 1)) {
            JsonNode root;
            try {
                root = mapper.readTree(text.substring(start, end + 1));
            } catch (Exception ignored) {
                continue;
            }
            if (root == null || !root.isObject() || !root.path("items").isArray()) {
                continue;
            }
            List<PhotoReadItem> items = new ArrayList<>();
            for (JsonNode node : root.path("items")) {
                if (!node.isObject()) {
                    continue;
                }
                items.add(new PhotoReadItem(
                        text(node, "itemName"), text(node, "spec"), text(node, "unit"),
                        number(node, "quantity"), number(node, "unitPrice")));
            }
            return Optional.of(new Parsed(text(root, "title"), items));
        }
        return Optional.empty();
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.get(field);
        if (v == null || v.isNull()) {
            return null;
        }
        String s = v.isTextual() ? v.asText() : v.toString();
        s = s.strip();
        return s.isEmpty() || "null".equalsIgnoreCase(s) ? null : s;
    }

    /** 숫자 또는 "1,250,000원" 같은 문자열을 숫자로. 읽을 수 없으면 null. */
    static BigDecimal number(JsonNode node, String field) {
        JsonNode v = node.get(field);
        if (v == null || v.isNull()) {
            return null;
        }
        if (v.isNumber()) {
            return v.decimalValue();
        }
        String digits = v.asText().replaceAll("[,\\s원₩]", "");
        if (digits.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(digits);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
