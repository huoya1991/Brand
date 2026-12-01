import { request } from './http'

export interface StoreRow {
  id: number
  storeNo: string
  storeName: string
  province: string | null
  city: string | null
  district: string | null
  storeStatus: string
  storeMode: string
  storeType: string | null
  franchiseType: string | null
  team: string | null
  opArea: string | null
  ownerName: string | null
  ownerPhone: string | null
  evaluatorName: string | null
  evaluatorPhone: string | null
  address: string | null
  supplierId: number | null
  supplierName: string | null
  openAt: string | null
  updatedAt: string
}

export interface PageResult<T> {
  total: number
  list: T[]
}

export interface SupplierOption {
  id: number
  name: string
}

export interface TagValue {
  id: number
  name: string
}

export interface TagGroup {
  typeId: number
  typeName: string
  tags: TagValue[]
}

export interface GoodsRef {
  id: number
  goodsNo: string
  goodsName: string
  mode: string | null
}

export interface StoreOptions {
  suppliers: SupplierOption[]
  tagGroups: TagGroup[]
  goods: GoodsRef[]
}

export interface Dimension {
  price: string | null
  door: string | null
  poster: string | null
  note: string | null
}

export interface PointImage {
  id: number
  objectKey: string
  url: string
  fileName: string
  fileSize: number
}

export interface StoreDetail {
  id: number
  storeNo: string
  storeName: string
  province: string | null
  city: string | null
  district: string | null
  storeStatus: string
  storeMode: string
  storeType: string | null
  franchiseType: string | null
  team: string | null
  opArea: string | null
  ownerName: string | null
  ownerPhone: string | null
  evaluatorName: string | null
  evaluatorPhone: string | null
  address: string | null
  supplierId: number | null
  supplierName: string | null
  renovationDays: number | null
  enterAt: string | null
  handoverAt: string | null
  openAt: string | null
  infoMsg: string | null
  dimension: Dimension
  remark: string | null
  updatedAt: string
  tagIds: number[]
  goods: GoodsRef[]
  pointImages: PointImage[]
}

export interface StoreQuery {
  page: number
  size: number
  keyword?: string
  storeStatus?: string
  storeMode?: string
  franchiseType?: string
  team?: string
  supplierId?: number | null
}

export interface StoreSavePayload {
  storeNo: string
  storeName: string
  storeStatus: string
  storeMode: string
  storeType: string | null
  franchiseType: string | null
  province: string | null
  city: string | null
  district: string | null
  team: string | null
  opArea: string | null
  ownerName: string | null
  ownerPhone: string | null
  evaluatorName: string | null
  evaluatorPhone: string | null
  address: string | null
  supplierId: number | null
  openAt: string | null
  remark: string | null
}

export interface StoreInfoPayload {
  supplierId: number | null
  renovationDays: number | null
  enterAt: string | null
  handoverAt: string | null
  openAt: string | null
  infoMsg: string | null
}

export function fetchStores(params: StoreQuery) {
  return request<PageResult<StoreRow>>({ url: '/stores', method: 'get', params })
}

export function fetchStoreOptions(userKeyword?: string) {
  return request<StoreOptions>({ url: '/stores/options', method: 'get', params: { keyword: userKeyword ?? '' } })
}

export function fetchGoodsOptions(keyword?: string) {
  return request<GoodsRef[]>({ url: '/stores/goods-options', method: 'get', params: { keyword: keyword ?? '' } })
}

export function fetchStoreDetail(id: number) {
  return request<StoreDetail>({ url: `/stores/${id}`, method: 'get' })
}

export function createStore(data: StoreSavePayload) {
  return request<number>({ url: '/stores', method: 'post', data })
}

export function updateStore(id: number, data: StoreSavePayload) {
  return request<void>({ url: `/stores/${id}`, method: 'put', data })
}

export function deleteStore(id: number) {
  return request<void>({ url: `/stores/${id}`, method: 'delete' })
}

export function saveStoreTags(id: number, tagIds: number[]) {
  return request<void>({ url: `/stores/${id}/tags`, method: 'put', data: { tagIds } })
}

export function saveStoreDimension(id: number, data: Dimension) {
  return request<void>({ url: `/stores/${id}/special-size`, method: 'put', data })
}

export function saveStoreInfo(id: number, data: StoreInfoPayload) {
  return request<void>({ url: `/stores/${id}/info`, method: 'put', data })
}

export function saveStoreGoods(id: number, goodsIds: number[]) {
  return request<void>({ url: `/stores/${id}/goods`, method: 'put', data: { goodsIds } })
}

export function uploadStorePointImage(id: number, file: File) {
  const form = new FormData()
  form.append('file', file)
  return request<PointImage>({ url: `/stores/${id}/point-images`, method: 'post', data: form })
}

export function deleteStorePointImage(id: number, imageId: number) {
  return request<void>({ url: `/stores/${id}/point-images/${imageId}`, method: 'delete' })
}
