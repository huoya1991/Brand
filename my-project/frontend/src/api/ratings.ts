import { request } from './http'
import type { PageResult } from './stores'

export interface LeaderboardRow {
  supplierId: number
  supplierNo: string
  supplierName: string
  fullName: string
  score: number | null
  grade: string | null
  evalCount: number
  lastEvaluatedAt: string | null
}

export interface EvaluableOrderRow {
  orderId: number
  orderNo: string
  orderName: string
  storeNo: string
  storeName: string | null
  totalFee: number | null
  completedAt: string | null
  evalCount: number
  myEvaluated: boolean
}

export interface EvaluationRow {
  id: number
  supplierId: number
  evaluatorId: number
  evaluatorName: string | null
  evaluatorRole: string
  overallScore: number
  deliveryScore: number | null
  qualityScore: number | null
  content: string
  modifyCount: number
  createdAt: string
  updatedAt: string
  replyContent: string | null
  replyAt: string | null
}

export interface RatingSubmitPayload {
  orderId: number
  overallScore: number
  deliveryScore: number | null
  qualityScore: number | null
  content: string
}

export function fetchLeaderboard(keyword?: string) {
  return request<LeaderboardRow[]>({
    url: '/ratings/leaderboard',
    method: 'get',
    params: { keyword: keyword ?? '' }
  })
}

export function fetchSupplierOrders(supplierId: number, page: number, size: number, keyword?: string) {
  return request<PageResult<EvaluableOrderRow>>({
    url: `/ratings/suppliers/${supplierId}/orders`,
    method: 'get',
    params: { page, size, keyword: keyword ?? '' }
  })
}

export function fetchOrderEvaluations(orderId: number) {
  return request<EvaluationRow[]>({ url: `/ratings/orders/${orderId}/evaluations`, method: 'get' })
}

export function submitRating(data: RatingSubmitPayload) {
  return request<number>({ url: '/ratings', method: 'post', data })
}

export function updateRating(id: number, data: RatingSubmitPayload) {
  return request<void>({ url: `/ratings/${id}`, method: 'put', data })
}

export function replyRating(id: number, content: string) {
  return request<void>({ url: `/ratings/${id}/reply`, method: 'post', data: { content } })
}
