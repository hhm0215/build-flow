import { describe, expect, it, vi, beforeEach } from 'vitest'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import ExportTemplateModal from './ExportTemplateModal'

const mutateAsync = vi.hoisted(() => vi.fn())
const templateState = vi.hoisted(() => ({ data: null as unknown, isLoading: false }))

vi.mock('../../api/estimates.api', () => ({
  useExportTemplate: () => templateState,
  useUploadExportTemplate: () => ({ mutateAsync, isPending: false }),
}))

beforeEach(() => {
  mutateAsync.mockReset()
  templateState.data = null
})

function pick(file: File) {
  const input = document.querySelector('input[type="file"]') as HTMLInputElement
  fireEvent.change(input, { target: { files: [file] } })
}

describe('ExportTemplateModal', () => {
  it('등록된 양식이 없으면 안내하고, xlsx를 올리면 등록한다', async () => {
    mutateAsync.mockResolvedValue({})
    render(<ExportTemplateModal open onClose={() => {}} notice="등록된 견적서 양식이 없습니다." />)

    expect(screen.getByTestId('template-status').textContent).toContain('등록된 양식이 없습니다')
    pick(new File(['x'], '회사양식.xlsx'))

    await waitFor(() => expect(mutateAsync).toHaveBeenCalledTimes(1))
    expect(await screen.findByText(/양식을 등록했습니다/)).toBeTruthy()
  })

  it('xlsx가 아니면 보내지 않고 안내한다', async () => {
    render(<ExportTemplateModal open onClose={() => {}} />)

    pick(new File(['x'], '양식.xls'))

    expect(await screen.findByText(/xlsx 파일\(5MB 이하\)/)).toBeTruthy()
    expect(mutateAsync).not.toHaveBeenCalled()
  })

  it('서버가 양식을 거절하면 서버 문구를 보여준다', async () => {
    mutateAsync.mockRejectedValue({ response: { data: { error: '견적서 양식을 찾지 못했습니다.' } } })
    render(<ExportTemplateModal open onClose={() => {}} />)

    pick(new File(['x'], '아무표.xlsx'))

    expect(await screen.findByText('견적서 양식을 찾지 못했습니다.')).toBeTruthy()
  })

  it('등록된 양식 이름과 품목 칸 수를 보여준다', () => {
    templateState.data = { fileName: '광명 양식.xlsx', sha256: 'a', fileSize: 1, itemCapacity: 29, uploadedAt: '2026-12-03T10:00:00' }
    render(<ExportTemplateModal open onClose={() => {}} />)

    expect(screen.getByTestId('template-status').textContent).toContain('광명 양식.xlsx')
    expect(screen.getByTestId('template-status').textContent).toContain('품목 29줄 칸 · 2026-12-03 등록')
  })
})
