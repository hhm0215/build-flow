/** 업무 날짜가 있는 자료를 최신순으로, 날짜 미입력은 맨 뒤에 둔다. */
export function compareDocumentDatesDesc(a?: string | null, b?: string | null): number {
  return (b?.slice(0, 10) ?? '').localeCompare(a?.slice(0, 10) ?? '')
}
