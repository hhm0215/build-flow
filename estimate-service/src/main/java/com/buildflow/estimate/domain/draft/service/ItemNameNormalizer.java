package com.buildflow.estimate.domain.draft.service;

import java.text.Normalizer;
import java.util.Locale;

/**
 * 품목명·단위 표기 차이(전각/반각, 띄어쓰기, 괄호·기호, 대소문자)를 흡수해 과거 견적과 비교할 키를 만든다.
 * 키는 비교 전용이며 화면·저장에는 원래 표기를 그대로 쓴다.
 */
final class ItemNameNormalizer {

    private ItemNameNormalizer() {
    }

    /** 한글·영문·숫자만 남긴 소문자 키. 기호·공백은 버린다(예: "SUS 304 (1.2T)" → "sus30412t"). */
    static String key(String raw) {
        if (raw == null) {
            return "";
        }
        String nfkc = Normalizer.normalize(raw, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(nfkc.length());
        nfkc.codePoints()
                .filter(cp -> Character.isLetterOrDigit(cp))
                .forEach(sb::appendCodePoint);
        return sb.toString();
    }

    /** 단위 키. ㎡·m2·M2, ㎥·m3, EA·ea·개 같은 같은 뜻의 표기를 하나로 모은다. */
    static String unitKey(String raw) {
        String k = key(raw);
        return switch (k) {
            case "m2", "㎡", "제곱미터", "평방미터" -> "m2";
            case "m3", "㎥", "세제곱미터", "입방미터" -> "m3";
            case "ea", "개", "개소" -> "ea";
            case "식", "式", "ls", "lot" -> "식";
            case "m", "미터" -> "m";
            default -> k;
        };
    }

    /**
     * 편집 거리 기반 유사도(0~1) = 1 - (고쳐야 할 글자 수 / 긴 쪽 글자 수).
     * 오타 한 글자("블루메쯔"/"블루메츠")는 높게, 글자가 덧붙은 다른 공사("유리파티션"/"유리파티션철거")는 낮게 나온다.
     */
    static double similarity(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        if (a.equals(b)) {
            return 1;
        }
        int[] x = a.codePoints().toArray();
        int[] y = b.codePoints().toArray();
        int[] prev = new int[y.length + 1];
        int[] cur = new int[y.length + 1];
        for (int j = 0; j <= y.length; j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= x.length; i++) {
            cur[0] = i;
            for (int j = 1; j <= y.length; j++) {
                int cost = x[i - 1] == y[j - 1] ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] t = prev;
            prev = cur;
            cur = t;
        }
        return 1.0 - (double) prev[y.length] / Math.max(x.length, y.length);
    }
}
