import { request } from './http'
import type { PageResult } from './stores'

export interface OrderRow {
  id: number
  orderNo: string
  orderName: string
  projectType: string
  orderKind: string
  status: string
  storeNo: string
  storeName: string | null
  team: string | null
  opArea: string | null
  storeStatus: string | null
  franchiseType: string | null
  supplierId: number | null
  supplierName: string | null
  ordererName: string | null
  createdAt: string | null
  arriveDate: string | null
  materialFee: number
  shipFee: number
  totalFee: number
  reqStoreNo: string | null
  reqStoreName: string | null
  reqName: string | null
  itemCount: number
  totalQty: number
}

export interface OrderItemView {
  goodsId: number
  goodsNo: string | null
  goodsName: string | null
  widthMm: number | null
  heightMm: number | null
  unit: string | null
  price: number
  qty: number
  subtotal: number
  customText: string | null
  remark: string | null
  imageUrl: string | null
  fileUrl: string | null
}

export interface OrderDetail extends Omit<OrderRow, 'itemCount' | 'totalQty'> {
  projectName: string | null
  orderStage: string
  needInstall: number
  remark: string | null
  itemCount: number
  totalQty: number
  items: OrderItemView[]
}

export interface OrderQueryParams {
  page?: number
  size?: number
  storeKeyword?: string
  projectTypes?: string[]
  statuses?: string[]
  teams?: string[]
  franchiseTypes?: string[]
  supplierIds?: string[]
  orderKind?: string
  needInstall?: boolean
  ordererKeyword?: string
  goodsKeyword?: string
  createdFrom?: string
  createdTo?: string
}

export interface OrderSupplierOption {
  id: number
  name: string
}

export interface OrderFilterOptions {
  teams: string[]
  suppliers: OrderSupplierOption[]
}

export function fetchOrders(params: OrderQueryParams) {
  return request<PageResult<OrderRow>>({
    url: '/orders',
    method: 'get',
    params,
    paramsSerializer: { indexes: null }
  })
}

export function fetchOrderDetail(id: number) {
  return request<OrderDetail>({ url: `/orders/${id}`, method: 'get' })
}

export function fetchOrderFilterOptions() {
  return request<OrderFilterOptions>({ url: '/orders/filter-options', method: 'get' })
}

export interface OrderUpdatePayload {
  reqName?: string | null
  arriveDate?: string | null
  remark?: string | null
}

export interface OrderShipPayload {
  shipMode: 'self' | 'express'
  expressCompany?: string | null
  trackingNo?: string | null
  pickupTime?: string | null
  remark?: string | null
}

export interface OrderTrace {
  traceTime: string
  content: string
}

export interface OrderLogistics {
  id: number
  shipMode: string
  expressCompany: string | null
  trackingNo: string | null
  pickupTime: string | null
  status: string | null
  remark: string | null
  createdAt: string
  traces: OrderTrace[]
}

export interface OrderProgress {
  fromStatus: string | null
  toStatus: string
  action: string | null
  operatorName: string | null
  remark: string | null
  createdAt: string
}

export interface OrderUploadResult {
  objectKey: string
  fileName: string | null
}

export function updateOrder(id: number, payload: OrderUpdatePayload) {
  return request<void>({ url: `/orders/${id}`, method: 'put', data: payload })
}

export function deleteOrder(id: number) {
  return request<void>({ url: `/orders/${id}`, method: 'delete' })
}

export function acceptOrder(id: number) {
  return request<void>({ url: `/orders/${id}/accept`, method: 'post' })
}

export function produceOrder(id: number) {
  return request<void>({ url: `/orders/${id}/produce`, method: 'post' })
}

export function finishProduction(id: number) {
  return request<void>({ url: `/orders/${id}/production-complete`, method: 'post' })
}

export function shipOrder(id: number, payload: OrderShipPayload) {
  return request<void>({ url: `/orders/${id}/ship`, method: 'post', data: payload })
}

export function afterSaleShip(id: number, payload: OrderShipPayload) {
  return request<void>({ url: `/orders/${id}/after-sale`, method: 'post', data: payload })
}

export function signOrder(id: number) {
  return request<void>({ url: `/orders/${id}/sign`, method: 'post' })
}

export function rejectOrder(id: number, reason: string) {
  return request<void>({ url: `/orders/${id}/reject`, method: 'post', data: { reason } })
}

export function uploadReceipt(id: number, fileKey: string, fileName: string) {
  return request<void>({
    url: `/orders/${id}/receipt`,
    method: 'post',
    data: { fileKey, fileName }
  })
}

export function uploadReceiptFile(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request<OrderUploadResult>({ url: '/orders/upload', method: 'post', data: form })
}

export function fetchOrderLogistics(id: number) {
  return request<OrderLogistics[]>({ url: `/orders/${id}/logistics`, method: 'get' })
}

export function fetchOrderProgress(id: number) {
  return request<OrderProgress[]>({ url: `/orders/${id}/progress`, method: 'get' })
}
