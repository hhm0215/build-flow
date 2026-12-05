import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { motion } from 'motion/react'
import { Select } from 'antd'
import {
  ArrowUpRight,
  Building2,
  CalendarDays,
  FileText,
  HardHat,
  Plus,
  Receipt,
  ShoppingBag,
  TrendingUp,
  X,
} from 'lucide-react'
import type { LucideIcon } from 'lucide-react'
import PageHeader from '../../components/PageHeader'
import ErrorState from '../../components/ErrorState'
import FilterSearch from '../../components/filters/FilterSearch'
import FilterSelect from '../../components/filters/FilterSelect'
import { FilterSchema } from '../../hooks/useFilterParams'
import { useListFilters } from '../../hooks/useListFilters'
import { useSites } from '../../api/sites.api'
import { useClients } from '../../api/clients.api'
import { useEstimates } from '../../api/estimates.api'
import { usePurchases } from '../../api/purchases.api'
import { useTaxes } from '../../api/taxes.api'
import { Site, SiteStatus } from '../../types'
import { compareEstimatesByDateDesc, formatDocumentDate } from '../../utils/estimate'
import { PAYMENT_STATUS_META, paymentStatusOf, remainingOf } from '../../utils/taxPayment'
import { NO_SALES_LABEL, calculateSiteProfit, hasPurchaseInput, siteMarginRateCaption } from '../../utils/marginEvaluation'
import { SITE_STATUSES } from '../../utils/siteStatus'
import { buildClientFilterOptions, matchesClientFilter } from '../../utils/siteClientFilter'
import SiteCreateModal from './SiteCreateModal'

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

const STATUS_OPTIONS = (Object.keys(STATUS_LABEL) as SiteStatus[]).map((s) => ({
  value: s,
  label: STATUS_LABEL[s],
  color: STATUS_COLOR[s],
}))

// 미지정이면 보관되지 않은 현장만 보여준다 (ADR-021: 보관해도 자료·손익은 유지)
type ArchiveView = 'ARCHIVED' | 'ALL'

const ARCHIVE_OPTIONS: { value: ArchiveView; label: string }[] = [
  { value: 'ARCHIVED', label: '보관된 현장만' },
  { value: 'ALL', label: '보관 포함 전체' },
]

interface SiteFilters {
  q: string
  status: SiteStatus
  archive: ArchiveView
  clientId: number
}

const FILTER_SCHEMA: FilterSchema = {
  q: { type: 'string' },
  clientId: { type: 'id' },
  status: { type: 'enum', values: SITE_STATUSES },
  archive: { type: 'enum', values: ['ARCHIVED', 'ALL'] },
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
  if (Math.abs(value) >= 100_000_000) {
    return `₩${(value / 100_000_000).toFixed(1)}억`
  }
  if (Math.abs(value) >= 1_000_000) {
    return `₩${(value / 1_000_000).toFixed(1)}M`
  }
  return formatKRW(value)
}

function formatDate(value: string) {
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
          <div className="bf-summary-value" style={{ fontWeight: 700, color: 'var(--text-primary)', letterSpacing: '-0.03em' }}>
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

function RelationSection({
  icon: Icon,
  title,
  caption,
  children,
}: {
  icon: LucideIcon
  title: string
  caption: string
  children: React.ReactNode
}) {
  return (
    <motion.section
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      style={{
        background: 'var(--bg-card)',
        border: '1px solid var(--border)',
        borderRadius: 12,
        padding: 18,
      }}
    >
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: 12,
          marginBottom: 14,
          flexWrap: 'wrap',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <div
            style={{
              width: 32,
              height: 32,
              borderRadius: 10,
              background: 'rgba(59,130,246,0.12)',
              border: '1px solid rgba(59,130,246,0.2)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <Icon size={15} color="var(--accent)" strokeWidth={2.3} />
          </div>
          <div>
            <div style={{ fontSize: 15, fontWeight: 700, color: 'var(--text-primary)' }}>{title}</div>
            <div style={{ fontSize: 12, color: 'var(--text-muted)', marginTop: 2 }}>{caption}</div>
          </div>
        </div>
      </div>
      {children}
    </motion.section>
  )
}

function EmptyRelation({ message }: { message: string }) {
  return (
    <div
      style={{
        border: '1px dashed var(--border-strong)',
        borderRadius: 10,
        padding: '18px 16px',
        fontSize: 13,
        color: 'var(--text-muted)',
        background: 'rgba(255,255,255,0.02)',
      }}
    >
      {message}
    </div>
  )
}

export default function SiteListPage() {
  const navigate = useNavigate()
  const { data: sitesData, isLoading: sitesLoading, isError: sitesError, refetch: sitesRefetch } = useSites()
  const { data: clientsData, isLoading: clientsLoading } = useClients()
  const { data: estimatesData, isLoading: estimatesLoading, isError: estimatesError, refetch: estimatesRefetch } = useEstimates()
  const { data: purchasesData, isLoading: purchasesLoading, isError: purchasesError, refetch: purchasesRefetch } = usePurchases()
  const { data: taxesData, isLoading: taxesLoading, isError: taxesError, refetch: taxesRefetch } = useTaxes()
  const estimatesFailed = estimatesError || (!estimatesLoading && !estimatesData)
  const purchasesFailed = purchasesError || (!purchasesLoading && !purchasesData)
  const taxesFailed = taxesError || (!taxesLoading && !taxesData)

  const sites = useMemo(() => sitesData ?? [], [sitesData])
  const estimates = useMemo(() => estimatesData ?? [], [estimatesData])
  const latestEstimateDates = useMemo(() => {
    const dates = new Map<number, string>()
    for (const estimate of estimates) {
      const date = estimate.estimateDate?.slice(0, 10)
      if (date && (!dates.has(estimate.siteId) || date > dates.get(estimate.siteId)!)) {
        dates.set(estimate.siteId, date)
      }
    }
    return dates
  }, [estimates])
  const estimateDateLabel = (siteId: number) => {
    if (estimatesLoading) return '견적일 불러오는 중'
    if (estimatesFailed) return '견적일 조회 실패'
    const date = latestEstimateDates.get(siteId)
    return date ? `최근 견적일 ${date}` : '견적일 없음'
  }
  const purchases = useMemo(() => purchasesData ?? [], [purchasesData])
  const taxes = useMemo(() => taxesData ?? [], [taxesData])
  const sortedSites = useMemo(() => {
    if (estimatesLoading || estimatesFailed) return sites
    return [...sites].sort((a, b) =>
      (latestEstimateDates.get(b.id) ?? '').localeCompare(latestEstimateDates.get(a.id) ?? ''))
  }, [sites, latestEstimateDates, estimatesLoading, estimatesFailed])

  const { filters, setFilters, filtered: filteredSites, activeCount, resetFilters } = useListFilters({
    schema: FILTER_SCHEMA,
    items: sortedSites,
    filterFn: (site, f: Partial<SiteFilters>, rawQ) => {
      const q = rawQ.trim().toLowerCase()
      if (q && !`${site.siteName} ${site.client?.companyName ?? ''}`.toLowerCase().includes(q)) return false
      if (!matchesClientFilter(site, f.clientId)) return false
      if (f.status && site.status !== f.status) return false
      if (f.archive === 'ARCHIVED' && !site.archivedAt) return false
      if (!f.archive && site.archivedAt) return false
      return true
    },
  })
  const clientOptions = useMemo(() => {
    const options = buildClientFilterOptions(clientsData, sites, filters.clientId)
    const active = options.filter((o) => !o.archived).map((o) => ({ value: o.value, label: o.label }))
    const archived = options.filter((o) => o.archived).map((o) => ({ value: o.value, label: `${o.label} (보관)` }))
    return archived.length > 0
      ? [
          { label: '거래처', options: active },
          { label: '보관된 거래처', options: archived },
        ]
      : active
  }, [clientsData, sites, filters.clientId])
  const [selectedSiteId, setSelectedSiteId] = useState<number | null>(null)
  const [createOpen, setCreateOpen] = useState(false)

  useEffect(() => {
    if (!filteredSites.length) {
      if (selectedSiteId !== null) setSelectedSiteId(null)
      return
    }

    if (!filteredSites.some((site) => site.id === selectedSiteId)) {
      setSelectedSiteId(filteredSites[0].id)
    }
  }, [filteredSites, selectedSiteId])

  const selectedSite: Site | null = filteredSites.find((site) => site.id === selectedSiteId) ?? null
  const selectedSiteIdResolved = selectedSite?.id ?? null

  const siteEstimates = useMemo(
    () =>
      selectedSiteIdResolved == null
        ? []
        : estimates
            .filter((estimate) => estimate.siteId === selectedSiteIdResolved)
            .sort(compareEstimatesByDateDesc),
    [estimates, selectedSiteIdResolved],
  )

  const sitePurchases = useMemo(
    () =>
      selectedSiteIdResolved == null
        ? []
        : purchases
            .filter((purchase) => purchase.siteId === selectedSiteIdResolved)
            .sort((a, b) => (b.purchaseDate ?? '').localeCompare(a.purchaseDate ?? '')),
    [purchases, selectedSiteIdResolved],
  )

  const siteTaxes = useMemo(
    () =>
      selectedSiteIdResolved == null
        ? []
        : taxes
            .filter((tax) => tax.siteId === selectedSiteIdResolved)
            .sort((a, b) => (b.issueDate ?? '').localeCompare(a.issueDate ?? '')),
    [taxes, selectedSiteIdResolved],
  )

  // 매출 = 선택 현장의 매출 세금계산서 공급가액 합계. 견적 합계는 참고값으로만 보여준다.
  const { salesInvoiceCount, salesTotal, estimateTotal, purchaseTotal, margin, taxTotal, unpaidTotal } = useMemo(() => {
    const profit = calculateSiteProfit(siteTaxes, sitePurchases, siteEstimates)
    const t = siteTaxes.reduce((sum, tt) => sum + tt.totalAmount, 0)
    const u = siteTaxes.reduce((sum, tt) => sum + remainingOf(tt), 0)
    return {
      salesInvoiceCount: profit.salesInvoiceCount,
      salesTotal: profit.totalSalesAmount,
      estimateTotal: profit.totalEstimateAmount,
      purchaseTotal: profit.totalPurchaseAmount,
      margin: profit.margin,
      taxTotal: t,
      unpaidTotal: u,
    }
  }, [siteEstimates, sitePurchases, siteTaxes])
  const profitFailed = taxesFailed || purchasesFailed
  const profitLoading = taxesLoading || purchasesLoading
  const estimateReference = estimatesFailed
    ? '견적 합계 조회 실패'
    : estimatesLoading ? '견적 합계 불러오는 중' : `견적 합계 ${formatCompactKRW(estimateTotal)} 참고`

  return (
    <div>
      <PageHeader
        icon={HardHat}
        title="현장 관리"
        description="현장을 검색하고 선택한 현장의 견적서, 세금계산서, 매입 내역을 한 번에 확인합니다."
        action={
          <motion.button
            whileHover={{ scale: 1.02 }}
            whileTap={{ scale: 0.98 }}
            onClick={() => setCreateOpen(true)}
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 6,
              padding: '8px 16px',
              background: 'var(--accent-gradient)',
              border: 'none',
              borderRadius: 'var(--radius-sm)',
              color: 'white',
              fontSize: 13,
              fontWeight: 600,
              cursor: 'pointer',
              boxShadow: '0 0 16px rgba(59,130,246,0.2)',
            }}
          >
            <Plus size={14} strokeWidth={2.5} />
            현장 추가
          </motion.button>
        }
      />

      <SiteCreateModal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        onCreated={(id) => navigate(`/sites/${id}`)}
      />

      {sitesError ? (
        <ErrorState onRetry={sitesRefetch} />
      ) : sitesLoading ? (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="shimmer" style={{ height: i === 1 ? 180 : 88, borderRadius: 12 }} />
          ))}
        </div>
      ) : (
        <div className="bf-site-explorer">
          <aside
            style={{
              background: 'var(--bg-card)',
              border: '1px solid var(--border)',
              borderRadius: 12,
              padding: 16,
              position: 'sticky',
              top: 0,
            }}
          >
            <div style={{ marginBottom: 12 }}>
              <div style={{ fontSize: 15, fontWeight: 700, color: 'var(--text-primary)', marginBottom: 4 }}>
                현장 탐색
              </div>
              <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                최근 견적일 순으로 표시합니다. 현장명 또는 발주처로 검색할 수 있습니다.
              </div>
            </div>

            <div className="bf-filter-fields" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              <FilterSearch
                value={filters.q ?? ''}
                onChange={(v) => setFilters({ q: v })}
                placeholder="현장명, 발주처 검색"
                width={288}
              />
              <Select<number>
                aria-label="거래처 필터"
                placeholder="거래처 전체"
                value={filters.clientId}
                options={clientOptions}
                onChange={(v) => setFilters({ clientId: v ?? undefined })}
                allowClear
                showSearch
                optionFilterProp="label"
                loading={clientsLoading}
                notFoundContent="일치하는 거래처가 없습니다"
                style={{ width: 288 }}
                size="middle"
              />
              <FilterSelect<SiteStatus>
                placeholder="상태"
                value={filters.status}
                options={STATUS_OPTIONS}
                onChange={(v) => setFilters({ status: v })}
                width={288}
              />
              <FilterSelect<ArchiveView>
                placeholder="보관 제외 (기본)"
                value={filters.archive}
                options={ARCHIVE_OPTIONS}
                onChange={(v) => setFilters({ archive: v })}
                width={288}
              />
              {activeCount > 0 && (
                <button
                  type="button"
                  onClick={resetFilters}
                  style={{
                    alignSelf: 'flex-start',
                    display: 'flex',
                    alignItems: 'center',
                    gap: 4,
                    padding: '6px 10px',
                    border: '1px solid var(--border)',
                    borderRadius: 'var(--radius-sm)',
                    background: 'transparent',
                    color: 'var(--text-secondary)',
                    fontSize: 12,
                    fontWeight: 500,
                    cursor: 'pointer',
                  }}
                >
                  <X size={12} strokeWidth={2.5} />
                  필터 {activeCount}개 초기화
                </button>
              )}
            </div>

            <div
              style={{
                display: 'grid',
                gridTemplateColumns: 'repeat(2, minmax(0, 1fr))',
                gap: 8,
                marginTop: 12,
                marginBottom: 14,
              }}
            >
              <div
                style={{
                  padding: '10px 12px',
                  borderRadius: 10,
                  background: 'rgba(59,130,246,0.08)',
                  border: '1px solid rgba(59,130,246,0.16)',
                }}
              >
                <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>전체 현장</div>
                <div style={{ fontSize: 18, fontWeight: 700, color: 'var(--text-primary)' }}>{sites.length}</div>
              </div>
              <div
                style={{
                  padding: '10px 12px',
                  borderRadius: 10,
                  background: 'rgba(34,197,94,0.08)',
                  border: '1px solid rgba(34,197,94,0.16)',
                }}
              >
                <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>필터 결과</div>
                <div style={{ fontSize: 18, fontWeight: 700, color: 'var(--text-primary)' }}>{filteredSites.length}</div>
              </div>
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {filteredSites.length > 0 ? (
                filteredSites.map((site) => {
                  const isSelected = site.id === selectedSiteId
                  return (
                    <motion.button
                      key={site.id}
                      whileHover={{ scale: 1.01 }}
                      whileTap={{ scale: 0.99 }}
                      onClick={() => setSelectedSiteId(site.id)}
                      style={{
                        width: '100%',
                        textAlign: 'left',
                        padding: 14,
                        borderRadius: 12,
                        border: isSelected ? '1px solid rgba(59,130,246,0.4)' : '1px solid var(--border)',
                        background: isSelected ? 'rgba(59,130,246,0.12)' : 'rgba(255,255,255,0.02)',
                        cursor: 'pointer',
                        transition: 'background 0.15s, border-color 0.15s',
                      }}
                    >
                      <div
                        style={{
                          display: 'flex',
                          alignItems: 'flex-start',
                          justifyContent: 'space-between',
                          gap: 10,
                          marginBottom: 10,
                        }}
                      >
                        <div>
                          <div
                            style={{
                              fontSize: 14,
                              fontWeight: 700,
                              color: 'var(--text-primary)',
                              marginBottom: 4,
                            }}
                          >
                            {site.siteName}
                          </div>
                          <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{site.client?.companyName ?? '-'}</div>
                        </div>
                        <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap', justifyContent: 'flex-end' }}>
                          {site.archivedAt && <InfoBadge color="#a1a1aa">보관</InfoBadge>}
                          <InfoBadge color={STATUS_COLOR[site.status]}>{STATUS_LABEL[site.status]}</InfoBadge>
                        </div>
                      </div>

                      <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12, color: 'var(--text-muted)' }}>
                          <CalendarDays size={13} strokeWidth={2} />
                          {estimateDateLabel(site.id)}
                        </div>
                        <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12, color: 'var(--text-secondary)' }}>
                          <TrendingUp size={13} strokeWidth={2} color="var(--text-muted)" />
                          {site.address || '주소 미등록'}
                        </div>
                      </div>
                    </motion.button>
                  )
                })
              ) : (
                <EmptyRelation message="필터 조건에 맞는 현장이 없습니다." />
              )}
            </div>
          </aside>

          <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
            {selectedSite ? (
              <>
                <motion.section
                  initial={{ opacity: 0, y: 8 }}
                  animate={{ opacity: 1, y: 0 }}
                  style={{
                    background:
                      'linear-gradient(135deg, rgba(59,130,246,0.18) 0%, rgba(15,23,42,0.92) 45%, rgba(9,9,11,1) 100%)',
                    border: '1px solid rgba(59,130,246,0.18)',
                    borderRadius: 16,
                    padding: 20,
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
                      <div style={{ fontSize: 12, color: 'rgba(255,255,255,0.6)', marginBottom: 8 }}>
                        선택된 현장
                      </div>
                      <div
                        className="bf-hero-title"
                        style={{
                          fontWeight: 800,
                          color: 'white',
                          letterSpacing: '-0.04em',
                          marginBottom: 8,
                        }}
                      >
                        {selectedSite.siteName}
                      </div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                        <InfoBadge color="#fafafa">{selectedSite.client?.companyName ?? '거래처 미지정'}</InfoBadge>
                        <InfoBadge color={STATUS_COLOR[selectedSite.status]}>{STATUS_LABEL[selectedSite.status]}</InfoBadge>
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
                      <div style={{ fontSize: 11, color: 'rgba(255,255,255,0.55)', marginBottom: 6 }}>견적일</div>
                      <div style={{ fontSize: 14, fontWeight: 600, color: 'white', marginBottom: 12 }}>
                        {estimateDateLabel(selectedSite.id)}
                      </div>
                      <motion.button
                        whileHover={{ scale: 1.02 }}
                        whileTap={{ scale: 0.98 }}
                        onClick={() => navigate(`/sites/${selectedSite.id}`)}
                        style={{
                          width: '100%',
                          display: 'flex',
                          alignItems: 'center',
                          justifyContent: 'center',
                          gap: 6,
                          padding: '9px 12px',
                          background: 'rgba(255,255,255,0.92)',
                          border: 'none',
                          borderRadius: 8,
                          color: '#0b1220',
                          fontSize: 13,
                          fontWeight: 700,
                          cursor: 'pointer',
                        }}
                      >
                        상세 페이지로 이동
                        <ArrowUpRight size={14} strokeWidth={2.5} />
                      </motion.button>
                    </div>
                  </div>
                </motion.section>

                <div className="bf-summary-grid">
                  <SummaryCard
                    icon={FileText}
                    title="매출 (세금계산서 공급가액)"
                    value={taxesFailed ? '조회 실패' : taxesLoading ? '불러오는 중' : salesTotal > 0 ? formatCompactKRW(salesTotal) : NO_SALES_LABEL}
                    description={taxesFailed
                      ? '세금계산서 목록을 다시 불러오세요'
                      : taxesLoading ? '조회 중' : salesInvoiceCount > 0 ? `매출 계산서 ${salesInvoiceCount}건 · ${estimateReference}` : estimateReference}
                    color="#8b5cf6"
                  />
                  <SummaryCard
                    icon={Receipt}
                    title="세금계산서 합계"
                    value={taxesFailed ? '조회 실패' : taxesLoading ? '불러오는 중' : formatCompactKRW(taxTotal)}
                    description={taxesFailed ? '세금계산서 목록을 다시 불러오세요' : taxesLoading ? '조회 중' : `${siteTaxes.length}건의 계산서`}
                    color="#3b82f6"
                  />
                  <SummaryCard
                    icon={ShoppingBag}
                    title="매입 합계"
                    value={purchasesFailed ? '조회 실패' : purchasesLoading ? '불러오는 중' : formatCompactKRW(purchaseTotal)}
                    description={purchasesFailed ? '매입 목록을 다시 불러오세요' : purchasesLoading ? '조회 중' : `${sitePurchases.length}건의 매입`}
                    color="#f59e0b"
                  />
                  <SummaryCard
                    icon={TrendingUp}
                    title="마진"
                    value={profitFailed ? '조회 실패' : profitLoading ? '불러오는 중' : margin === null ? '-' : formatCompactKRW(margin)}
                    description={profitFailed ? '세금계산서·매입 조회 후 산출' : profitLoading ? '조회 중' : siteMarginRateCaption(salesTotal, purchaseTotal)}
                    color={profitFailed || profitLoading || margin === null || !hasPurchaseInput(purchaseTotal) ? '#a1a1aa' : margin >= 0 ? '#22c55e' : '#ef4444'}
                  />
                </div>

                <RelationSection
                  icon={FileText}
                  title="견적서"
                  caption={estimatesFailed ? '견적서 조회 실패' : estimatesLoading ? '견적서 불러오는 중' : `선택 현장 기준 ${siteEstimates.length}건`}
                >
                  {estimatesFailed ? (
                    <ErrorState message="견적서를 불러오지 못했습니다." onRetry={estimatesRefetch} />
                  ) : estimatesLoading ? (
                    <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                      {[1, 2].map((i) => (
                        <div key={i} className="shimmer" style={{ height: 74, borderRadius: 10 }} />
                      ))}
                    </div>
                  ) : siteEstimates.length > 0 ? (
                    <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                      {siteEstimates.map((estimate) => (
                        <div
                          key={estimate.id}
                          style={{
                            padding: 14,
                            borderRadius: 10,
                            border: '1px solid var(--border)',
                            background: 'rgba(255,255,255,0.02)',
                          }}
                        >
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
                        </div>
                      ))}
                    </div>
                  ) : (
                    <EmptyRelation message="이 현장에 연결된 견적서가 아직 없습니다." />
                  )}
                </RelationSection>

                <RelationSection
                  icon={Receipt}
                  title="세금계산서"
                  caption={taxesFailed ? '세금계산서 조회 실패' : taxesLoading ? '세금계산서 불러오는 중' : `선택 현장 기준 ${siteTaxes.length}건 · 미수금 ${formatCompactKRW(unpaidTotal)}`}
                >
                  {taxesFailed ? (
                    <ErrorState message="세금계산서를 불러오지 못했습니다." onRetry={taxesRefetch} />
                  ) : taxesLoading ? (
                    <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                      {[1, 2].map((i) => (
                        <div key={i} className="shimmer" style={{ height: 74, borderRadius: 10 }} />
                      ))}
                    </div>
                  ) : siteTaxes.length > 0 ? (
                    <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                      {siteTaxes.map((invoice) => (
                        <div
                          key={invoice.id}
                          style={{
                            padding: 14,
                            borderRadius: 10,
                            border: '1px solid var(--border)',
                            background: 'rgba(255,255,255,0.02)',
                          }}
                        >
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
                              <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>합계 금액</div>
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
                                    ? `입금일 ${invoice.paymentDate}`
                                    : `잔액 ${formatKRW(remainingOf(invoice))}`}
                              </div>
                            </div>
                          </div>
                        </div>
                      ))}
                    </div>
                  ) : (
                    <EmptyRelation message="이 현장에 연결된 세금계산서가 아직 없습니다." />
                  )}
                </RelationSection>

                <RelationSection
                  icon={ShoppingBag}
                  title="공내역 / 매입 내역"
                  caption={purchasesFailed ? '매입 조회 실패' : purchasesLoading ? '매입 불러오는 중' : `선택 현장 기준 ${sitePurchases.length}건`}
                >
                  {purchasesFailed ? (
                    <ErrorState message="매입 내역을 불러오지 못했습니다." onRetry={purchasesRefetch} />
                  ) : purchasesLoading ? (
                    <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                      {[1, 2].map((i) => (
                        <div key={i} className="shimmer" style={{ height: 74, borderRadius: 10 }} />
                      ))}
                    </div>
                  ) : sitePurchases.length > 0 ? (
                    <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                      {sitePurchases.map((purchase) => (
                        <div
                          key={purchase.id}
                          style={{
                            padding: 14,
                            borderRadius: 10,
                            border: '1px solid var(--border)',
                            background: 'rgba(255,255,255,0.02)',
                          }}
                        >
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
                        </div>
                      ))}
                    </div>
                  ) : (
                    <EmptyRelation message="이 현장에 연결된 공내역 또는 매입 내역이 아직 없습니다." />
                  )}
                </RelationSection>
              </>
            ) : (
              <motion.div
                initial={{ opacity: 0, y: 8 }}
                animate={{ opacity: 1, y: 0 }}
                style={{
                  background: 'var(--bg-card)',
                  border: '1px dashed var(--border-strong)',
                  borderRadius: 12,
                  padding: '40px 28px',
                  textAlign: 'center',
                }}
              >
                <div
                  style={{
                    width: 48,
                    height: 48,
                    borderRadius: 14,
                    background: 'rgba(59,130,246,0.12)',
                    border: '1px solid rgba(59,130,246,0.2)',
                    display: 'inline-flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    marginBottom: 14,
                  }}
                >
                  <Building2 size={22} color="var(--accent)" strokeWidth={2.2} />
                </div>
                <div style={{ fontSize: 18, fontWeight: 700, color: 'var(--text-primary)', marginBottom: 8 }}>
                  선택된 현장이 없습니다
                </div>
                <div style={{ fontSize: 13, color: 'var(--text-muted)' }}>
                  검색 결과에서 현장을 하나 선택하면 관련 견적서, 세금계산서, 매입 내역을 바로 확인할 수 있습니다.
                </div>
              </motion.div>
            )}
          </div>
        </div>
      )}
    </div>
  )
}
