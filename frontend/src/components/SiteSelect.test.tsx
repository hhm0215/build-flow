import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import SiteSelect from './SiteSelect'

const api = vi.hoisted(() => ({
  sites: [{ id: 1, siteName: '역삼동 사무실', client: null, archivedAt: null }],
  create: vi.fn(),
}))

vi.mock('../api/sites.api', () => ({
  useSites: () => ({ data: api.sites, isLoading: false }),
}))

beforeEach(() => {
  api.create.mockReset()
  vi.stubGlobal('matchMedia', (query: string) => ({
    matches: false, media: query, addListener: vi.fn(), removeListener: vi.fn(),
    addEventListener: vi.fn(), removeEventListener: vi.fn(),
  }))
})

const typeSearch = (text: string) => {
  const input = screen.getByRole('combobox')
  fireEvent.mouseDown(input)
  fireEvent.change(input, { target: { value: text } })
}

describe('SiteSelect 새 현장 만들기', () => {
  it('없는 이름을 입력하고 고르면 수주 전 현장을 만들어 선택한다', async () => {
    api.create.mockResolvedValue(9)
    const onChange = vi.fn()
    render(<SiteSelect onCreate={api.create} onChange={onChange} />)

    typeSearch(' 판교  창고 ')
    fireEvent.click(await screen.findByText('+ 새 현장 ‘판교 창고’ 만들기 (수주 전)'))

    await waitFor(() => expect(api.create).toHaveBeenCalledWith('판교 창고'))
    await waitFor(() => expect(onChange).toHaveBeenCalledWith(9, expect.anything()))
  })

  it('같은 이름 현장이 있으면 새로 만들기를 보이지 않는다', async () => {
    render(<SiteSelect onCreate={api.create} onChange={vi.fn()} />)

    typeSearch('역삼동 사무실')

    expect(await screen.findByTitle('역삼동 사무실 (#1)')).toBeInTheDocument()
    expect(screen.queryByText(/새 현장/)).not.toBeInTheDocument()
  })

  it('onCreate가 없으면 새로 만들기를 보이지 않는다', async () => {
    render(<SiteSelect onChange={vi.fn()} />)

    typeSearch('판교 창고')

    await waitFor(() => expect(screen.queryByText(/새 현장/)).not.toBeInTheDocument())
  })

  it('만들기에 실패하면 선택을 바꾸지 않는다', async () => {
    api.create.mockResolvedValue(null)
    const onChange = vi.fn()
    render(<SiteSelect onCreate={api.create} onChange={onChange} />)

    typeSearch('판교 창고')
    fireEvent.click(await screen.findByText('+ 새 현장 ‘판교 창고’ 만들기 (수주 전)'))

    await waitFor(() => expect(api.create).toHaveBeenCalled())
    expect(onChange).not.toHaveBeenCalled()
  })
})
