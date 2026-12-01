import { request } from './http'

export interface TagTypeView {
  id: number
  typeCode: string
  typeName: string
  ownerRole: string | null
  sort: number
  status: string
  tagCount: number
}

export interface TagValueView {
  id: number
  typeId: number
  tagName: string
  status: string
  createdAt: string
}

export interface TypePayload {
  typeCode: string
  typeName: string
  ownerRole: string | null
  sort: number
}

export interface TagPayload {
  typeId: number
  tagName: string
}

export function fetchTagTypes() {
  return request<TagTypeView[]>({ url: '/tags/types', method: 'get' })
}

export function createTagType(data: TypePayload) {
  return request<number>({ url: '/tags/types', method: 'post', data })
}

export function updateTagType(id: number, data: TypePayload) {
  return request<void>({ url: `/tags/types/${id}`, method: 'put', data })
}

export function updateTagTypeStatus(id: number, status: string) {
  return request<void>({ url: `/tags/types/${id}/status`, method: 'put', data: { status } })
}

export function fetchTagValues(params: { typeId?: number; keyword?: string; status?: string }) {
  return request<TagValueView[]>({ url: '/tags/values', method: 'get', params })
}

export function createTagValue(data: TagPayload) {
  return request<number>({ url: '/tags/values', method: 'post', data })
}

export function updateTagValue(id: number, data: TagPayload) {
  return request<void>({ url: `/tags/values/${id}`, method: 'put', data })
}

export function updateTagValueStatus(id: number, status: string) {
  return request<void>({ url: `/tags/values/${id}/status`, method: 'put', data: { status } })
}

export function deleteTagValue(id: number) {
  return request<void>({ url: `/tags/values/${id}`, method: 'delete' })
}
