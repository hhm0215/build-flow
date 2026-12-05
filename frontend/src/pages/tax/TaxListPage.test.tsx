import { fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { Purchase, TaxInvoice } from '../../types'
import TaxListPage from './TaxListPage'

const invoices = vi.hoisted(() => ({ items: [] as TaxInvoice[], isError: false, refetch: vi.fn() }))
const purchases = vi.hoisted(() => ({ items: [] as Purchase[], isError: false, refetch: vi.fn() }))

vi.mock('../../api/taxes.api', () => ({
  useTaxes: () => ({ data: invoices.items, isLoading: false, isError: invoices.isError, refetch: invoices.refetch }),
  useCreateTax: () => ({ mutateAsync: vi.fn(), isPending: false }),
}))
vi.mock('../../api/sites.api', () => ({
  useSites: () => ({
    data: [
      { id: 1, siteName: '강남 리모델링', archivedAt: null },
      { id: 2, siteName: '지난 현장', archivedAt: '2026-10-01T00:00:00' },
    ],
  }),
}))
vi.mock('../../api/purchases.api', () => ({
  usePurchases: () => ({ data: purchases.items, isLoading: false, isError: purchases.isError, refetch: purchases.refetch }),
}))
vi.mock('../purchase/PurchaseCreateModal', () => ({ default: () => <div data-testid="purchase-create">지출 등록 창</div> }))
vi.mock('../purchase/PurchaseEditModal', () => ({ default: ({ purchase }: { purchase: Purchase }) => <div data-testid="purchase-edit">{purchase.id}</div> }))
vi.mock('../purchase/PurchaseDeleteModal', () => ({ default: ({ purchase }: { purchase: Purchase }) => <div data-testid="purchase-delete">{purchase.id}</div> }))
vi.mock('./TaxSiteAssign', () => ({
  default: ({ invoiceId }: { invoiceId: number }) => <span>계산서 배정 {invoiceId}</span>,
}))
vi.mock('./TaxPaymentsModal', () => ({
  default: ({ invoice }: { invoice: TaxInvoice }) => (
    <div data-testid="payment-target">{invoice.id}:{invoice.remainingAmount}</div>
  ),
}))
vi.mock('./TaxEditModal', () => ({
  default: ({ invoice }: { invoice: TaxInvoice }) => <div data-testid="edit-target">{invoice.id}</div>,
}))
vi.mock('./TaxDeleteModal', () => ({
  default: ({ invoice }: { invoice: TaxInvoice }) => <div data-testid="delete-target">{invoice.id}</div>,
}))

const invoice = (
  id: number, type: TaxInvoice['type'], paymentConfirmed: boolean, paidAmount = paymentConfirmed ? 110000 : 0,
): TaxInvoice => ({
  id,
  siteId: 1,
  type,
  supplyAmount: 100000,
  taxAmount: 10000,
  totalAmount: 110000,
  counterparty: `거래처 ${id}`,
  issueDate: '2026-09-01',
  paymentConfirmed,
  paymentDate: paymentConfirmed ? '2026-09-15' : null,
  paidAmount: type === 'SALES' ? paidAmount : null,
  remainingAmount: type === 'SALES' ? 110000 - paidAmount : null,
  paymentStatus: type === 'SALES'
    ? (paymentConfirmed ? 'PAID' : paidAmount > 0 ? 'PARTIAL' : 'UNPAID')
    : null,
  memo: '',
  createdAt: '2026-09-01T00:00:00',
  updatedAt: '2026-09-01T00:00:00',
})

beforeEach(() => {
  invoices.items = [invoice(1, 'SALES', false), invoice(2, 'SALES', true), invoice(3, 'PURCHASE', false)]
  purchases.items = []
  invoices.isError = false
  purchases.isError = false
  invoices.refetch.mockClear()
  purchases.refetch.mockClear()
  vi.stubGlobal('matchMedia', (query: string) => ({
    matches: false,
    media: query,
    addListener: vi.fn(),
    removeListener: vi.fn(),
    addEventListener: vi.fn(),
    removeEventListener: vi.fn(),
  }))
})

afterEach(() => {
  vi.restoreAllMocks()
  vi.unstubAllGlobals()
})

describe('TaxListPage', () => {
  it('계산서 조회가 실패해도 매입은 보여주고 계산서만 다시 불러온다', () => {
    invoices.items = []
    invoices.isError = true
    purchases.items = [{ id: 2, siteId: null, itemName: '자재', quantity: 1, unitPrice: 100,
      totalAmount: 100, supplier: '합성 매입처', purchaseDate: '2026-04-01',
      memo: null, evidenceTaxInvoiceId: null, createdAt: '', updatedAt: '' }]
    render(<MemoryRouter><TaxListPage /></MemoryRouter>)
    expect(screen.getByText('합성 매입처')).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('세금계산서를 불러오지 못했습니다')
    fireEvent.click(screen.getByRole('button', { name: '세금계산서 다시 불러오기' }))
    expect(invoices.refetch).toHaveBeenCalledOnce()
  })

  it('매입 조회가 실패해도 계산서를 보여주고 매입만 다시 불러온다', () => {
    purchases.isError = true
    render(<MemoryRouter><TaxListPage /></MemoryRouter>)
    expect(screen.getByText('거래처 1')).toBeInTheDocument()
    expect(screen.getByRole('alert')).toHaveTextContent('매입·지출을 불러오지 못했습니다')
    fireEvent.click(screen.getByRole('button', { name: '매입·지출 다시 불러오기' }))
    expect(purchases.refetch).toHaveBeenCalledOnce()
  })
  it('미배정 매출과 기존 매입 계산서 출처 원가를 보여주되 일반 원가는 제외한다', () => {
    invoices.items = [{ ...invoice(1, 'SALES', false), siteId: null }]
    const base: Purchase = { id: 1, siteId: null, itemName: '자재', quantity: 1, unitPrice: 100,
      totalAmount: 100, supplier: '합성 거래처', purchaseDate: '2026-01-01', memo: '[가져오기 매입 sha256:0123456789abcdef 행:2]',
      evidenceTaxInvoiceId: null, createdAt: '', updatedAt: '' }
    purchases.items = [base, { ...base, id: 2, supplier: '일반 지출 거래처', memo: '일반 지출' }, { ...base, id: 3, supplier: '연결 지출 거래처', evidenceTaxInvoiceId: 7 }]
    render(<MemoryRouter><TaxListPage /></MemoryRouter>)
    expect(screen.getByText('계산서 배정 1')).toBeInTheDocument()
    expect(screen.getByText('합성 거래처')).toBeInTheDocument()
    expect(screen.queryByText('매입 배정 1')).not.toBeInTheDocument()
    expect(screen.getByText('일반 지출 거래처')).toBeInTheDocument()
    expect(screen.getByText('연결 지출 거래처')).toBeInTheDocument()
    expect(screen.getByText(/계산서 #7 연결된 원가/)).toBeInTheDocument()
    expect(screen.getAllByRole('row')).toHaveLength(5)
    expect(screen.getAllByText('확인 필요')).toHaveLength(4)
    fireEvent.click(screen.getByRole('button', { name: '2번 지출 수정' }))
    expect(screen.getByTestId('purchase-edit')).toHaveTextContent('2')
    fireEvent.click(screen.getByRole('button', { name: '3번 지출 삭제' }))
    expect(screen.getByTestId('purchase-delete')).toHaveTextContent('3')
    expect(screen.getByText(/세액과 합계는 원본 확인/)).toBeInTheDocument()
  })
  it('가져온 매입과 계산서를 한 표에서 발행일 최신순으로 보여준다', () => {
    invoices.items = [{ ...invoice(1, 'SALES', false), issueDate: '2026-03-01' }]
    purchases.items = [{ id: 2, siteId: null, itemName: '합성 품목', quantity: 1, unitPrice: 100,
      totalAmount: 100, supplier: '합성 매입처', purchaseDate: '2026-04-01',
      memo: '[가져오기 매입 sha256:0123456789abcdef 행:2]', evidenceTaxInvoiceId: null, createdAt: '', updatedAt: '' }]
    render(<MemoryRouter><TaxListPage /></MemoryRouter>)
    const table = screen.getByRole('table')
    const rows = within(table).getAllByRole('row').slice(1)
    expect(rows[0]).toHaveTextContent('합성 매입처')
    expect(rows[1]).toHaveTextContent('거래처 1')
    fireEvent.click(screen.getByRole('button', { name: '매입' }))
    expect(within(screen.getByRole('table')).getAllByRole('row')).toHaveLength(2)
    expect(screen.queryByRole('button', { name: '배정' })).not.toBeInTheDocument()
  })

  it('매출 입금 필터에서 매입 탭으로 이동하면 매입 내역이 보인다', () => {
    purchases.items = [{ id: 2, siteId: null, itemName: '지출 항목', quantity: 1, unitPrice: 100,
      totalAmount: 100, supplier: '합성 매입처', purchaseDate: '2026-04-01',
      memo: null, evidenceTaxInvoiceId: null, createdAt: '', updatedAt: '' }]
    render(<MemoryRouter initialEntries={['/taxes?type=SALES&payment=UNPAID']}><TaxListPage /></MemoryRouter>)
    fireEvent.click(screen.getByRole('button', { name: '매입' }))
    expect(screen.getByText('합성 매입처')).toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: '지출 등록' }))
    expect(screen.getByTestId('purchase-create')).toBeInTheDocument()
  })

  it('발행일 최신순으로 표시하고 날짜 미입력 건은 마지막에 둔다', () => {
    invoices.items = [
      { ...invoice(1, 'SALES', false), issueDate: null },
      { ...invoice(2, 'SALES', false), issueDate: '2025-12-31', createdAt: '2026-12-01T00:00:00' },
      { ...invoice(3, 'SALES', false), issueDate: '2026-01-01' },
    ]
    render(<MemoryRouter><TaxListPage /></MemoryRouter>)
    const rows = within(screen.getAllByRole('table')[0]).getAllByRole('row').slice(1)
    expect(rows.map((row) => row.textContent)).toEqual([
      expect.stringContaining('거래처 3'),
      expect.stringContaining('거래처 2'),
      expect.stringContaining('날짜 미입력'),
    ])
  })
  it('매출에만 입금 관리를 노출하고 대상 인보이스를 선택한다', () => {
    render(<MemoryRouter><TaxListPage /></MemoryRouter>)
    expect(screen.getAllByRole('button', { name: /입금 관리/ })).toHaveLength(2)
    expect(screen.queryByRole('button', { name: '3번 세금계산서 입금 관리' })).not.toBeInTheDocument()
    fireEvent.click(screen.getByRole('button', { name: '1번 세금계산서 입금 관리' }))
    expect(screen.getByTestId('payment-target')).toHaveTextContent('1:110000')
  })

  it('부분 입금은 상태·잔액을 보여주고 수정·삭제를 숨기며 미수금은 잔액 합계다', () => {
    invoices.items = [invoice(1, 'SALES', false, 40000), invoice(2, 'SALES', true), invoice(4, 'SALES', false)]
    render(<MemoryRouter><TaxListPage /></MemoryRouter>)
    expect(screen.getByText('부분 입금')).toBeInTheDocument()
    expect(screen.getByText('잔액 ₩70,000')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: '1번 세금계산서 수정' })).not.toBeInTheDocument()
    expect(screen.getAllByText('입금 내역이 있어 수정·삭제할 수 없습니다. 입금 버튼에서 확인하세요.')).toHaveLength(2)
    expect(screen.getByRole('button', { name: '4번 세금계산서 수정' })).toBeInTheDocument()
    expect(screen.getByText('미수금 합계 (2건)')).toBeInTheDocument()
    expect(screen.getByText('₩180,000')).toBeInTheDocument()
  })

  it('미확정 건에만 수정·삭제를 노출하고 행별 대상을 선택한다', () => {
    render(<MemoryRouter><TaxListPage /></MemoryRouter>)
    expect(screen.getAllByRole('button', { name: /세금계산서 수정/ })).toHaveLength(2)
    expect(screen.getAllByRole('button', { name: /세금계산서 삭제/ })).toHaveLength(2)
    expect(screen.queryByRole('button', { name: '2번 세금계산서 수정' })).not.toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: '3번 세금계산서 수정' }))
    expect(screen.getByTestId('edit-target')).toHaveTextContent('3')
    fireEvent.click(screen.getByRole('button', { name: '1번 세금계산서 삭제' }))
    expect(screen.getByTestId('delete-target')).toHaveTextContent('1')
  })

  it('현장명·보관 표식과 발행일 열을 보여준다', () => {
    invoices.items = [invoice(1, 'SALES', false), { ...invoice(5, 'PURCHASE', false), siteId: 2, issueDate: '2026-10-31' }]
    render(<MemoryRouter><TaxListPage /></MemoryRouter>)
    expect(within(screen.getAllByRole('table')[0]).getByRole('columnheader', { name: '현장' })).toBeInTheDocument()
    expect(within(screen.getAllByRole('table')[0]).getByRole('columnheader', { name: '발행일' })).toBeInTheDocument()
    expect(screen.getByText('강남 리모델링')).toBeInTheDocument()
    expect(screen.getByText('지난 현장')).toBeInTheDocument()
    expect(screen.getByText('보관')).toBeInTheDocument()
    expect(screen.getByText('2026-09-01')).toBeInTheDocument()
    expect(screen.getByText('2026-10-31')).toBeInTheDocument()
  })

  it('nullable 거래처를 안전하게 표시한다', () => {
    invoices.items = [{ ...invoice(1, 'SALES', false), counterparty: null, issueDate: null, memo: null }]
    render(<MemoryRouter><TaxListPage /></MemoryRouter>)
    expect(screen.getByText('-')).toBeInTheDocument()
    expect(screen.getByText('날짜 미입력')).toBeInTheDocument()
  })
})
