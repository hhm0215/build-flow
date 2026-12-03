import { describe, expect, it } from 'vitest'
import { findActiveSiteByName, hasSiteNamed, normalizeSiteName } from './siteMatch'
import type { Site } from '../types'

const site = (id: number, siteName: string, archivedAt: string | null = null) =>
  ({ id, siteName, archivedAt }) as Site

describe('siteMatch', () => {
  it('공백·대소문자 차이는 같은 이름으로 본다', () => {
    expect(normalizeSiteName('  역삼동   A동 ')).toBe('역삼동 a동')
  })

  it('보관되지 않은 같은 이름 현장이 하나면 그 현장을 고른다', () => {
    const sites = [site(1, '역삼동 사무실'), site(2, '판교 창고')]
    expect(findActiveSiteByName(sites, ' 역삼동  사무실')?.id).toBe(1)
  })

  it('같은 이름이 여러 곳이거나 보관된 현장뿐이면 고르지 않는다', () => {
    expect(findActiveSiteByName([site(1, 'A'), site(2, 'a')], 'A')).toBeNull()
    expect(findActiveSiteByName([site(1, 'A', '2026-01-01')], 'A')).toBeNull()
    expect(findActiveSiteByName([site(1, 'A')], '  ')).toBeNull()
  })

  it('보관된 현장도 같은 이름이면 새로 만들기를 권하지 않는다', () => {
    expect(hasSiteNamed([site(1, 'A', '2026-01-01')], ' a ')).toBe(true)
    expect(hasSiteNamed([site(1, 'A')], 'B')).toBe(false)
  })
})
