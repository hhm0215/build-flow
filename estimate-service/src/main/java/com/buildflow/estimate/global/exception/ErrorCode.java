package com.buildflow.estimate.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // Estimate
    ESTIMATE_NOT_FOUND(HttpStatus.NOT_FOUND, "견적서를 찾을 수 없습니다."),
    ESTIMATE_ALREADY_CONFIRMED(HttpStatus.CONFLICT, "이미 확정된 견적서입니다."),
    CONFIRMED_ESTIMATE_DELETE_NOT_ALLOWED(HttpStatus.CONFLICT, "확정된 견적서는 삭제할 수 없습니다."),
    ESTIMATE_SUPERSEDED(HttpStatus.CONFLICT, "수정본으로 대체된 견적서는 이력으로 보존되어 수정·확정·삭제할 수 없습니다."),
    INVALID_ESTIMATE_RELATION(HttpStatus.BAD_REQUEST,
            "수정본·추가공사는 같은 현장의 확정(또는 대체된) 원 견적을 선택해야 합니다."),
    ESTIMATE_ITEMS_REQUIRED(HttpStatus.BAD_REQUEST, "견적 항목이 최소 1개 이상 필요합니다."),
    INVALID_ESTIMATE_AMOUNT(HttpStatus.BAD_REQUEST, "견적 수량·단가·금액은 저장 가능한 소수 2자리와 범위에 맞아야 합니다."),
    INVALID_SITE_REFERENCE(HttpStatus.BAD_REQUEST, "유효한 현장을 찾을 수 없습니다."),
    SITE_REFERENCE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "현장 확인 서비스를 사용할 수 없습니다."),
    SITE_ARCHIVED_DOCUMENT_LOCKED(HttpStatus.CONFLICT, "보관된 현장의 자료는 현장을 복원한 뒤 수정·삭제할 수 있습니다."),
    SITE_ARCHIVED(HttpStatus.BAD_REQUEST, "보관된 현장에는 새 자료를 등록할 수 없습니다. 현장을 복원한 뒤 등록해 주세요."),

    // Parse
    INVALID_FILE_FORMAT(HttpStatus.BAD_REQUEST, "xlsx 형식의 파일만 업로드 가능합니다."),
    EXCEL_PARSE_FAILED(HttpStatus.UNPROCESSABLE_ENTITY, "엑셀 파일 파싱에 실패했습니다."),
    OLLAMA_API_FAILED(HttpStatus.SERVICE_UNAVAILABLE, "AI 파싱 서비스에 연결할 수 없습니다. Ollama가 실행 중인지 확인해주세요."),
    OLLAMA_PARSE_FAILED(HttpStatus.UNPROCESSABLE_ENTITY, "AI가 공내역서 항목을 추출하지 못했습니다. 파일 형식을 확인해주세요."),

    // Photo draft
    INVALID_PHOTO_FORMAT(HttpStatus.BAD_REQUEST, "JPG·PNG·WebP 사진만 올릴 수 있습니다(10MB 이하)."),
    PHOTO_STORAGE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "사진 원본을 보관하지 못했습니다. 잠시 후 다시 시도해 주세요."),
    PHOTO_READER_BUSY(HttpStatus.TOO_MANY_REQUESTS, "다른 사진을 읽는 중입니다. 잠시 후 다시 시도해 주세요."),
    PHOTO_READ_FAILED(HttpStatus.UNPROCESSABLE_ENTITY, "사진에서 견적 품목을 읽지 못했습니다. 표가 잘 보이게 다시 찍어 주세요."),
    PHOTO_READER_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "사진을 읽을 AI에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요."),
    INVALID_EXPORT_TEMPLATE(HttpStatus.BAD_REQUEST, "견적서 양식을 찾지 못했습니다. 품명·수량·단가·금액 머리글과 합계 칸이 있는 xlsx(5MB 이하)를 올려 주세요."),
    EXPORT_TEMPLATE_NOT_REGISTERED(HttpStatus.CONFLICT, "등록된 견적서 양식이 없습니다. 먼저 회사 견적서 양식을 올려 주세요."),
    EXPORT_TEMPLATE_STORAGE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "견적서 양식을 보관하거나 읽지 못했습니다. 잠시 후 다시 시도해 주세요."),
    INVALID_SYNC_FILE(HttpStatus.BAD_REQUEST, "사이트에서 내려받은 견적서 엑셀(xlsx, 5MB 이하)만 다시 올릴 수 있습니다. 다른 이름으로 저장해도 되지만 다른 파일에 옮겨 적으면 인식하지 못합니다.");

    private final HttpStatus status;
    private final String message;
}
