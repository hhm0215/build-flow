import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { message } from 'antd'
import { describe, expect, it, vi } from 'vitest'
import PhotoDraftModal, { priceSourceLabel } from './PhotoDraftModal'
import type { PhotoDraftItem, PhotoDraftResult } from '../../types'

const mutate = vi.hoisted(() => vi.fn())

vi.mock('../../api/estimates.api', () => ({
  useCreatePhotoDraft: () => ({ mutate, reset: vi.fn(), isPending: false }),
}))

const base: PhotoDraftItem = {
  itemName: '강화유리 12T', unit: '㎡', quantity: 12.5, unitPrice: 160000, amount: 2000000,
  priceSource: 'HISTORY', matchType: 'EXACT', referenceItemName: '강화유리 12T', referenceEstimateId: 1,
  referenceDate: '2026-05-20', historyMinUnitPrice: 150000, historyMaxUnitPrice: 160000, historyCount: 4,
}

const result: PhotoDraftResult = {
  draftId: 1, fileName: 'a.jpg', title: '성수동 카페', provider: 'ollama', model: 'qwen2.5vl:3b',
  itemCount: 2, historyMatched: 1, needsPrice: 1, dictionarySize: 100,
  items: [
    base,
    { ...base, itemName: '방수 시트', unit: '식', quantity: 1, unitPrice: 0, amount: 0, priceSource: 'NONE',
      matchType: null, referenceItemName: null, referenceEstimateId: null, referenceDate: null,
      historyMinUnitPrice: null, historyMaxUnitPrice: null, historyCount: null },
  ],
}

describe('PhotoDraftModal', () => {
  it('사진 형식만 받도록 안내한다', () => {
    render(<PhotoDraftModal open onClose={vi.fn()} onConfirm={vi.fn()} />)

    expect(screen.getByText(/지원 형식: JPG·PNG·WebP · 최대 10MB/)).toBeInTheDocument()
    expect(document.querySelector('input[type="file"]')).toHaveAttribute('accept', 'image/jpeg,image/png,image/webp')
  })

  it('사진이 아닌 파일은 API로 보내지 않는다', async () => {
    mutate.mockClear()
    const error = vi.spyOn(message, 'error').mockImplementation(() => ({}) as ReturnType<typeof message.error>)
    render(<PhotoDraftModal open onClose={vi.fn()} onConfirm={vi.fn()} />)

    const input = document.querySelector('input[type="file"]') as HTMLInputElement
    fireEvent.change(input, { target: { files: [new File(['x'], '견적.xlsx', { type: 'application/vnd.ms-excel' })] } })

    await waitFor(() => expect(error).toHaveBeenCalledWith('JPG·PNG·WebP 사진만 올릴 수 있습니다.'))
    expect(mutate).not.toHaveBeenCalled()
    error.mockRestore()
  })

  it('결과를 보여 주고 견적서로 만들기는 품목 기본 값과 읽은 제목을 넘긴다', async () => {
    mutate.mockReset()
    mutate.mockImplementation((_file: File, opts: { onSuccess: (d: PhotoDraftResult) => void }) => opts.onSuccess(result))
    const onConfirm = vi.fn()
    render(<PhotoDraftModal open onClose={vi.fn()} onConfirm={onConfirm} />)

    const input = document.querySelector('input[type="file"]') as HTMLInputElement
    fireEvent.change(input, { target: { files: [new File(['x'], '현장.jpg', { type: 'image/jpeg' })] } })

    expect(await screen.findByText('✓ 2개 품목')).toBeInTheDocument()
    expect(screen.getByText('과거 견적 26.05.20')).toBeInTheDocument()
    expect(screen.getByText('단가 입력 필요')).toBeInTheDocument()

    fireEvent.click(screen.getByRole('button', { name: '견적서로 만들기' }))
    expect(onConfirm).toHaveBeenCalledWith([
      { itemName: '강화유리 12T', unit: '㎡', quantity: 12.5, unitPrice: 160000, amount: 2000000 },
      { itemName: '방수 시트', unit: '식', quantity: 1, unitPrice: 0, amount: 0 },
    ], '성수동 카페')
  })
})

describe('priceSourceLabel', () => {
  it('비슷한 품목은 사람이 확인하도록 다른 색으로 표시한다', () => {
    expect(priceSourceLabel({ ...base, matchType: 'SIMILAR' })).toEqual({ text: '비슷한 품목 26.05.20', color: 'orange' })
    expect(priceSourceLabel({ ...base, priceSource: 'PHOTO' })).toEqual({ text: '사진 단가', color: 'blue' })
  })
})
