export const SUPPLIER_CATEGORY = ['印刷类', '包装类', '广告制作', '陈列道具', '综合服务']

export const COOP_STATUS = [
  { value: 'cooperating', label: '合作中' },
  { value: 'expired', label: '已失效' }
]

export const SUPPLIER_GRADE = [
  { value: 'excellent', label: '优秀' },
  { value: 'good', label: '良好' },
  { value: 'normal', label: '一般' },
  { value: 'improve', label: '待改进' }
]

export function labelOf(options: { value: string; label: string }[], value: string) {
  return options.find(item => item.value === value)?.label ?? value
}

export function coopTone(status: string) {
  return status === 'cooperating' ? 'tag' : 'tag tag-danger'
}

export function gradeTone(grade: string | null) {
  switch (grade) {
    case 'excellent':
      return 'tag'
    case 'good':
      return 'tag'
    case 'normal':
      return 'tag tag-gold'
    case 'improve':
      return 'tag tag-danger'
    default:
      return 'tag tag-gray'
  }
}
