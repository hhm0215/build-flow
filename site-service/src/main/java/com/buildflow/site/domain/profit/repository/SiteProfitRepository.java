package com.buildflow.site.domain.profit.repository;

import com.buildflow.site.domain.profit.entity.SiteProfit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SiteProfitRepository extends JpaRepository<SiteProfit, Long> {

    Optional<SiteProfit> findBySiteId(Long siteId);

    List<SiteProfit> findBySiteIdIn(Collection<Long> siteIds);

    /** 엔티티를 영속성 컨텍스트에 올리지 않고 현장 id만 읽는다(잠금 후 최신 행을 다시 읽기 위해). */
    @org.springframework.data.jpa.repository.Query("SELECT p.siteId FROM SiteProfit p ORDER BY p.siteId")
    List<Long> findAllSiteIds();
}
