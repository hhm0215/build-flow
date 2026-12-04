package com.buildflow.tax.domain.taxinvoice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** 기동 시 기존 매출 계산서의 손익 이벤트를 보충 발행한다. 실패해도 기동은 막지 않고 다음 기동에 다시 시도한다. */
@Slf4j
@Component
@RequiredArgsConstructor
public class SalesProfitEventBackfillRunner implements ApplicationRunner {

    private final SalesProfitEventBackfill backfill;

    @Override
    public void run(ApplicationArguments args) {
        try {
            int enqueued = backfill.backfill();
            if (enqueued > 0) {
                log.info("기존 매출 세금계산서 {}건의 현장 매출 이벤트를 발행 대기에 넣었습니다.", enqueued);
            }
        } catch (RuntimeException e) {
            log.warn("기존 매출 세금계산서 손익 이벤트 보충 실패 — 다음 기동에 다시 시도합니다: {}", e.getMessage());
        }
    }
}
