package com.buildflow.tax.domain.taxinvoice.service;

import com.buildflow.tax.domain.taxinvoice.entity.TaxInvoice;
import com.buildflow.tax.domain.taxinvoice.entity.TaxInvoiceType;
import com.buildflow.tax.domain.taxinvoice.event.TaxSalesProfitPayload;
import com.buildflow.tax.domain.taxinvoice.repository.TaxInvoiceRepository;
import com.buildflow.tax.global.kafka.KafkaProducerService;
import com.buildflow.tax.global.outbox.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SalesProfitEventBackfillTest {

    @Mock TaxInvoiceRepository taxInvoiceRepository;
    @Mock OutboxEventRepository outboxEventRepository;
    @Mock KafkaProducerService kafkaProducerService;
    @InjectMocks SalesProfitEventBackfill backfill;

    @Test
    void 미배정_매출은_기동시_현장_손익으로_발행하지_않는다() {
        when(outboxEventRepository.findRecordKeysByTopicIn(SalesProfitEventBackfill.SALES_TOPICS)).thenReturn(List.of());
        when(taxInvoiceRepository.findIdsByType(TaxInvoiceType.SALES)).thenReturn(List.of(1L));
        TaxInvoice unassigned = invoice(1L, 1L);
        ReflectionTestUtils.setField(unassigned, "siteId", null);
        when(taxInvoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(unassigned));
        assertEquals(0, backfill.backfill());
        verify(kafkaProducerService, never()).sendSalesRegistered(any());
    }

    @Test
    void 매출_이벤트를_보낸_적_없는_매출_계산서만_현재_revision으로_보낸다() {
        when(outboxEventRepository.findRecordKeysByTopicIn(SalesProfitEventBackfill.SALES_TOPICS))
                .thenReturn(List.of("1"));
        when(taxInvoiceRepository.findIdsByType(TaxInvoiceType.SALES)).thenReturn(List.of(1L, 2L, 3L));
        when(taxInvoiceRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(invoice(2L, 1L)));
        when(taxInvoiceRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(invoice(3L, 4L)));

        assertEquals(2, backfill.backfill());

        verify(taxInvoiceRepository, never()).findByIdForUpdate(1L);
        ArgumentCaptor<TaxSalesProfitPayload> registered = ArgumentCaptor.forClass(TaxSalesProfitPayload.class);
        verify(kafkaProducerService).sendSalesRegistered(registered.capture());
        assertEquals(2L, registered.getValue().getTaxInvoiceId());
        assertEquals(1L, registered.getValue().getRevision());
        ArgumentCaptor<TaxSalesProfitPayload> updated = ArgumentCaptor.forClass(TaxSalesProfitPayload.class);
        verify(kafkaProducerService).sendSalesUpdated(updated.capture());
        assertEquals(3L, updated.getValue().getTaxInvoiceId());
        assertEquals(4L, updated.getValue().getRevision());
        assertEquals(0, new BigDecimal("100.00").compareTo(updated.getValue().getSalesAmount()));
    }

    @Test
    void 이미_보냈으면_다시_보내지_않는다() {
        when(outboxEventRepository.findRecordKeysByTopicIn(SalesProfitEventBackfill.SALES_TOPICS))
                .thenReturn(List.of("1"));
        when(taxInvoiceRepository.findIdsByType(TaxInvoiceType.SALES)).thenReturn(List.of(1L));

        assertEquals(0, backfill.backfill());

        verify(kafkaProducerService, never()).sendSalesRegistered(any());
        verify(kafkaProducerService, never()).sendSalesUpdated(any());
    }

    private TaxInvoice invoice(Long id, long revision) {
        TaxInvoice invoice = TaxInvoice.builder()
                .siteId(7L)
                .type(TaxInvoiceType.SALES)
                .supplyAmount(new BigDecimal("100.00"))
                .taxAmount(new BigDecimal("10.00"))
                .counterparty("거래처")
                .issueDate(LocalDate.of(2026, 10, 28))
                .build();
        ReflectionTestUtils.setField(invoice, "id", id);
        ReflectionTestUtils.setField(invoice, "eventRevision", revision);
        return invoice;
    }
}
