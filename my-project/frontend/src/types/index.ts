export interface ApiResponse<T> {
  code: string
  message: string
  data: T
  traceId?: string
}

export interface UserInfo {
  id: number
  username: string
  realName: string
  roleCode: string
  roleName: string
  dataScope: string
  supplierId: number | null
  storeNo: string | null
  perms: string[]
}

export interface LoginResponse {
  token: string
  tokenType: string
  expiresIn: number
  user: UserInfo
}

export interface MenuNode {
  id: number
  parentId: number
  menuName: string
  path: string
  permLevel: 'edit' | 'view'
}
