import { request } from './http'

export interface PackageRow {
  id: number
  name: string
  tags: string[]
  teamCodes: string[]
  storeModes: string[]
  items: number
  shelf: string
  creatorName: string | null
  createdAt: string
}

export interface PackageGoodsView {
  id: number
  goodsNo: string
  goodsName: string
  goodsType: string
  mode: string | null
  material: string | null
  widthMm: number | null
  heightMm: number | null
  price: number | null
  unit: string
  parentId?: number | null
  parentName?: string | null
}

export interface PackageDetail {
  id: number
  name: string
  tags: string[]
  teamCodes: string[]
  storeModes: string[]
  shelf: string
  creatorName: string | null
  createdAt: string
  goods: PackageGoodsView[]
}

export interface PackageSavePayload {
  name: string
  tags: string[]
  teamCodes: string[]
  storeModes: string[]
  goodsIds: number[]
}

export function fetchPackages() {
  return request<PackageRow[]>({ url: '/packages', method: 'get' })
}

export function fetchPackageDetail(id: number) {
  return request<PackageDetail>({ url: `/packages/${id}`, method: 'get' })
}

export function fetchPackagePool() {
  return request<PackageGoodsView[]>({ url: '/packages/goods-pool', method: 'get' })
}

export function createPackage(data: PackageSavePayload) {
  return request<number>({ url: '/packages', method: 'post', data })
}

export function updatePackage(id: number, data: PackageSavePayload) {
  return request<void>({ url: `/packages/${id}`, method: 'put', data })
}

export function shelfPackage(id: number, on: boolean) {
  return request<void>({ url: `/packages/${id}/shelf`, method: 'put', data: { on } })
}
