import { useState } from 'react'
import { Alert, Button } from 'antd'
import SiteSelect from '../../components/SiteSelect'
import { useAssignTaxSite } from '../../api/taxes.api'

/** 미배정 계산서만 현장을 지정한다. 서버가 중복·다른 현장 배정을 검증한다. */
export default function TaxSiteAssign({ invoiceId }: { invoiceId: number }) {
  const enabled = import.meta.env.VITE_TAX_UNASSIGNED_ENABLED === 'true'
  const [siteId, setSiteId] = useState<number | undefined>()
  const [error, setError] = useState<string | null>(null)
  const assign = useAssignTaxSite()
  const submit = async () => {
    if (siteId == null || assign.isPending) return
    setError(null)
    try {
      await assign.mutateAsync({ id: invoiceId, siteId })
    } catch {
      setError('현장을 배정하지 못했습니다. 현장 상태를 확인하고 다시 시도해 주세요.')
    }
  }
  if (!enabled) return <span>현장 미배정 · 서버 적용 대기</span>
  return (
    <div style={{ minWidth: 170 }}>
      <span>현장 미배정</span>
      <SiteSelect aria-label={`${invoiceId}번 계산서 현장 선택`} value={siteId} onChange={setSiteId} />
      <Button size="small" disabled={siteId == null || assign.isPending} loading={assign.isPending} onClick={submit}>
        현장 배정
      </Button>
      {error && <Alert type="error" message={error} showIcon />}
    </div>
  )
}
