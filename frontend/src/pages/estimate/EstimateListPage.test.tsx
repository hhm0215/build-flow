import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import dayjs from 'dayjs'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { Estimate } from '../../types'
import EstimateListPage from './EstimateListPage'

const estimates = vi.hoisted(() => ({ items: [] as Estimate[], create: vi.fn(), download: vi.fn() }))

vi.mock('antd', async (importOriginal) => {
  const actual = await importOriginal<typeof import('antd')>()
  return {
    ...actual,
    DatePicker: ({ onChange }: { onChange?: (date: dayjs.Dayjs, dateString: string) => void }) => (
      <input aria-label="견적일" onChange={(event) => onChange?.(dayjs(event.target.value), event.target.value)} />
    ),
  }
})
vi.mock('../../components/SiteSelect', () => ({
  default: ({ value, onChange }: { value?: number; onChange?: (siteId: number) => void }) => (
    <input aria-label="현장" value={value ?? ''} onChange={(event) => onChange?.(Number(event.target.value))} />
  ),
}))
const siteApi = vi.hoisted(() => ({
  sites: [] as Array<{ id: number; siteName: string; archivedAt: string | null }>,
  create: vi.fn(),
}))
vi.mock('../../api/sites.api', () => ({
  useSites: () => ({ data: siteApi.sites }),
  useCreateSite: () => ({ mutateAsync: siteApi.create, isPending: false }),
}))
vi.mock('../../components/filters/FilterDateRange', () => ({ default: () => null }))

vi.mock('../../api/estimates.api', () => ({
  useEstimates: () => ({ data: estimates.items, isLoading: false, isError: false }),
  useCreateEstimate: () => ({ mutateAsync: estimates.create, isPending: false }),
  downloadEstimateXlsx: estimates.download,
  EstimateExportError: class extends Error {
    constructor(message: string, readonly status?: number) { super(message) }
  },
}))
vi.mock('./UploadParseModal', () => ({ default: () => null }))
vi.mock('./XlsxSyncModal', () => ({ default: () => null }))
vi.mock('./ExportTemplateModal', () => ({
  default: ({ open, notice }: { open: boolean; notice?: string | null }) =>
    open ? <div data-testid="template-modal">{notice ?? ''}</div> : null,
}))
vi.mock('./PhotoDraftModal', () => ({
  default: ({ open, onConfirm }: { open: boolean; onConfirm: (items: unknown[], title: string) => void }) =>
    open ? <button onClick={() => onConfirm([], photoTitle.value)}>사진 결과 적용</button> : null,
}))
const photoTitle = vi.hoisted(() => ({ value: '' }))
vi.mock('./EstimateConfirmModal', () => ({
  default: ({ estimate }: { estimate: Estimate }) => <div data-testid="confirm-target">{estimate.title}</div>,
}))
vi.mock('./EstimateEditModal', () => ({
  default: ({ estimate }: { estimate: Estimate }) => <div data-testid="edit-target">{estimate.title}</div>,
}))
vi.mock('./EstimateDeleteModal', () => ({
  default: ({ estimate }: { estimate: Estimate }) => <div data-testid="delete-target">{estimate.title}</div>,
}))

const estimate = (id: number, status: Estimate['status']): Estimate => ({
  id,
  siteId: 3,
  title: `${status} 견적 ${id}`,
  status,
  estimateDate: '2026-09-19',
  totalAmount: 120000,
  memo: '',
  kind: 'ORIGINAL',
  revisionOfId: null,
  chainRootId: id,
  supersededById: null,
  items: [],
  createdAt: '2026-09-19T00:00:00',
  updatedAt: '2026-09-19T00:00:00',
})

beforeEach(() => {
  siteApi.sites = []
  siteApi.create.mockReset()
  estimates.download.mockReset()
  estimates.items = [estimate(1, 'DRAFT'), estimate(2, 'CONFIRMED')]
  estimates.create.mockReset()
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

describe('EstimateListPage', () => {
  const fillCreateForm = () => {
    fireEvent.click(screen.getByRole('button', { name: '견적서 작성' }))
    fireEvent.change(screen.getByRole('textbox', { name: '현장' }), { target: { value: '3' } })
    fireEvent.change(screen.getByPlaceholderText('견적 제목'), { target: { value: '테스트 견적' } })
    fireEvent.change(screen.getByRole('textbox', { name: '견적일' }), { target: { value: '2026-10-19' } })
    fireEvent.click(screen.getByRole('button', { name: '항목 추가' }))
    fireEvent.change(screen.getByPlaceholderText('품목명'), { target: { value: '자재' } })
    fireEvent.change(screen.getByPlaceholderText('EA'), { target: { value: 'EA' } })
    fireEvent.change(screen.getByPlaceholderText('수량'), { target: { value: '2' } })
    fireEvent.change(screen.getByPlaceholderText('단가'), { target: { value: '1000' } })
  }

  it('새 견적에서 같은 품목의 다른 사이즈를 추가한다', () => {
    render(<MemoryRouter><EstimateListPage /></MemoryRouter>)
    fillCreateForm()
    fireEvent.click(screen.getByRole('button', { name: '같은 품목 사이즈 추가' }))
    expect(screen.getAllByPlaceholderText('품목명').map((input) => (input as HTMLInputElement).value)).toEqual(['자재', '자재'])
    expect(screen.getAllByPlaceholderText('수량')[1]).toHaveValue('')
    expect(screen.getAllByPlaceholderText('단가')[1]).toHaveValue('')
  })

  it('저장 중 중복 제출을 막고 실패 시 입력값과 오류를 유지한다', async () => {
    let rejectCreate: (error: unknown) => void = () => {}
    estimates.create.mockImplementation(() => new Promise((_, reject) => { rejectCreate = reject }))
    render(<MemoryRouter><EstimateListPage /></MemoryRouter>)
    fillCreateForm()

    const submit = screen.getByRole('button', { name: /^작성$/ })
    fireEvent.click(submit)
    await waitFor(() => expect(estimates.create).toHaveBeenCalledTimes(1))
    fireEvent.click(submit)
    expect(estimates.create).toHaveBeenCalledTimes(1)

    rejectCreate({ response: { data: { error: '현장을 다시 확인하세요.' } } })
    expect(await screen.findByText('현장을 다시 확인하세요.')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('견적 제목')).toHaveValue('테스트 견적')
  })

  it('엑셀 버튼을 파일 보존이나 엑셀 편집으로 오해하지 않도록 AI 파싱으로 표시한다', () => {
    render(<MemoryRouter><EstimateListPage /></MemoryRouter>)

    expect(screen.getByRole('button', { name: '공내역서 AI 파싱' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: '엑셀로 작성' })).not.toBeInTheDocument()
  })

  it('작성 중인 견적에만 확정 버튼을 표시하고 해당 견적을 선택한다', () => {
    render(<MemoryRouter><EstimateListPage /></MemoryRouter>)

    const buttons = screen.getAllByRole('button', { name: '확정' })
    expect(buttons).toHaveLength(1)
    fireEvent.click(buttons[0])
    expect(screen.getByTestId('confirm-target')).toHaveTextContent('DRAFT 견적 1')
  })

  it('확정 견적에서 항목을 복사한 수정본 초안을 원 견적 관계와 함께 작성한다', async () => {
    estimates.items = [{
      ...estimate(2, 'CONFIRMED'),
      title: '본공사',
      items: [{ id: 1, itemName: '철골', unit: '식', quantity: 2, unitPrice: 5000, amount: 10000 }],
    }]
    estimates.create.mockResolvedValue({})
    render(<MemoryRouter><EstimateListPage /></MemoryRouter>)

    fireEvent.click(screen.getByRole('button', { name: '수정본' }))
    expect(await screen.findByText('수정본 작성')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('견적 제목')).toHaveValue('본공사 (수정본)')
    expect(screen.getByPlaceholderText('품목명')).toHaveValue('철골')
    fireEvent.change(screen.getByRole('textbox', { name: '견적일' }), { target: { value: '2026-10-23' } })
    fireEvent.click(screen.getByRole('button', { name: /^작성$/ }))

    await waitFor(() => expect(estimates.create).toHaveBeenCalledTimes(1))
    expect(estimates.create.mock.calls[0][0]).toMatchObject({
      siteId: 3, kind: 'REVISION', revisionOfId: 2, title: '본공사 (수정본)',
      items: [{ itemName: '철골', unit: '식', quantity: 2, unitPrice: 5000, amount: 10000 }],
    })
  })

  it('대체된 견적은 금액에 취소선을 긋고 관계·이력을 표시한다', () => {
    estimates.items = [
      { ...estimate(1, 'SUPERSEDED'), supersededById: 2 },
      { ...estimate(2, 'CONFIRMED'), kind: 'REVISION', revisionOfId: 1, chainRootId: 1 },
    ]
    render(<MemoryRouter><EstimateListPage /></MemoryRouter>)

    expect(screen.getByText('대체됨')).toBeInTheDocument()
    expect(screen.getByText('수정본 ← #1')).toBeInTheDocument()
    expect(screen.getAllByRole('button', { name: '이력' })).toHaveLength(2)
    expect(screen.queryByRole('button', { name: '확정' })).not.toBeInTheDocument()
    fireEvent.click(screen.getAllByRole('button', { name: '이력' })[1])
    expect(screen.getByText('견적 변경 이력')).toBeInTheDocument()
    expect(screen.getByTestId('chain-1')).toHaveTextContent('#2로 대체')
  })

  it('작성 중인 견적에만 수정·삭제 버튼을 표시하고 대상 견적을 연다', () => {
    render(<MemoryRouter><EstimateListPage /></MemoryRouter>)

    expect(screen.getAllByRole('button', { name: '수정' })).toHaveLength(1)
    expect(screen.getAllByRole('button', { name: '삭제' })).toHaveLength(1)
    fireEvent.click(screen.getByRole('button', { name: '수정' }))
    expect(screen.getByTestId('edit-target')).toHaveTextContent('DRAFT 견적 1')
    fireEvent.click(screen.getByRole('button', { name: '삭제' }))
    expect(screen.getByTestId('delete-target')).toHaveTextContent('DRAFT 견적 1')
  })

  it('모든 견적에 엑셀 내려받기 버튼을 두고 해당 견적을 내려받는다', async () => {
    estimates.download.mockResolvedValue(undefined)
    render(<MemoryRouter><EstimateListPage /></MemoryRouter>)

    const buttons = screen.getAllByRole('button', { name: /엑셀$/ })
    expect(buttons).toHaveLength(2)
    fireEvent.click(buttons[0])

    await waitFor(() => expect(estimates.download).toHaveBeenCalledWith(2))
  })

  it('양식이 없어 거절되면 양식 등록 창을 안내와 함께 연다', async () => {
    const { EstimateExportError } = await import('../../api/estimates.api')
    estimates.download.mockRejectedValue(new EstimateExportError('등록된 견적서 양식이 없습니다.', 409))
    render(<MemoryRouter><EstimateListPage /></MemoryRouter>)

    fireEvent.click(screen.getAllByRole('button', { name: /엑셀$/ })[0])

    expect(await screen.findByTestId('template-modal')).toHaveTextContent('등록된 견적서 양식이 없습니다.')
  })

  it('사진에서 읽은 제목과 같은 현장이 있으면 그 현장을 자동으로 고른다', async () => {
    siteApi.sites = [{ id: 7, siteName: '역삼동 사무실', archivedAt: null }]
    photoTitle.value = ' 역삼동  사무실 '
    render(<MemoryRouter><EstimateListPage /></MemoryRouter>)

    fireEvent.click(screen.getByRole('button', { name: /사진으로 견적/ }))
    fireEvent.click(screen.getByRole('button', { name: '사진 결과 적용' }))

    await waitFor(() => expect(screen.getByRole('textbox', { name: '현장' })).toHaveValue('7'))
    expect(screen.queryByRole('button', { name: /새 현장으로 만들기/ })).not.toBeInTheDocument()
  })

  it('같은 현장이 없으면 읽은 제목으로 수주 전 현장을 만들어 고르게 한다', async () => {
    siteApi.sites = [{ id: 7, siteName: '역삼동 사무실', archivedAt: null }]
    siteApi.create.mockResolvedValue({ id: 9, siteName: '판교 창고' })
    photoTitle.value = '판교 창고'
    render(<MemoryRouter><EstimateListPage /></MemoryRouter>)

    fireEvent.click(screen.getByRole('button', { name: /사진으로 견적/ }))
    fireEvent.click(screen.getByRole('button', { name: '사진 결과 적용' }))
    fireEvent.click(await screen.findByRole('button', { name: /‘판교 창고’ 새 현장으로 만들기/ }))

    await waitFor(() => expect(siteApi.create).toHaveBeenCalledWith({ siteName: '판교 창고', status: 'BIDDING' }))
    await waitFor(() => expect(screen.getByRole('textbox', { name: '현장' })).toHaveValue('9'))
  })

  it('제목을 못 읽은 기본 제목은 현장명으로 제안하지 않는다', async () => {
    photoTitle.value = '사진 견적 초안'
    render(<MemoryRouter><EstimateListPage /></MemoryRouter>)

    fireEvent.click(screen.getByRole('button', { name: /사진으로 견적/ }))
    fireEvent.click(screen.getByRole('button', { name: '사진 결과 적용' }))

    expect(await screen.findByText('목록에 없는 현장은 이름을 입력해 바로 만들 수 있습니다.')).toBeInTheDocument()
  })
})
