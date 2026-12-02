package com.buildflow.estimate.domain.draft.repository;

import com.buildflow.estimate.domain.draft.entity.EstimatePhotoDraft;
import com.buildflow.estimate.domain.draft.service.ItemPriceRow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EstimatePhotoDraftRepository extends JpaRepository<EstimatePhotoDraft, Long> {

    /**
     * 단가 사전 원천: 단가가 있는 모든 과거 견적 품목. 초안·확정·대체본 모두 실제로 낸 견적이라 포함한다.
     * 품목 수천 줄 규모라 요청마다 읽어도 충분히 가볍다.
     */
    @Query("select new com.buildflow.estimate.domain.draft.service.ItemPriceRow("
            + "e.id, e.estimateDate, i.itemName, i.unit, i.unitPrice) "
            + "from EstimateItem i join i.estimate e where i.unitPrice > 0")
    List<ItemPriceRow> findItemPriceRows();
}
