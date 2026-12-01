export const GOODS_MODES = [
  '店面通用物料',
  '邻里店专用物料',
  '极速店专用物料',
  '特殊区域物料',
  '可见度物料&店面软装',
  '营销活动物料',
  '综合服务项',
  '常用材质',
  '其他'
]

export const GOODS_AREAS = [
  '气球', '新零售专区', '门口提示', '入口区', '取餐区', '就餐区', '公示区', '外卖区', '自助区',
  '卫生间区', '营销物料', '后厨标签', '后厨提示', '安全提示', '办公区', '温馨提示', '消防提示',
  '消毒提示', '超级会员物料', '扫码点餐物料', '团餐物料', '早餐物料', '单页物料', '收银区',
  '称重店(专用)', '口水罩玻璃贴(口水罩玻璃门店)', '广东', '可见度物料', '店面软装',
  '开业道具(其他)', '背包旗', '开业单页', '活动手举牌', '活动展台', '活动桌贴', '抽奖类',
  '刀型旗', '注水道旗', '活动折页', '亚克力', '户外写真', '喷绘布', '室内写真', '活动', '玻璃贴',
  '白胶车贴', '户外车贴', '橫幅', '黑胶', '车贴', '即时贴', '太阳膜', '灰胶车贴', '软膜',
  '户外双喷布', '3P布', '刀刮布', '灯箱片', '其他', '宾馆物料', '广告物料', '活动道具',
  '档口菜品吊牌(档口牌挂钩门店)', '招聘物料', '收银取餐区', '统配单页', '食集店专用'
]

export const GOODS_UNITS = [
  '人次', '次', '店/次', '块', '条', '平方', '个', '套(一套4个)', '盒', '张', '根套', '层',
  '厘米', '人', '项', '台', '平方米', '米'
]

export const GOODS_COLORS = [
  'SK-PP背胶(户外)(pp复合)', 'SK-软膜UV(内打光)', 'SK-软膜UV(外打光)', 'SK-车贴(户外)',
  'SK-玻璃贴UV(外打光)', 'SK-油画布(户外)', 'SK-写真布(户外)', 'SK-双喷布(户外)', 'SK-外光刀刮布',
  'SK-外光喷绘布', 'SK-乳白灯片(户外)', 'SK-UV亚克力背喷彩白(反打正看)', 'SK-不干胶',
  'SK-铜版纸(数码)', 'SK-热转印棉麻布', 'SK-内光刀刮布'
]

export const GOODS_BELONGS = ['国内', '马来西亚', '新加坡']

export const GOODS_CTEXT_OPTS = ['二维码', '菜品名称', '尺寸']

export const SIZE_OP_OPTIONS = [
  { value: 'EQ', label: '等于' },
  { value: 'GT', label: '大于' },
  { value: 'GE', label: '大于等于' }
]

export function sizeOpLabel(value: string | null | undefined) {
  return SIZE_OP_OPTIONS.find(item => item.value === value)?.label ?? '等于'
}

export const GOODS_TYPE_OPTIONS = [
  { value: 'regular', label: '常规物料' },
  { value: 'custom', label: '定制物料' }
]

export const AUDIT_STATUS_OPTIONS = [
  { value: 'unaudited', label: '待审核' },
  { value: 'audited', label: '已审核' }
]

export const SHELF_STATUS_OPTIONS = [
  { value: 'onshelf', label: '已上架' },
  { value: 'offshelf', label: '已下架' }
]

export function labelOf(options: { value: string; label: string }[], value: string | null | undefined) {
  return options.find(item => item.value === value)?.label ?? (value ?? '-')
}

export function goodsTypeLabel(value: string | null | undefined) {
  return value === 'custom' ? '定制物料' : '常规物料'
}
