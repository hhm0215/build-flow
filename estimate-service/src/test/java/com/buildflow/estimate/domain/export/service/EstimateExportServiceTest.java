package com.buildflow.estimate.domain.export.service;

import com.buildflow.estimate.domain.estimate.dto.EstimateItemResponse;
import com.buildflow.estimate.domain.estimate.dto.EstimateResponse;
import com.buildflow.estimate.domain.estimate.service.EstimateService;
import com.buildflow.estimate.domain.export.dto.ExportTemplateResponse;
import com.buildflow.estimate.domain.export.entity.EstimateExportTemplate;
import com.buildflow.estimate.domain.export.repository.EstimateExportTemplateRepository;
import com.buildflow.estimate.global.exception.BusinessException;
import com.buildflow.estimate.global.exception.ErrorCode;
import com.buildflow.estimate.infra.feign.SiteReferenceClient;
import com.buildflow.estimate.infra.feign.SiteSummaryResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EstimateExportServiceTest {

    @TempDir
    Path tempDir;

    private EstimateExportTemplateRepository repository;
    private EstimateService estimateService;
    private SiteReferenceClient siteClient;
    private EstimateExportService service;
    private final AtomicReference<EstimateExportTemplate> latest = new AtomicReference<>();

    @BeforeEach
    void setUp() {
        repository = mock(EstimateExportTemplateRepository.class);
        estimateService = mock(EstimateService.class);
        siteClient = mock(SiteReferenceClient.class);
        when(repository.save(any(EstimateExportTemplate.class))).thenAnswer(inv -> {
            latest.set(inv.getArgument(0));
            return inv.getArgument(0);
        });
        when(repository.findTopByOrderByIdDesc()).thenAnswer(inv -> Optional.ofNullable(latest.get()));
        service = new EstimateExportService(repository, estimateService, siteClient, tempDir.toString());
    }

    private static MockMultipartFile xlsx(byte[] data) {
        return new MockMultipartFile("file", "../회사 양식.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", data);
    }

    private static EstimateResponse estimate() {
        return EstimateResponse.builder()
                .id(5L).siteId(3L).title("1차 견적").estimateDate(LocalDate.parse("2026-12-03"))
                .status(com.buildflow.estimate.domain.estimate.entity.EstimateStatus.DRAFT)
                .totalAmount(new BigDecimal("300000.00"))
                .updatedAt(LocalDateTime.parse("2026-12-03T09:00:00"))
                .items(List.of(EstimateItemResponse.builder()
                        .itemName("강화유리").size("1200*2400").unit("EA")
                        .quantity(new BigDecimal("2.00")).unitPrice(new BigDecimal("150000.00"))
                        .amount(new BigDecimal("300000.00")).note("실측 후 확정").build()))
                .build();
    }

    @Test
    void 양식을_원본_그대로_보관하고_품목_칸_수를_알려준다() throws IOException {
        byte[] data = SyntheticTemplate.bytes();

        ExportTemplateResponse res = service.registerTemplate(xlsx(data));

        assertThat(res.itemCapacity()).isEqualTo(29);
        assertThat(res.fileName()).isEqualTo("회사 양식.xlsx");
        assertThat(Files.readAllBytes(tempDir.resolve(res.sha256() + ".xlsx"))).isEqualTo(data);
    }

    @Test
    void 엑셀이_아니거나_머리글이_없으면_양식으로_받지_않는다() throws IOException {
        assertThatThrownBy(() -> service.registerTemplate(xlsx("not a workbook".getBytes())))
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.INVALID_EXPORT_TEMPLATE);

        try (XSSFWorkbook wb = new XSSFWorkbook(); var out = new java.io.ByteArrayOutputStream()) {
            wb.createSheet("x").createRow(0).createCell(0).setCellValue("표 아님");
            wb.write(out);
            assertThatThrownBy(() -> service.registerTemplate(xlsx(out.toByteArray())))
                    .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.INVALID_EXPORT_TEMPLATE);
        }
        assertThat(latest.get()).isNull();
    }

    @Test
    void 양식이_없으면_내려받기를_거절한다() {
        assertThatThrownBy(() -> service.export(5L))
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.EXPORT_TEMPLATE_NOT_REGISTERED);
    }

    @Test
    void 견적과_현장_정보로_양식을_채운다() throws IOException {
        service.registerTemplate(xlsx(SyntheticTemplate.bytes()));
        when(estimateService.findById(5L)).thenReturn(estimate());
        when(siteClient.findSummaryById(3L)).thenReturn(new SiteSummaryResponse(true,
                new SiteSummaryResponse.Site(3L, "합성 현장", new SiteSummaryResponse.Client(1L, "합성 거래처"))));

        EstimateExportService.ExportFile file = service.export(5L);

        assertThat(file.fileName()).isEqualTo("견적서_합성 현장_1차 견적.xlsx");
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(file.content()))) {
            var s = wb.getSheetAt(0);
            assertThat(s.getRow(4).getCell(2).getStringCellValue()).isEqualTo("합성 거래처");
            assertThat(s.getRow(12).getCell(2).getStringCellValue()).isEqualTo("강화유리");
            assertThat(s.getRow(12).getCell(15).getStringCellValue()).isEqualTo("실측 후 확정");
            assertThat(s.getRow(10).getCell(6).getNumericCellValue()).isEqualTo(300000.0);
        }
    }

    @Test
    void 현장_서비스가_안_돼도_머리_칸만_비우고_내려받는다() throws IOException {
        service.registerTemplate(xlsx(SyntheticTemplate.bytes()));
        when(estimateService.findById(5L)).thenReturn(estimate());
        when(siteClient.findSummaryById(3L)).thenThrow(new RuntimeException("연결 거부"));

        EstimateExportService.ExportFile file = service.export(5L);

        assertThat(file.fileName()).isEqualTo("견적서_1차 견적.xlsx");
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(file.content()))) {
            assertThat(wb.getSheetAt(0).getRow(12).getCell(2).getStringCellValue()).isEqualTo("강화유리");
        }
    }

    @Test
    void 내려받은_파일을_다시_올리면_같은_견적과_품목을_미리_보여준다() throws IOException {
        service.registerTemplate(xlsx(SyntheticTemplate.bytes()));
        when(estimateService.findById(5L)).thenReturn(estimate());
        byte[] exported = service.export(5L).content();

        var preview = service.previewSync(xlsx(exported));

        assertThat(preview.estimateId()).isEqualTo(5L);
        assertThat(preview.editable()).isTrue();
        assertThat(preview.versionChanged()).isFalse();
        assertThat(preview.errors()).isEmpty();
        assertThat(preview.items()).hasSize(1);
        assertThat(preview.items().get(0).size()).isEqualTo("1200*2400");
        assertThat(preview.newTotal()).isEqualByComparingTo("300000");
    }

    @Test
    void 내려받은_뒤_사이트에서_견적이_바뀌었으면_알려준다() throws IOException {
        service.registerTemplate(xlsx(SyntheticTemplate.bytes()));
        when(estimateService.findById(5L)).thenReturn(estimate());
        byte[] exported = service.export(5L).content();
        EstimateResponse changed = EstimateResponse.builder().id(5L).siteId(3L).title("1차 견적")
                .status(com.buildflow.estimate.domain.estimate.entity.EstimateStatus.CONFIRMED)
                .updatedAt(LocalDateTime.parse("2026-12-04T08:00:00")).totalAmount(BigDecimal.ZERO).items(List.of()).build();
        when(estimateService.findById(5L)).thenReturn(changed);

        var preview = service.previewSync(xlsx(exported));

        assertThat(preview.versionChanged()).isTrue();
        assertThat(preview.editable()).isFalse();
    }

    @Test
    void 사이트에서_내려받지_않은_엑셀은_거절한다() throws IOException {
        assertThatThrownBy(() -> service.previewSync(xlsx(SyntheticTemplate.bytes())))
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.INVALID_SYNC_FILE);
        assertThatThrownBy(() -> service.previewSync(xlsx("plain".getBytes())))
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.INVALID_SYNC_FILE);
    }

    @Test
    void 현장_서비스_응답의_거래처_회사명을_수신처로_읽는다() throws Exception {
        // site-service SiteResponse.client는 ClientResponse(companyName …) — 필드 이름이 어긋나면 수신처가 조용히 비던 회귀
        String json = "{\"success\":true,\"data\":{\"id\":3,\"siteName\":\"합성 현장\","
                + "\"client\":{\"id\":1,\"companyName\":\"합성 거래처\",\"representative\":\"x\"},\"status\":\"ACTIVE\"}}";

        SiteSummaryResponse parsed = new ObjectMapper().readValue(json, SiteSummaryResponse.class);

        assertThat(parsed.data().siteName()).isEqualTo("합성 현장");
        assertThat(parsed.data().client().companyName()).isEqualTo("합성 거래처");
    }
}
