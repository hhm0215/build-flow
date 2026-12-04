package com.buildflow.tax.global.kafka;

import com.buildflow.tax.domain.taxinvoice.event.TaxInvoiceRegisteredPayload;
import com.buildflow.tax.domain.taxinvoice.event.TaxSalesProfitPayload;
import com.buildflow.tax.global.outbox.OutboxWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class KafkaProducerService {

    private static final String TOPIC_TAX_REGISTERED = "tax.registered";
    private static final String TOPIC_TAX_PAYMENT_CONFIRMED = "tax.payment.confirmed";
    public static final String TOPIC_SALES_REGISTERED = "tax.sales.registered";
    public static final String TOPIC_SALES_UPDATED = "tax.sales.updated";
    public static final String TOPIC_SALES_DELETED = "tax.sales.deleted";

    private final OutboxWriter outboxWriter;

    public void sendTaxRegistered(TaxInvoiceRegisteredPayload payload) {
        outboxWriter.enqueue(TOPIC_TAX_REGISTERED, String.valueOf(payload.getTaxInvoiceId()),
                "TAX_REGISTERED", payload);
    }

    public void sendTaxPaymentConfirmed(TaxInvoiceRegisteredPayload payload) {
        outboxWriter.enqueue(TOPIC_TAX_PAYMENT_CONFIRMED, String.valueOf(payload.getTaxInvoiceId()),
                "TAX_PAYMENT_CONFIRMED", payload);
    }

    /** 매출 계산서 손익 이벤트(현장 매출 = 매출 계산서 공급가액 합계). 같은 계산서는 같은 key로 순서를 지킨다. */
    public void sendSalesRegistered(TaxSalesProfitPayload payload) {
        enqueueSales(TOPIC_SALES_REGISTERED, "TAX_SALES_REGISTERED", payload);
    }

    public void sendSalesUpdated(TaxSalesProfitPayload payload) {
        enqueueSales(TOPIC_SALES_UPDATED, "TAX_SALES_UPDATED", payload);
    }

    public void sendSalesDeleted(TaxSalesProfitPayload payload) {
        enqueueSales(TOPIC_SALES_DELETED, "TAX_SALES_DELETED", payload);
    }

    private void enqueueSales(String topic, String eventType, TaxSalesProfitPayload payload) {
        outboxWriter.enqueue(topic, String.valueOf(payload.getTaxInvoiceId()), eventType, payload);
    }
}
