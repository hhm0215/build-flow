import { fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import DashboardPage, { buildStatCards, formatPurchaseTotal } from './DashboardPage'

describe('buildStatCards', () => {
  it('매입 합계는 큰 금액 여러 건도 소수점까지 정확히 표시한다', () => {
    expect(formatPurchaseTotal(Array.from({ length: 1000 }, () => ({ totalAmount: 9999999999999.99 })))).toBe('9,999,999,999,999,990')
  })

  const empty = {
    sitesByStatus: {}, totalSalesAmount: 0, invoicedSiteCount: 0, totalEstimateAmount: 0, totalPurchaseAmount: 0,
    totalMargin: 0, averageMarginRate: 0, totalSites: 0,
  }
  const card = (cards: ReturnType<typeof buildStatCards>, title: string) => cards.find((c) => c.title === title)!
  const site = (siteId: number, salesAmount: number, purchaseAmount: number, estimateAmount = 0, status = 'COMPLETED') => ({
    siteId, siteName: `현장 ${siteId}`, status, salesAmount, estimateAmount, purchaseAmount,
    margin: salesAmount - purchaseAmount, marginRate: salesAmount > 0 ? ((salesAmount - purchaseAmount) / salesAmount) * 100 : 0,
  })

  it('현장이 없으면 흑자·주의 평가 배지를 숨기고 마진율은 -로 둔다', () => {
    const cards = buildStatCards(empty)
    expect(card(cards, '총 마진').change).toBe('')
    expect(card(cards, '총 마진').changeType).toBe('neutral')
    expect(card(cards, '총 마진').note).toBe('')
    expect(card(cards, '평균 마진율').value).toBe('-')
    expect(card(cards, '평균 마진율').change).toBe('')
    expect(card(cards, '현장별 합산 매입').change).toBe('매출 대비 -')
  })

  it('매출은 견적이 아니라 세금계산서 합계로 보여주고 견적 합계는 참고로만 둔다', () => {
    const cards = buildStatCards({
      ...empty, sitesByStatus: { IN_PROGRESS: 1 }, totalSites: 1,
      totalSalesAmount: 500_000, invoicedSiteCount: 1, totalEstimateAmount: 600_000,
      totalPurchaseAmount: 273_000, totalMargin: 227_000, averageMarginRate: 45.4,
      siteProfits: [site(1, 500_000, 273_000, 600_000, 'IN_PROGRESS')],
    })
    expect(card(cards, '총 매출 (세금계산서)').value).toBe('₩50만')
    expect(card(cards, '총 매출 (세금계산서)').change).toBe('계산서 발행 1개 현장 합산')
    expect(card(cards, '총 매출 (세금계산서)').note).toBe('견적 합계 ₩60만 참고')
    expect(card(cards, '현장별 합산 매입').change).toBe('매출 대비 55%')
    expect(card(cards, '총 마진').value).toBe('₩23만')
    expect(card(cards, '총 마진').change).toBe('흑자')
    expect(card(cards, '평균 마진율').value).toBe('45.4%')
    expect(card(cards, '평균 마진율').change).toBe('양호')
    expect(card(cards, '평균 마진율').note).toBe('계산서·매입 입력된 1개 현장 기준')
  })

  it('계산서가 하나도 없으면 견적·매입이 있어도 마진을 계산하지 않고 계산서 발행을 안내한다', () => {
    const cards = buildStatCards({
      ...empty, sitesByStatus: { IN_PROGRESS: 2 }, totalSites: 2,
      totalEstimateAmount: 1_000_000, totalPurchaseAmount: 300_000,
      siteProfits: [site(1, 0, 300_000, 600_000, 'IN_PROGRESS'), site(2, 0, 0, 400_000, 'IN_PROGRESS')],
    })
    expect(card(cards, '총 매출 (세금계산서)').value).toBe('₩0')
    expect(card(cards, '총 매출 (세금계산서)').change).toBe('계산서 발행 0개 현장 합산')
    expect(card(cards, '총 마진').value).toBe('-')
    expect(card(cards, '총 마진').change).toBe('')
    expect(card(cards, '총 마진').note).toBe('매출 계산서 발행 후 계산')
    expect(card(cards, '평균 마진율').value).toBe('-')
    expect(card(cards, '평균 마진율').note).toBe('매출 계산서 발행 후 계산')
  })

  it('계산서는 있지만 매입이 모두 0원이면 100% 양호·흑자 대신 매입 입력 후 계산을 안내한다', () => {
    const cards = buildStatCards({
      ...empty, sitesByStatus: { COMPLETED: 2 }, totalSites: 2,
      totalSalesAmount: 1_000_000, invoicedSiteCount: 2, totalEstimateAmount: 1_000_000,
      totalPurchaseAmount: 0, totalMargin: 1_000_000, averageMarginRate: 100,
      siteProfits: [site(1, 600_000, 0), site(2, 400_000, 0)],
    })
    expect(card(cards, '총 매출 (세금계산서)').value).toBe('₩100만')
    expect(card(cards, '총 마진').value).toBe('-')
    expect(card(cards, '총 마진').change).toBe('')
    expect(card(cards, '총 마진').note).toBe('매입 입력 후 계산')
    expect(card(cards, '평균 마진율').value).toBe('-')
    expect(card(cards, '평균 마진율').change).toBe('')
    expect(card(cards, '평균 마진율').note).toBe('매입 입력 후 계산')
  })

  it('계산서·매입 입력 현장만으로 평균 마진율을 다시 계산하고 뺀 현장을 안내한다', () => {
    const cards = buildStatCards({
      ...empty, sitesByStatus: { COMPLETED: 3 }, totalSites: 3,
      totalSalesAmount: 2_000_000, invoicedSiteCount: 2, totalEstimateAmount: 3_000_000,
      totalPurchaseAmount: 1_400_000, totalMargin: 1_100_000, averageMarginRate: 55,
      siteProfits: [site(1, 1_000_000, 900_000), site(2, 1_000_000, 0), site(3, 0, 500_000)],
    })
    expect(card(cards, '현장별 합산 매입').value).toBe('₩140만')
    expect(card(cards, '총 마진').value).toBe('₩10만')
    expect(card(cards, '평균 마진율').value).toBe('10.0%')
    expect(card(cards, '평균 마진율').change).toBe('주의')
    expect(card(cards, '평균 마진율').note).toBe('계산서·매입 입력된 1개 현장 기준 · 계산서 미발행 1곳, 매입 미입력 1곳 제외')
  })
})

const { summaryRefetch, summaryQuery, statsQuery } = vi.hoisted(() => ({
  summaryRefetch: vi.fn(),
  summaryQuery: vi.fn(),
  statsQuery: vi.fn(),
}))

const unassigned = vi.hoisted(() => ({ items: [] as { siteId: number | null, totalAmount: number }[] }))
vi.mock('../../api/purchases.api', () => ({
  usePurchases: () => ({ data: unassigned.items }),
}))

vi.mock('../../api/dashboard.api', () => ({
  useDashboardStats: statsQuery,
  useDashboardSummary: summaryQuery,
}))

beforeEach(() => {
  statsQuery.mockReset()
  statsQuery.mockReturnValue({ data: undefined, isLoading: true, isError: false, refetch: vi.fn() })
  summaryRefetch.mockReset()
  summaryQuery.mockReset()
  summaryQuery.mockReturnValue({ data: undefined, isLoading: true, isError: false, refetch: summaryRefetch })
})

describe('DashboardPage', () => {
  it('현장별 손익의 전체 보기를 누르면 현장 목록으로 이동한다', () => {
    render(
      <MemoryRouter initialEntries={['/dashboard']}>
        <Routes>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/sites" element={<div>현장 목록 도착</div>} />
        </Routes>
      </MemoryRouter>,
    )

    fireEvent.click(screen.getByRole('button', { name: '전체 보기' }))
    expect(screen.getByText('현장 목록 도착')).toBeInTheDocument()
  })

  it('AI 요약 실패 시 빈 결과 대신 오류와 재시도를 표시한다', () => {
    summaryQuery.mockReturnValue({ data: undefined, isLoading: false, isError: true, refetch: summaryRefetch })
    render(<MemoryRouter><DashboardPage /></MemoryRouter>)

    expect(screen.getByText('AI 요약을 불러오지 못했습니다.')).toBeInTheDocument()
    expect(screen.queryByText('요약 데이터가 없습니다')).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: '다시 시도' }))
    expect(summaryRefetch).toHaveBeenCalledOnce()
  })

  it('캐시된 오래된 요약이 있어도 최신 요청이 실패하면 오류를 표시한다', () => {
    summaryQuery.mockReturnValue({ data: { summary: '오래된 요약' }, isLoading: false, isError: true, refetch: summaryRefetch })
    render(<MemoryRouter><DashboardPage /></MemoryRouter>)

    expect(screen.getByText('AI 요약을 불러오지 못했습니다.')).toBeInTheDocument()
    expect(screen.queryByText('오래된 요약')).not.toBeInTheDocument()
  })

  it('정상적인 빈 요약은 빈 결과로 안내한다', () => {
    summaryQuery.mockReturnValue({ data: { summary: '' }, isLoading: false, isError: false, refetch: summaryRefetch })
    render(<MemoryRouter><DashboardPage /></MemoryRouter>)

    expect(screen.getByText('요약 데이터가 없습니다')).toBeInTheDocument()
    expect(screen.queryByText('AI 요약을 불러오지 못했습니다.')).not.toBeInTheDocument()
  })

  it('현장 미배정 매입이 있으면 건수·합계 안내를 보이고 매입 목록 미배정 필터로 이동한다', () => {
    unassigned.items = [{ siteId: null, totalAmount: 1000 }, { siteId: null, totalAmount: 500.5 }]
    render(
      <MemoryRouter initialEntries={['/dashboard']}>
        <Routes>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/purchases" element={<div>매입 목록 도착</div>} />
        </Routes>
      </MemoryRouter>,
    )

    fireEvent.click(screen.getByRole('button', { name: /전체 매입 2건 · ₩1,500.5/ }))
    expect(screen.getByText('매입 목록 도착')).toBeInTheDocument()
    unassigned.items = []
  })

  it('현장별 손익은 계산서 매출 기준으로 보여주고 계산서 미발행 현장은 마진 대신 미발행으로 표시한다', () => {
    statsQuery.mockReturnValue({
      data: {
        totalSites: 3, sitesByStatus: { IN_PROGRESS: 3 },
        totalSalesAmount: 1_500_000, invoicedSiteCount: 2, totalEstimateAmount: 4_000_000,
        totalPurchaseAmount: 1_100_000, totalMargin: 1_100_000, averageMarginRate: 73.33,
        siteProfits: [
          { siteId: 1, siteName: '합성 발행 현장', status: 'IN_PROGRESS', salesAmount: 1_000_000, estimateAmount: 1_200_000, purchaseAmount: 400_000, margin: 600_000, marginRate: 60 },
          { siteId: 2, siteName: '합성 매입 없음', status: 'IN_PROGRESS', salesAmount: 500_000, estimateAmount: 800_000, purchaseAmount: 0, margin: 500_000, marginRate: 100 },
          { siteId: 3, siteName: '합성 미발행 현장', status: 'IN_PROGRESS', salesAmount: 0, estimateAmount: 2_000_000, purchaseAmount: 700_000, margin: -700_000, marginRate: 0 },
        ],
      },
      isLoading: false, isError: false, refetch: vi.fn(),
    })
    render(<MemoryRouter><DashboardPage /></MemoryRouter>)

    expect(screen.getByRole('columnheader', { name: '매출(계산서)' })).toBeInTheDocument()
    expect(screen.getByRole('columnheader', { name: '견적(참고)' })).toBeInTheDocument()
    const issued = screen.getByText('합성 발행 현장').closest('tr') as HTMLElement
    expect(within(issued).getByText('100만')).toBeInTheDocument()
    expect(within(issued).getByText('60.0%')).toBeInTheDocument()
    const noPurchase = screen.getByText('합성 매입 없음').closest('tr') as HTMLElement
    expect(within(noPurchase).getByText('매입 미입력')).toBeInTheDocument()
    const notIssued = screen.getByText('합성 미발행 현장').closest('tr') as HTMLElement
    expect(within(notIssued).getByText('계산서 미발행')).toBeInTheDocument()
    expect(within(notIssued).queryByText('-70만')).not.toBeInTheDocument()
    expect(within(notIssued).getByText('200만')).toBeInTheDocument()
    expect(screen.getByText('총 매출 (세금계산서)')).toBeInTheDocument()
    expect(screen.queryByText('총 매출 (견적)')).not.toBeInTheDocument()
  })

  it('미배정 매입이 없으면 안내를 숨긴다', () => {
    unassigned.items = []
    render(<MemoryRouter><DashboardPage /></MemoryRouter>)
    expect(screen.getByRole('button', { name: /전체 매입 0건/ })).toBeInTheDocument()
  })
})
