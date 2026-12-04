package com.buildflow.site.domain.profit.service;

import com.buildflow.site.domain.profit.entity.SiteProfit;
import com.buildflow.site.domain.profit.repository.SiteProfitRepository;
import com.buildflow.site.domain.site.repository.SiteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 마진 공식 변경(2026-12-04: 견적 기준 → 매출 세금계산서 기준) 뒤 저장된 마진·마진율을 현재 합계로 다시 계산한다.
 * 손익 소비자와 같은 현장 행 잠금을 잡고 손익 행을 잠금 읽기로 다시 읽어 계산하므로 동시에 도착한 이벤트와 엇갈리지 않는다.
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
            // 손익 소비자와 같은 순서(현장 → 손익 행)로 잠그고, 손익 행은 잠금 읽기로 최신 커밋 값을 읽는다.
            // 잠금 없는 읽기는 REPEATABLE READ 스냅샷(이 트랜잭션의 첫 읽기 시점)을 돌려줘, 그 사이 반영된
            // 매출·매입을 옛 값으로 덮어쓸 수 있다(2026-12-04 리뷰).
            if (siteRepository.findByIdForUpdate(siteId).isEmpty()) {
                continue;
            }
            SiteProfit profit = siteProfitRepository.findBySiteIdForUpdate(siteId).orElse(null);
            if (profit != null && profit.marginOutdated()) {
                profit.recalculateMargin();
                fixed++;
            }
        }
        return fixed;
    }
}
