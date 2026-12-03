package com.buildflow.estimate.domain.export.service;

import com.buildflow.estimate.domain.draft.service.PhotoDraftService;
import com.buildflow.estimate.domain.draft.service.PhotoStorage;
import com.buildflow.estimate.domain.estimate.dto.EstimateResponse;
import com.buildflow.estimate.domain.estimate.service.EstimateService;
import com.buildflow.estimate.domain.estimate.entity.EstimateStatus;
import com.buildflow.estimate.domain.export.dto.ExportTemplateResponse;
import com.buildflow.estimate.domain.export.dto.XlsxSyncPreviewResponse;
import com.buildflow.estimate.domain.export.entity.EstimateExportTemplate;
import com.buildflow.estimate.domain.export.repository.EstimateExportTemplateRepository;
import com.buildflow.estimate.global.exception.BusinessException;
import com.buildflow.estimate.global.exception.ErrorCode;
import com.buildflow.estimate.infra.feign.SiteReferenceClient;
import com.buildflow.estimate.infra.feign.SiteSummaryResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

/**
 * 회사 견적서 양식 등록과 견적 → 양식 엑셀 내려받기.
 * 양식 원본은 내용 SHA-256 이름으로 그대로 보관하고(덮어쓰지 않음), 내려받기 때마다 원본을 열어 새 파일을 만든다.
 */
@Slf4j
@Service
public class EstimateExportService {

    static final long MAX_TEMPLATE_BYTES = 5L * 1024 * 1024;
    static final long MAX_SYNC_BYTES = 5L * 1024 * 1024;
    private static final byte[] ZIP_SIGNATURE = {0x50, 0x4B, 0x03, 0x04};

    private final EstimateExportTemplateRepository templateRepository;
    private final EstimateService estimateService;
    private final SiteReferenceClient siteReferenceClient;
    private final Path root;

    public EstimateExportService(EstimateExportTemplateRepository templateRepository,
                                 EstimateService estimateService,
                                 SiteReferenceClient siteReferenceClient,
                                 @Value("${estimate.export.template-dir:${estimate.photo.storage-dir:./data/estimate-photos}/templates}") String root) {
        this.templateRepository = templateRepository;
        this.estimateService = estimateService;
        this.siteReferenceClient = siteReferenceClient;
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    public record ExportFile(byte[] content, String fileName) {
    }

    @Transactional
    public ExportTemplateResponse registerTemplate(MultipartFile file) {
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_EXPORT_TEMPLATE);
        }
        if (data.length == 0 || data.length > MAX_TEMPLATE_BYTES || !startsWithZip(data)) {
            throw new BusinessException(ErrorCode.INVALID_EXPORT_TEMPLATE);
        }
        TemplateLayout layout = layoutOf(data).orElseThrow(() -> new BusinessException(ErrorCode.INVALID_EXPORT_TEMPLATE));

        String sha = PhotoStorage.sha256(data);
        String relative = sha + ".xlsx";
        store(data, relative);
        EstimateExportTemplate saved = templateRepository.save(EstimateExportTemplate.builder()
                .sha256(sha)
                .originalFileName(PhotoDraftService.safeFileName(file.getOriginalFilename()))
                .storedPath(relative)
                .fileSize((long) data.length)
                .itemCapacity(layout.itemCapacity())
                .build());
        return ExportTemplateResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Optional<ExportTemplateResponse> currentTemplate() {
        return templateRepository.findTopByOrderByIdDesc().map(ExportTemplateResponse::from);
    }

    @Transactional(readOnly = true)
    public ExportFile export(Long estimateId) {
        EstimateExportTemplate template = templateRepository.findTopByOrderByIdDesc()
                .orElseThrow(() -> new BusinessException(ErrorCode.EXPORT_TEMPLATE_NOT_REGISTERED));
        EstimateResponse estimate = estimateService.findById(estimateId);
        SiteSummaryResponse.Site site = siteSummary(estimate.getSiteId());

        byte[] templateBytes = read(template.getStoredPath());
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(templateBytes));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            TemplateLayout layout = detect(wb).orElseThrow(() -> new BusinessException(ErrorCode.EXPORT_TEMPLATE_STORAGE_FAILED));
            ExportData data = new ExportData(
                    estimate.getId(), estimate.getUpdatedAt(), estimate.getEstimateDate(),
                    site == null || site.client() == null ? null : site.client().companyName(),
                    site == null ? null : site.siteName(),
                    estimate.getItems().stream()
                            .map(i -> new ExportItem(i.getItemName(), i.getSize(), i.getUnit(), i.getQuantity(), i.getUnitPrice(), i.getNote()))
                            .toList());
            TemplateFiller.fill(wb, layout, data);
            wb.write(out);
            return new ExportFile(out.toByteArray(), fileName(site, estimate));
        } catch (IOException | RuntimeException e) {
            if (e instanceof BusinessException be) {
                throw be;
            }
            log.error("견적서 엑셀 생성 실패 estimateId={}", estimateId, e);
            throw new BusinessException(ErrorCode.EXPORT_TEMPLATE_STORAGE_FAILED);
        }
    }

    /** 엑셀에서 고친 파일을 읽어 어느 견적을 어떻게 바꾸는지 미리 보여준다(저장 안 함). */
    @Transactional(readOnly = true)
    public XlsxSyncPreviewResponse previewSync(MultipartFile file) {
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_SYNC_FILE);
        }
        if (data.length == 0 || data.length > MAX_SYNC_BYTES || !startsWithZip(data)) {
            throw new BusinessException(ErrorCode.INVALID_SYNC_FILE);
        }
        XlsxEstimateReader.Result read;
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(data))) {
            read = XlsxEstimateReader.read(wb).orElseThrow(() -> new BusinessException(ErrorCode.INVALID_SYNC_FILE));
        } catch (IOException | RuntimeException e) {
            if (e instanceof BusinessException be) {
                throw be;
            }
            throw new BusinessException(ErrorCode.INVALID_SYNC_FILE);
        }
        EstimateResponse estimate = estimateService.findById(read.estimateId());
        List<XlsxSyncPreviewResponse.Item> items = read.items().stream()
                .map(i -> new XlsxSyncPreviewResponse.Item(i.excelRow(), i.itemName(), i.size(), i.unit(), i.quantity(), i.unitPrice(),
                        i.quantity().multiply(i.unitPrice()).setScale(2, RoundingMode.HALF_UP), i.note()))
                .toList();
        BigDecimal newTotal = items.stream().map(XlsxSyncPreviewResponse.Item::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        String current = estimate.getUpdatedAt() == null ? "" : estimate.getUpdatedAt().toString();
        boolean versionChanged = !Objects.equals(current, read.exportedVersion() == null ? "" : read.exportedVersion());
        return new XlsxSyncPreviewResponse(estimate.getId(), estimate.getTitle(), estimate.getStatus().name(),
                estimate.getStatus() == EstimateStatus.DRAFT, versionChanged, items, estimate.getItems(),
                estimate.getTotalAmount(), newTotal, read.errors(), read.warnings());
    }

    /** 현장명·수신처는 머리 칸을 채우는 보조 정보라 현장 서비스 장애 때는 비워 두고 내려받기는 진행한다. */
    private SiteSummaryResponse.Site siteSummary(Long siteId) {
        try {
            SiteSummaryResponse response = siteReferenceClient.findSummaryById(siteId);
            return response != null && response.success() ? response.data() : null;
        } catch (RuntimeException e) {
            log.warn("견적서 엑셀 머리용 현장 조회 실패 siteId={}", siteId);
            return null;
        }
    }

    static String fileName(SiteSummaryResponse.Site site, EstimateResponse estimate) {
        String base = site != null && site.siteName() != null && !site.siteName().isBlank()
                ? site.siteName() + "_" + estimate.getTitle() : estimate.getTitle();
        String safe = base.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").replaceAll("\\s+", " ").strip();
        if (safe.length() > 100) {
            safe = safe.substring(0, 100);
        }
        return "견적서_" + (safe.isEmpty() ? String.valueOf(estimate.getId()) : safe) + ".xlsx";
    }

    static Optional<TemplateLayout> layoutOf(byte[] data) {
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(data))) {
            return detect(wb);
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private static Optional<TemplateLayout> detect(XSSFWorkbook wb) {
        for (int i = 0; i < Math.min(wb.getNumberOfSheets(), 5); i++) {
            Optional<TemplateLayout> layout = TemplateLayout.detect(wb.getSheetAt(i), i);
            if (layout.isPresent()) {
                return layout;
            }
        }
        return Optional.empty();
    }

    private static boolean startsWithZip(byte[] data) {
        if (data.length < ZIP_SIGNATURE.length) {
            return false;
        }
        for (int i = 0; i < ZIP_SIGNATURE.length; i++) {
            if (data[i] != ZIP_SIGNATURE[i]) {
                return false;
            }
        }
        return true;
    }

    private void store(byte[] data, String relative) {
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException(ErrorCode.EXPORT_TEMPLATE_STORAGE_FAILED);
        }
        try {
            Files.createDirectories(root);
            if (Files.exists(target)) {
                return;
            }
            Path tmp = Files.createTempFile(root, ".upload-", ".tmp");
            try {
                Files.write(tmp, data);
                try {
                    Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmp, target);
                } catch (FileAlreadyExistsException e) {
                    // 같은 양식이 동시에 올라온 경우: 내용이 같으므로 기존 파일 유지
                }
            } finally {
                Files.deleteIfExists(tmp);
            }
        } catch (IOException e) {
            log.error("견적서 양식 보관 실패");
            throw new BusinessException(ErrorCode.EXPORT_TEMPLATE_STORAGE_FAILED);
        }
    }

    private byte[] read(String relative) {
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException(ErrorCode.EXPORT_TEMPLATE_STORAGE_FAILED);
        }
        try {
            return Files.readAllBytes(target);
        } catch (IOException e) {
            log.error("견적서 양식 원본 읽기 실패");
            throw new BusinessException(ErrorCode.EXPORT_TEMPLATE_STORAGE_FAILED);
        }
    }
}
