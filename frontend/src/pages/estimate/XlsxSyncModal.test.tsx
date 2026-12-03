import { describe, expect, it, vi, beforeEach } from 'vitest'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import XlsxSyncModal from './XlsxSyncModal'
import type { Estimate, XlsxSyncPreview } from '../../types'

const preview = vi.hoisted(() => vi.fn())
const update = vi.hoisted(() => vi.fn())

vi.mock('../../api/estimates.api', () => ({
  usePreviewXlsxSync: () => ({ mutateAsync: preview, isPending: false }),
  useUpdateEstimate: () => ({ mutateAsync: update, isPending: false }),
}))

const source: Estimate = {
  id: 5, siteId: 1, title: '1차 견적', status: 'DRAFT', estimateDate: '2026-12-03', totalAmount: 300000, memo: '메모',
  items: [{ id: 1, itemName: '강화유리', size: '1200*2400', unit: 'EA', quantity: 2, unitPrice: 150000, amount: 300000, note: null }],
} as Estimate

function result(overrides: Partial<XlsxSyncPreview> = {}): XlsxSyncPreview {
  return {
    estimateId: 5, title: '1차 견적', status: 'DRAFT', editable: true, versionChanged: false,
    items: [{ excelRow: 13, itemName: '강화유리', size: '1200*2400', unit: 'EA', quantity: 2, unitPrice: 160000, amount: 320000, note: '실측' }],
    currentItems: source.items, currentTotal: 300000, newTotal: 320000, errors: [], warnings: [],
    ...overrides,
  }
}

function pick(name = '견적서_1차.xlsx') {
  const input = document.querySelector('input[type="file"]') as HTMLInputElement
  fireEvent.change(input, { target: { files: [new File(['x'], name)] } })
}

beforeEach(() => {
  preview.mockReset()
  update.mockReset()
})

describe('XlsxSyncModal', () => {
  it('미리보기 후 반영하면 제목·견적일·메모는 그대로 두고 품목만 바꿔 저장한다', async () => {
    preview.mockResolvedValue(result())
    update.mockResolvedValue({})
    const onClose = vi.fn()
    render(<XlsxSyncModal open onClose={onClose} findEstimate={() => source} onRevision={vi.fn()} />)

    pick()
    expect(await screen.findByTestId('sync-preview')).toHaveTextContent('품목 1줄 → 1줄')
    fireEvent.click(screen.getByRole('button', { name: '견적에 반영' }))

    await waitFor(() => expect(update).toHaveBeenCalledWith({
      id: 5, title: '1차 견적', estimateDate: '2026-12-03', memo: '메모',
      items: [{ itemName: '강화유리', size: '1200*2400', unit: 'EA', quantity: 2, unitPrice: 160000, note: '실측' }],
    }))
    expect(onClose).toHaveBeenCalled()
  })

  it('오류가 있으면 행별 이유를 보여주고 반영을 막는다', async () => {
    preview.mockResolvedValue(result({ errors: ['14행: 단가를 숫자로 읽을 수 없습니다.'] }))
    render(<XlsxSyncModal open onClose={vi.fn()} findEstimate={() => source} onRevision={vi.fn()} />)

    pick()

    expect(await screen.findByText('14행: 단가를 숫자로 읽을 수 없습니다.')).toBeTruthy()
    expect(screen.getByRole('button', { name: '견적에 반영' })).toBeDisabled()
  })

  it('확정된 견적이면 고친 품목으로 수정본 초안을 연다', async () => {
    preview.mockResolvedValue(result({ editable: false, status: 'CONFIRMED', versionChanged: true }))
    const onRevision = vi.fn()
    render(<XlsxSyncModal open onClose={vi.fn()} findEstimate={() => ({ ...source, status: 'CONFIRMED' })} onRevision={onRevision} />)

    pick()
    expect(await screen.findByText(/사이트에서 견적이 바뀌었습니다/)).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: '고친 내용으로 수정본 만들기' }))

    expect(onRevision).toHaveBeenCalledWith(expect.objectContaining({ id: 5 }), [
      expect.objectContaining({ itemName: '강화유리', unitPrice: 160000, note: '실측' }),
    ])
    expect(update).not.toHaveBeenCalled()
  })

  it('xlsx가 아니면 보내지 않는다', async () => {
    render(<XlsxSyncModal open onClose={vi.fn()} findEstimate={() => source} onRevision={vi.fn()} />)

    pick('견적.xls')

    expect(await screen.findByText(/xlsx, 5MB 이하/)).toBeTruthy()
    expect(preview).not.toHaveBeenCalled()
  })
})
