package com.buildflow.estimate.domain.draft.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * 사진 견적 초안 1건. 원본 사진(체크섬·저장 경로)은 업로드 시점에 고정하고 덮어쓰지 않으며,
 * AI 해석 결과(제공자·모델·원문 응답)는 별도 칸에 남겨 나중에 원본과 대조할 수 있게 한다.
 */
@Entity
@Table(name = "estimate_photo_drafts",
        indexes = @Index(name = "idx_estimate_photo_drafts_sha256", columnList = "sha256"))
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EstimatePhotoDraft {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 255)
    private String originalFilename;

    @Column(nullable = false, length = 50)
    private String contentType;

    @Column(nullable = false)
    private Long sizeBytes;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(nullable = false, length = 500)
    private String storedPath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PhotoDraftStatus status;

    @Column(length = 20)
    private String provider;

    @Column(length = 100)
    private String model;

    @Column(columnDefinition = "longtext")
    private String rawResponse;

    private Integer itemCount;

    @Column(length = 500)
    private String errorMessage;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime completedAt;

    @Builder
    public EstimatePhotoDraft(String originalFilename, String contentType, Long sizeBytes,
                              String sha256, String storedPath) {
        this.originalFilename = originalFilename;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.sha256 = sha256;
        this.storedPath = storedPath;
        this.status = PhotoDraftStatus.PROCESSING;
    }

    public void succeed(String provider, String model, String rawResponse, int itemCount) {
        this.status = PhotoDraftStatus.SUCCESS;
        this.provider = provider;
        this.model = model;
        this.rawResponse = rawResponse;
        this.itemCount = itemCount;
        this.completedAt = LocalDateTime.now();
    }

    public void fail(String provider, String model, String rawResponse, String errorMessage) {
        this.status = PhotoDraftStatus.FAILED;
        this.provider = provider;
        this.model = model;
        this.rawResponse = rawResponse;
        this.errorMessage = errorMessage == null || errorMessage.length() <= 500
                ? errorMessage : errorMessage.substring(0, 500);
        this.completedAt = LocalDateTime.now();
    }
}
