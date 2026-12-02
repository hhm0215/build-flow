package com.buildflow.estimate.domain.draft.dto;

import java.util.List;

/**
 * 사진 견적 초안 결과. 저장되는 견적이 아니라 견적 작성 화면을 미리 채우는 값이다(사람이 확인·저장해야 견적이 된다).
 *
 * @param draftId       보존된 원본 사진·판독 기록 id
 * @param fileName      올린 파일 이름
 * @param title         사진에서 읽은 제목·현장명(없으면 null)
 * @param provider      판독에 쓴 제공자(claude / ollama)
 * @param model         판독에 쓴 모델
 * @param itemCount     품목 수
 * @param historyMatched 과거 견적에서 단가를 찾은 품목 수(사진 단가가 있어도 과거 기록이 있으면 포함)
 * @param needsPrice    단가 근거가 없어 직접 입력해야 하는 품목 수
 * @param dictionarySize 단가 사전에 든 과거 품목 종류 수
 * @param items         품목 목록
 */
public record PhotoDraftResponse(
        Long draftId,
        String fileName,
        String title,
        String provider,
        String model,
        int itemCount,
        int historyMatched,
        int needsPrice,
        int dictionarySize,
        List<PhotoDraftItemResponse> items
) {
}
