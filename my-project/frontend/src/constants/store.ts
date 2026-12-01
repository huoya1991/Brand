export const STORE_STATUS = [
  { value: 'OPEN', label: '营业中' },
  { value: 'PENDING_OPEN', label: '新店待开' },
  { value: 'PREPARING', label: '筹备中' },
  { value: 'RENOVATING', label: '重装中' },
  { value: 'CLOSED', label: '已闭店' }
]

// 店铺模式：与原型 SHOP_MODES 完全一致（含组合模式）
export const STORE_MODE = [
  '5代店',
  '精选',
  '外卖',
  '邻里,极速+',
  '邻里,邻里+',
  '极速,邻里+',
  '新风格',
  '品牌旗舰',
  '邻里精选',
  '邻里',
  '极速',
  '特通渠道',
  '邻里店,极速店',
  '精选小店',
  '极速+',
  '选餐式',
  '点餐式,选餐式外卖店',
  '点餐式',
  '旗舰店',
  '外卖店'
].map(value => ({ value, label: value }))

export const STORE_TYPE = ['5代', '3.5代', '4代', '6代', '3代', '新风格', '新模式'].map(value => ({
  value,
  label: value
}))

// 门店类型：直营 / 加盟（订单中心门店类型以门店数据为数据源）
export const FRANCHISE_TYPE = [
  { value: 'DIRECT', label: '直营门店' },
  { value: 'FRANCHISE', label: '加盟门店' }
]

export const STORE_TEAM = [
  '上海战队',
  '北京战队',
  '宁波战队',
  '安徽加盟一省区',
  '安徽加盟二省区',
  '安徽战队',
  '广东加盟部'
].map(value => ({ value, label: value }))

/** 历史枚举值展示兼容 */
export const LEGACY_STORE_MODE: Record<string, string> = {
  NORMAL: '常规',
  EXPRESS: '极速',
  GROUP: '团餐'
}

export const LEGACY_STORE_TYPE: Record<string, string> = {
  SUPER_MEMBER: '超级会员店',
  STANDARD: '标准店',
  FLAGSHIP: '旗舰店'
}

export function labelOf(options: { value: string; label: string }[], value: string) {
  return options.find(item => item.value === value)?.label ?? value
}

export function modeLabel(value: string) {
  return LEGACY_STORE_MODE[value] ?? value
}

export function typeLabel(value: string) {
  return LEGACY_STORE_TYPE[value] ?? value
}

/** 下拉选项：保留历史值，避免编辑旧数据时被清空 */
export function selectOptions(options: { value: string; label: string }[], current: string | null) {
  if (!current || options.some(item => item.value === current)) {
    return options
  }
  return [...options, { value: current, label: `${current}（历史值）` }]
}

export function statusTone(value: string) {
  switch (value) {
    case 'OPEN':
      return 'tag'
    case 'PENDING_OPEN':
      return 'tag tag-gold'
    case 'CLOSED':
      return 'tag tag-danger'
    case 'RENOVATING':
      return 'tag'
    default:
      return 'tag tag-gray'
  }
}
