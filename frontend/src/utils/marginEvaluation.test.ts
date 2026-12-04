import { describe, expect, it } from 'vitest'
import type { Estimate, Purchase, TaxInvoice } from '../types'
import {
  calculateSiteProfit,
  evaluateMargin,
  evaluationBasisCaption,
  evaluationExclusionCaption,
  evaluationPendingCaption,
  hasPurchaseInput,
  hasSalesInvoice,
  siteMarginRateCaption,
  siteSalesMargin,
  sumSalesSupplyAmount,
} from './marginEvaluation'

describe('hasPurchaseInput / hasSalesInvoice', () => {
  it('1원 이상만 입력으로 본다', () => {
    for (const check of [hasPurchaseInput, hasSalesInvoice]) {
      expect(check(1)).toBe(true)
      expect(check(0)).toBe(false)
      expect(check(-100)).toBe(false)
      expect(check(Number.NaN)).toBe(false)
      expect(check(null)).toBe(false)
      expect(check(undefined)).toBe(false)
    }
  })
})

describe('sumSalesSupplyAmount', () => {
  it('매출 계산서 공급가액만 더하고 세액·매입 계산서는 뺀다', () => {
    const invoices = [
      { type: 'SALES', supplyAmount: 1_000, taxAmount: 100, totalAmount: 1_100 },
      { type: 'SALES', supplyAmount: 500.5, taxAmount: 50, totalAmount: 550.5 },
      { type: 'PURCHASE', supplyAmount: 9_000, taxAmount: 900, totalAmount: 9_900 },
    ] as TaxInvoice[]
    expect(sumSalesSupplyAmount(invoices)).toBe(1_500.5)
    expect(sumSalesSupplyAmount([])).toBe(0)
  })
})

describe('siteSalesMargin', () => {
  it('매출 계산서가 없으면 산출하지 않는다', () => {
    expect(siteSalesMargin(0, 300)).toBeNull()
  })

  it('마진 = 매출 − 매입, 마진율 = 마진 ÷ 매출 × 100', () => {
    expect(siteSalesMargin(1_000, 250)).toEqual({ margin: 750, marginRate: 75 })
    expect(siteSalesMargin(1_000, 1_500)).toEqual({ margin: -500, marginRate: -50 })
  })
})

describe('calculateSiteProfit', () => {
  const estimates = [
    { status: 'DRAFT', totalAmount: 900_000 },
    { status: 'CONFIRMED', totalAmount: 200_000 },
  ] as Estimate[]
  const purchases = [{ totalAmount: 50_000 }] as Purchase[]

  it('확정 견적이 아니라 매출 계산서 공급가액으로 매출·마진을 계산하고 견적 합계는 참고로만 둔다', () => {
    const invoices = [
      { type: 'SALES', supplyAmount: 100_000, taxAmount: 10_000, totalAmount: 110_000 },
      { type: 'PURCHASE', supplyAmount: 40_000, taxAmount: 4_000, totalAmount: 44_000 },
    ] as TaxInvoice[]

    expect(calculateSiteProfit(invoices, purchases, estimates)).toEqual({
      salesInvoiceCount: 1,
      totalSalesAmount: 100_000,
      totalPurchaseAmount: 50_000,
      totalEstimateAmount: 200_000,
      margin: 50_000,
      marginRate: 50,
    })
  })

  it('매출 계산서가 없으면 견적이 있어도 마진을 산출하지 않는다', () => {
    const result = calculateSiteProfit([], purchases, estimates)
    expect(result.totalSalesAmount).toBe(0)
    expect(result.totalEstimateAmount).toBe(200_000)
    expect(result.margin).toBeNull()
    expect(result.marginRate).toBeNull()
  })
})

describe('evaluateMargin', () => {
  it('계산서는 있고 매입 0원인 현장은 판정에서 빼고 매입 미입력 현장 수로 센다', () => {
    const result = evaluateMargin([
      { status: 'COMPLETED', salesAmount: 1_000, purchaseAmount: 0 },
      { status: 'IN_PROGRESS', salesAmount: 2_000, purchaseAmount: 0 },
    ])
    expect(result.evaluatedSiteCount).toBe(0)
    expect(result.noPurchaseSiteCount).toBe(2)
    expect(result.noSalesSiteCount).toBe(0)
    expect(result.marginRate).toBeNull()
    expect(evaluationPendingCaption(result)).toBe('매입 입력 후 계산')
  })

  it('계산서 미발행 현장은 매입이 있어도 판정·합계에서 빼고 따로 센다', () => {
    const result = evaluateMargin([
      { status: 'IN_PROGRESS', salesAmount: 0, purchaseAmount: 300 },
      { status: 'COMPLETED', salesAmount: 0, purchaseAmount: 0 },
    ])
    expect(result.evaluatedSiteCount).toBe(0)
    expect(result.noSalesSiteCount).toBe(2)
    expect(result.noPurchaseSiteCount).toBe(0)
    expect(result.salesAmount).toBe(0)
    expect(result.purchaseAmount).toBe(0)
    expect(result.marginRate).toBeNull()
    expect(evaluationPendingCaption(result)).toBe('매출 계산서 발행 후 계산')
  })

  it('계산서·매입 입력 현장만 매출 가중 평균한다', () => {
    const result = evaluateMargin([
      { status: 'COMPLETED', salesAmount: 1_000, purchaseAmount: 800 },
      { status: 'SETTLING', salesAmount: 3_000, purchaseAmount: 1_200 },
      { status: 'COMPLETED', salesAmount: 5_000, purchaseAmount: 0 },
      { status: 'IN_PROGRESS', salesAmount: 0, purchaseAmount: 700 },
    ])
    expect(result.evaluatedSiteCount).toBe(2)
    expect(result.noPurchaseSiteCount).toBe(1)
    expect(result.noSalesSiteCount).toBe(1)
    expect(result.salesAmount).toBe(4_000)
    expect(result.purchaseAmount).toBe(2_000)
    expect(result.margin).toBe(2_000)
    expect(result.marginRate).toBe(50)
    expect(evaluationBasisCaption(result)).toBe('계산서·매입 입력된 2개 현장 기준')
    expect(evaluationExclusionCaption(result)).toBe('계산서 미발행 1곳, 매입 미입력 1곳 제외')
  })

  it('수주 전 현장은 계산서·매입이 있어도 판정과 미발행 집계에서 모두 뺀다', () => {
    const result = evaluateMargin([
      { status: 'BIDDING', salesAmount: 1_000, purchaseAmount: 500 },
      { status: 'BIDDING', salesAmount: 0, purchaseAmount: 0 },
      { status: 'IN_PROGRESS', salesAmount: 1_000, purchaseAmount: 1_500 },
    ])
    expect(result.evaluatedSiteCount).toBe(1)
    expect(result.noPurchaseSiteCount).toBe(0)
    expect(result.noSalesSiteCount).toBe(0)
    expect(result.margin).toBe(-500)
    expect(result.marginRate).toBe(-50)
    expect(evaluationExclusionCaption(result)).toBe('')
  })

  it('구버전 응답처럼 salesAmount가 없으면 계산서 미발행으로 본다', () => {
    const result = evaluateMargin([
      { status: 'IN_PROGRESS', purchaseAmount: 500 } as unknown as { status: string; salesAmount: number; purchaseAmount: number },
    ])
    expect(result.noSalesSiteCount).toBe(1)
    expect(result.marginRate).toBeNull()
  })

  it('빈 목록은 판정 대상이 없다', () => {
    expect(evaluateMargin([]).marginRate).toBeNull()
  })
})

describe('siteMarginRateCaption', () => {
  it('계산서가 없으면 미발행, 매입이 없으면 미입력, 둘 다 있으면 매출 기준 마진율', () => {
    expect(siteMarginRateCaption(0, 0)).toBe('계산서 미발행')
    expect(siteMarginRateCaption(0, 500)).toBe('계산서 미발행')
    expect(siteMarginRateCaption(1_000, 0)).toBe('매입 미입력 · 매입 입력 후 계산')
    expect(siteMarginRateCaption(1_000, 250)).toBe('마진율 75.0%')
  })
})
