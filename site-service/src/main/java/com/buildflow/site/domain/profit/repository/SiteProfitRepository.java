package com.buildflow.site.domain.profit.repository;

import com.buildflow.site.domain.profit.entity.SiteProfit;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SiteProfitRepository extends JpaRepository<SiteProfit, Long> {

    Optional<SiteProfit> findBySiteId(Long siteId);

    List<SiteProfit> findBySiteIdIn(Collection<Long> siteIds);

    /** 엔티티를 영속성 컨텍스트에 올리지 않고 현장 id만 읽는다(잠금 후 최신 행을 다시 읽기 위해). */
    @Query("SELECT p.siteId FROM SiteProfit p ORDER BY p.siteId")
    List<Long> findAllSiteIds();

    /**
     * 잠금 읽기(SELECT ... FOR UPDATE). MySQL REPEATABLE READ에서 잠금 없는 읽기는 트랜잭션 첫 읽기 시점의
     * 스냅샷을 돌려주므로, 그 뒤 커밋된 손익 이벤트 반영을 보려면 잠금 읽기로 최신 행을 읽어야 한다.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM SiteProfit p WHERE p.siteId = :siteId")
    Optional<SiteProfit> findBySiteIdForUpdate(@Param("siteId") Long siteId);
}
