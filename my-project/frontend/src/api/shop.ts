import { request } from './http'

export interface ShopChild {
  id: number
  goodsNo: string
  goodsName: string
  goodsType: string
  price: number | null
  unit: string
  ctexts: string[]
  widthMm: number | null
  heightMm: number | null
  widthOp: string | null
  heightOp: string | null
}

export interface ShopGoods {
  id: number
  goodsNo: string
  goodsName: string
  goodsType: string
  mode: string | null
  area: string[]
  tags: string[]
  price: number | null
  unit: string
  remark: string | null
  ctexts: string[]
  imageUrl: string | null
  inCart: boolean
  children: ShopChild[]
  widthMm: number | null
  heightMm: number | null
  widthOp: string | null
  heightOp: string | null
}

export interface ShopPackage {
  id: number
  name: string
  tags: string[]
  goodsCount: number
  refPrice: number
  goods: ShopGoods[]
}

export interface ShopCatalog {
  goods: ShopGoods[]
  packages: ShopPackage[]
}

export interface CartLine {
  goodsId: number
  qty: number
  width?: number | null
  height?: number | null
  customText?: string | null
  remark?: string | null
  fileKey?: string | null
}

export function fetchShopCatalog() {
  return request<ShopCatalog>({ url: '/shop/catalog', method: 'get' })
}

export function fetchCartCount() {
  return request<number>({ url: '/shop/cart/count', method: 'get' })
}

export function addToCart(data: CartLine) {
  return request<void>({ url: '/shop/cart', method: 'post', data })
}

export function addCartBatch(items: CartLine[]) {
  return request<void>({ url: '/shop/cart/batch', method: 'post', data: { items } })
}

export function removeFromCart(goodsId: number) {
  return request<void>({ url: `/shop/cart/${goodsId}`, method: 'delete' })
}

export interface ShopDish {
  id: number
  storeNo: string
  storeName: string | null
  nameCn: string
  nameEn: string | null
  price: number | null
}

export interface ShopUploadResult {
  objectKey: string
  url: string
}

export function fetchShopDishes(keyword?: string) {
  return request<ShopDish[]>({ url: '/shop/dishes', method: 'get', params: { keyword: keyword ?? '' } })
}

export function uploadShopImage(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request<ShopUploadResult>({ url: '/shop/upload', method: 'post', data: form })
}

export interface CartItemRow {
  goodsId: number
  goodsNo: string
  goodsName: string
  mode: string | null
  goodsType: string
  widthMm: number | null
  heightMm: number | null
  price: number | null
  unit: string
  qty: number
  customText: string | null
  fileKey: string | null
  fileUrl: string | null
  imageUrl: string | null
}

export interface CartStoreOption {
  storeNo: string
  storeName: string
  ownerName: string | null
}

export interface CartRequisition {
  fixed: boolean
  stores: CartStoreOption[]
  owner: string
}

export interface OrderResult {
  orderId: number
  orderNo: string
  orderName: string
  materialFee: number
  shipFee: number
  totalFee: number
  qty: number
}

export function fetchCartItems() {
  return request<CartItemRow[]>({ url: '/shop/cart', method: 'get' })
}

export function updateCartItem(goodsId: number, data: { qty?: number; customText?: string | null }) {
  return request<void>({ url: `/shop/cart/${goodsId}`, method: 'put', data })
}

export function batchDeleteCart(goodsIds: number[]) {
  return request<void>({ url: '/shop/cart/batch-delete', method: 'post', data: { goodsIds } })
}

export function clearCart() {
  return request<void>({ url: '/shop/cart/clear', method: 'post' })
}

export function fetchCartRequisition() {
  return request<CartRequisition>({ url: '/shop/requisition', method: 'get' })
}

export function createOrder(data: {
  storeNo: string
  reqName: string
  arriveDate: string
  remark?: string | null
  idempotencyKey?: string | null
}) {
  return request<OrderResult>({ url: '/shop/orders', method: 'post', data })
}
