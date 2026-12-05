import { useMemo, useState } from 'react'
import { motion } from 'motion/react'
import { Receipt, Plus, Wallet, Pencil, Trash2 } from 'lucide-react'
import SiteNameCell from '../../components/SiteNameCell'
import PageHeader from '../../components/PageHeader'
import FilterBar from '../../components/filters/FilterBar'
import FilterSearch from '../../components/filters/FilterSearch'
import FilterSelect from '../../components/filters/FilterSelect'
import FilterDateRange from '../../components/filters/FilterDateRange'
import FilterAmountRange from '../../components/filters/FilterAmountRange'
import { FilterSchema } from '../../hooks/useFilterParams'
import { useListFilters } from '../../hooks/useListFilters'
import { useTaxes } from '../../api/taxes.api'
import { usePurchases } from '../../api/purchases.api'
import { useSites } from '../../api/sites.api'
import type { Purchase, TaxInvoice, TaxInvoiceType, TaxPaymentStatus } from '../../types'
import TaxPaymentsModal from './TaxPaymentsModal'
import TaxEditModal from './TaxEditModal'
import TaxDeleteModal from './TaxDeleteModal'
import TaxCreateModal from './TaxCreateModal'
import TaxSiteAssign from './TaxSiteAssign'
import PurchaseCreateModal from '../purchase/PurchaseCreateModal'
import PurchaseEditModal from '../purchase/PurchaseEditModal'
import PurchaseDeleteModal from '../purchase/PurchaseDeleteModal'
import { buildSiteDisplayMap } from '../../utils/siteName'
import { compareDocumentDatesDesc } from '../../utils/documentDate'
import { PAYMENT_STATUS_META, hasActivePayment, paymentStatusOf, remainingOf } from '../../utils/taxPayment'

type PaymentStatus = TaxPaymentStatus

const PAYMENT_OPTIONS = [
  { value: 'PAID' as const, label: PAYMENT_STATUS_META.PAID.label, color: PAYMENT_STATUS_META.PAID.color },
  { value: 'PARTIAL' as const, label: PAYMENT_STATUS_META.PARTIAL.label, color: PAYMENT_STATUS_META.PARTIAL.color },
  { value: 'UNPAID' as const, label: PAYMENT_STATUS_META.UNPAID.label, color: PAYMENT_STATUS_META.UNPAID.color },
] as const

interface TaxFilters {
  q: string
  type: TaxInvoiceType
  payment: PaymentStatus
  startDate: string
  endDate: string
  minAmount: number
  maxAmount: number
}

const FILTER_SCHEMA: FilterSchema = {
  q: { type: 'string' },
  type: { type: 'enum', values: ['SALES', 'PURCHASE'] },
  payment: { type: 'enum', values: ['PAID', 'PARTIAL', 'UNPAID'] },
  startDate: { type: 'date' },
  endDate: { type: 'date' },
  minAmount: { type: 'number' },
  maxAmount: { type: 'number' },
}

export default function TaxListPage() {
  const { data, isLoading, isError, refetch } = useTaxes()
  const { data: purchases, isLoading: purchasesLoading, isError: purchasesError, refetch: refetchPurchases } = usePurchases()
  const { data: sites } = useSites()
  const siteDisplay = useMemo(() => buildSiteDisplayMap(sites), [sites])
  const [modalOpen, setModalOpen] = useState(false)
  const [purchaseCreateOpen, setPurchaseCreateOpen] = useState(false)
  const [editingPurchase, setEditingPurchase] = useState<Purchase | null>(null)
  const [deletingPurchase, setDeletingPurchase] = useState<Purchase | null>(null)
  // 입금 기록·취소 뒤 목록이 다시 조회되면 모달도 최신 잔액을 보도록 ID로 보관한다.
  const [paymentInvoiceId, setPaymentInvoiceId] = useState<number | null>(null)
  const [editingInvoice, setEditingInvoice] = useState<TaxInvoice | null>(null)
  const [deletingInvoice, setDeletingInvoice] = useState<TaxInvoice | null>(null)
  const invoices = useMemo(() => [...(data ?? [])].sort((a, b) => compareDocumentDatesDesc(a.issueDate, b.issueDate)), [data])

  const { filters, setFilters, filtered, activeCount, resetFilters } =
    useListFilters({
      schema: FILTER_SCHEMA,
      items: invoices,
      groups: [
        ['startDate', 'endDate'],
        ['minAmount', 'maxAmount'],
      ],
      filterFn: (inv, f: Partial<TaxFilters>, rawQ) => {
        const q = rawQ.trim().toLowerCase()
        if (q && !(inv.counterparty ?? '').toLowerCase().includes(q)) return false
        if (f.type && inv.type !== f.type) return false
        // 입금 상태는 매출만 해당한다(매입은 수금 대상 아님).
        if (f.payment && paymentStatusOf(inv) !== f.payment) return false
        const dateKey = inv.issueDate?.slice(0, 10) ?? ''
        if ((f.startDate || f.endDate) && !dateKey) return false
        if (f.startDate && dateKey < f.startDate) return false
        if (f.endDate && dateKey > f.endDate) return false
        if (f.minAmount != null && inv.totalAmount < f.minAmount) return false
        if (f.maxAmount != null && inv.totalAmount > f.maxAmount) return false
        return true
      },
    })

  const unpaidInvoices = filtered.filter((t) => remainingOf(t) > 0)
  const unpaidTotal = unpaidInvoices.reduce((sum, t) => sum + remainingOf(t), 0)
  const unpaidCount = unpaidInvoices.length
  const paymentInvoice = paymentInvoiceId == null ? null : invoices.find((t) => t.id === paymentInvoiceId) ?? null
  // 지출은 계산서와 구분해 같은 화면에 표시한다. 손익은 기존 매입 원가만 사용한다.
  const importedPurchases = useMemo(() => {
    if (filters.type === 'SALES' || filters.payment) return []
    const q = (filters.q ?? '').trim().toLowerCase()
    return (purchases ?? []).filter((purchase) => {
      if (q && !`${purchase.supplier ?? ''} ${purchase.itemName}`.toLowerCase().includes(q)) return false
      const date = purchase.purchaseDate ?? ''
      if ((filters.startDate || filters.endDate) && !date) return false
      if (filters.startDate && date < filters.startDate) return false
      if (filters.endDate && date > filters.endDate) return false
      if (filters.minAmount != null && purchase.totalAmount < filters.minAmount) return false
      if (filters.maxAmount != null && purchase.totalAmount > filters.maxAmount) return false
      return true
    }).sort((a, b) => compareDocumentDatesDesc(a.purchaseDate, b.purchaseDate))
  }, [purchases, filters])

  const rows = [
    ...filtered.map((invoice) => ({ kind: 'invoice' as const, invoice })),
    ...importedPurchases.map((purchase) => ({ kind: 'purchase' as const, purchase })),
  ].sort((a, b) => compareDocumentDatesDesc(
    a.kind === 'invoice' ? a.invoice.issueDate : a.purchase.purchaseDate,
    b.kind === 'invoice' ? b.invoice.issueDate : b.purchase.purchaseDate,
  ))

  return (
    <div>
      <PageHeader
        icon={Receipt}
        title="세금계산서"
        description="발행일 최신순 · 날짜 미입력 자료는 맨 뒤에 표시"
        action={
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {filters.type !== 'SALES' && <button type="button" onClick={() => setPurchaseCreateOpen(true)}
            style={{ padding: '8px 14px', border: '1px solid var(--border)', borderRadius: 8, background: 'var(--bg-card)', color: 'var(--text-primary)', cursor: 'pointer' }}>지출 등록</button>}
          <motion.button
            whileHover={{ scale: 1.02 }}
            whileTap={{ scale: 0.98 }}
            onClick={() => setModalOpen(true)}
            style={{
              display: 'flex', alignItems: 'center', gap: 6,
              padding: '8px 16px',
              background: 'var(--accent-gradient)',
              border: 'none', borderRadius: 'var(--radius-sm)',
              color: 'white', fontSize: 13, fontWeight: 600, cursor: 'pointer',
              boxShadow: '0 0 16px rgba(59,130,246,0.2)',
            }}
          >
            <Plus size={14} strokeWidth={2.5} />
            세금계산서 등록
          </motion.button>
          </div>
        }
      />

      <div role="group" aria-label="계산서 구분" style={{ display: 'flex', gap: 8, marginBottom: 16 }}>
        {([['전체', undefined], ['매출', 'SALES'], ['매입', 'PURCHASE']] as const).map(([label, value]) => (
          <button key={label} type="button" aria-pressed={filters.type === value}
            onClick={() => setFilters({ type: value, ...(value === 'PURCHASE' ? { payment: undefined } : {}) })}
            style={{ padding: '8px 18px', cursor: 'pointer', borderRadius: 8, fontWeight: 600, fontSize: 13, border: filters.type === value ? '1px solid var(--accent)' : '1px solid var(--border)', background: filters.type === value ? 'rgba(59,130,246,0.16)' : 'var(--bg-card)', color: filters.type === value ? 'var(--accent)' : 'var(--text-secondary)' }}>
            {label}
          </button>
        ))}
      </div>

      <FilterBar activeCount={activeCount} onReset={resetFilters}>
        <FilterSearch
          value={filters.q ?? ''}
          onChange={(v) => setFilters({ q: v })}
          placeholder="거래처, 품목 검색"
        />
        <FilterSelect<PaymentStatus>
          placeholder="입금 상태"
          value={filters.payment}
          options={PAYMENT_OPTIONS}
          onChange={(v) => setFilters({ payment: v })}
        />
        <FilterDateRange
          startDate={filters.startDate}
          endDate={filters.endDate}
          onChange={(range) =>
            setFilters({ startDate: range.startDate ?? '', endDate: range.endDate ?? '' })
          }
        />
        <FilterAmountRange
          minAmount={filters.minAmount}
          maxAmount={filters.maxAmount}
          onChange={(range) =>
            setFilters({ minAmount: range.minAmount, maxAmount: range.maxAmount })
          }
        />
      </FilterBar>

      {!isLoading && !isError && unpaidTotal > 0 && (
        <motion.div
          initial={{ opacity: 0, y: -8 }}
          animate={{ opacity: 1, y: 0 }}
          style={{
            background: 'rgba(239,68,68,0.06)',
            border: '1px solid rgba(239,68,68,0.2)',
            borderRadius: 10,
            padding: '12px 20px',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            marginBottom: 12,
          }}
        >
          <span style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
            {activeCount > 0 ? `필터 결과 미수금 (${unpaidCount}건)` : `미수금 합계 (${unpaidCount}건)`}
          </span>
          <span style={{ fontSize: 18, fontWeight: 700, color: '#ef4444', letterSpacing: '-0.03em' }}>
            ₩{unpaidTotal.toLocaleString('ko-KR')}
          </span>
        </motion.div>
      )}

      {isError && (
        <p role="alert" style={{ color: 'var(--danger)', marginBottom: 12 }}>
          세금계산서를 불러오지 못했습니다. 다른 자료는 표시됩니다.{' '}
          <button type="button" onClick={() => void refetch()}>세금계산서 다시 불러오기</button>
        </p>
      )}
      {isLoading && rows.length > 0 && (
        <p role="status" style={{ color: 'var(--text-secondary)', marginBottom: 12 }}>세금계산서를 불러오는 중입니다.</p>
      )}
      {filters.type !== 'SALES' && !filters.payment && purchasesError && (
        <p role="alert" style={{ color: 'var(--danger)', marginBottom: 12 }}>
          매입·지출을 불러오지 못했습니다. 다른 자료는 표시됩니다.{' '}
          <button type="button" onClick={() => void refetchPurchases()}>매입·지출 다시 불러오기</button>
        </p>
      )}
      {filters.type !== 'SALES' && !filters.payment && purchasesLoading && (
        <p role="status" style={{ color: 'var(--text-secondary)', marginBottom: 12 }}>매입 자료를 불러오는 중입니다.</p>
      )}
      {importedPurchases.length > 0 && (
        <p style={{ color: 'var(--text-secondary)', fontSize: 13, margin: '0 0 12px' }}>
          매입 계산서와 지출을 함께 표시합니다. 연결된 지출은 원가 내역이며 계산서와 따로 합산하지 않습니다.
          {importedPurchases.some((purchase) => purchase.memo?.includes('[가져오기 매입 sha256:')) && ' 가져온 자료의 세액과 합계는 원본 확인이 필요합니다.'}
          {(filters.minAmount != null || filters.maxAmount != null) && ' 금액 필터는 계산서 합계와 지출 금액을 각각 기준으로 합니다.'}
        </p>
      )}

      {isLoading && rows.length === 0 ? (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          {[1, 2, 3].map((i) => (
            <div key={i} className="shimmer" style={{ height: 64, borderRadius: 10 }} />
          ))}
        </div>
      ) : rows.length === 0 ? (
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          style={{
            textAlign: 'center',
            padding: '48px 0',
            color: 'var(--text-muted)',
            fontSize: 14,
          }}
        >
          {isError || (purchasesError && filters.type !== 'SALES' && !filters.payment) ? '일부 자료를 확인할 수 없습니다. 위의 다시 불러오기 버튼을 눌러 주세요.' : purchasesLoading && filters.type !== 'SALES' && !filters.payment ? '매입 자료를 불러오는 중입니다.' : activeCount > 0 ? '필터 조건에 맞는 자료가 없습니다.' : '등록된 자료가 없습니다.'}
        </motion.div>
      ) : (
        <motion.div
          className="bf-table-wrap"
          style={{ background: 'var(--bg-card)', border: '1px solid var(--border)', borderRadius: 12, overflowX: 'auto', overflowY: 'hidden' }}
        >
          <table className="bf-list-table bf-list-table--sticky bf-tax-table" style={{ width: '100%', borderCollapse: 'collapse' }}>
            <thead>
              <tr style={{ borderBottom: '1px solid var(--border)' }}>
                {['구분', '현장', '거래처', '발행일', '공급가 / 지출액', '세액', '합계', '입금 상태', '처리'].map((h) => (
                  <th key={h} style={{
                    padding: '11px 20px', textAlign: 'left',
                    fontSize: 11, fontWeight: 600, color: 'var(--text-muted)',
                    letterSpacing: '0.05em', textTransform: 'uppercase',
                  }}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {rows.map((entry, i) => {
                if (entry.kind === 'purchase') {
                  const purchase = entry.purchase
                  const imported = purchase.memo?.includes('[가져오기 매입 sha256:') ?? false
                  return (
                    <tr className="bf-tax-imported" key={`purchase:${purchase.id}`} style={{ borderBottom: i < rows.length - 1 ? '1px solid var(--border)' : 'none' }}>
                      <td style={{ padding: '14px 20px' }}><span style={{ fontSize: 11, fontWeight: 600, padding: '3px 8px', borderRadius: 20, background: 'rgba(239,68,68,0.1)', color: '#ef4444', border: '1px solid rgba(239,68,68,0.2)' }}>{purchase.evidenceTaxInvoiceId != null ? '원가' : imported ? '매입' : '지출'}</span></td>
                      <td style={{ padding: '14px 20px', fontSize: 13, color: 'var(--text-muted)' }}>{purchase.siteId == null ? '—' : <SiteNameCell site={siteDisplay(purchase.siteId)} />}</td>
                      <td style={{ padding: '14px 20px', fontSize: 13, color: 'var(--text-primary)', fontWeight: 500 }}>
                        {purchase.supplier ?? '거래처 미입력'}
                        <div style={{ color: 'var(--text-muted)', fontSize: 11, fontWeight: 400, marginTop: 4 }}>{purchase.itemName} · {purchase.evidenceTaxInvoiceId != null ? `계산서 #${purchase.evidenceTaxInvoiceId} 연결된 원가` : imported ? '가져온 자료 · 상호 확인 필요' : '지출 내역'}</div>
                      </td>
                      <td style={{ padding: '14px 20px', fontSize: 12, color: 'var(--text-muted)', whiteSpace: 'nowrap' }}>{purchase.purchaseDate ?? '날짜 미입력'}</td>
                      <td style={{ padding: '14px 20px', fontSize: 13, color: 'var(--text-secondary)' }}>₩{purchase.totalAmount.toLocaleString('ko-KR')}</td>
                      <td style={{ padding: '14px 20px', fontSize: 12, color: 'var(--text-muted)' }}>{imported ? '확인 필요' : '—'}</td>
                      <td style={{ padding: '14px 20px', fontSize: 12, color: 'var(--text-muted)' }}>{imported ? '확인 필요' : '—'}</td>
                      <td style={{ padding: '14px 20px', color: 'var(--text-muted)' }}>—</td>
                      <td style={{ padding: '14px 20px' }}>
                        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                          <button type="button" aria-label={`${purchase.id}번 지출 수정`} onClick={() => setEditingPurchase(purchase)} style={{ padding: '4px 8px', borderRadius: 6, border: '1px solid rgba(59,130,246,0.2)', background: 'rgba(59,130,246,0.1)', color: '#60a5fa', cursor: 'pointer' }}>수정</button>
                          <button type="button" aria-label={`${purchase.id}번 지출 삭제`} onClick={() => setDeletingPurchase(purchase)} style={{ padding: '4px 8px', borderRadius: 6, border: '1px solid rgba(239,68,68,0.2)', background: 'rgba(239,68,68,0.1)', color: '#f87171', cursor: 'pointer' }}>삭제</button>
                        </div>
                      </td>
                    </tr>
                  )
                }
                const inv = entry.invoice
                return (
                <motion.tr
                  key={`tax:${inv.id}`}
                  initial={{ opacity: 0, x: -8 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: Math.min(i, 9) * 0.03 }}
                  style={{ borderBottom: i < rows.length - 1 ? '1px solid var(--border)' : 'none' }}
                  onMouseEnter={(e) => { (e.currentTarget as HTMLElement).style.background = 'rgba(255,255,255,0.03)' }}
                  onMouseLeave={(e) => { (e.currentTarget as HTMLElement).style.background = 'transparent' }}
                >
                  <td style={{ padding: '14px 20px' }}>
                    <span style={{
                      fontSize: 11, fontWeight: 600, padding: '3px 8px',
                      borderRadius: 20,
                      background: inv.type === 'SALES' ? 'rgba(34,197,94,0.1)' : 'rgba(239,68,68,0.1)',
                      color: inv.type === 'SALES' ? '#22c55e' : '#ef4444',
                      border: `1px solid ${inv.type === 'SALES' ? 'rgba(34,197,94,0.2)' : 'rgba(239,68,68,0.2)'}`,
                    }}>
                      {inv.type === 'SALES' ? '매출' : '매입'}
                    </span>
                  </td>
                  <td style={{ padding: '14px 20px', fontSize: 13 }}>
                    {inv.siteId == null ? <TaxSiteAssign invoiceId={inv.id} /> : <SiteNameCell site={siteDisplay(inv.siteId)} />}
                  </td>
                  <td style={{ padding: '14px 20px', fontSize: 13, color: 'var(--text-primary)', fontWeight: 500 }}>
                    {inv.counterparty ?? '-'}
                  </td>
                  <td style={{ padding: '14px 20px', fontSize: 12, color: 'var(--text-muted)', whiteSpace: 'nowrap' }}>
                    {inv.issueDate || '날짜 미입력'}
                  </td>
                  <td style={{ padding: '14px 20px', fontSize: 13, color: 'var(--text-secondary)' }}>
                    ₩{inv.supplyAmount.toLocaleString('ko-KR')}
                  </td>
                  <td style={{ padding: '14px 20px', fontSize: 13, color: 'var(--text-secondary)' }}>
                    ₩{inv.taxAmount.toLocaleString('ko-KR')}
                  </td>
                  <td style={{ padding: '14px 20px', fontSize: 13, color: 'var(--text-primary)', fontWeight: 600 }}>
                    ₩{inv.totalAmount.toLocaleString('ko-KR')}
                  </td>
                  <td style={{ padding: '14px 20px' }}>
                    <PaymentBadge invoice={inv} />
                  </td>
                  <td style={{ padding: '14px 20px' }}>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      {inv.type === 'SALES' && (
                        <motion.button
                          whileHover={{ scale: 1.05 }} whileTap={{ scale: 0.95 }}
                          onClick={() => setPaymentInvoiceId(inv.id)} aria-label={`${inv.id}번 세금계산서 입금 관리`}
                          style={{ display: 'flex', alignItems: 'center', gap: 4, fontSize: 11, fontWeight: 600, padding: '4px 10px', borderRadius: 6, background: 'rgba(34,197,94,0.1)', border: '1px solid rgba(34,197,94,0.2)', color: '#22c55e', cursor: 'pointer' }}
                        >
                          <Wallet size={11} strokeWidth={2.5} /> 입금
                        </motion.button>
                      )}
                      {!hasActivePayment(inv) && (
                        <>
                          <motion.button
                            whileHover={{ scale: 1.05 }} whileTap={{ scale: 0.95 }}
                            onClick={() => setEditingInvoice(inv)} aria-label={`${inv.id}번 세금계산서 수정`}
                            style={{ display: 'flex', alignItems: 'center', gap: 4, fontSize: 11, padding: '4px 8px', borderRadius: 6, background: 'rgba(59,130,246,0.1)', border: '1px solid rgba(59,130,246,0.2)', color: '#60a5fa', cursor: 'pointer' }}
                          >
                            <Pencil size={11} /> 수정
                          </motion.button>
                          <motion.button
                            whileHover={{ scale: 1.05 }} whileTap={{ scale: 0.95 }}
                            onClick={() => setDeletingInvoice(inv)} aria-label={`${inv.id}번 세금계산서 삭제`}
                            style={{ display: 'flex', alignItems: 'center', gap: 4, fontSize: 11, padding: '4px 8px', borderRadius: 6, background: 'rgba(239,68,68,0.1)', border: '1px solid rgba(239,68,68,0.2)', color: '#f87171', cursor: 'pointer' }}
                          >
                            <Trash2 size={11} /> 삭제
                          </motion.button>
                        </>
                      )}
                      {hasActivePayment(inv) && (
                        <span style={{ color: 'var(--text-secondary)', fontSize: 12 }}>
                          입금 내역이 있어 수정·삭제할 수 없습니다. 입금 버튼에서 확인하세요.
                        </span>
                      )}
                    </div>
                  </td>
                </motion.tr>
                )
              })}
            </tbody>
          </table>
        </motion.div>
      )}

      {modalOpen && <TaxCreateModal onClose={() => setModalOpen(false)} />}
      {purchaseCreateOpen && <PurchaseCreateModal onClose={() => setPurchaseCreateOpen(false)} />}
      {editingPurchase && <PurchaseEditModal purchase={editingPurchase} onClose={() => setEditingPurchase(null)} />}
      {deletingPurchase && <PurchaseDeleteModal purchase={deletingPurchase} onClose={() => setDeletingPurchase(null)} />}
      {paymentInvoice && (
        <TaxPaymentsModal
          invoice={paymentInvoice}
          onClose={() => setPaymentInvoiceId(null)}
        />
      )}
      {editingInvoice && (
        <TaxEditModal invoice={editingInvoice} onClose={() => setEditingInvoice(null)} />
      )}
      {deletingInvoice && (
        <TaxDeleteModal invoice={deletingInvoice} onClose={() => setDeletingInvoice(null)} />
      )}
    </div>
  )
}

function PaymentBadge({ invoice }: { invoice: TaxInvoice }) {
  const status = paymentStatusOf(invoice)
  if (status == null) {
    return <span style={{ fontSize: 12, color: 'var(--text-muted)' }}>-</span>
  }
  const meta = PAYMENT_STATUS_META[status]
  return (
    <div>
      <span style={{
        fontSize: 11, fontWeight: 600, padding: '3px 8px',
        borderRadius: 20,
        background: `${meta.color}1a`,
        color: meta.color,
        border: `1px solid ${meta.color}33`,
      }}>
        {meta.label}
      </span>
      {status === 'PARTIAL' && (
        <div style={{ fontSize: 11, color: 'var(--text-muted)', marginTop: 4 }}>
          잔액 ₩{remainingOf(invoice).toLocaleString('ko-KR')}
        </div>
      )}
    </div>
  )
}
