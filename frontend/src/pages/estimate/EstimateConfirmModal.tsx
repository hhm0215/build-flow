import { useRef, useState } from 'react'
import { Alert, Checkbox, Modal, message } from 'antd'
import { useConfirmEstimate } from '../../api/estimates.api'
import { useSites, useUpdateSiteStatus } from '../../api/sites.api'
import type { Estimate } from '../../types'

interface Props {
  estimate: Estimate
  /** 확정하면 대체될 같은 수정 체인의 현재 확정본 */
  supersedes?: Estimate | null
  onClose: () => void
}

export default function EstimateConfirmModal({ estimate, supersedes, onClose }: Props) {
  const confirmEstimate = useConfirmEstimate()
  const { data: sites } = useSites()
  const updateSiteStatus = useUpdateSiteStatus()
  const site = sites?.find((s) => s.id === estimate.siteId)
  const bidding = site?.status === 'BIDDING' && !site.archivedAt
  // 수주 전 현장의 견적을 확정하면 보통 수주한 것이므로 현장도 시공 중으로 함께 바꾼다(끌 수 있음).
  const [promoteSite, setPromoteSite] = useState(true)
  const busy = confirmEstimate.isPending || updateSiteStatus.isPending
  const [error, setError] = useState<string | null>(null)
  const inFlight = useRef(false)

  const close = () => {
    if (!inFlight.current && !busy) onClose()
  }

  const submit = async () => {
    if (inFlight.current || confirmEstimate.isPending) return
    inFlight.current = true
    setError(null)
    try {
      await confirmEstimate.mutateAsync(estimate.id)
      if (bidding && promoteSite && site) {
        try {
          await updateSiteStatus.mutateAsync({ id: site.id, status: 'IN_PROGRESS' })
          message.success(`현장 ‘${site.siteName}’을 시공 중으로 바꿨습니다.`)
        } catch {
          message.warning('견적은 확정했지만 현장 단계를 바꾸지 못했습니다. 현장 화면에서 시공 중으로 바꿔 주세요.')
        }
      }
      onClose()
    } catch (cause: unknown) {
      const responseError = (cause as { response?: { data?: { error?: string } } })?.response?.data?.error
      setError(responseError ?? '견적서를 확정하지 못했습니다. 다시 시도해 주세요.')
    } finally {
      inFlight.current = false
    }
  }

  return (
    <Modal
      title="견적서 확정"
      open
      onOk={submit}
      onCancel={close}
      okText="확정"
      cancelText="취소"
      confirmLoading={busy}
      closable={!busy}
      okButtonProps={{ disabled: busy }}
      cancelButtonProps={{ disabled: busy }}
      maskClosable={!busy}
      keyboard={!busy}
    >
      <p>‘{estimate.title}’ 견적서를 확정할까요? 확정 후에는 수정할 수 없습니다.</p>
      {supersedes && (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 12 }}
          message={`기존 확정본 ‘${supersedes.title}’(₩${supersedes.totalAmount.toLocaleString('ko-KR')})은 대체됨으로 바뀌고 손익 합계에서 빠집니다. 기존 견적과 이력은 그대로 남습니다.`}
        />
      )}
      {bidding && site && (
        <Checkbox
          checked={promoteSite}
          onChange={(event) => setPromoteSite(event.target.checked)}
          disabled={busy}
          style={{ marginBottom: 12 }}
        >
          현장 ‘{site.siteName}’을 수주 전에서 시공 중으로 바꾸기 (수주 전 현장의 견적은 손익 합계에 들어가지 않습니다)
        </Checkbox>
      )}
      {error && <Alert type="error" message={error} showIcon />}
    </Modal>
  )
}
