package com.buildflow.site.domain.profit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 매출 세금계산서별 현장 매출 기여분. tax-service의 계산서 revision 중 가장 높은 것만 반영해
 * 순서가 뒤바뀌어 도착한 이벤트가 매출을 되돌리지 않게 한다(매입 projection과 같은 방식).
 */
@Entity
@Table(name = "sales_profit_projections", indexes = {
        @Index(name = "idx_sales_profit_projection_site", columnList = "site_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SalesProfitProjection {

    @Id
    private Long taxInvoiceId;

    @Column(name = "site_id", nullable = false)
    private Long siteId;

    @Column(nullable = false)
    private Long lastRevision;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal currentAmount;

    @Column(nullable = false)
    private boolean deleted;

    @Column(nullable = false, length = 36)
    private String lastEventId;

    public SalesProfitProjection(Long taxInvoiceId, Long siteId, long revision,
                                 BigDecimal currentAmount, boolean deleted, String eventId) {
        this.taxInvoiceId = taxInvoiceId;
        this.siteId = siteId;
        this.lastRevision = revision;
        this.currentAmount = currentAmount;
        this.deleted = deleted;
        this.lastEventId = eventId;
    }

    public BigDecimal contribution() {
        return deleted ? BigDecimal.ZERO : currentAmount;
    }

    public boolean hasSameState(Long candidateSiteId, BigDecimal candidateAmount, boolean candidateDeleted) {
        return siteId.equals(candidateSiteId)
                && currentAmount.compareTo(candidateAmount) == 0
                && deleted == candidateDeleted;
    }

    public void replace(long revision, BigDecimal amount, boolean deleted, String eventId) {
        this.lastRevision = revision;
        this.currentAmount = amount;
        this.deleted = deleted;
        this.lastEventId = eventId;
    }
}
