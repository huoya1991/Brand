import { request } from './http'
import type { LoginResponse, UserInfo } from '@/types'

export function login(data: { username: string; password: string }) {
  return request<LoginResponse>({ url: '/auth/login', method: 'post', data })
}

export function fetchMe() {
  return request<UserInfo>({ url: '/auth/me' })
}
