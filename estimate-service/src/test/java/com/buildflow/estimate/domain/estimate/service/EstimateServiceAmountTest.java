package com.buildflow.estimate.domain.estimate.service;

import com.buildflow.estimate.domain.estimate.dto.EstimateCreateRequest;
import com.buildflow.estimate.domain.estimate.dto.EstimateItemRequest;
import com.buildflow.estimate.domain.estimate.repository.EstimateRepository;
import com.buildflow.estimate.global.exception.BusinessException;
import com.buildflow.estimate.global.exception.ErrorCode;
import com.buildflow.estimate.global.kafka.KafkaProducerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstimateServiceAmountTest {

    @Mock EstimateRepository estimateRepository;
    @Mock KafkaProducerService kafkaProducerService;
    @Mock SiteReferenceValidator siteReferenceValidator;
    @InjectMocks EstimateService estimateService;

    @ParameterizedTest
    @CsvSource({
            "0.004, 1000",
            "1000, 0.004",
            "0.01, 0.01",
            "2, 9999999999999.99",
            "100000000, 1"
    })
    void rejectsAmountsThatWouldRoundOrOverflow(String quantity, String price) {
        EstimateCreateRequest request = request(quantity, price);

        assertThrows(BusinessException.class, () -> estimateService.create(request));

        verify(estimateRepository, never()).save(any());
    }

    @Test
    void acceptsExactTwoDecimalAmounts() {
        EstimateCreateRequest request = request("1.25", "1000");

        var result = estimateService.create(request);

        assertEquals(0, new BigDecimal("1250.00").compareTo(result.getTotalAmount()));
        verify(estimateRepository).save(any());
    }

    @Test
    void 사이즈와_비고는_앞뒤_공백을_지우고_빈_값은_null로_저장한다() {
        EstimateCreateRequest request = request("2", "1000");
        EstimateItemRequest item = request.getItems().get(0);
        when(item.getItemName()).thenReturn("강화유리");
        when(item.getUnit()).thenReturn("EA");
        when(item.getSize()).thenReturn("  1200*2400 ");
        when(item.getNote()).thenReturn("   ");

        var result = estimateService.create(request);

        assertEquals("1200*2400", result.getItems().get(0).getSize());
        assertEquals(null, result.getItems().get(0).getNote());
    }

    @Test
    void unknownSiteIsRejectedBeforeEstimateIsSaved() {
        EstimateCreateRequest request = request("1", "1000");
        when(request.getSiteId()).thenReturn(7L);
        doThrow(new BusinessException(ErrorCode.INVALID_SITE_REFERENCE))
                .when(siteReferenceValidator).requireExistingSite(7L);

        BusinessException error = assertThrows(BusinessException.class, () -> estimateService.create(request));

        assertEquals(ErrorCode.INVALID_SITE_REFERENCE, error.getErrorCode());
        verify(estimateRepository, never()).save(any());
    }

    @Test
    void createRechecksSiteAfterSaveBeforeCommit() {
        EstimateCreateRequest request = request("1", "1000");
        when(request.getSiteId()).thenReturn(7L);

        estimateService.create(request);

        InOrder order = inOrder(siteReferenceValidator, estimateRepository);
        order.verify(siteReferenceValidator).requireExistingSite(7L);
        order.verify(estimateRepository).save(any());
        order.verify(estimateRepository).flush();
        order.verify(siteReferenceValidator).recheckBeforeCommit(7L);
    }

    @ParameterizedTest
    @EnumSource(value = ErrorCode.class, names = {"SITE_ARCHIVED", "INVALID_SITE_REFERENCE", "SITE_REFERENCE_UNAVAILABLE"})
    void siteRecheckFailureAfterSavePropagatesForRollback(ErrorCode code) {
        EstimateCreateRequest request = request("1", "1000");
        when(request.getSiteId()).thenReturn(7L);
        doThrow(new BusinessException(code)).when(siteReferenceValidator).recheckBeforeCommit(7L);

        BusinessException error = assertThrows(BusinessException.class, () -> estimateService.create(request));

        assertEquals(code, error.getErrorCode());
        verify(siteReferenceValidator).requireExistingSite(7L);
        verify(estimateRepository).save(any());
    }

    private EstimateCreateRequest request(String quantity, String price) {
        EstimateCreateRequest request = mock(EstimateCreateRequest.class);
        EstimateItemRequest item = mock(EstimateItemRequest.class);
        when(request.getItems()).thenReturn(List.of(item));
        // Mockito는 Long 반환에 0L을 주므로 관계 없는 원본 견적(null)으로 고정한다.
        lenient().when(request.getRevisionOfId()).thenReturn(null);
        when(item.getQuantity()).thenReturn(new BigDecimal(quantity));
        when(item.getUnitPrice()).thenReturn(new BigDecimal(price));
        return request;
    }
}
