import { fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import SiteDetailPage from './SiteDetailPage'

const query = vi.hoisted(() => ({
  estimatesError: false,
  purchasesError: false,
  taxesError: false,
  taxesLoading: false,
  warrantiesError: false,
  estimates: [] as unknown[],
  purchases: [] as unknown[],
  taxes: [] as unknown[],
  warranties: [] as unknown[],
  estimatesRefetch: vi.fn(),
  purchasesRefetch: vi.fn(),
  taxesRefetch: vi.fn(),
  warrantiesRefetch: vi.fn(),
  archivedAt: null as string | null,
}))

vi.mock('../../api/sites.api', () => ({
  useSite: () => ({
    data: {
      id: 4, siteName: '합성 현장', client: null, address: null, status: 'IN_PROGRESS',
      startDate: null, endDate: null, memo: null, archivedAt: query.archivedAt,
      createdAt: '2026-10-19T00:00:00', updatedAt: '2026-10-19T00:00:00',
    },
    isLoading: false, isError: false, refetch: vi.fn(),
  }),
  useUpdateSiteStatus: () => ({ mutate: vi.fn(), isPending: false }),
  useArchiveSite: () => ({ mutate: vi.fn(), isPending: false }),
  useRestoreSite: () => ({ mutate: vi.fn(), isPending: false }),
}))
vi.mock('../../api/estimates.api', () => ({
  useEstimates: () => ({ data: query.estimates, isLoading: false, isError: query.estimatesError, refetch: query.estimatesRefetch }),
}))
vi.mock('../../api/purchases.api', () => ({
  usePurchases: () => ({ data: query.purchases, isLoading: false, isError: query.purchasesError, refetch: query.purchasesRefetch }),
  usePurchaseEvidenceSummary: () => ({ data: undefined, isLoading: true, isError: false, refetch: vi.fn() }),
}))
vi.mock('../../api/taxes.api', () => ({
  useTaxes: () => ({
    data: query.taxesLoading ? undefined : query.taxes, isLoading: query.taxesLoading, isError: query.taxesError, refetch: query.taxesRefetch,
  }),
}))
vi.mock('../../api/warranties.api', () => ({
  useWarranties: () => ({ data: query.warranties, isLoading: false, isError: query.warrantiesError, refetch: query.warrantiesRefetch }),
}))
vi.mock('./SiteEditModal', () => ({ default: () => null }))
vi.mock('./ClientEditModal', () => ({ default: () => null }))
vi.mock('../purchase/PurchaseCreateModal', () => ({
  default: ({ initialSiteId }: { initialSiteId?: number }) => <div data-testid="purchase-create">{initialSiteId}</div>,
}))
vi.mock('../tax/TaxCreateModal', () => ({
  default: ({ initialSiteId }: { initialSiteId?: number }) => <div data-testid="tax-create">{initialSiteId}</div>,
}))
vi.mock('../warranty/WarrantyUploadModal', () => ({
  default: ({ initialSiteId }: { initialSiteId?: number }) => <div data-testid="warranty-create">{initialSiteId}</div>,
}))

beforeEach(() => {
  query.estimatesError = false
  query.purchasesError = false
  query.taxesError = false
  query.taxesLoading = false
  query.warrantiesError = false
  query.estimates = []
  query.purchases = []
  query.taxes = []
  query.warranties = []
  query.archivedAt = null
  for (const refetch of [query.estimatesRefetch, query.purchasesRefetch, query.taxesRefetch, query.warrantiesRefetch]) refetch.mockReset()
  vi.stubGlobal('matchMedia', (media: string) => ({
    matches: false, media, addListener: vi.fn(), removeListener: vi.fn(),
    addEventListener: vi.fn(), removeEventListener: vi.fn(),
  }))
})

afterEach(() => {
  vi.restoreAllMocks()
  vi.unstubAllGlobals()
})

const renderPage = () => render(
  <MemoryRouter initialEntries={['/sites/4']}>
    <Routes><Route path="/sites/:id" element={<SiteDetailPage />} /></Routes>
  </MemoryRouter>,
)

describe('SiteDetailPage relation failures', () => {
  it.each([
    ['estimatesError', '견적서', '견적서를 불러오지 못했습니다.', query.estimatesRefetch],
    ['purchasesError', '매입', '매입 내역을 불러오지 못했습니다.', query.purchasesRefetch],
    ['taxesError', '세금계산서', '세금계산서를 불러오지 못했습니다.', query.taxesRefetch],
    ['warrantiesError', '보증보험', '보증보험을 불러오지 못했습니다.', query.warrantiesRefetch],
  ] as const)('%s 상태는 0건 대신 오류·재시도를 표시한다', (errorKey, label, errorMessage, refetch) => {
    query[errorKey] = true
    renderPage()

    fireEvent.click(screen.getByRole('tab', { name: `${label} (조회 실패)` }))
    expect(screen.getByText(errorMessage)).toBeInTheDocument()
    expect(screen.queryByRole('tab', { name: `${label} (0)` })).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: '다시 시도' }))
    expect(refetch).toHaveBeenCalledOnce()
  })

  it('성공한 빈 목록만 0건으로 안내한다', () => {
    renderPage()

    expect(screen.getByRole('tab', { name: '견적서 (0)' })).toBeInTheDocument()
    expect(screen.getByText('이 현장에 연결된 견적서가 아직 없습니다.')).toBeInTheDocument()
  })

  it('견적 카드는 등록일이 아닌 견적일을 업무 날짜로 표시하고 견적일 최신순으로 놓는다', () => {
    const base = { siteId: 4, status: 'DRAFT', totalAmount: 1000, memo: '', kind: 'ORIGINAL', revisionOfId: null, supersededById: null, items: [] }
    query.estimates = [
      { ...base, id: 21, chainRootId: 21, title: '합성 과거 견적', estimateDate: '2026-01-02',
        createdAt: '2026-11-01T09:00:00', updatedAt: '2026-11-01T09:00:00' },
      { ...base, id: 20, chainRootId: 20, title: '합성 최근 견적', estimateDate: '2026-10-20',
        createdAt: '2026-10-20T09:00:00', updatedAt: '2026-10-20T09:00:00' },
    ]
    renderPage()

    expect(screen.getByText('견적일 2026-01-02 · 항목 0건 · 등록일 2026-11-01')).toBeInTheDocument()
    expect(screen.getByText('견적일 2026-10-20 · 항목 0건 · 등록일 2026-10-20')).toBeInTheDocument()
    expect(screen.queryByText(/작성일/)).not.toBeInTheDocument()
    const titles = screen.getAllByText(/^합성 (과거|최근) 견적$/).map((el) => el.textContent)
    expect(titles).toEqual(['합성 최근 견적', '합성 과거 견적'])
  })

  it('실패 후 캐시된 옛 견적이 있어도 현재 목록처럼 표시하지 않는다', () => {
    query.estimates = [{
      id: 10, siteId: 4, title: '오래된 합성 견적', status: 'CONFIRMED', totalAmount: 3000,
      items: [], createdAt: '2026-10-18T00:00:00', updatedAt: '2026-10-18T00:00:00',
    }]
    query.estimatesError = true
    renderPage()

    expect(screen.getByRole('tab', { name: '견적서 (조회 실패)' })).toBeInTheDocument()
    expect(screen.getByText('견적서를 불러오지 못했습니다.')).toBeInTheDocument()
    expect(screen.queryByText('오래된 합성 견적')).not.toBeInTheDocument()
  })
})

describe('SiteDetailPage tab add actions', () => {
  it.each([
    ['매입', '매입 추가', 'purchase-create'],
    ['세금계산서', '세금계산서 추가', 'tax-create'],
    ['보증보험', '보증보험 추가', 'warranty-create'],
  ] as const)('%s 탭의 추가 버튼은 이 현장이 선택된 등록 모달을 연다', (tab, button, testId) => {
    renderPage()
    fireEvent.click(screen.getByRole('tab', { name: `${tab} (0)` }))
    fireEvent.click(screen.getByRole('button', { name: button }))
    expect(screen.getByTestId(testId)).toHaveTextContent('4')
  })

  it('견적서 추가는 견적서 화면으로 현장 ID를 넘긴다', () => {
    function EstimatesProbe() {
      const state = useLocation().state as { createForSiteId?: number } | null
      return <div data-testid="estimate-target">{state?.createForSiteId}</div>
    }
    render(
      <MemoryRouter initialEntries={['/sites/4']}>
        <Routes>
          <Route path="/sites/:id" element={<SiteDetailPage />} />
          <Route path="/estimates" element={<EstimatesProbe />} />
        </Routes>
      </MemoryRouter>,
    )
    fireEvent.click(screen.getByRole('button', { name: '견적서 추가' }))
    expect(screen.getByTestId('estimate-target')).toHaveTextContent('4')
  })

  it('보관된 현장은 추가 버튼을 막고 이유를 보여준다', () => {
    query.archivedAt = '2026-10-30T00:00:00'
    renderPage()
    expect(screen.getByRole('button', { name: '견적서 추가' })).toBeDisabled()
    expect(screen.getByText('보관된 현장에는 새 자료를 등록할 수 없습니다. 복원 후 등록하세요.')).toBeInTheDocument()
  })
})

describe('SiteDetailPage profit summary', () => {
  const salesInvoice = {
    id: 12, siteId: 4, type: 'SALES', supplyAmount: 1000, taxAmount: 100, totalAmount: 1100,
    counterparty: null, issueDate: '2026-10-19', paymentConfirmed: false, paymentDate: null,
    paidAmount: 0, remainingAmount: 1100, paymentStatus: 'UNPAID',
    memo: null, createdAt: '2026-10-19T00:00:00', updatedAt: '2026-10-19T00:00:00',
  }
  const purchaseInvoice = {
    ...salesInvoice, id: 13, type: 'PURCHASE', supplyAmount: 9000, taxAmount: 900, totalAmount: 9900,
    paidAmount: null, remainingAmount: null, paymentStatus: null,
  }
  const populate = () => {
    query.estimates = [{
      id: 10, siteId: 4, title: '합성 견적', status: 'CONFIRMED', estimateDate: '2026-10-19', totalAmount: 3000,
      memo: '', kind: 'ORIGINAL', revisionOfId: null, chainRootId: 10, supersededById: null, items: [],
      createdAt: '2026-10-19T00:00:00', updatedAt: '2026-10-19T00:00:00',
    }]
    query.purchases = [{
      id: 11, siteId: 4, itemName: '합성 매입', quantity: 1, unitPrice: 800, totalAmount: 800,
      supplier: null, purchaseDate: '2026-10-19', memo: null, evidenceTaxInvoiceId: null,
      createdAt: '2026-10-19T00:00:00', updatedAt: '2026-10-19T00:00:00',
    }]
    query.taxes = [salesInvoice, purchaseInvoice]
  }

  it('매출은 매출 계산서 공급가액으로, 마진은 매출 − 매입으로 표시하고 견적 합계는 참고로 둔다', () => {
    populate()
    renderPage()

    expect(screen.getByText('매출 (세금계산서 공급가액)')).toBeInTheDocument()
    expect(screen.queryByText('매출 (견적서 합계)')).not.toBeInTheDocument()
    expect(screen.getByText('매출 계산서 1건 · 견적 합계 ₩3,000 참고')).toBeInTheDocument()
    expect(screen.getByText('₩1,000')).toBeInTheDocument()
    expect(screen.getByText('₩200')).toBeInTheDocument()
    expect(screen.getByText('마진율 20.0%')).toBeInTheDocument()
    expect(screen.queryByText('₩2,200')).not.toBeInTheDocument()
  })

  it('매출 계산서가 없으면 견적·매입 계산서가 있어도 계산서 미발행으로 두고 마진을 산출하지 않는다', () => {
    populate()
    query.taxes = [purchaseInvoice]
    renderPage()

    // 매출 카드 값 + 마진 카드 보조 문구
    expect(screen.getAllByText('계산서 미발행')).toHaveLength(2)
    expect(screen.getByText('견적 합계 ₩3,000 참고')).toBeInTheDocument()
    expect(screen.queryByText('₩-800')).not.toBeInTheDocument()
    expect(screen.queryByText(/마진율/)).not.toBeInTheDocument()
  })

  it('세금계산서 조회 중에는 매출·마진을 0원이나 계산서 미발행으로 확정하지 않는다', () => {
    populate()
    query.taxesLoading = true
    renderPage()

    // 매출·마진·미수금 카드
    expect(screen.getAllByText('불러오는 중')).toHaveLength(3)
    expect(screen.queryByText('계산서 미발행')).not.toBeInTheDocument()
    expect(screen.queryByText('마진율 20.0%')).not.toBeInTheDocument()
    expect(screen.getByText('세금계산서·매입 조회 후 산출')).toBeInTheDocument()
  })

  it('세금계산서 조회 실패 시 매출·마진을 조회 실패로 표시한다', () => {
    populate()
    query.taxesError = true
    renderPage()

    expect(screen.getAllByText('조회 실패')).toHaveLength(3)
    expect(screen.getAllByText('세금계산서 조회 상태를 확인하세요')).toHaveLength(2)
    expect(screen.queryByText('계산서 미발행')).not.toBeInTheDocument()
  })
})
