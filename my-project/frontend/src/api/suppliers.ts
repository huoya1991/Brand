import { request } from './http'
import type { PageResult } from './stores'

export interface SupplierRow {
  id: number
  supplierNo: string
  fullName: string
  shortName: string
  category: string | null
  contactName: string | null
  contactPhone: string | null
  coopStatus: string
  coopStart: string | null
  coopEnd: string | null
  enabled: boolean
  score: number | null
  grade: string | null
  address: string | null
  updatedAt: string
}

export interface SupplierDetail {
  id: number
  supplierNo: string
  fullName: string
  shortName: string
  category: string | null
  contactName: string | null
  contactPhone: string | null
  address: string | null
  coopStatus: string
  coopStart: string | null
  coopEnd: string | null
  enabled: boolean
  score: number | null
  grade: string | null
  licenseKey: string | null
  remark: string | null
  createdAt: string
  updatedAt: string
}

export interface SupplierQuery {
  page: number
  size: number
  keyword?: string
  category?: string
  coopStatus?: string
  enabled?: boolean | null
}

export interface SupplierSavePayload {
  fullName: string
  shortName: string
  category: string | null
  contactName: string | null
  contactPhone: string | null
  address: string | null
  coopStatus: string
  coopStart: string | null
  coopEnd: string | null
  licenseKey: string | null
  remark: string | null
}

export function fetchSuppliers(params: SupplierQuery) {
  return request<PageResult<SupplierRow>>({ url: '/suppliers', method: 'get', params })
}

export function fetchSupplierDetail(id: number) {
  return request<SupplierDetail>({ url: `/suppliers/${id}`, method: 'get' })
}

export function createSupplier(data: SupplierSavePayload) {
  return request<number>({ url: '/suppliers', method: 'post', data })
}

export function updateSupplier(id: number, data: SupplierSavePayload) {
  return request<void>({ url: `/suppliers/${id}`, method: 'put', data })
}

export function updateSupplierEnabled(id: number, enabled: boolean) {
  return request<void>({ url: `/suppliers/${id}/enabled`, method: 'put', data: { enabled } })
}

export function deleteSupplier(id: number) {
  return request<void>({ url: `/suppliers/${id}`, method: 'delete' })
}
