import { useState } from 'react'
import { Modal, Upload, message, Button, Tag, Tooltip } from 'antd'
import type { RcFile } from 'antd/es/upload'
import { isAxiosError } from 'axios'
import { Camera, RotateCcw } from 'lucide-react'
import { motion, AnimatePresence } from 'motion/react'
import { useCreatePhotoDraft } from '../../api/estimates.api'
import type { ParsedItemResult, PhotoDraftItem, PhotoDraftResult } from '../../types'
import { DEFAULT_PHOTO_DRAFT_TITLE } from '../../utils/estimate'

interface PhotoDraftModalProps {
  open: boolean
  onClose: () => void
  /** 견적 작성 화면에 채울 품목과 제목 */
  onConfirm: (items: ParsedItemResult[], title: string) => void
}

export const PHOTO_ACCEPT = 'image/jpeg,image/png,image/webp'
const MAX_BYTES = 10 * 1024 * 1024
const ALLOWED = /\.(jpe?g|png|webp)$/i

function formatKRW(n: number) {
  return `₩${n.toLocaleString('ko-KR')}`
}

/** 단가 근거 표시. 사람이 확인해야 할 것(비슷한 품목·근거 없음)은 눈에 띄게. */
export function priceSourceLabel(item: PhotoDraftItem): { text: string; color: string } {
  if (item.priceSource === 'PHOTO') return { text: '사진 단가', color: 'blue' }
  if (item.priceSource === 'NONE') return { text: '단가 입력 필요', color: 'red' }
  const date = item.referenceDate ? item.referenceDate.slice(2).replace(/-/g, '.') : ''
  return item.matchType === 'SIMILAR'
    ? { text: `비슷한 품목 ${date}`.trim(), color: 'orange' }
    : { text: `과거 견적 ${date}`.trim(), color: 'green' }
}

function historyTooltip(item: PhotoDraftItem): string | null {
  if (item.historyCount == null || item.historyMinUnitPrice == null || item.historyMaxUnitPrice == null) return null
  const range = item.historyMinUnitPrice === item.historyMaxUnitPrice
    ? formatKRW(item.historyMinUnitPrice)
    : `${formatKRW(item.historyMinUnitPrice)} ~ ${formatKRW(item.historyMaxUnitPrice)}`
  return `과거 "${item.referenceItemName ?? ''}" ${item.historyCount}회 · 단가 ${range}`
}

export default function PhotoDraftModal({ open, onClose, onConfirm }: PhotoDraftModalProps) {
  const [result, setResult] = useState<PhotoDraftResult | null>(null)
  const draftMutation = useCreatePhotoDraft()

  const handleBeforeUpload = (file: RcFile) => {
    if (!ALLOWED.test(file.name) && !PHOTO_ACCEPT.split(',').includes(file.type)) {
      message.error('JPG·PNG·WebP 사진만 올릴 수 있습니다.')
      return Upload.LIST_IGNORE
    }
    if (file.size > MAX_BYTES) {
      message.error('사진 크기는 10MB 이하여야 합니다.')
      return Upload.LIST_IGNORE
    }

    draftMutation.mutate(file, {
      onSuccess: (data) => {
        setResult(data)
        message.success(`${data.itemCount}개 품목을 읽었습니다.`)
      },
      onError: (error) => {
        const backendMsg = isAxiosError(error) ? error.response?.data?.error : undefined
        message.error(typeof backendMsg === 'string' ? backendMsg : '사진을 읽지 못했습니다. 다시 시도해 주세요.')
      },
    })
    return false
  }

  const reset = () => {
    setResult(null)
    draftMutation.reset()
  }

  const handleClose = () => {
    reset()
    onClose()
  }

  const handleConfirm = () => {
    if (!result) return
    const items: ParsedItemResult[] = result.items.map(({ itemName, size, unit, quantity, unitPrice, amount }) => ({
      itemName, size, unit, quantity, unitPrice, amount,
    }))
    onConfirm(items, result.title ?? DEFAULT_PHOTO_DRAFT_TITLE)
    reset()
  }

  const totalAmount = result?.items.reduce((sum, it) => sum + it.amount, 0) ?? 0

  return (
    <Modal
      title={
        <span style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <Camera size={16} color="#22c55e" />
          사진으로 견적 초안 만들기
        </span>
      }
      open={open}
      onCancel={handleClose}
      footer={
        result ? (
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
            <Button onClick={reset} icon={<RotateCcw size={14} />}>
              다른 사진
            </Button>
            <div style={{ display: 'flex', gap: 8 }}>
              <Button onClick={handleClose}>취소</Button>
              <Button type="primary" onClick={handleConfirm}>
                견적서로 만들기
              </Button>
            </div>
          </div>
        ) : (
          <Button onClick={handleClose}>닫기</Button>
        )
      }
      width={860}
      destroyOnClose
    >
      <AnimatePresence mode="wait">
        {!result ? (
          <motion.div key="dropzone" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
            style={{ padding: '16px 0' }}>
            <Upload.Dragger
              name="file"
              accept={PHOTO_ACCEPT}
              beforeUpload={handleBeforeUpload}
              showUploadList={false}
              disabled={draftMutation.isPending}
              multiple={false}
              style={{ padding: '32px 16px' }}
            >
              <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 12 }}>
                <Camera size={40} color="#22c55e" strokeWidth={1.5} />
                <div style={{ fontSize: 15, fontWeight: 600, color: 'var(--text-primary)' }}>
                  {draftMutation.isPending ? 'AI가 사진을 읽고 과거 견적 단가를 찾는 중입니다…' : '견적서·공내역서 사진을 올리거나 찍으세요'}
                </div>
                <div style={{ fontSize: 12, color: 'var(--text-muted)', textAlign: 'center', lineHeight: 1.6 }}>
                  지원 형식: JPG·PNG·WebP · 최대 10MB
                  <br />
                  표가 화면에 꽉 차고 글자가 흔들리지 않게 찍으면 정확도가 올라갑니다.
                  <br />
                  사진에 단가가 없으면 지금까지 작성한 견적의 최근 단가로 채웁니다.
                </div>
              </div>
            </Upload.Dragger>
            {draftMutation.isPending && (
              <div style={{ marginTop: 16, textAlign: 'center', fontSize: 12, color: 'var(--text-muted)' }}>
                사진 한 장에 30초~2분 정도 걸릴 수 있습니다.
              </div>
            )}
          </motion.div>
        ) : (
          <motion.div key="result" initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0 }}
            style={{ padding: '8px 0' }}>
            <div
              style={{
                display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, flexWrap: 'wrap',
                padding: '10px 14px', marginBottom: 12,
                background: 'rgba(34,197,94,0.08)', border: '1px solid rgba(34,197,94,0.25)', borderRadius: 8,
              }}
            >
              <div style={{ fontSize: 13, color: 'var(--text-primary)' }}>
                <span style={{ color: '#22c55e', fontWeight: 600 }}>✓ {result.itemCount}개 품목</span>
                <span style={{ color: 'var(--text-muted)', marginLeft: 8 }}>
                  과거 견적에서 단가 {result.historyMatched}개 찾음
                  {result.needsPrice > 0 && (
                    <span style={{ color: '#ef4444', marginLeft: 8 }}>· 단가 입력 필요 {result.needsPrice}개</span>
                  )}
                </span>
              </div>
              <div style={{ fontSize: 13, fontWeight: 700, color: 'var(--text-primary)' }}>
                합계 {formatKRW(totalAmount)}
              </div>
            </div>

            <div style={{ maxHeight: 380, overflowY: 'auto', background: 'var(--bg-card)',
              border: '1px solid var(--border)', borderRadius: 8 }}>
              <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 12 }}>
                <thead>
                  <tr style={{ borderBottom: '1px solid var(--border)', position: 'sticky', top: 0, background: 'var(--bg-card)' }}>
                    {['품목', '단위', '수량', '단가', '금액', '단가 근거'].map((h) => (
                      <th key={h} style={{
                        padding: '10px 12px',
                        textAlign: h === '품목' || h === '단위' || h === '단가 근거' ? 'left' : 'right',
                        fontSize: 11, fontWeight: 600, color: 'var(--text-muted)',
                      }}>
                        {h}
                      </th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {result.items.map((it, i) => {
                    const label = priceSourceLabel(it)
                    const tip = historyTooltip(it)
                    return (
                      <tr key={i} style={{ borderBottom: i < result.items.length - 1 ? '1px solid var(--border)' : 'none' }}>
                        <td style={{ padding: '10px 12px', color: 'var(--text-primary)' }}>
                          {it.itemName}
                          {it.size && <span style={{ color: 'var(--text-muted)', marginLeft: 6 }}>{it.size}</span>}
                        </td>
                        <td style={{ padding: '10px 12px', color: 'var(--text-secondary)' }}>{it.unit}</td>
                        <td style={{ padding: '10px 12px', textAlign: 'right', color: 'var(--text-secondary)' }}>
                          {it.quantity.toLocaleString('ko-KR')}
                        </td>
                        <td style={{ padding: '10px 12px', textAlign: 'right', color: 'var(--text-secondary)' }}>
                          {formatKRW(it.unitPrice)}
                        </td>
                        <td style={{ padding: '10px 12px', textAlign: 'right', color: 'var(--text-primary)', fontWeight: 600 }}>
                          {formatKRW(it.amount)}
                        </td>
                        <td style={{ padding: '10px 12px' }}>
                          {tip ? (
                            <Tooltip title={tip}><Tag color={label.color}>{label.text}</Tag></Tooltip>
                          ) : (
                            <Tag color={label.color}>{label.text}</Tag>
                          )}
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>

            <div style={{ marginTop: 12, fontSize: 11, color: 'var(--text-muted)', lineHeight: 1.6 }}>
              ※ AI가 읽은 값과 과거 단가는 참고용입니다. 다음 화면에서 확인·수정한 뒤 저장해야 견적서가 됩니다.
              {result.provider === 'ollama' ? ' (이 PC의 로컬 AI로 읽음)' : ' (Claude로 읽음)'}
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </Modal>
  )
}
