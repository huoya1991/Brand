import { request, downloadFile } from './http'
import type { PageResult } from './stores'

export interface GoodsRow {
  id: number
  goodsNo: string
  goodsName: string
  mode: string | null
  area: string | null
  tags: string | null
  goodsType: string
  material: string | null
  widthMm: number | null
  heightMm: number | null
  price: number | null
  unit: string
  remark: string | null
  auditStatus: string
  shelfStatus: string
  rejected: boolean
  rejectNote: string | null
  childCount: number
  firstImageUrl: string | null
  updatedAt: string
}

export interface GoodsChildView {
  id: number
  goodsNo: string
  goodsName: string
  goodsType: string
  material: string | null
  widthMm: number | null
  heightMm: number | null
  price: number | null
  unit: string
  auditStatus: string
  shelfStatus: string
}

export interface GoodsImageRow {
  id: number | null
  objectKey: string
  url: string
}

export interface GoodsImportResult {
  success: number
  failed: number
  errors: string[]
}

export interface GoodsDetail {
  id: number
  goodsNo: string
  goodsName: string
  mode: string | null
  area: string | null
  tags: string | null
  goodsType: string
  material: string | null
  craft: string | null
  factoryMaterial: string | null
  factoryCraft: string | null
  widthMm: number | null
  heightMm: number | null
  widthOp: string
  heightOp: string
  weightG: number | null
  price: number | null
  unit: string
  needInstall: boolean
  arriveExtendDays: number | null
  minQty: number | null
  superMember: boolean
  discountRate: number | null
  specialColor: string | null
  productParams: string | null
  checkCode: string | null
  ctexts: string[]
  needUpload: boolean
  remark: string | null
  belong: string | null
  auditStatus: string
  rejected: boolean
  rejectNote: string | null
  shelfStatus: string
  supplierId: number | null
  storeNos: string[]
  images: GoodsImageRow[]
  children: GoodsChildView[]
  createdAt: string
  updatedAt: string
}

export interface GoodsStats {
  total: number
  pending: number
  onShelf: number
  offShelf: number
  updatedAt: string
}

export interface GoodsOptions {
  stores: { storeNo: string; storeName: string }[]
  tags: string[]
  goodsPool: { id: number; label: string }[]
}

export interface GoodsQuery {
  page: number
  size: number
  keyword?: string
  mode?: string
  goodsType?: string
  auditStatus?: string
  shelfStatus?: string
}

export interface GoodsSavePayload {
  name: string
  mode: string | null
  area: string | null
  tags: string | null
  goodsType: string
  mat: string | null
  craft: string | null
  fmat: string | null
  fcraft: string | null
  width: number | null
  height: number | null
  widthOp: string
  heightOp: string
  weight: number | null
  price: number
  unit: string
  moq: number | null
  days: number | null
  disc: number | null
  color: string | null
  install: boolean
  superVip: boolean
  chk: boolean
  param: string | null
  belong: string | null
  ctexts: string[]
  cfile: boolean
  remark: string | null
  images: string[]
}

export function fetchGoods(params: GoodsQuery) {
  return request<PageResult<GoodsRow>>({ url: '/goods', method: 'get', params })
}

export function fetchGoodsStats() {
  return request<GoodsStats>({ url: '/goods/stats', method: 'get' })
}

export function fetchGoodsOptions() {
  return request<GoodsOptions>({ url: '/goods/options', method: 'get' })
}

export function fetchGoodsDetail(id: number) {
  return request<GoodsDetail>({ url: `/goods/${id}`, method: 'get' })
}

export function createGoods(data: GoodsSavePayload) {
  return request<number>({ url: '/goods', method: 'post', data })
}

export function updateGoods(id: number, data: GoodsSavePayload) {
  return request<void>({ url: `/goods/${id}`, method: 'put', data })
}

export function deleteGoods(id: number) {
  return request<void>({ url: `/goods/${id}`, method: 'delete' })
}

export function auditGoods(id: number, approve: boolean, rejectNote: string | null) {
  return request<void>({ url: `/goods/${id}/audit`, method: 'put', data: { approve, rejectNote } })
}

export function publishGoods(id: number) {
  return request<void>({ url: `/goods/${id}/publish`, method: 'put' })
}

export function offlineGoods(id: number) {
  return request<void>({ url: `/goods/${id}/offline`, method: 'put' })
}

export function batchPassGoods() {
  return request<number>({ url: '/goods/batch/pass', method: 'put' })
}

export function batchPublishGoods() {
  return request<number>({ url: '/goods/batch/publish', method: 'put' })
}

export function batchOfflineGoods() {
  return request<number>({ url: '/goods/batch/offline', method: 'put' })
}

export function relateGoodsStores(id: number, storeNos: string[]) {
  return request<void>({ url: `/goods/${id}/stores`, method: 'put', data: { storeNos } })
}

export function relateGoodsChildren(id: number, childIds: number[]) {
  return request<void>({ url: `/goods/${id}/children`, method: 'put', data: { childIds } })
}

export function uploadGoodsImage(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request<GoodsImageRow>({ url: '/goods/images', method: 'post', data: form })
}

export function importGoodsExcel(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request<GoodsImportResult>({ url: '/goods/import', method: 'post', data: form })
}

export function downloadGoodsTemplate() {
  return downloadFile('/goods/import/template', 'goods-import-template.xlsx')
}
