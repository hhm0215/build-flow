package com.buildflow.estimate.domain.draft.controller;

import com.buildflow.estimate.domain.draft.dto.PhotoDraftResponse;
import com.buildflow.estimate.domain.draft.service.PhotoDraftService;
import com.buildflow.estimate.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/estimates")
@RequiredArgsConstructor
public class PhotoDraftController {

    private final PhotoDraftService photoDraftService;

    /** 견적서·공내역서 사진 한 장 → 견적 작성 화면에 채울 초안(저장된 견적 아님). */
    @PostMapping(value = "/photo-drafts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PhotoDraftResponse>> create(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success(photoDraftService.createDraft(file)));
    }
}
