package com.buildflow.site.domain.profit.service;

import com.buildflow.site.domain.profit.entity.SalesProfitProjection;
import com.buildflow.site.domain.profit.entity.SiteProfit;
import com.buildflow.site.domain.profit.event.ProfitEventType;
import com.buildflow.site.domain.profit.repository.ProcessedProfitEventRepository;
import com.buildflow.site.domain.profit.repository.SalesProfitProjectionRepository;
import com.buildflow.site.domain.profit.repository.SiteProfitRepository;
import com.buildflow.site.domain.site.entity.Site;
import com.buildflow.site.domain.site.repository.SiteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 현장 매출 = 매출 세금계산서 공급가액: 계산서별 최신 revision만 매출에 기여한다(매입 projection과 같은 규칙). */
@DataJpaTest
@ActiveProfiles("test")
@Import({ProfitService.class, ProfitFormulaBackfill.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class SalesProfitProjectionJpaTest {

    private static final Long INVOICE_ID = 31L;

    private final ProfitService profitService;
    private final ProfitFormulaBackfill formulaBackfill;
    private final SiteRepository siteRepository;
    private final SiteProfitRepository profitRepository;
    private final SalesProfitProjectionRepository projectionRepository;
    private final ProcessedProfitEventRepository processedRepository;

    private Long siteId;

    SalesProfitProjectionJpaTest(ProfitService profitService, ProfitFormulaBackfill formulaBackfill,
                                 SiteRepository siteRepository, SiteProfitRepository profitRepository,
                                 SalesProfitProjectionRepository projectionRepository,
                                 ProcessedProfitEventRepository processedRepository) {
        this.profitService = profitService;
        this.formulaBackfill = formulaBackfill;
        this.siteRepository = siteRepository;
        this.profitRepository = profitRepository;
        this.projectionRepository = projectionRepository;
        this.processedRepository = processedRepository;
    }

    @BeforeEach
    void setUp() {
        reset("매출 현장");
    }

    @Test
    void 모든_도착_순서에서_마지막_삭제로_수렴하고_매출은_0이다() {
        Snapshot registered = new Snapshot(ProfitEventType.TAX_SALES_REGISTERED, 1L, "1000.00");
        Snapshot updated = new Snapshot(ProfitEventType.TAX_SALES_UPDATED, 2L, "1500.00");
        Snapshot deleted = new Snapshot(ProfitEventType.TAX_SALES_DELETED, 3L, "1500.00");
        List<List<Snapshot>> permutations = List.of(
                List.of(registered, updated, deleted),
                List.of(registered, deleted, updated),
                List.of(updated, registered, deleted),
                List.of(updated, deleted, registered),
                List.of(deleted, registered, updated),
                List.of(deleted, updated, registered));

        for (int i = 0; i < permutations.size(); i++) {
            if (i > 0) {
                reset("매출 현장 " + i);
            }
            for (Snapshot snapshot : permutations.get(i)) {
                apply(snapshot);
            }
            SalesProfitProjection projection = projectionRepository.findById(INVOICE_ID).orElseThrow();
            assertEquals(3L, projection.getLastRevision());
            assertTrue(projection.isDeleted());
            // 삭제가 먼저 오면 기여분 변화가 없어 손익 행이 생기지 않을 수 있다
            assertAmount("0.00", profitRepository.findBySiteId(siteId)
                    .map(SiteProfit::getTotalSalesAmount).orElse(BigDecimal.ZERO));
        }
    }

    @Test
    void 매출이_바뀌면_마진과_마진율이_매출_기준으로_다시_계산된다() {
        apply(new Snapshot(ProfitEventType.TAX_SALES_REGISTERED, 1L, "1000.00"));
        profitService.applyPurchaseEvent(UUID.randomUUID().toString(), ProfitEventType.PURCHASE_REGISTERED,
                77L, siteId, 1L, new BigDecimal("400.00"));

        assertAmount("1000.00", profit().getTotalSalesAmount());
        assertAmount("600.00", profit().getMargin());
        assertAmount("60.00", profit().getMarginRate());

        // 매입 계산서로 바뀌면 매출 0으로 온다
        apply(new Snapshot(ProfitEventType.TAX_SALES_UPDATED, 2L, "0"));
        assertAmount("0.00", profit().getTotalSalesAmount());
        assertAmount("-400.00", profit().getMargin());
        assertAmount("0.00", profit().getMarginRate());
    }

    @Test
    void 지연_도착한_이전_revision은_매출을_되돌리지_않는다() {
        assertTrue(apply(new Snapshot(ProfitEventType.TAX_SALES_UPDATED, 2L, "1500.00")));
        assertFalse(apply(new Snapshot(ProfitEventType.TAX_SALES_REGISTERED, 1L, "1000.00")));

        assertAmount("1500.00", profit().getTotalSalesAmount());
        assertEquals(2, processedRepository.count());
    }

    @Test
    void 같은_revision_같은_상태는_무시하고_다른_상태는_실패시킨다() {
        assertTrue(apply(new Snapshot(ProfitEventType.TAX_SALES_REGISTERED, 1L, "1000.00")));
        assertFalse(apply(new Snapshot(ProfitEventType.TAX_SALES_REGISTERED, 1L, "1000.00")));
        long processedBefore = processedRepository.count();

        assertThrows(IllegalArgumentException.class,
                () -> apply(new Snapshot(ProfitEventType.TAX_SALES_REGISTERED, 1L, "1200.00")));

        assertEquals(processedBefore, processedRepository.count());
        assertAmount("1000.00", profit().getTotalSalesAmount());
    }

    @Test
    void 같은_eventId는_한_번만_반영한다() {
        String eventId = UUID.randomUUID().toString();
        assertTrue(profitService.applySalesEvent(eventId, ProfitEventType.TAX_SALES_REGISTERED,
                INVOICE_ID, siteId, 1L, new BigDecimal("1000.00")));
        assertFalse(profitService.applySalesEvent(eventId, ProfitEventType.TAX_SALES_REGISTERED,
                INVOICE_ID, siteId, 1L, new BigDecimal("1000.00")));

        assertAmount("1000.00", profit().getTotalSalesAmount());
    }

    @Test
    void 다른_현장으로_온_같은_계산서와_잘못된_revision은_거부한다() {
        apply(new Snapshot(ProfitEventType.TAX_SALES_REGISTERED, 1L, "1000.00"));
        Long otherSiteId = siteRepository.saveAndFlush(Site.builder().siteName("다른 현장").build()).getId();

        assertThrows(IllegalArgumentException.class, () -> profitService.applySalesEvent(
                UUID.randomUUID().toString(), ProfitEventType.TAX_SALES_UPDATED,
                INVOICE_ID, otherSiteId, 2L, new BigDecimal("1000.00")));
        assertThrows(IllegalArgumentException.class,
                () -> apply(new Snapshot(ProfitEventType.TAX_SALES_REGISTERED, 2L, "1000.00")));
        assertThrows(IllegalArgumentException.class,
                () -> apply(new Snapshot(ProfitEventType.TAX_SALES_UPDATED, 1L, "1000.00")));
        assertThrows(IllegalArgumentException.class,
                () -> apply(new Snapshot(ProfitEventType.TAX_SALES_UPDATED, 2L, "-1.00")));
        assertAmount("1000.00", profit().getTotalSalesAmount());
    }

    @Test
    void 공식_변경_전_견적_기준_마진은_기동_보정으로_매출_기준으로_바뀐다() {
        SiteProfit legacy = SiteProfit.builder().siteId(siteId).build();
        legacy.addEstimateAmount(new BigDecimal("5000.00"));
        legacy.adjustPurchaseAmount(new BigDecimal("1000.00"));
        // 이전 공식(견적 − 매입)으로 저장된 값을 흉내 낸다
        org.springframework.test.util.ReflectionTestUtils.setField(legacy, "margin", new BigDecimal("4000.00"));
        org.springframework.test.util.ReflectionTestUtils.setField(legacy, "marginRate", new BigDecimal("80.00"));
        profitRepository.saveAndFlush(legacy);

        assertEquals(1, formulaBackfill.recalculateOutdatedMargins());
        assertEquals(0, formulaBackfill.recalculateOutdatedMargins());

        assertAmount("5000.00", profit().getTotalEstimateAmount());
        assertAmount("-1000.00", profit().getMargin());
        assertAmount("0.00", profit().getMarginRate());
    }

    private boolean apply(Snapshot snapshot) {
        return profitService.applySalesEvent(UUID.randomUUID().toString(), snapshot.type(),
                INVOICE_ID, siteId, snapshot.revision(), new BigDecimal(snapshot.amount()));
    }

    private SiteProfit profit() {
        return profitRepository.findBySiteId(siteId).orElseThrow();
    }

    private void reset(String siteName) {
        processedRepository.deleteAll();
        projectionRepository.deleteAll();
        profitRepository.deleteAll();
        siteRepository.deleteAll();
        siteId = siteRepository.saveAndFlush(Site.builder().siteName(siteName).build()).getId();
    }

    private void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, actual.compareTo(new BigDecimal(expected)), () -> expected + " != " + actual);
    }

    private record Snapshot(ProfitEventType type, long revision, String amount) {
    }
}
