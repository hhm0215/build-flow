package com.buildflow.estimate.domain.export.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/** 등록한 회사 견적서 양식 원본(체크섬·보관 경로). 가장 최근 등록본을 쓰고 이전 등록본은 이력으로 남긴다. */
@Entity
@Table(name = "estimate_export_templates")
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EstimateExportTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(length = 255)
    private String originalFileName;

    @Column(nullable = false, length = 255)
    private String storedPath;

    @Column(nullable = false)
    private Long fileSize;

    @Column(nullable = false)
    private Integer itemCapacity;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public EstimateExportTemplate(String sha256, String originalFileName, String storedPath, Long fileSize, Integer itemCapacity) {
        this.sha256 = sha256;
        this.originalFileName = originalFileName;
        this.storedPath = storedPath;
        this.fileSize = fileSize;
        this.itemCapacity = itemCapacity;
    }
}
