export interface DictItem {
  value: string
  label: string
}

export const ORDER_STATUS: Array<DictItem & { tone: 'wait' | 'doing' | 'ship' | 'after' | 'done' }> = [
  { value: 'PENDING_ACCEPT', label: '待接单', tone: 'wait' },
  { value: 'ACCEPTED', label: '已接单', tone: 'doing' },
  { value: 'PRODUCING', label: '生产中', tone: 'doing' },
  { value: 'PENDING_SHIP', label: '待发货', tone: 'wait' },
  { value: 'SHIPPED', label: '已发货', tone: 'ship' },
  { value: 'PENDING_SIGN', label: '待签收', tone: 'ship' },
  { value: 'PENDING_AFTER_CONFIRM', label: '待售后确认', tone: 'after' },
  { value: 'PENDING_AFTER_HANDLE', label: '待售后处理', tone: 'after' },
  { value: 'PENDING_SIGN_RECEIPT', label: '待上传签收单', tone: 'wait' },
  { value: 'PENDING_SUPPLIER_RECON', label: '待供应商对账', tone: 'wait' },
  { value: 'PENDING_SUPPLIER_HANDLE', label: '待供应商处理', tone: 'after' },
  { value: 'PENDING_DESIGN_RECON', label: '待设计部对账', tone: 'doing' },
  { value: 'PENDING_MEDIA_RECON', label: '待媒介采购部对账', tone: 'doing' },
  { value: 'PENDING_INVOICE', label: '待供应商开票（确认）', tone: 'wait' },
  { value: 'PENDING_PUSH_FIN', label: '待媒介采购部推送财务', tone: 'ship' },
  { value: 'COMPLETED', label: '已完成', tone: 'done' }
]

export const PROJECT_TYPES: DictItem[] = [
  { value: 'REGION_MKT', label: '区域营销活动' },
  { value: 'NATIONAL_MKT', label: '全国营销活动' },
  { value: 'TRIAL_OPENING', label: '试营业物料' },
  { value: 'OPENING', label: '开业物料' },
  { value: 'SINGLE_STORE_MKT', label: '单店营销活动' },
  { value: 'REGION', label: '区域' },
  { value: 'SPECIAL', label: '特殊需求' },
  { value: 'NATIONAL_DISH', label: '全国菜品上新' },
  { value: 'REGION_DISH', label: '区域菜品上新' },
  { value: 'STORE_ORDER', label: '店铺订购' },
  { value: 'NEW_STORE_ORDER', label: '新店订购' },
  { value: 'EVENT_MATERIAL', label: '活动物料' },
  { value: 'REGION_EVENT', label: '区域活动' }
]

export const ORDER_KINDS: DictItem[] = [
  { value: 'normal', label: '正常单' },
  { value: 'after_sale', label: '售后单' },
  { value: 'overtime', label: '超时单' }
]

export const FRANCHISE_TYPES = [
  { value: 'DIRECT', label: '直营门店' },
  { value: 'FRANCHISE', label: '加盟门店' }
]

export const STORE_STATUS: DictItem[] = [
  { value: 'OPEN', label: '营业中' },
  { value: 'PENDING_OPEN', label: '新店待开' },
  { value: 'PREPARING', label: '筹备中' },
  { value: 'RENOVATING', label: '重装中' },
  { value: 'CLOSED', label: '已闭店' }
]

export function labelOf(items: DictItem[], value: string | null | undefined): string {
  if (!value) {
    return '-'
  }
  return items.find(item => item.value === value)?.label ?? value
}

export function statusTone(value: string | null | undefined): string {
  return ORDER_STATUS.find(item => item.value === value)?.tone ?? 'wait'
}

export function statusIndex(value: string | null | undefined): number {
  return ORDER_STATUS.findIndex(item => item.value === value)
}
