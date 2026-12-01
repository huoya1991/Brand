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
