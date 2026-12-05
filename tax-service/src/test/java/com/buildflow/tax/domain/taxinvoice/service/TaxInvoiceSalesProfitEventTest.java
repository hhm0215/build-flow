package com.buildflow.tax.domain.taxinvoice.service;

import com.buildflow.tax.domain.taxinvoice.dto.TaxInvoiceCreateRequest;
import com.buildflow.tax.domain.taxinvoice.dto.TaxInvoiceUpdateRequest;
import com.buildflow.tax.domain.taxinvoice.entity.TaxInvoice;
import com.buildflow.tax.domain.taxinvoice.entity.TaxInvoiceType;
import com.buildflow.tax.domain.taxinvoice.event.TaxSalesProfitPayload;
import com.buildflow.tax.domain.taxinvoice.repository.TaxInvoiceRepository;
import com.buildflow.tax.global.kafka.KafkaProducerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 현장 매출 = 매출 세금계산서 공급가액: 생성·수정·삭제가 계산서별 revision을 붙인 매출 손익 이벤트를 남긴다. */
@ExtendWith(MockitoExtension.class)
class TaxInvoiceSalesProfitEventTest {

    @Mock TaxInvoiceRepository taxInvoiceRepository;
    @Mock KafkaProducerService kafkaProducerService;
    @Mock SiteReferenceValidator siteReferenceValidator;
    @Mock TaxPaymentService taxPaymentService;
    @Mock PurchaseEvidenceGuard purchaseEvidenceGuard;
    @InjectMocks TaxInvoiceService taxInvoiceService;

    @Test
    void 미배정_매출은_현장_이벤트를_보내지_않고_배정할_때_한번_반영한다() {
        TaxInvoice invoice = invoice(TaxInvoiceType.SALES);
        ReflectionTestUtils.setField(invoice, "siteId", null);
        when(taxInvoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(invoice));

        taxInvoiceService.assignSite(1L, 7L);
        taxInvoiceService.assignSite(1L, 7L);

        TaxSalesProfitPayload payload = captureUpdated();
        assertEquals(7L, payload.getSiteId());
        assertEquals(2L, payload.getRevision());
        assertThrows(RuntimeException.class, () -> taxInvoiceService.assignSite(1L, 8L));
    }

    @Test
    void 미배정_매출_생성은_현장_알림과_손익_이벤트를_보내지_않는다() {
        TaxInvoiceCreateRequest request = createRequest(TaxInvoiceType.SALES);
        when(request.getSiteId()).thenReturn(null);
        when(taxInvoiceRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        taxInvoiceService.create(request);

        verify(kafkaProducerService, never()).sendTaxRegistered(any());
        verify(kafkaProducerService, never()).sendSalesRegistered(any());
        verify(siteReferenceValidator, never()).requireExistingSite(any());
    }

    @Test
    void 매출_계산서_생성은_revision_1과_공급가액으로_매출_이벤트를_남긴다() {
        when(taxInvoiceRepository.save(any())).thenAnswer(invocation -> {
            TaxInvoice saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 11L);
            return saved;
        });

        taxInvoiceService.create(createRequest(TaxInvoiceType.SALES));

        TaxSalesProfitPayload payload = captureRegistered();
        assertEquals(11L, payload.getTaxInvoiceId());
        assertEquals(7L, payload.getSiteId());
        assertEquals(1L, payload.getRevision());
        assertEquals(0, new BigDecimal("100.00").compareTo(payload.getSalesAmount()));
    }

    @Test
    void 매입_계산서_생성은_매출_이벤트를_남기지_않는다() {
        when(taxInvoiceRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        taxInvoiceService.create(createRequest(TaxInvoiceType.PURCHASE));

        verify(kafkaProducerService, never()).sendSalesRegistered(any());
    }

    @Test
    void 매출_계산서_수정은_올린_revision과_새_공급가액을_보낸다() {
        when(taxInvoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(invoice(TaxInvoiceType.SALES)));
        when(taxPaymentService.activePaidAmount(any())).thenReturn(BigDecimal.ZERO);

        taxInvoiceService.update(1L, updateRequest(TaxInvoiceType.SALES, "250.00"));

        TaxSalesProfitPayload payload = captureUpdated();
        assertEquals(2L, payload.getRevision());
        assertEquals(0, new BigDecimal("250.00").compareTo(payload.getSalesAmount()));
    }

    @Test
    void 매출에서_매입으로_바꾸면_매출_0으로_알린다() {
        when(taxInvoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(invoice(TaxInvoiceType.SALES)));
        when(taxPaymentService.activePaidAmount(any())).thenReturn(BigDecimal.ZERO);

        taxInvoiceService.update(1L, updateRequest(TaxInvoiceType.PURCHASE, "250.00"));

        TaxSalesProfitPayload payload = captureUpdated();
        assertEquals(2L, payload.getRevision());
        assertEquals(0, BigDecimal.ZERO.compareTo(payload.getSalesAmount()));
    }

    @Test
    void 매입에서_매출로_바꾸면_첫_매출_이벤트가_수정_revision으로_나간다() {
        when(taxInvoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(invoice(TaxInvoiceType.PURCHASE)));
        when(taxPaymentService.activePaidAmount(any())).thenReturn(BigDecimal.ZERO);

        taxInvoiceService.update(1L, updateRequest(TaxInvoiceType.SALES, "300.00"));

        TaxSalesProfitPayload payload = captureUpdated();
        assertEquals(2L, payload.getRevision());
        assertEquals(0, new BigDecimal("300.00").compareTo(payload.getSalesAmount()));
    }

    @Test
    void 매입_계산서끼리의_수정은_매출_이벤트가_없다() {
        TaxInvoice invoice = invoice(TaxInvoiceType.PURCHASE);
        when(taxInvoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(invoice));
        when(taxPaymentService.activePaidAmount(any())).thenReturn(BigDecimal.ZERO);

        taxInvoiceService.update(1L, updateRequest(TaxInvoiceType.PURCHASE, "300.00"));

        verify(kafkaProducerService, never()).sendSalesUpdated(any());
        // 다음에 매출로 바뀔 때 순서가 뒤집히지 않도록 revision은 계속 올린다
        assertEquals(2L, invoice.getEventRevision());
    }

    @Test
    void 매출_계산서_삭제는_올린_revision으로_삭제_이벤트를_보낸다() {
        when(taxInvoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(invoice(TaxInvoiceType.SALES)));
        when(taxPaymentService.activePaidAmount(any())).thenReturn(BigDecimal.ZERO);

        taxInvoiceService.delete(1L);

        ArgumentCaptor<TaxSalesProfitPayload> captor = ArgumentCaptor.forClass(TaxSalesProfitPayload.class);
        verify(kafkaProducerService).sendSalesDeleted(captor.capture());
        assertEquals(2L, captor.getValue().getRevision());
        assertEquals(7L, captor.getValue().getSiteId());
    }

    @Test
    void 매입_계산서_삭제는_매출_이벤트가_없다() {
        when(taxInvoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(invoice(TaxInvoiceType.PURCHASE)));
        when(taxPaymentService.activePaidAmount(any())).thenReturn(BigDecimal.ZERO);

        taxInvoiceService.delete(1L);

        verify(kafkaProducerService, never()).sendSalesDeleted(any());
    }

    private TaxSalesProfitPayload captureRegistered() {
        ArgumentCaptor<TaxSalesProfitPayload> captor = ArgumentCaptor.forClass(TaxSalesProfitPayload.class);
        verify(kafkaProducerService).sendSalesRegistered(captor.capture());
        return captor.getValue();
    }

    private TaxSalesProfitPayload captureUpdated() {
        ArgumentCaptor<TaxSalesProfitPayload> captor = ArgumentCaptor.forClass(TaxSalesProfitPayload.class);
        verify(kafkaProducerService).sendSalesUpdated(captor.capture());
        return captor.getValue();
    }

    private TaxInvoiceCreateRequest createRequest(TaxInvoiceType type) {
        TaxInvoiceCreateRequest request = mock(TaxInvoiceCreateRequest.class);
        when(request.getSiteId()).thenReturn(7L);
        when(request.getType()).thenReturn(type);
        when(request.getSupplyAmount()).thenReturn(new BigDecimal("100.00"));
        when(request.getTaxAmount()).thenReturn(new BigDecimal("10.00"));
        when(request.getIssueDate()).thenReturn(LocalDate.of(2026, 10, 28));
        return request;
    }

    private TaxInvoice invoice(TaxInvoiceType type) {
        TaxInvoice invoice = TaxInvoice.builder()
                .siteId(7L)
                .type(type)
                .supplyAmount(new BigDecimal("100.00"))
                .taxAmount(new BigDecimal("10.00"))
                .counterparty("거래처")
                .issueDate(LocalDate.of(2026, 10, 28))
                .build();
        ReflectionTestUtils.setField(invoice, "id", 1L);
        return invoice;
    }

    private TaxInvoiceUpdateRequest updateRequest(TaxInvoiceType type, String supply) {
        TaxInvoiceUpdateRequest request = new TaxInvoiceUpdateRequest();
        ReflectionTestUtils.setField(request, "type", type);
        ReflectionTestUtils.setField(request, "supplyAmount", new BigDecimal(supply));
        ReflectionTestUtils.setField(request, "taxAmount", BigDecimal.ZERO);
        ReflectionTestUtils.setField(request, "counterparty", "거래처");
        ReflectionTestUtils.setField(request, "issueDate", LocalDate.of(2026, 10, 28));
        return request;
    }
}
