import axios, { type AxiosRequestConfig } from 'axios'
import type { ApiResponse } from '@/types'

const TOKEN_KEY = 'bc_token'

export const tokenStorage = {
  get: () => localStorage.getItem(TOKEN_KEY) ?? '',
  set: (token: string) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY)
}

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  timeout: 15000
})

http.interceptors.request.use(config => {
  const token = tokenStorage.get()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  response => {
    const body = response.data as ApiResponse<unknown>
    if (body && typeof body === 'object' && 'code' in body && body.code !== 'SUCCESS') {
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return response
  },
  error => {
    if (error.response?.status === 401) {
      tokenStorage.clear()
      if (window.location.pathname !== '/login') {
        const redirect = encodeURIComponent(window.location.pathname + window.location.search)
        window.location.href = `/login?redirect=${redirect}`
      }
      return Promise.reject(new Error('登录已失效，请重新登录'))
    }
    const message = error.response?.data?.message || error.message || '网络异常'
    return Promise.reject(new Error(message))
  }
)

/** 统一解包 R<T>，业务层只拿到 data */
export async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const response = await http.request<ApiResponse<T>>(config)
  return response.data.data
}

/** 下载二进制文件（携带鉴权），用于 Excel 模板等 */
export async function downloadFile(url: string, fallbackName: string): Promise<void> {
  const response = await http.request<Blob>({ url, method: 'get', responseType: 'blob' })
  const disposition = response.headers['content-disposition'] as string | undefined
  let fileName = fallbackName
  if (disposition) {
    const match = /filename\*?=(?:UTF-8'')?["']?([^"';]+)/i.exec(disposition)
    if (match && match[1]) {
      fileName = decodeURIComponent(match[1])
    }
  }
  const blob = response.data
  const link = document.createElement('a')
  const objectUrl = URL.createObjectURL(blob)
  link.href = objectUrl
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(objectUrl)
}
