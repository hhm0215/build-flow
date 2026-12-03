import { useState } from 'react'
import { Alert, Button, Modal, Upload } from 'antd'
import { FileUp } from 'lucide-react'
import { usePreviewXlsxSync, useUpdateEstimate } from '../../api/estimates.api'
import type { Estimate, ParsedItemResult, XlsxSyncPreview } from '../../types'

interface Props {
  open: boolean
  onClose: () => void
  /** 목록에서 견적 찾기(제목·견적일·메모 유지용) */
  findEstimate: (id: number) => Estimate | undefined
  /** 확정된 견적이면 고친 품목으로 수정본 초안을 연다 */
  onRevision: (source: Estimate, items: ParsedItemResult[]) => void
}

const MAX_BYTES = 5 * 1024 * 1024

function formatKRW(n: number) {
  return `₩${Math.round(n).toLocaleString('ko-KR')}`
}

export default function XlsxSyncModal({ open, onClose, findEstimate, onRevision }: Props) {
  const preview = usePreviewXlsxSync()
  const update = useUpdateEstimate()
  const [result, setResult] = useState<XlsxSyncPreview | null>(null)
  const [error, setError] = useState<string | null>(null)

  const reset = () => {
    setResult(null)
    setError(null)
  }

  const close = () => {
    if (preview.isPending || update.isPending) return
    reset()
    onClose()
  }

  const send = async (file: File) => {
    reset()
    if (!file.name.toLowerCase().endsWith('.xlsx') || file.size > MAX_BYTES) {
      setError('사이트에서 내려받은 견적서 엑셀(xlsx, 5MB 이하)만 올릴 수 있습니다.')
      return
    }
    try {
      setResult(await preview.mutateAsync(file))
    } catch (cause: unknown) {
      const message = (cause as { response?: { data?: { error?: string } } })?.response?.data?.error
      setError(message ?? '엑셀을 읽지 못했습니다. 다시 시도해 주세요.')
    }
  }

  const source = result ? findEstimate(result.estimateId) : undefined
  const items: ParsedItemResult[] = (result?.items ?? []).map(({ itemName, size, unit, quantity, unitPrice, amount, note }) => ({
    itemName, size, unit, quantity, unitPrice, amount, note,
  }))
  const blocked = !result || result.errors.length > 0 || !source

  const apply = async () => {
    if (!result || !source || blocked) return
    if (!result.editable) {
      onRevision(source, items)
      reset()
      onClose()
      return
    }
    try {
      await update.mutateAsync({
        id: source.id,
        title: source.title,
        estimateDate: source.estimateDate,
        memo: source.memo || undefined,
        items: items.map(({ itemName, size, unit, quantity, unitPrice, note }) => ({
          itemName, size: size ?? null, unit, quantity, unitPrice, note: note ?? null,
        })),
      })
      reset()
      onClose()
    } catch (cause: unknown) {
      const message = (cause as { response?: { data?: { error?: string } } })?.response?.data?.error
      setError(message ?? '견적에 반영하지 못했습니다. 다시 시도해 주세요.')
    }
  }

  return (
    <Modal
      title="엑셀 다시 올리기"
      open={open}
      onCancel={close}
      width={760}
      destroyOnHidden
      footer={[
        <Button key="close" onClick={close} disabled={update.isPending}>닫기</Button>,
        <Button key="apply" type="primary" disabled={blocked} loading={update.isPending} onClick={() => void apply()}>
          {result && !result.editable ? '고친 내용으로 수정본 만들기' : '견적에 반영'}
        </Button>,
      ]}
    >
      <p style={{ color: 'var(--text-secondary)', fontSize: 13, lineHeight: 1.6 }}>
        사이트에서 <b>엑셀</b> 버튼으로 내려받아 고친 파일을 올리면, 어느 견적인지 자동으로 찾아 바뀌는 내용을 먼저 보여줍니다.
        반영을 누르기 전에는 저장하지 않습니다.
      </p>
      <Upload
        accept=".xlsx"
        showUploadList={false}
        beforeUpload={(file) => {
          void send(file)
          return false
        }}
      >
        <Button icon={<FileUp size={14} />} loading={preview.isPending}>고친 엑셀 파일 고르기</Button>
      </Upload>

      {error && <Alert type="error" showIcon message={error} style={{ marginTop: 12 }} />}

      {result && (
        <div style={{ marginTop: 16 }} data-testid="sync-preview">
          <div style={{ fontWeight: 600, marginBottom: 8 }}>
            견적 #{result.estimateId} ‘{result.title}’ · 품목 {result.currentItems.length}줄 → {result.items.length}줄 ·
            합계 {formatKRW(result.currentTotal)} → {formatKRW(result.newTotal)}
          </div>
          {!source && (
            <Alert type="warning" showIcon style={{ marginBottom: 8 }}
              message="이 견적이 지금 목록에 없습니다(필터를 풀거나 새로고침 후 다시 올려 주세요)." />
          )}
          {result.versionChanged && (
            <Alert type="warning" showIcon style={{ marginBottom: 8 }}
              message="이 파일을 내려받은 뒤 사이트에서 견적이 바뀌었습니다. 반영하면 사이트에서 바꾼 품목을 이 파일 내용으로 덮어씁니다." />
          )}
          {!result.editable && (
            <Alert type="info" showIcon style={{ marginBottom: 8 }}
              message="확정된 견적은 직접 고칠 수 없어, 고친 품목으로 수정본 초안을 만듭니다(확정하면 기존 확정본을 대체)." />
          )}
          {result.errors.length > 0 && (
            <Alert type="error" showIcon style={{ marginBottom: 8 }} message="엑셀에서 고쳐야 반영할 수 있습니다"
              description={<ul style={{ margin: 0, paddingLeft: 18 }}>{result.errors.map((e) => <li key={e}>{e}</li>)}</ul>} />
          )}
          {result.warnings.length > 0 && (
            <Alert type="warning" showIcon style={{ marginBottom: 8 }} message="확인하세요"
              description={<ul style={{ margin: 0, paddingLeft: 18 }}>{result.warnings.map((w) => <li key={w}>{w}</li>)}</ul>} />
          )}
          <div style={{ maxHeight: 280, overflow: 'auto', border: '1px solid var(--border)', borderRadius: 'var(--radius-sm)' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 12 }}>
              <thead>
                <tr style={{ background: 'var(--bg-elevated)' }}>
                  {['행', '품명', '사이즈', '규격', '수량', '단가', '금액', '비고'].map((h) => (
                    <th key={h} style={{ padding: '8px 10px', textAlign: 'left', color: 'var(--text-muted)' }}>{h}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {result.items.map((it) => (
                  <tr key={it.excelRow} style={{ borderTop: '1px solid var(--border)' }}>
                    <td style={{ padding: '6px 10px', color: 'var(--text-muted)' }}>{it.excelRow}</td>
                    <td style={{ padding: '6px 10px' }}>{it.itemName}</td>
                    <td style={{ padding: '6px 10px' }}>{it.size ?? ''}</td>
                    <td style={{ padding: '6px 10px' }}>{it.unit}</td>
                    <td style={{ padding: '6px 10px' }}>{it.quantity.toLocaleString('ko-KR')}</td>
                    <td style={{ padding: '6px 10px' }}>{formatKRW(it.unitPrice)}</td>
                    <td style={{ padding: '6px 10px' }}>{formatKRW(it.amount)}</td>
                    <td style={{ padding: '6px 10px' }}>{it.note ?? ''}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </Modal>
  )
}
