package com.buildflow.site.domain.profit.service;

import com.buildflow.site.domain.profit.entity.SiteProfit;
import com.buildflow.site.domain.profit.repository.SiteProfitRepository;
import com.buildflow.site.domain.site.repository.SiteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 마진 공식 변경(2026-12-04: 견적 기준 → 매출 세금계산서 기준) 뒤 저장된 마진·마진율을 현재 합계로 다시 계산한다.
 * 손익 소비자와 같은 현장 행 잠금을 잡고 다시 읽어 계산하므로 동시에 도착한 이벤트와 엇갈리지 않는다.
 * 이미 맞는 행은 건드리지 않아 여러 번 기동해도 무해하다.
 */
@Service
@RequiredArgsConstructor
public class ProfitFormulaBackfill {

    private final SiteProfitRepository siteProfitRepository;
    private final SiteRepository siteRepository;

    @Transactional
    public int recalculateOutdatedMargins() {
        int fixed = 0;
        for (Long siteId : siteProfitRepository.findAllSiteIds()) {
            // 현장 행을 먼저 잠근 뒤 손익 행을 처음 읽어, 잠금 이전 값으로 합계를 덮어쓰지 않는다
            if (siteRepository.findByIdForUpdate(siteId).isEmpty()) {
                continue;
            }
            SiteProfit profit = siteProfitRepository.findBySiteId(siteId).orElse(null);
            if (profit != null && profit.marginOutdated()) {
                profit.recalculateMargin();
                fixed++;
            }
        }
        return fixed;
    }
}
