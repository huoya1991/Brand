import { request } from './http'

export interface PageResult<T> {
  total: number
  list: T[]
}

export interface UserRow {
  id: number
  username: string
  realName: string
  phone: string | null
  roleCode: string
  roleName: string
  deptId: number | null
  deptName: string | null
  supplierId: number | null
  supplierName: string | null
  storeNo: string | null
  status: string
  lastLoginAt: string | null
  createdAt: string
}

export interface DeptNode {
  id: number
  parentId: number
  deptCode: string | null
  deptName: string
  leader: string | null
  phone: string | null
  sort: number
  status: string
  remark: string | null
  userCount: number
  children: DeptNode[]
}

export interface RoleRow {
  id: number
  roleCode: string
  roleName: string
  dataScope: string
  sort: number
  status: string
  remark: string | null
  userCount: number
  menuCount: number
}

export interface MenuRow {
  id: number
  parentId: number
  menuCode: string
  menuName: string
  menuType: 'menu' | 'button'
  path: string | null
  permCode: string | null
  sort: number
  visible: number
  children: MenuRow[]
}

export interface UserOptions {
  roles: { id: number; roleCode: string; roleName: string; dataScope: string }[]
  depts: DeptNode[]
  suppliers: { id: number; name: string }[]
  stores: { id: number; storeNo: string; storeName: string }[]
}

export interface UserQuery {
  page: number
  size: number
  keyword?: string
  status?: string
  roleCode?: string
  deptId?: number | null
}

export interface UserSavePayload {
  username: string
  realName: string
  phone: string | null
  password?: string
  roleCode: string
  deptId: number | null
  supplierId: number | null
  storeNo: string | null
  status: string
  remark: string | null
}

// ------------------------------ 用户 ------------------------------

export function fetchUsers(params: UserQuery) {
  return request<PageResult<UserRow>>({ url: '/system/users', method: 'get', params })
}

export function fetchUserOptions() {
  return request<UserOptions>({ url: '/system/users/options', method: 'get' })
}

export function createUser(data: UserSavePayload) {
  return request<number>({ url: '/system/users', method: 'post', data })
}

export function updateUser(id: number, data: UserSavePayload) {
  return request<void>({ url: `/system/users/${id}`, method: 'put', data })
}

export function updateUserStatus(id: number, status: string) {
  return request<void>({ url: `/system/users/${id}/status`, method: 'put', data: { status } })
}

export function resetUserPassword(id: number, password: string) {
  return request<void>({ url: `/system/users/${id}/password`, method: 'put', data: { password } })
}

export function deleteUser(id: number) {
  return request<void>({ url: `/system/users/${id}`, method: 'delete' })
}

// ------------------------------ 部门 ------------------------------

export function fetchDepts() {
  return request<DeptNode[]>({ url: '/system/depts', method: 'get' })
}

export interface DeptSavePayload {
  parentId: number
  deptCode: string | null
  deptName: string
  leader: string | null
  phone: string | null
  sort: number
  status: string
  remark: string | null
}

export function createDept(data: DeptSavePayload) {
  return request<number>({ url: '/system/depts', method: 'post', data })
}

export function updateDept(id: number, data: DeptSavePayload) {
  return request<void>({ url: `/system/depts/${id}`, method: 'put', data })
}

export function deleteDept(id: number) {
  return request<void>({ url: `/system/depts/${id}`, method: 'delete' })
}

// ------------------------------ 角色 ------------------------------

export function fetchRoles() {
  return request<RoleRow[]>({ url: '/system/roles', method: 'get' })
}

export interface RoleSavePayload {
  roleCode: string
  roleName: string
  dataScope: string
  sort: number
  status: string
  remark: string | null
}

export function createRole(data: RoleSavePayload) {
  return request<number>({ url: '/system/roles', method: 'post', data })
}

export function updateRole(id: number, data: RoleSavePayload) {
  return request<void>({ url: `/system/roles/${id}`, method: 'put', data })
}

export function deleteRole(id: number) {
  return request<void>({ url: `/system/roles/${id}`, method: 'delete' })
}

export function fetchRoleMenus(id: number) {
  return request<number[]>({ url: `/system/roles/${id}/menus`, method: 'get' })
}

export function saveRoleMenus(id: number, menuIds: number[]) {
  return request<void>({ url: `/system/roles/${id}/menus`, method: 'put', data: { menuIds } })
}

// ------------------------------ 菜单 ------------------------------

export function fetchMenuTree() {
  return request<MenuRow[]>({ url: '/system/menus/tree', method: 'get' })
}

export interface MenuSavePayload {
  parentId: number
  menuCode: string
  menuName: string
  menuType: 'menu' | 'button'
  path: string | null
  permCode: string | null
  sort: number
  visible: number
}

export function createMenu(data: MenuSavePayload) {
  return request<number>({ url: '/system/menus', method: 'post', data })
}

export function updateMenu(id: number, data: MenuSavePayload) {
  return request<void>({ url: `/system/menus/${id}`, method: 'put', data })
}

export function deleteMenu(id: number) {
  return request<void>({ url: `/system/menus/${id}`, method: 'delete' })
}
