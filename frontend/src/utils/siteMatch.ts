import type { Site } from '../types'

/** 현장명 비교용: 앞뒤 공백 제거, 연속 공백 하나로, 대소문자 무시. */
export function normalizeSiteName(name: string): string {
  return name.trim().replace(/\s+/g, ' ').toLowerCase()
}

/** 보관되지 않은 현장 중 이름이 정확히 같은 현장이 하나뿐일 때만 돌려준다(여러 곳이면 고르지 않는다). */
export function findActiveSiteByName(sites: readonly Site[] | undefined, name: string | null | undefined): Site | null {
  if (!sites || !name) return null
  const key = normalizeSiteName(name)
  if (!key) return null
  const matches = sites.filter((s) => !s.archivedAt && normalizeSiteName(s.siteName) === key)
  return matches.length === 1 ? matches[0] : null
}

/** 같은 이름의 현장이 하나라도 있으면(보관 포함) 새로 만들기를 권하지 않는다. */
export function hasSiteNamed(sites: readonly Site[] | undefined, name: string): boolean {
  const key = normalizeSiteName(name)
  return (sites ?? []).some((s) => normalizeSiteName(s.siteName) === key)
}
