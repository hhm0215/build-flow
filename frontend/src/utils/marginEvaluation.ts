import type { Estimate, Purchase, TaxInvoice } from '../types'
import { sumConfirmedEstimateAmount } from './estimate'

// 매출은 매출(SALES) 세금계산서 공급가액 합계(부가세 제외, 매입과 같은 기준)로만 잡는다.
// 견적 합계는 참고값일 뿐 매출이 아니다. 계산서가 없는 현장은 매출이 없으므로 "계산서 미발행"으로 보고 손익 판정에서 뺀다.
// 매입이 아직 입력되지 않은 현장은 매출이 그대로 마진처럼 보여 마진율 100%로 오해된다.
// 매입 0원은 "진짜 100% 마진"이 아니라 "데이터 미입력"으로 보고, 역시 손익 판정에서 뺀다.

export interface MarginSiteInput {
  status: string
  /** 매출 세금계산서 공급가액 합계 */
  salesAmount: number
  purchaseAmount: number
}

export interface MarginEvaluation {
  /** 판정에 쓴 현장 수 (수주 전 제외, 매출 계산서·매입이 모두 1원 이상) */
  evaluatedSiteCount: number
  /** 수주 전이 아니고 매출 계산서는 있지만 매입이 0원인 현장 수 */
  noPurchaseSiteCount: number
  /** 수주 전이 아니고 매출 계산서가 없는(공급가액 0원) 현장 수 */
  noSalesSiteCount: number
  salesAmount: number
  purchaseAmount: number
  margin: number
  /** 판정 대상이 없으면 null */
  marginRate: number | null
}

export const NO_PURCHASE_LABEL = '매입 미입력'
export const NEEDS_PURCHASE_LABEL = '매입 입력 후 계산'
export const NO_SALES_LABEL = '계산서 미발행'
export const NEEDS_SALES_LABEL = '매출 계산서 발행 후 계산'

function positive(value: number | null | undefined): boolean {
  return typeof value === 'number' && Number.isFinite(value) && value > 0
}

export function hasPurchaseInput(purchaseAmount: number | null | undefined): boolean {
  return positive(purchaseAmount)
}

/** 매출 계산서(공급가액 1원 이상)가 있는지 */
export function hasSalesInvoice(salesAmount: number | null | undefined): boolean {
  return positive(salesAmount)
}

/** 매출(SALES) 세금계산서 공급가액 합계. 매입 계산서는 더하지 않는다. */
export function sumSalesSupplyAmount(invoices: readonly Pick<TaxInvoice, 'type' | 'supplyAmount'>[]): number {
  return invoices
    .filter((invoice) => invoice.type === 'SALES')
    .reduce((sum, invoice) => sum + invoice.supplyAmount, 0)
}

/** 현장 단위 마진. 매출 계산서가 없으면 산출 대상이 아니므로 null. */
export function siteSalesMargin(salesAmount: number, purchaseAmount: number): { margin: number; marginRate: number } | null {
  if (!hasSalesInvoice(salesAmount)) return null
  const margin = salesAmount - purchaseAmount
  return { margin, marginRate: (margin / salesAmount) * 100 }
}

export interface SiteProfit {
  /** 매출 세금계산서 건수 */
  salesInvoiceCount: number
  totalSalesAmount: number
  totalPurchaseAmount: number
  /** 참고용 확정 견적 합계 — 손익 계산에 쓰지 않는다 */
  totalEstimateAmount: number
  /** 매출 계산서가 없으면 null */
  margin: number | null
  /** 매출 계산서가 없으면 null */
  marginRate: number | null
}

/**
 * 현장 상세·목록 손익. 비동기 손익 집계 대신 최신 문서 목록으로 계산한다.
 * 매출 = 매출 계산서 공급가액 합계, 마진 = 매출 − 매입, 마진율 = 마진 ÷ 매출 × 100.
 */
export function calculateSiteProfit(
  invoices: readonly TaxInvoice[],
  purchases: readonly Purchase[],
  estimates: Estimate[],
): SiteProfit {
  const salesInvoices = invoices.filter((invoice) => invoice.type === 'SALES')
  const totalSalesAmount = sumSalesSupplyAmount(salesInvoices)
  const totalPurchaseAmount = purchases.reduce((sum, purchase) => sum + purchase.totalAmount, 0)
  const result = siteSalesMargin(totalSalesAmount, totalPurchaseAmount)
  return {
    salesInvoiceCount: salesInvoices.length,
    totalSalesAmount,
    totalPurchaseAmount,
    totalEstimateAmount: sumConfirmedEstimateAmount(estimates),
    margin: result?.margin ?? null,
    marginRate: result?.marginRate ?? null,
  }
}

/**
 * 대시보드 평균 마진율·흑자 판정용 집계.
 * 서버 합계와 같이 수주 전(BIDDING) 현장은 빼고, 매출 계산서·매입이 모두 입력된 현장만 매출 가중 평균한다.
 */
export function evaluateMargin(sites: readonly MarginSiteInput[]): MarginEvaluation {
  let evaluatedSiteCount = 0
  let noPurchaseSiteCount = 0
  let noSalesSiteCount = 0
  let salesAmount = 0
  let purchaseAmount = 0

  for (const site of sites) {
    if (site.status === 'BIDDING') continue
    if (!hasSalesInvoice(site.salesAmount)) {
      noSalesSiteCount += 1
      continue
    }
    if (!hasPurchaseInput(site.purchaseAmount)) {
      noPurchaseSiteCount += 1
      continue
    }
    evaluatedSiteCount += 1
    salesAmount += site.salesAmount
    purchaseAmount += site.purchaseAmount
  }

  const margin = salesAmount - purchaseAmount
  return {
    evaluatedSiteCount,
    noPurchaseSiteCount,
    noSalesSiteCount,
    salesAmount,
    purchaseAmount,
    margin,
    marginRate: salesAmount > 0 ? (margin / salesAmount) * 100 : null,
  }
}

export function evaluationBasisCaption(evaluation: MarginEvaluation): string {
  return `계산서·매입 입력된 ${evaluation.evaluatedSiteCount}개 현장 기준`
}

/** 판정에서 뺀 현장 안내. 뺀 현장이 없으면 빈 문자열. */
export function evaluationExclusionCaption(evaluation: MarginEvaluation): string {
  const parts: string[] = []
  if (evaluation.noSalesSiteCount > 0) parts.push(`${NO_SALES_LABEL} ${evaluation.noSalesSiteCount}곳`)
  if (evaluation.noPurchaseSiteCount > 0) parts.push(`${NO_PURCHASE_LABEL} ${evaluation.noPurchaseSiteCount}곳`)
  return parts.length ? `${parts.join(', ')} 제외` : ''
}

/** 판정 대상이 없을 때 다음 할 일 안내. 계산서는 있는데 매입만 없으면 매입 입력을, 아니면 계산서 발행을 안내한다. */
export function evaluationPendingCaption(evaluation: MarginEvaluation): string {
  return evaluation.noPurchaseSiteCount > 0 ? NEEDS_PURCHASE_LABEL : NEEDS_SALES_LABEL
}

/** 현장 단위 마진 카드 보조 문구 (현장 상세·목록) */
export function siteMarginRateCaption(salesAmount: number, purchaseAmount: number): string {
  const result = siteSalesMargin(salesAmount, purchaseAmount)
  if (!result) return NO_SALES_LABEL
  if (!hasPurchaseInput(purchaseAmount)) return `${NO_PURCHASE_LABEL} · ${NEEDS_PURCHASE_LABEL}`
  return `마진율 ${result.marginRate.toFixed(1)}%`
}
