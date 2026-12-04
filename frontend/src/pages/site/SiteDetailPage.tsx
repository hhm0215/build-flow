import { useMemo, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { Button, Popconfirm, Select, Tabs, message } from 'antd'
import { motion } from 'motion/react'
import {
  Archive,
  ArchiveRestore,
  ArrowLeft,
  Building2,
  CalendarDays,
  FileText,
  HardHat,
  MapPin,
  Pencil,
  Plus,
  ShieldCheck,
  ShoppingBag,
  TrendingUp,
  Wallet,
} from 'lucide-react'
import type { LucideIcon } from 'lucide-react'
import ErrorState from '../../components/ErrorState'
import NotFoundState from '../../components/NotFoundState'
import { isNotFoundError } from '../../utils/httpError'
import {
  useArchiveSite,
  useRestoreSite,
  useSite,
  useUpdateSiteStatus,
} from '../../api/sites.api'
import { useEstimates } from '../../api/estimates.api'
import { usePurchases } from '../../api/purchases.api'
import { useTaxes } from '../../api/taxes.api'
import { useWarranties } from '../../api/warranties.api'
import type { Site, SiteStatus } from '../../types'
import { SITE_STATUSES, canTransitionSiteStatus } from '../../utils/siteStatus'
import { compareEstimatesByDateDesc, formatDocumentDate } from '../../utils/estimate'
import { PAYMENT_STATUS_META, paymentStatusOf, remainingOf } from '../../utils/taxPayment'
import { NO_SALES_LABEL, calculateSiteProfit, hasPurchaseInput, siteMarginRateCaption } from '../../utils/marginEvaluation'
import SiteEditModal from './SiteEditModal'
import ClientEditModal from './ClientEditModal'
import PurchaseEvidenceSummaryCard from './PurchaseEvidenceSummaryCard'
import PurchaseCreateModal from '../purchase/PurchaseCreateModal'
import TaxCreateModal from '../tax/TaxCreateModal'
import WarrantyUploadModal from '../warranty/WarrantyUploadModal'
import type { EstimateCreateLocationState } from '../estimate/EstimateListPage'

const STATUS_LABEL: Record<SiteStatus, string> = {
  BIDDING: '수주 전',
  IN_PROGRESS: '시공 중',
  SETTLING: '정산 중',
  WARRANTY: '하자보증',
  COMPLETED: '완료',
}
const STATUS_COLOR: Record<SiteStatus, string> = {
  BIDDING: '#06b6d4',
  IN_PROGRESS: '#3b82f6',
  SETTLING: '#f59e0b',
  WARRANTY: '#8b5cf6',
  COMPLETED: '#52525b',
}
/** 서버 전환 규칙과 같게, 현재 상태에서 갈 수 없는 상태는 비활성화한다 (수주 전 ↔ 수주 이후 단방향) */
function statusOptions(current: SiteStatus) {
  return SITE_STATUSES.map((s) => ({
    value: s,
    label: STATUS_LABEL[s],
    disabled: !canTransitionSiteStatus(current, s),
  }))
}

const ESTIMATE_STATUS_LABEL: Record<string, string> = {
  DRAFT: '작성 중',
  CONFIRMED: '확정',
  SUPERSEDED: '대체됨',
}
const ESTIMATE_STATUS_COLOR: Record<string, string> = {
  DRAFT: '#71717a',
  CONFIRMED: '#22c55e',
  SUPERSEDED: '#a1a1aa',
}

function formatKRW(value: number) {
  return `₩${value.toLocaleString('ko-KR')}`
}

function formatCompactKRW(value: number) {
  if (value === 0) return '₩0'
  if (Math.abs(value) >= 100_000_000) return `₩${(value / 100_000_000).toFixed(1)}억`
  if (Math.abs(value) >= 1_000_000) return `₩${(value / 1_000_000).toFixed(1)}M`
  return formatKRW(value)
}

function tabLabel(name: string, count: number, loading: boolean, error: boolean) {
  return `${name} (${error ? '조회 실패' : loading ? '불러오는 중' : count})`
}

function formatDate(value?: string | null) {
  if (!value) return '-'
  return value.split('T')[0]
}

function InfoBadge({
  color,
  children,
}: {
  color: string
  children: React.ReactNode
}) {
  return (
    <span
      style={{
        fontSize: 11,
        fontWeight: 600,
        padding: '4px 8px',
        borderRadius: 20,
        background: `${color}18`,
        color,
        border: `1px solid ${color}30`,
        whiteSpace: 'nowrap',
      }}
    >
      {children}
    </span>
  )
}

function SummaryCard({
  icon: Icon,
  title,
  value,
  description,
  color,
}: {
  icon: LucideIcon
  title: string
  value: string
  description: string
  color: string
}) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      style={{
        background: 'var(--bg-card)',
        border: '1px solid var(--border)',
        borderRadius: 12,
        padding: 16,
      }}
    >
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 12 }}>
        <div style={{ minWidth: 0 }}>
          <div style={{ fontSize: 12, color: 'var(--text-muted)', marginBottom: 8 }}>{title}</div>
          <div
            className="bf-summary-value"
            style={{
              fontWeight: 700,
              color: 'var(--text-primary)',
              letterSpacing: '-0.03em',
            }}
          >
            {value}
          </div>
          <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 6 }}>{description}</div>
        </div>
        <div
          style={{
            width: 34,
            height: 34,
            borderRadius: 10,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            background: `${color}16`,
            border: `1px solid ${color}28`,
            flexShrink: 0,
          }}
        >
          <Icon size={16} color={color} strokeWidth={2.2} />
        </div>
      </div>
    </motion.div>
  )
}

function MetaRow({
  icon: Icon,
  label,
  value,
}: {
  icon: LucideIcon
  label: string
  value: string | null
}) {
  return (
    <div style={{ display: 'flex', alignItems: 'flex-start', gap: 10 }}>
      <Icon size={14} color="rgba(255,255,255,0.55)" strokeWidth={2} style={{ marginTop: 2, flexShrink: 0 }} />
      <div>
        <div style={{ fontSize: 11, color: 'rgba(255,255,255,0.55)', marginBottom: 2 }}>{label}</div>
        <div style={{ fontSize: 13, color: 'rgba(255,255,255,0.92)' }}>{value || '-'}</div>
      </div>
    </div>
  )
}

function EmptyTab({ message }: { message: string }) {
  return (
    <div
      style={{
        border: '1px dashed var(--border-strong)',
        borderRadius: 10,
        padding: '24px 16px',
        fontSize: 13,
        color: 'var(--text-muted)',
        background: 'rgba(255,255,255,0.02)',
        textAlign: 'center',
      }}
    >
      {message}
    </div>
  )
}

/** 탭 상단의 '추가' 버튼. 보관된 현장은 신규 등록을 서버가 거부하므로 버튼을 막고 이유를 보여준다. */
function TabAddAction({ label, archived, onClick }: { label: string; archived: boolean; onClick: () => void }) {
  return (
    <div style={{ display: 'flex', justifyContent: 'flex-end', alignItems: 'center', gap: 8, marginBottom: 12 }}>
      {archived && (
        <span style={{ fontSize: 12, color: 'var(--text-muted)' }}>보관된 현장에는 새 자료를 등록할 수 없습니다. 복원 후 등록하세요.</span>
      )}
      <Button size="small" type="primary" icon={<Plus size={13} />} disabled={archived} onClick={onClick}>
        {label}
      </Button>
    </div>
  )
}

function ListSkeleton() {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
      {[1, 2].map((i) => (
        <div key={i} className="shimmer" style={{ height: 74, borderRadius: 10 }} />
      ))}
    </div>
  )
}

function ItemCard({ children }: { children: React.ReactNode }) {
  return (
    <div
      style={{
        padding: 14,
        borderRadius: 10,
        border: '1px solid var(--border)',
        background: 'rgba(255,255,255,0.02)',
      }}
    >
      {children}
    </div>
  )
}

export default function SiteDetailPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const siteId = Number(id)
  // 0·음수·소수는 조회가 꺼져(enabled: !!id) 로딩 화면에 멈추므로 잘못된 ID로 함께 처리한다
  const invalidId = !id || !Number.isInteger(siteId) || siteId <= 0

  const {
    data: site,
    isLoading: siteLoading,
    isError: siteError,
    error: siteErrorDetail,
    refetch: siteRefetch,
  } = useSite(siteId)
  const updateStatus = useUpdateSiteStatus()
  const archiveSite = useArchiveSite()
  const restoreSite = useRestoreSite()

  const params = useMemo(() => ({ siteId: String(siteId) }), [siteId])
  const { data: estimatesData, isLoading: estimatesLoading, isError: estimatesError, refetch: estimatesRefetch } = useEstimates(params)
  const { data: purchasesData, isLoading: purchasesLoading, isError: purchasesError, refetch: purchasesRefetch } = usePurchases(params)
  const { data: taxesData, isLoading: taxesLoading, isError: taxesError, refetch: taxesRefetch } = useTaxes(params)
  const { data: warrantiesData, isLoading: warrantiesLoading, isError: warrantiesError, refetch: warrantiesRefetch } = useWarranties(params)

  const estimates = (estimatesData ?? []).filter((e) => e.siteId === siteId)
  const purchases = (purchasesData ?? []).filter((p) => p.siteId === siteId)
  const taxes = (taxesData ?? []).filter((t) => t.siteId === siteId)
  const warranties = (warrantiesData ?? []).filter((w) => w.siteId === siteId)

  const sortedEstimates = [...estimates].sort(compareEstimatesByDateDesc)
  const sortedPurchases = [...purchases].sort((a, b) =>
    (b.purchaseDate ?? '').localeCompare(a.purchaseDate ?? ''))
  const sortedTaxes = [...taxes].sort((a, b) =>
    (b.issueDate ?? '').localeCompare(a.issueDate ?? ''))
  const sortedWarranties = [...warranties].sort((a, b) => (a.endDate ?? '9999-12-31').localeCompare(b.endDate ?? '9999-12-31'))

  // 손익 집계는 늦게 도착할 수 있으므로 이 화면은 최신 문서 목록으로 표시한다.
  // 매출 = 매출 세금계산서 공급가액 합계. 견적 합계는 참고값으로만 보여준다.
  const {
    salesInvoiceCount,
    totalSalesAmount: salesTotal,
    totalEstimateAmount: estimateTotal,
    totalPurchaseAmount: purchaseTotal,
    margin,
  } = calculateSiteProfit(taxes, purchases, estimates)
  const unpaidTotal = taxes.reduce((sum, t) => sum + remainingOf(t), 0)
  const estimateReady = !estimatesLoading && !estimatesError && !!estimatesData
  const purchaseReady = !purchasesLoading && !purchasesError && !!purchasesData
  const taxReady = !taxesLoading && !taxesError && !!taxesData
  const profitReady = taxReady && purchaseReady
  const financialValue = (ready: boolean, failed: boolean, amount: number) =>
    ready ? formatCompactKRW(amount) : failed ? '조회 실패' : '불러오는 중'
  const estimateReference = estimateReady
    ? `견적 합계 ${formatCompactKRW(estimateTotal)} 참고`
    : estimatesError ? '견적 합계 조회 실패' : '견적 합계 불러오는 중'

  const [tab, setTab] = useState<string>('estimates')
  const [editOpen, setEditOpen] = useState(false)
  const [clientEditOpen, setClientEditOpen] = useState(false)
  const [createKind, setCreateKind] = useState<'purchase' | 'tax' | 'warranty' | null>(null)

  const handleStatusChange = (next: SiteStatus) => {
    if (!site || next === site.status) return
    updateStatus.mutate(
      { id: siteId, status: next },
      {
        onSuccess: () => message.success(`현장 상태를 '${STATUS_LABEL[next]}'(으)로 변경했습니다.`),
        onError: () => message.error('상태 변경에 실패했습니다. 잠시 후 다시 시도해 주세요.'),
      },
    )
  }

  const handleArchiveToggle = () => {
    if (!site) return
    const restoring = !!site.archivedAt
    const mutation = restoring ? restoreSite : archiveSite
    mutation.mutate(siteId, {
      onSuccess: () => message.success(restoring ? '현장을 복원했습니다.' : '현장을 보관했습니다. 자료와 손익은 그대로 유지됩니다.'),
      onError: () => message.error(restoring ? '복원에 실패했습니다. 잠시 후 다시 시도해 주세요.' : '보관에 실패했습니다. 잠시 후 다시 시도해 주세요.'),
    })
  }

  if (invalidId || (siteError && isNotFoundError(siteErrorDetail))) {
    return (
      <NotFoundState
        title="현장을 찾을 수 없습니다"
        subTitle="삭제됐거나 주소가 잘못된 현장입니다. 현장 목록에서 다시 선택해 주세요."
        actionLabel="목록으로"
        to="/sites"
      />
    )
  }

  if (siteError) {
    return <ErrorState onRetry={siteRefetch} />
  }

  if (siteLoading || !site) {
    return (
      <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div className="shimmer" style={{ height: 40, width: 120, borderRadius: 8 }} />
        <div className="shimmer" style={{ height: 180, borderRadius: 16 }} />
        <div className="shimmer" style={{ height: 88, borderRadius: 12 }} />
        <div className="shimmer" style={{ height: 320, borderRadius: 12 }} />
      </div>
    )
  }

  const archived = !!site.archivedAt
  const openEstimateCreate = () => {
    const state: EstimateCreateLocationState = { createForSiteId: siteId }
    navigate('/estimates', { state })
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <motion.button
        whileHover={{ x: -2 }}
        whileTap={{ scale: 0.97 }}
        onClick={() => navigate('/sites')}
        style={{
          alignSelf: 'flex-start',
          display: 'flex',
          alignItems: 'center',
          gap: 6,
          padding: '6px 12px',
          background: 'var(--bg-card)',
          border: '1px solid var(--border)',
          borderRadius: 8,
          color: 'var(--text-secondary)',
          fontSize: 13,
          cursor: 'pointer',
        }}
      >
        <ArrowLeft size={14} strokeWidth={2} />
        현장 목록
      </motion.button>

      <SiteHeaderHero
        site={site}
        onEdit={() => setEditOpen(true)}
        onClientEdit={() => setClientEditOpen(true)}
        onStatusChange={handleStatusChange}
        statusChanging={updateStatus.isPending}
        onArchiveToggle={handleArchiveToggle}
        archiveChanging={archiveSite.isPending || restoreSite.isPending}
      />

      {/* 열 배치는 index.css .bf-summary-grid (데스크톱 4열 · 태블릿 2열 · 모바일 1열) */}
      <div className="bf-summary-grid">
        <SummaryCard
          icon={FileText}
          title="매출 (세금계산서 공급가액)"
          value={taxReady && salesTotal <= 0 ? NO_SALES_LABEL : financialValue(taxReady, taxesError, salesTotal)}
          description={taxReady
            ? (salesInvoiceCount > 0 ? `매출 계산서 ${salesInvoiceCount}건 · ${estimateReference}` : estimateReference)
            : '세금계산서 조회 상태를 확인하세요'}
          color="#8b5cf6"
        />
        <SummaryCard
          icon={ShoppingBag}
          title="매입 합계"
          value={financialValue(purchaseReady, purchasesError, purchaseTotal)}
          description={purchaseReady ? `${purchases.length}건의 매입` : '매입 조회 상태를 확인하세요'}
          color="#f59e0b"
        />
        <SummaryCard
          icon={TrendingUp}
          title="마진"
          value={profitReady && margin === null ? '-' : financialValue(profitReady, taxesError || purchasesError, margin ?? 0)}
          description={profitReady
            ? siteMarginRateCaption(salesTotal, purchaseTotal)
            : '세금계산서·매입 조회 후 산출'}
          color={!profitReady || margin === null || !hasPurchaseInput(purchaseTotal) ? '#a1a1aa' : margin < 0 ? '#ef4444' : '#22c55e'}
        />
        <SummaryCard
          icon={Wallet}
          title="미수금"
          value={financialValue(taxReady, taxesError, unpaidTotal)}
          description={taxReady ? (unpaidTotal > 0 ? '입금 미확인 매출' : '미수금 없음') : '세금계산서 조회 상태를 확인하세요'}
          color={taxReady && unpaidTotal > 0 ? '#ef4444' : '#52525b'}
        />
      </div>

      <motion.section
        initial={{ opacity: 0, y: 8 }}
        animate={{ opacity: 1, y: 0 }}
        style={{
          background: 'var(--bg-card)',
          border: '1px solid var(--border)',
          borderRadius: 12,
          padding: '12px 18px 18px',
        }}
      >
        <Tabs
          activeKey={tab}
          onChange={setTab}
          items={[
            {
              key: 'estimates',
              label: tabLabel('견적서', estimates.length, estimatesLoading, estimatesError),
              children: <>
                <TabAddAction label="견적서 추가" archived={archived} onClick={openEstimateCreate} />
                {estimatesError ? (
                <ErrorState message="견적서를 불러오지 못했습니다." onRetry={estimatesRefetch} />
              ) : estimatesLoading ? (
                <ListSkeleton />
              ) : sortedEstimates.length > 0 ? (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                  {sortedEstimates.map((estimate) => (
                    <ItemCard key={estimate.id}>
                      <div
                        style={{
                          display: 'flex',
                          alignItems: 'flex-start',
                          justifyContent: 'space-between',
                          gap: 12,
                          marginBottom: 10,
                          flexWrap: 'wrap',
                        }}
                      >
                        <div>
                          <div style={{ fontSize: 14, fontWeight: 700, color: 'var(--text-primary)' }}>
                            {estimate.title}
                          </div>
                          <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 4 }}>
                            견적일 {formatDocumentDate(estimate.estimateDate)} · 항목 {estimate.items.length}건 · 등록일 {formatDocumentDate(estimate.createdAt)}
                          </div>
                        </div>
                        <InfoBadge color={ESTIMATE_STATUS_COLOR[estimate.status]}>
                          {ESTIMATE_STATUS_LABEL[estimate.status]}
                        </InfoBadge>
                      </div>
                      <div
                        style={{
                          display: 'grid',
                          gridTemplateColumns: 'repeat(2, minmax(0, 1fr))',
                          gap: 10,
                        }}
                      >
                        <div>
                          <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>총액</div>
                          <div style={{ fontSize: 15, fontWeight: 700, color: 'var(--text-primary)' }}>
                            {estimate.totalAmount > 0 ? formatKRW(estimate.totalAmount) : '미정'}
                          </div>
                        </div>
                        <div>
                          <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>최근 수정</div>
                          <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                            {formatDate(estimate.updatedAt)}
                          </div>
                        </div>
                      </div>
                    </ItemCard>
                  ))}
                </div>
              ) : (
                <EmptyTab message="이 현장에 연결된 견적서가 아직 없습니다." />
              )}
              </>,
            },
            {
              key: 'purchases',
              label: tabLabel('매입', purchases.length, purchasesLoading, purchasesError),
              children: <>
                <TabAddAction label="매입 추가" archived={archived} onClick={() => setCreateKind('purchase')} />
                <PurchaseEvidenceSummaryCard siteId={siteId} />
                {purchasesError ? (
                <ErrorState message="매입 내역을 불러오지 못했습니다." onRetry={purchasesRefetch} />
              ) : purchasesLoading ? (
                <ListSkeleton />
              ) : sortedPurchases.length > 0 ? (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                  {sortedPurchases.map((purchase) => (
                    <ItemCard key={purchase.id}>
                      <div
                        style={{
                          display: 'flex',
                          alignItems: 'flex-start',
                          justifyContent: 'space-between',
                          gap: 12,
                          marginBottom: 10,
                          flexWrap: 'wrap',
                        }}
                      >
                        <div>
                          <div style={{ fontSize: 14, fontWeight: 700, color: 'var(--text-primary)' }}>
                            {purchase.itemName}
                          </div>
                          <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 4 }}>
                            거래처 {purchase.supplier || '-'} · 매입일 {purchase.purchaseDate || '-'}
                          </div>
                        </div>
                      </div>
                      <div
                        style={{
                          display: 'grid',
                          gridTemplateColumns: 'repeat(2, minmax(0, 1fr))',
                          gap: 10,
                        }}
                      >
                        <div>
                          <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>금액</div>
                          <div style={{ fontSize: 15, fontWeight: 700, color: 'var(--text-primary)' }}>
                            {formatKRW(purchase.totalAmount)}
                          </div>
                        </div>
                        <div>
                          <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>수량 × 단가</div>
                          <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                            {purchase.quantity} × {formatKRW(purchase.unitPrice)}
                          </div>
                        </div>
                      </div>
                    </ItemCard>
                  ))}
                </div>
              ) : (
                <EmptyTab message="이 현장에 연결된 매입 내역이 아직 없습니다." />
              )}
              </>,
            },
            {
              key: 'taxes',
              label: tabLabel('세금계산서', taxes.length, taxesLoading, taxesError),
              children: <>
                <TabAddAction label="세금계산서 추가" archived={archived} onClick={() => setCreateKind('tax')} />
                {taxesError ? (
                <ErrorState message="세금계산서를 불러오지 못했습니다." onRetry={taxesRefetch} />
              ) : taxesLoading ? (
                <ListSkeleton />
              ) : sortedTaxes.length > 0 ? (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                  {sortedTaxes.map((invoice) => (
                    <ItemCard key={invoice.id}>
                      <div
                        style={{
                          display: 'flex',
                          alignItems: 'flex-start',
                          justifyContent: 'space-between',
                          gap: 12,
                          marginBottom: 10,
                          flexWrap: 'wrap',
                        }}
                      >
                        <div>
                          <div style={{ fontSize: 14, fontWeight: 700, color: 'var(--text-primary)' }}>
                            {invoice.counterparty ?? '거래처 미지정'}
                          </div>
                          <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 4 }}>
                            발행일 {invoice.issueDate ?? '-'}
                          </div>
                        </div>
                        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                          <InfoBadge color={invoice.type === 'SALES' ? '#22c55e' : '#ef4444'}>
                            {invoice.type === 'SALES' ? '매출' : '매입'}
                          </InfoBadge>
                          {paymentStatusOf(invoice) && (
                            <InfoBadge color={PAYMENT_STATUS_META[paymentStatusOf(invoice)!].color}>
                              {PAYMENT_STATUS_META[paymentStatusOf(invoice)!].label}
                            </InfoBadge>
                          )}
                        </div>
                      </div>
                      <div className="bf-info-grid"
                        style={{
                          display: 'grid',
                          gridTemplateColumns: 'repeat(3, minmax(0, 1fr))',
                          gap: 10,
                        }}
                      >
                        <div>
                          <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>합계</div>
                          <div style={{ fontSize: 15, fontWeight: 700, color: 'var(--text-primary)' }}>
                            {formatKRW(invoice.totalAmount)}
                          </div>
                        </div>
                        <div>
                          <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>공급가 / 세액</div>
                          <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                            {formatKRW(invoice.supplyAmount)} / {formatKRW(invoice.taxAmount)}
                          </div>
                        </div>
                        <div>
                          <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>입금 상태</div>
                          <div
                            style={{
                              fontSize: 13,
                              fontWeight: 700,
                              color: remainingOf(invoice) > 0 ? '#ef4444' : 'var(--text-secondary)',
                            }}
                          >
                            {invoice.type !== 'SALES'
                              ? '-'
                              : invoice.paymentConfirmed
                                ? `입금일 ${formatDate(invoice.paymentDate)}`
                                : `잔액 ${formatKRW(remainingOf(invoice))}`}
                          </div>
                        </div>
                      </div>
                    </ItemCard>
                  ))}
                </div>
              ) : (
                <EmptyTab message="이 현장에 연결된 세금계산서가 아직 없습니다." />
              )}
              </>,
            },
            {
              key: 'warranties',
              label: tabLabel('보증보험', warranties.length, warrantiesLoading, warrantiesError),
              children: <>
                <TabAddAction label="보증보험 추가" archived={archived} onClick={() => setCreateKind('warranty')} />
                {warrantiesError ? (
                <ErrorState message="보증보험을 불러오지 못했습니다." onRetry={warrantiesRefetch} />
              ) : warrantiesLoading ? (
                <ListSkeleton />
              ) : sortedWarranties.length > 0 ? (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                  {sortedWarranties.map((w) => {
                    const expiryConfirmed = w.ocrStatus === 'MANUAL' && w.expiryConfirmed === true
                    const expiringColor = !expiryConfirmed || !w.endDate
                      ? '#94a3b8'
                      : w.expired
                      ? '#ef4444'
                      : w.daysUntilExpiry <= 30
                        ? '#f59e0b'
                        : '#22c55e'
                    const expiringLabel = !expiryConfirmed || !w.endDate
                      ? w.ocrStatus === 'PENDING' ? '분석 중' : '정보 확인 필요'
                      : w.expired
                      ? '만료됨'
                      : `D-${w.daysUntilExpiry}`
                    return (
                      <ItemCard key={w.id}>
                        <div
                          style={{
                            display: 'flex',
                            alignItems: 'flex-start',
                            justifyContent: 'space-between',
                            gap: 12,
                            marginBottom: 10,
                            flexWrap: 'wrap',
                          }}
                        >
                          <div>
                            <div style={{ fontSize: 14, fontWeight: 700, color: 'var(--text-primary)' }}>
                              {w.insuranceCompany || '보험사 미입력'}
                            </div>
                            <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 4 }}>
                              증권번호 {w.policyNumber || '미입력'}
                            </div>
                          </div>
                          <InfoBadge color={expiringColor}>{expiringLabel}</InfoBadge>
                        </div>
                        <div className="bf-info-grid"
                          style={{
                            display: 'grid',
                            gridTemplateColumns: 'repeat(3, minmax(0, 1fr))',
                            gap: 10,
                          }}
                        >
                          <div>
                            <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>보증금액</div>
                            <div style={{ fontSize: 15, fontWeight: 700, color: 'var(--text-primary)' }}>
                              {w.coverageAmount != null ? formatKRW(w.coverageAmount) : '—'}
                            </div>
                          </div>
                          <div>
                            <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>보증 기간</div>
                            <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                              {w.startDate || '미입력'} ~ {w.endDate || '미입력'}
                            </div>
                          </div>
                          <div>
                            <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>메모</div>
                            <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                              {w.memo || '-'}
                            </div>
                          </div>
                        </div>
                      </ItemCard>
                    )
                  })}
                </div>
              ) : (
                <EmptyTab message="이 현장에 등록된 하자보증보험이 아직 없습니다." />
              )}
              </>,
            },
          ]}
        />
      </motion.section>
      {editOpen && <SiteEditModal site={site} onClose={() => setEditOpen(false)} />}
      {createKind === 'purchase' && !archived && (
        <PurchaseCreateModal initialSiteId={siteId} onClose={() => setCreateKind(null)} />
      )}
      {createKind === 'tax' && !archived && (
        <TaxCreateModal initialSiteId={siteId} onClose={() => setCreateKind(null)} />
      )}
      {createKind === 'warranty' && !archived && (
        <WarrantyUploadModal open initialSiteId={siteId} onClose={() => setCreateKind(null)} />
      )}
      {clientEditOpen && site.client && (
        <ClientEditModal client={site.client} onClose={() => setClientEditOpen(false)} />
      )}
    </div>
  )
}

function SiteHeaderHero({
  site,
  onEdit,
  onClientEdit,
  onStatusChange,
  statusChanging,
  onArchiveToggle,
  archiveChanging,
}: {
  site: Site
  onEdit: () => void
  onClientEdit: () => void
  onStatusChange: (status: SiteStatus) => void
  statusChanging: boolean
  onArchiveToggle: () => void
  archiveChanging: boolean
}) {
  const archived = !!site.archivedAt
  return (
    <motion.section
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      style={{
        background:
          'linear-gradient(135deg, rgba(59,130,246,0.18) 0%, rgba(15,23,42,0.92) 45%, rgba(9,9,11,1) 100%)',
        border: '1px solid rgba(59,130,246,0.18)',
        borderRadius: 16,
        padding: 22,
        boxShadow: 'var(--shadow-lg)',
      }}
    >
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'flex-start',
          gap: 16,
          flexWrap: 'wrap',
        }}
      >
        <div className="bf-hero-main">
          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 10,
              marginBottom: 10,
              color: 'rgba(255,255,255,0.6)',
              fontSize: 12,
            }}
          >
            <HardHat size={14} strokeWidth={2} />
            현장 상세
          </div>
          <div
            className="bf-hero-title"
            style={{
              fontWeight: 800,
              color: 'white',
              letterSpacing: '-0.04em',
              marginBottom: 12,
              wordBreak: 'keep-all',
            }}
          >
            {site.siteName}
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap', marginBottom: 16 }}>
            <InfoBadge color="#fafafa">
              {site.client?.companyName ?? '거래처 미지정'}
            </InfoBadge>
            <InfoBadge color={STATUS_COLOR[site.status]}>{STATUS_LABEL[site.status]}</InfoBadge>
            {archived && <InfoBadge color="#a1a1aa">보관됨 · {formatDate(site.archivedAt)}</InfoBadge>}
          </div>
          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
              gap: 14,
            }}
          >
            <MetaRow icon={Building2} label="발주처" value={site.client?.companyName ?? '-'} />
            <MetaRow
              icon={CalendarDays}
              label="공사 기간"
              value={`${site.startDate || '-'} ~ ${site.endDate || '-'}`}
            />
            <MetaRow icon={MapPin} label="현장 주소" value={site.address} />
            <MetaRow icon={ShieldCheck} label="메모" value={site.memo} />
          </div>
        </div>

        <div
          className="bf-hero-side"
          style={{
            padding: '14px 16px',
            borderRadius: 12,
            background: 'rgba(255,255,255,0.05)',
            border: '1px solid rgba(255,255,255,0.08)',
          }}
        >
          <div style={{ fontSize: 11, color: 'rgba(255,255,255,0.55)', marginBottom: 6 }}>현장 상태</div>
          <Select
            value={site.status}
            options={statusOptions(site.status)}
            onChange={onStatusChange}
            disabled={statusChanging || archived}
            loading={statusChanging}
            style={{ width: '100%' }}
          />
          <Button
            icon={<Pencil size={14} />}
            onClick={onEdit}
            disabled={archived}
            style={{ width: '100%', marginTop: 12 }}
          >
            현장 수정
          </Button>
          {site.client && (
            <Button
              icon={<Pencil size={14} />}
              onClick={onClientEdit}
              style={{ width: '100%', marginTop: 8 }}
            >
              거래처 수정
            </Button>
          )}
          <Popconfirm
            title={archived ? '현장을 복원할까요?' : '현장을 보관할까요?'}
            description={archived
              ? '복원하면 다시 수정하고 새 자료를 등록할 수 있습니다.'
              : '보관하면 수정과 새 자료 등록이 막힙니다. 기존 자료와 손익은 유지되고 언제든 복원할 수 있습니다.'}
            okText={archived ? '복원' : '보관'}
            cancelText="취소"
            onConfirm={onArchiveToggle}
          >
            <Button
              icon={archived ? <ArchiveRestore size={14} /> : <Archive size={14} />}
              loading={archiveChanging}
              style={{ width: '100%', marginTop: 8 }}
            >
              {archived ? '현장 복원' : '현장 보관'}
            </Button>
          </Popconfirm>
          {archived && (
            <div style={{ fontSize: 11, color: 'rgba(255,255,255,0.55)', marginTop: 6 }}>
              보관된 현장은 복원한 뒤 수정할 수 있습니다.
            </div>
          )}
          <div style={{ fontSize: 11, color: 'rgba(255,255,255,0.55)', marginTop: 12, marginBottom: 4 }}>
            등록일
          </div>
          <div style={{ fontSize: 13, color: 'rgba(255,255,255,0.85)' }}>
            {formatDate(site.createdAt)}
          </div>
        </div>
      </div>
    </motion.section>
  )
}

