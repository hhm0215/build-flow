import { http, HttpResponse } from 'msw'
import { ApiResponse, DashboardStats, DashboardSummary, Profit, SiteProfitSummary } from '../../types'
import { sumConfirmedEstimateAmount } from '../../utils/estimate'
import { sumSalesSupplyAmount } from '../../utils/marginEvaluation'
import { listMockSites } from './sites.handlers'
import { listMockTaxInvoices } from './taxes.handlers'
import { listMockPurchases } from './purchases.handlers'
import { listMockEstimates } from './estimates.handlers'

const round2 = (value: number) => Math.round(value * 100) / 100

/**
 * 서버(site-service)와 같은 손익 기준으로 현재 목업 문서에서 현장 손익을 만든다.
 * 매출 = 매출 세금계산서 공급가액 합계, 마진 = 매출 − 매입, 마진율 = 마진 ÷ 매출 × 100 (매출 0이면 0).
 * 견적 합계는 참고값이다.
 */
function mockSiteFinancials(siteId: number) {
  const salesAmount = sumSalesSupplyAmount(listMockTaxInvoices().filter((invoice) => invoice.siteId === siteId))
  const purchaseAmount = listMockPurchases()
    .filter((purchase) => purchase.siteId === siteId)
    .reduce((sum, purchase) => sum + purchase.totalAmount, 0)
  const estimateAmount = sumConfirmedEstimateAmount(listMockEstimates().filter((estimate) => estimate.siteId === siteId))
  const margin = salesAmount - purchaseAmount
  return {
    salesAmount,
    purchaseAmount,
    estimateAmount,
    margin,
    marginRate: salesAmount > 0 ? round2((margin / salesAmount) * 100) : 0,
  }
}

export const dashboardHandlers = [
  http.get('/api/v1/dashboard/stats', () => {
    const sites = listMockSites()
    const sitesByStatus: Record<string, number> = {}
    sites.forEach((s) => {
      sitesByStatus[s.status] = (sitesByStatus[s.status] || 0) + 1
    })

    // 목업 데이터에서 매출 계산서가 없는 현장(4·5번)은 '계산서 미발행'으로 표시되어야 한다.
    const siteProfits: SiteProfitSummary[] = sites.map((s) => ({
      siteId: s.id,
      siteName: s.siteName,
      status: s.status,
      ...mockSiteFinancials(s.id),
    }))

    // 합계는 수주 전(BIDDING) 현장 제외. 마진·평균 마진율은 매출 계산서가 있는 현장만으로 계산한다.
    const active = siteProfits.filter((s) => s.status !== 'BIDDING')
    const invoiced = active.filter((s) => s.salesAmount > 0)
    const invoicedSales = invoiced.reduce((sum, s) => sum + s.salesAmount, 0)
    const totalMargin = invoiced.reduce((sum, s) => sum + s.salesAmount - s.purchaseAmount, 0)

    const stats: DashboardStats = {
      totalSites: sites.length,
      sitesByStatus,
      totalSalesAmount: active.reduce((sum, s) => sum + s.salesAmount, 0),
      invoicedSiteCount: invoiced.length,
      totalEstimateAmount: active.reduce((sum, s) => sum + s.estimateAmount, 0),
      totalPurchaseAmount: active.reduce((sum, s) => sum + s.purchaseAmount, 0),
      totalMargin,
      averageMarginRate: invoicedSales > 0 ? round2((totalMargin / invoicedSales) * 100) : 0,
      siteProfits,
    }

    return HttpResponse.json<ApiResponse<DashboardStats>>({
      success: true,
      data: stats,
      error: null,
    })
  }),

  // 현장 손익 — GET /api/v1/sites/{id}/profit (site-service ProfitResponse)
  http.get('/api/v1/sites/:id/profit', ({ params }) => {
    const siteId = Number(params.id)
    const { salesAmount, purchaseAmount, estimateAmount, margin, marginRate } = mockSiteFinancials(siteId)
    return HttpResponse.json<ApiResponse<Profit>>({
      success: true,
      data: {
        siteId,
        totalSalesAmount: salesAmount,
        totalEstimateAmount: estimateAmount,
        totalPurchaseAmount: purchaseAmount,
        margin,
        marginRate,
      },
      error: null,
    })
  }),

  http.get('/api/v1/dashboard/summary', () => {
    const summary: DashboardSummary = {
      summary: '## 현장 종합 요약\n\n현재 5개 현장 운영 중이며, 매출 세금계산서 기준 전체 마진율 56.1%로 양호합니다.\n\n### 주의 현장\n- 계산서 미발행 현장 2곳\n\n### 액션 아이템\n1. 정산 중인 현장 미수금 확인 필요',
      generatedAt: new Date().toISOString(),
    }

    return HttpResponse.json<ApiResponse<DashboardSummary>>({
      success: true,
      data: summary,
      error: null,
    })
  }),
]
