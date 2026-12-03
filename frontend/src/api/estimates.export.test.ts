import { describe, expect, it } from 'vitest'
import { fileNameFromDisposition } from './estimates.api'

describe('fileNameFromDisposition', () => {
  it('UTF-8 파일 이름을 우선 해석한다', () => {
    expect(fileNameFromDisposition(`attachment; filename="=?UTF-8?Q?x?="; filename*=UTF-8''${encodeURIComponent('견적서_합성 현장.xlsx')}`))
      .toBe('견적서_합성 현장.xlsx')
  })

  it('일반 filename만 있으면 그 값을, 없으면 null', () => {
    expect(fileNameFromDisposition('attachment; filename="a.xlsx"')).toBe('a.xlsx')
    expect(fileNameFromDisposition(undefined)).toBeNull()
  })
})
