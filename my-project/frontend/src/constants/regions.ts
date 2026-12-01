import regionData from 'china-area-data/data.json'

export interface RegionOption {
  code: string
  name: string
}

const data = regionData as Record<string, Record<string, string>>
const provinceMap = data['86'] ?? {}

export const PROVINCES: RegionOption[] = Object.entries(provinceMap).map(([code, name]) => ({ code, name }))

function codeOf(options: RegionOption[], name: string) {
  return options.find(item => item.name === name)?.code ?? ''
}

/** 过滤“市辖区 / 县”等非实际城市节点 */
function cityEntries(provinceCode: string) {
  return Object.entries(data[provinceCode] ?? {}).filter(
    ([, name]) => !['市辖区', '县', '省直辖县级行政区划', '自治区直辖县级行政区划'].includes(name)
  )
}

export function citiesOf(provinceName: string): RegionOption[] {
  const provinceCode = codeOf(PROVINCES, provinceName)
  if (!provinceCode) {
    return []
  }
  const entries = cityEntries(provinceCode)
  if (entries.length === 0) {
    // 直辖市：省即市
    return [{ code: provinceCode, name: provinceName }]
  }
  return entries.map(([code, name]) => ({ code, name }))
}

export function areasOf(provinceName: string, cityName: string): RegionOption[] {
  const provinceCode = codeOf(PROVINCES, provinceName)
  if (!provinceCode) {
    return []
  }
  let cityCode = ''
  if (cityName === provinceName) {
    cityCode = Object.keys(data[provinceCode] ?? {})[0] ?? ''
  } else {
    cityCode = codeOf(citiesOf(provinceName), cityName)
  }
  if (!cityCode) {
    return []
  }
  return Object.entries(data[cityCode] ?? {})
    .filter(([, name]) => !['市辖区', '县'].includes(name))
    .map(([code, name]) => ({ code, name }))
}
