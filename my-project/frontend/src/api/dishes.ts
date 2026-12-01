import { request } from './http'
import type { PageResult } from './stores'

export interface DishRow {
  id: number
  storeNo: string
  storeName: string
  nameCn: string
  nameEn: string | null
  price: number | null
  archiveKey: string | null
  updatedAt: string
}

export interface DishDetail {
  id: number
  storeNo: string
  storeName: string
  nameCn: string
  nameEn: string | null
  price: number | null
  archiveKey: string | null
  createdAt: string
  updatedAt: string
}

export interface DishQuery {
  page: number
  size: number
  keyword?: string
  storeNo?: string
}

export interface DishSavePayload {
  storeNo: string
  nameCn: string
  nameEn: string | null
  price: number
  archiveKey: string | null
}

export interface StoreOption {
  storeNo: string
  storeName: string
}

export function fetchDishes(params: DishQuery) {
  return request<PageResult<DishRow>>({ url: '/dishes', method: 'get', params })
}

export function fetchDishDetail(id: number) {
  return request<DishDetail>({ url: `/dishes/${id}`, method: 'get' })
}

export function fetchDishStoreOptions() {
  return request<StoreOption[]>({ url: '/dishes/store-options', method: 'get' })
}

export function createDish(data: DishSavePayload) {
  return request<number>({ url: '/dishes', method: 'post', data })
}

export function updateDish(id: number, data: DishSavePayload) {
  return request<void>({ url: `/dishes/${id}`, method: 'put', data })
}

export function deleteDish(id: number) {
  return request<void>({ url: `/dishes/${id}`, method: 'delete' })
}
