package com.buildflow.estimate.domain.export.controller;

import com.buildflow.estimate.domain.export.dto.ExportTemplateResponse;
import com.buildflow.estimate.domain.export.dto.XlsxSyncPreviewResponse;
import com.buildflow.estimate.domain.export.service.EstimateExportService;
import com.buildflow.estimate.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/estimates")
@RequiredArgsConstructor
public class EstimateExportController {

    static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final EstimateExportService exportService;

    /** 회사 견적서 양식(xlsx) 등록. 가장 최근 등록본으로 내려받는다. */
    @PostMapping(value = "/export-template", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ExportTemplateResponse>> registerTemplate(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success(exportService.registerTemplate(file)));
    }

    /** 등록된 양식 정보. 없으면 data가 null. */
    @GetMapping("/export-template")
    public ResponseEntity<ApiResponse<ExportTemplateResponse>> currentTemplate() {
        return ResponseEntity.ok(ApiResponse.success(exportService.currentTemplate().orElse(null)));
    }

    /** 견적을 등록된 회사 양식으로 채운 xlsx. */
    @GetMapping("/{id}/export")
    public ResponseEntity<byte[]> export(@PathVariable Long id) {
        EstimateExportService.ExportFile file = exportService.export(id);
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(file.content());
    }

    /** 엑셀에서 고친 견적서 파일 미리보기(저장 안 함). 반영은 기존 견적 수정 API로 한다. */
    @PostMapping(value = "/xlsx-sync/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<XlsxSyncPreviewResponse>> previewSync(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success(exportService.previewSync(file)));
    }
}
