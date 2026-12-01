import { request } from './http'
import type { MenuNode } from '@/types'

export function fetchMenus() {
  return request<MenuNode[]>({ url: '/system/menus' })
}
