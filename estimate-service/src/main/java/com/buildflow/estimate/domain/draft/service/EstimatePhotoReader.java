package com.buildflow.estimate.domain.draft.service;

/**
 * 견적 사진을 읽어 모델의 원문 응답(JSON 포함 텍스트)을 돌려주는 판독기. 해석은 {@link PhotoReadParser}가 맡는다.
 */
public interface EstimatePhotoReader {

    /** 기록용 제공자 이름(claude / ollama). */
    String provider();

    /** 기록용 모델 이름. */
    String model();

    /** 설정상 사용할 수 있는지(예: API 키가 있는지). */
    boolean available();

    /** 사진(JPEG/PNG/WebP 바이트)을 읽어 모델 원문 응답을 돌려준다. 실패하면 예외. */
    String read(byte[] image, String mediaType);
}
