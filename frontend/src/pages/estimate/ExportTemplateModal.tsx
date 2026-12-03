import { useState } from 'react'
import { Alert, Button, Modal, Upload } from 'antd'
import { FileSpreadsheet, Upload as UploadIcon } from 'lucide-react'
import { useExportTemplate, useUploadExportTemplate } from '../../api/estimates.api'

interface Props {
  open: boolean
  onClose: () => void
  /** 양식이 없어서 내려받기가 막혀 열린 경우의 안내 */
  notice?: string | null
}

const MAX_BYTES = 5 * 1024 * 1024

export default function ExportTemplateModal({ open, onClose, notice }: Props) {
  const { data: template, isLoading } = useExportTemplate()
  const upload = useUploadExportTemplate()
  const [error, setError] = useState<string | null>(null)
  const [done, setDone] = useState(false)

  const send = async (file: File) => {
    setError(null)
    setDone(false)
    if (!file.name.toLowerCase().endsWith('.xlsx') || file.size > MAX_BYTES) {
      setError('xlsx 파일(5MB 이하)만 올릴 수 있습니다.')
      return
    }
    try {
      await upload.mutateAsync(file)
      setDone(true)
    } catch (cause: unknown) {
      const message = (cause as { response?: { data?: { error?: string } } })?.response?.data?.error
      setError(message ?? '양식을 등록하지 못했습니다. 다시 시도해 주세요.')
    }
  }

  return (
    <Modal
      title="견적서 엑셀 양식"
      open={open}
      onCancel={() => !upload.isPending && onClose()}
      footer={<Button onClick={onClose} disabled={upload.isPending}>닫기</Button>}
      destroyOnHidden
    >
      {notice && <Alert type="info" showIcon message={notice} style={{ marginBottom: 12 }} />}
      <p style={{ color: 'var(--text-secondary)', fontSize: 13, lineHeight: 1.6 }}>
        평소 쓰시는 회사 견적서 엑셀 파일을 한 번 올려 두면, 견적 목록의 <b>엑셀</b> 버튼으로 그 양식 그대로 채운 파일을 내려받습니다.
        수신처·현장명·품목·사이즈·규격(단위)·수량·단가·비고가 채워지고 금액·합계는 엑셀 수식으로 들어갑니다.
        지난 견적 파일을 올려도 품목 칸은 비우고 씁니다.
      </p>
      <div style={{
        display: 'flex', alignItems: 'center', gap: 10, padding: 12, margin: '12px 0',
        border: '1px solid var(--border)', borderRadius: 'var(--radius-sm)',
      }}>
        <FileSpreadsheet size={18} />
        <div style={{ fontSize: 13 }} data-testid="template-status">
          {isLoading ? '확인 중…' : template ? (
            <>
              <div style={{ fontWeight: 600 }}>{template.fileName ?? '이름 없는 양식'}</div>
              <div style={{ color: 'var(--text-muted)' }}>
                품목 {template.itemCapacity}줄 칸{template.uploadedAt ? ` · ${template.uploadedAt.slice(0, 10)} 등록` : ''}
              </div>
            </>
          ) : '등록된 양식이 없습니다.'}
        </div>
      </div>
      {error && <Alert type="error" showIcon message={error} style={{ marginBottom: 12 }} />}
      {done && <Alert type="success" showIcon message="양식을 등록했습니다. 이제 견적을 엑셀로 내려받을 수 있습니다." style={{ marginBottom: 12 }} />}
      <Upload
        accept=".xlsx"
        showUploadList={false}
        beforeUpload={(file) => {
          void send(file)
          return false
        }}
      >
        <Button icon={<UploadIcon size={14} />} loading={upload.isPending}>
          {template ? '다른 양식으로 바꾸기' : '양식 올리기'}
        </Button>
      </Upload>
    </Modal>
  )
}
