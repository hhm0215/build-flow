package com.buildflow.tax.domain.taxinvoice.service;

import com.buildflow.tax.domain.taxinvoice.entity.TaxInvoice;
import com.buildflow.tax.domain.taxinvoice.entity.TaxInvoiceType;
import com.buildflow.tax.domain.taxinvoice.event.TaxSalesProfitPayload;
import com.buildflow.tax.domain.taxinvoice.repository.TaxInvoiceRepository;
import com.buildflow.tax.global.kafka.KafkaProducerService;
import com.buildflow.tax.global.outbox.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 매출 손익 이벤트 도입(2026-12-04) 전에 만든 매출 계산서를 현장 손익에 한 번 알린다.
 *
 * <p>매출 손익 토픽으로 발행 대기에 넣은 적이 없는 매출 계산서만 대상이라 여러 번 기동해도 다시 보내지 않는다.
 * 행 잠금 후 현재 revision으로 보내므로, 그 사이 수정 이벤트가 먼저 나갔어도 site-service는 같은 revision을
 * 같은 상태로 보고 무시한다.
 */
@Service
@RequiredArgsConstructor
public class SalesProfitEventBackfill {

    static final List<String> SALES_TOPICS = List.of(
            KafkaProducerService.TOPIC_SALES_REGISTERED,
            KafkaProducerService.TOPIC_SALES_UPDATED,
            KafkaProducerService.TOPIC_SALES_DELETED);

    private final TaxInvoiceRepository taxInvoiceRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final KafkaProducerService kafkaProducerService;

    @Transactional
    public int backfill() {
        Set<String> published = new HashSet<>(outboxEventRepository.findRecordKeysByTopicIn(SALES_TOPICS));
        int enqueued = 0;
        for (Long id : taxInvoiceRepository.findIdsByType(TaxInvoiceType.SALES)) {
            if (published.contains(String.valueOf(id))) {
                continue;
            }
            TaxInvoice invoice = taxInvoiceRepository.findByIdForUpdate(id).orElse(null);
            if (invoice == null || !invoice.isSales() || invoice.getSiteId() == null) {
                continue;
            }
            TaxSalesProfitPayload payload = TaxSalesProfitPayload.builder()
                    .taxInvoiceId(invoice.getId())
                    .siteId(invoice.getSiteId())
                    .revision(invoice.getEventRevision())
                    .salesAmount(invoice.getSupplyAmount())
                    .build();
            if (invoice.getEventRevision() == 1L) {
                kafkaProducerService.sendSalesRegistered(payload);
            } else {
                kafkaProducerService.sendSalesUpdated(payload);
            }
            enqueued++;
        }
        return enqueued;
    }
}
