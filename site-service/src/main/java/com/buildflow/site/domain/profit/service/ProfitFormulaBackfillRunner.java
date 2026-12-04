package com.buildflow.site.domain.profit.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** 기동 시 마진 공식 변경분을 반영한다. 실패해도 기동은 막지 않고 다음 기동에 다시 시도한다. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProfitFormulaBackfillRunner implements ApplicationRunner {

    private final ProfitFormulaBackfill backfill;

    @Override
    public void run(ApplicationArguments args) {
        try {
            int fixed = backfill.recalculateOutdatedMargins();
            if (fixed > 0) {
                log.info("마진 공식(매출 세금계산서 기준) 변경으로 현장 {}곳의 마진을 다시 계산했습니다.", fixed);
            }
        } catch (RuntimeException e) {
            log.warn("마진 재계산 실패 — 다음 기동에 다시 시도합니다: {}", e.getMessage());
        }
    }
}
