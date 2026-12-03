import { useState } from 'react'
import { Select, type SelectProps } from 'antd'
import { useSites } from '../api/sites.api'
import { hasSiteNamed } from '../utils/siteMatch'

/**
 * AntD Select<number>의 props를 그대로 받고 (Form.Item 주입 id/onBlur/aria-* 포함),
 * options/showSearch/optionFilterProp/filterOption은 본 컴포넌트가 관리.
 *
 * Form.Item과 함께 쓸 때 라벨 클릭 포커스/검증 status/접근성 props가 전부 forward됨.
 * 신규 등록 폼 전용이므로 보관된 현장은 선택지에서 뺀다(서버도 400으로 거부).
 *
 * onCreate: 주면 검색한 이름의 현장이 없을 때 "새 현장 만들기" 선택지를 보이고,
 * 고르면 onCreate(이름)으로 만든 현장 id를 선택한다. 실패하면 선택을 바꾸지 않는다(오류 안내는 호출자).
 */
type SiteSelectProps = Omit<
  SelectProps<number>,
  'options' | 'showSearch' | 'optionFilterProp' | 'filterOption' | 'loading' | 'mode'
> & { onCreate?: (siteName: string) => Promise<number | null> }

const CREATE_VALUE = -1

export default function SiteSelect({
  placeholder = '현장 선택',
  allowClear = true,
  style,
  onCreate,
  onChange,
  ...rest
}: SiteSelectProps) {
  const { data, isLoading } = useSites()
  const [creating, setCreating] = useState(false)
  const [search, setSearch] = useState('')
  const allowCreate = onCreate != null
  const newName = search.trim().replace(/\s+/g, ' ')

  const options: { value: number; label: string; searchKey: string }[] = (data ?? [])
    .filter((s) => !s.archivedAt)
    .map((s) => ({
      value: s.id,
      label: `${s.siteName} (#${s.id})`,
      searchKey: `${s.siteName} ${s.id} ${s.client?.companyName ?? ''}`.toLowerCase(),
    }))
  if (allowCreate && newName && !hasSiteNamed(data, newName)) {
    options.push({
      value: CREATE_VALUE,
      label: `+ 새 현장 ‘${newName}’ 만들기 (수주 전)`,
      // 검색어와 늘 맞도록 검색어 자체를 키로 둔다.
      searchKey: search.toLowerCase(),
    })
  }

  const handleChange: SelectProps<number>['onChange'] = async (value, option) => {
    if (value !== CREATE_VALUE) {
      setSearch('')
      onChange?.(value, option)
      return
    }
    if (!onCreate || creating) return
    setCreating(true)
    try {
      const id = await onCreate(newName)
      if (id != null) {
        setSearch('')
        onChange?.(id, option)
      }
    } finally {
      setCreating(false)
    }
  }

  return (
    <Select<number>
      {...rest}
      placeholder={placeholder}
      allowClear={allowClear}
      showSearch
      loading={isLoading || creating}
      disabled={rest.disabled || creating}
      searchValue={allowCreate ? search : undefined}
      onSearch={allowCreate ? setSearch : rest.onSearch}
      optionFilterProp="label"
      filterOption={(input, option) =>
        (option?.searchKey ?? '').includes(input.toLowerCase())
      }
      options={options}
      onChange={handleChange}
      style={{ width: '100%', ...style }}
    />
  )
}
