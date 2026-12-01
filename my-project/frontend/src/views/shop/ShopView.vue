<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  addCartBatch,
  addToCart,
  fetchCartCount,
  fetchShopCatalog,
  fetchShopDishes,
  removeFromCart,
  uploadShopImage,
  type CartLine,
  type ShopDish,
  type ShopGoods,
  type ShopPackage,
  type ShopUploadResult
} from '@/api/shop'
import { GOODS_AREAS, GOODS_MODES } from '@/constants/goods'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

const loading = ref(false)
const error = ref('')
const tip = ref('')
const goods = ref<ShopGoods[]>([])
const packages = ref<ShopPackage[]>([])
const cartCount = ref(0)

const keyword = ref('')
const typeSel = ref('全部')
const modeSel = ref<string[]>([])
const areaSel = ref<string[]>([])
const tagSel = ref<string[]>([])
const openMs = ref<'mode' | 'area' | 'tag' | ''>('')
const msKw = reactive({ mode: '', area: '', tag: '' })

const allTags = computed(() => {
  const set = new Set<string>()
  goods.value.forEach(g => g.tags.forEach(t => set.add(t)))
  return Array.from(set)
})
const msOptions = computed<Record<'mode' | 'area' | 'tag', string[]>>(() => ({
  mode: GOODS_MODES,
  area: GOODS_AREAS,
  tag: allTags.value
}))
function filteredMsOptions(key: 'mode' | 'area' | 'tag') {
  const arr = msOptions.value[key]
  const kw = msKw[key].trim().toLowerCase()
  return kw ? arr.filter(o => o.toLowerCase().includes(kw)) : arr
}

const filteredGoods = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return goods.value.filter(g => {
    if (typeSel.value !== '全部' && g.goodsType !== typeSel.value) return false
    if (modeSel.value.length && !(g.mode && modeSel.value.includes(g.mode))) return false
    if (areaSel.value.length && !g.area.some(a => areaSel.value.includes(a))) return false
    if (tagSel.value.length && !g.tags.some(t => tagSel.value.includes(t))) return false
    if (kw && !(g.goodsName + ' ' + g.goodsNo).toLowerCase().includes(kw)) return false
    return true
  })
})

const activeChips = computed(() => {
  const chips: { key: string; label: string }[] = []
  if (keyword.value.trim()) chips.push({ key: 'kw', label: '名称：' + keyword.value.trim() })
  modeSel.value.forEach(v => chips.push({ key: 'mode|' + v, label: '模式：' + v }))
  areaSel.value.forEach(v => chips.push({ key: 'area|' + v, label: '区域：' + v }))
  tagSel.value.forEach(v => chips.push({ key: 'tag|' + v, label: '标签：' + v }))
  if (typeSel.value !== '全部') {
    chips.push({ key: 'type', label: '类型：' + (typeSel.value === 'custom' ? '定制物料' : '常规物料') })
  }
  return chips
})

function showTip(text: string) {
  tip.value = text
  window.setTimeout(() => {
    tip.value = ''
  }, 2000)
}

function msRef(key: 'mode' | 'area' | 'tag') {
  return key === 'mode' ? modeSel : key === 'area' ? areaSel : tagSel
}
function toggleMs(key: 'mode' | 'area' | 'tag') {
  openMs.value = openMs.value === key ? '' : key
}
function toggleMsValue(key: 'mode' | 'area' | 'tag', val: string) {
  const r = msRef(key)
  const i = r.value.indexOf(val)
  if (i >= 0) {
    r.value.splice(i, 1)
  } else {
    r.value.push(val)
  }
}
function msClear(key: 'mode' | 'area' | 'tag') {
  msRef(key).value = []
}
function msText(key: 'mode' | 'area' | 'tag') {
  const arr = msRef(key).value
  if (!arr.length) return '全部'
  if (arr.length === 1) return arr[0]
  return arr[0] + ' 等 ' + arr.length + ' 项'
}
function removeChip(key: string) {
  if (key === 'kw') {
    keyword.value = ''
  } else if (key === 'type') {
    typeSel.value = '全部'
  } else {
    const [k, v] = key.split('|')
    const r = msRef(k as 'mode' | 'area' | 'tag')
    r.value = r.value.filter(x => x !== v)
  }
}
function resetFilters() {
  keyword.value = ''
  typeSel.value = '全部'
  modeSel.value = []
  areaSel.value = []
  tagSel.value = []
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [cat, count] = await Promise.all([fetchShopCatalog(), fetchCartCount()])
    goods.value = cat.goods
    packages.value = cat.packages
    cartCount.value = count
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载报货目录失败'
  } finally {
    loading.value = false
  }
}

async function quickAdd(g: ShopGoods) {
  try {
    await addToCart({ goodsId: g.id, qty: 1 })
    await load()
    showTip('已加入购物车：' + g.goodsName)
  } catch (e) {
    showTip(e instanceof Error ? e.message : '加入失败')
  }
}

async function uncart(g: ShopGoods) {
  try {
    await removeFromCart(g.id)
    await load()
    showTip('已取消：' + g.goodsName)
  } catch (e) {
    showTip(e instanceof Error ? e.message : '取消失败')
  }
}

function goCart() {
  router.push('/cart')
}

// 定制物料弹窗
const customGoods = ref<ShopGoods | null>(null)
const customForm = reactive({
  qty: 1,
  content: '',
  remark: '',
  width: '',
  height: '',
  qrFile: null as ShopUploadResult | null,
  qrBusy: false,
  dishes: [] as { query: string; price: string; open: boolean }[]
})
const dishList = ref<ShopDish[]>([])
const customBusy = ref(false)
const customError = ref('')

function hasCtext(g: ShopGoods | null, value: string) {
  return Boolean(g && g.ctexts.includes(value))
}

function openCustom(g: ShopGoods) {
  customGoods.value = g
  Object.assign(customForm, {
    qty: 1, content: '', remark: '', width: '', height: '',
    qrFile: null, qrBusy: false, dishes: [{ query: '', price: '', open: false }]
  })
  customError.value = ''
  if (g.ctexts.includes('菜品名称')) {
    loadDishes()
  }
}

async function loadDishes() {
  try {
    dishList.value = await fetchShopDishes()
  } catch {
    dishList.value = []
  }
}

function buildCustomText() {
  const parts = [customForm.content.trim()]
  if (customForm.width || customForm.height) {
    parts.push(`尺寸:${customForm.width || 0}x${customForm.height || 0}mm`)
  }
  const dishParts = customForm.dishes
    .filter(d => d.query.trim())
    .map(d => d.query.trim() + (d.price ? ' ¥' + d.price : ''))
  if (dishParts.length) parts.push('菜品:' + dishParts.join('、'))
  return parts.filter(Boolean).join('；')
}

function opWord(op: string | null | undefined) {
  return op === 'GT' ? '大于' : op === 'GE' ? '大于等于' : '等于'
}

function sizeReqText(g: ShopGoods) {
  const parts: string[] = []
  if (g.widthMm != null) parts.push('宽度' + opWord(g.widthOp) + ' ' + g.widthMm + 'mm')
  if (g.heightMm != null) parts.push('高度' + opWord(g.heightOp) + ' ' + g.heightMm + 'mm')
  return parts.join(' · ')
}

function checkSize(
  label: string,
  op: string | null | undefined,
  required: number | null,
  value: number | null
): string {
  if (required == null || value == null || Number.isNaN(value)) {
    return ''
  }
  if (op === 'GT') {
    return value > required ? '' : `${label}要求大于 ${required}mm`
  }
  if (op === 'GE') {
    return value >= required ? '' : `${label}要求大于等于 ${required}mm`
  }
  return value === required ? '' : `${label}要求等于 ${required}mm`
}

function sizeError(g: ShopGoods): string {
  if (!hasCtext(g, '尺寸')) {
    return ''
  }
  const width = customForm.width === '' ? null : Number(customForm.width)
  const height = customForm.height === '' ? null : Number(customForm.height)
  return (
    checkSize('宽度', g.widthOp, g.widthMm, width) || checkSize('高度', g.heightOp, g.heightMm, height)
  )
}

function onQrFile(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files && input.files[0] ? input.files[0] : null
  input.value = ''
  if (!file) return
  customForm.qrBusy = true
  customError.value = ''
  uploadShopImage(file)
    .then(result => {
      customForm.qrFile = result
    })
    .catch(e => {
      customError.value = e instanceof Error ? e.message : '二维码上传失败'
    })
    .finally(() => {
      customForm.qrBusy = false
    })
}

function removeQr() {
  customForm.qrFile = null
}

function addDish() {
  customForm.dishes.push({ query: '', price: '', open: false })
}

function removeDish(index: number) {
  customForm.dishes.splice(index, 1)
}

function filteredDishes(row: { query: string }) {
  const kw = row.query.trim().toLowerCase()
  const list = kw
    ? dishList.value.filter(d =>
        (d.nameCn + ' ' + (d.nameEn || '') + ' ' + d.storeNo + ' ' + (d.storeName || ''))
          .toLowerCase()
          .includes(kw)
      )
    : dishList.value
  return list.slice(0, 10)
}

function pickDish(row: { query: string; price: string; open: boolean }, d: ShopDish) {
  row.query = d.nameCn
  row.price = d.price === null || d.price === undefined ? '' : String(d.price)
  row.open = false
}

function closeDish(row: { open: boolean }) {
  window.setTimeout(() => {
    row.open = false
  }, 150)
}

async function submitCustom() {
  if (!customGoods.value) return
  if (!customForm.content.trim()) {
    customError.value = '请填写定制内容'
    return
  }
  if (!customForm.qty || customForm.qty < 1) {
    customError.value = '数量至少为 1'
    return
  }
  const se = sizeError(customGoods.value)
  if (se) {
    customError.value = se
    return
  }
  customBusy.value = true
  try {
    await addToCart({
      goodsId: customGoods.value.id,
      qty: customForm.qty,
      width: customForm.width === '' ? null : Number(customForm.width),
      height: customForm.height === '' ? null : Number(customForm.height),
      customText: buildCustomText(),
      remark: customForm.remark.trim() || null,
      fileKey: customForm.qrFile?.objectKey ?? null
    })
    customGoods.value = null
    await load()
    showTip('已加入购物车')
  } catch (e) {
    customError.value = e instanceof Error ? e.message : '加入失败'
  } finally {
    customBusy.value = false
  }
}

// 子物料弹窗
const subGoods = ref<ShopGoods | null>(null)
type LineSel = { selected: boolean; qty: number; content: string }
const subSel = ref<Record<number, LineSel>>({})
const subBusy = ref(false)

function openSub(g: ShopGoods) {
  subGoods.value = g
  const map: Record<number, LineSel> = {}
  g.children.forEach(c => {
    map[c.id] = { selected: false, qty: 1, content: '' }
  })
  subSel.value = map
  error.value = ''
}

async function submitSub() {
  if (!subGoods.value) return
  const items: CartLine[] = []
  for (const c of subGoods.value.children) {
    const s = subSel.value[c.id]
    if (!s || !s.selected) continue
    if (c.goodsType === 'custom' && !s.content.trim()) {
      error.value = `子物料「${c.goodsName}」需填写定制内容`
      return
    }
    items.push({ goodsId: c.id, qty: s.qty, customText: s.content.trim() || null })
  }
  if (!items.length) {
    error.value = '请至少选择一个子物料'
    return
  }
  subBusy.value = true
  try {
    await addCartBatch(items)
    subGoods.value = null
    await load()
    showTip(`已加入 ${items.length} 个子物料`)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加入失败'
  } finally {
    subBusy.value = false
  }
}

// 整包弹窗
type PkgLine = {
  selected: boolean
  qty: number
  content: string
  width: string
  height: string
  qrFile: ShopUploadResult | null
  qrBusy: boolean
  dishes: { query: string; price: string; open: boolean }[]
}
const pkg = ref<ShopPackage | null>(null)
const pkgSel = ref<Record<number, PkgLine>>({})
const pkgBusy = ref(false)

function openPkg(p: ShopPackage) {
  pkg.value = p
  const map: Record<number, PkgLine> = {}
  p.goods.forEach(g => {
    map[g.id] = {
      selected: true,
      qty: 1,
      content: '',
      width: '',
      height: '',
      qrFile: null,
      qrBusy: false,
      dishes: hasCtext(g, '菜品名称') ? [{ query: '', price: '', open: false }] : []
    }
  })
  pkgSel.value = map
  error.value = ''
  if (p.goods.some(g => hasCtext(g, '菜品名称'))) {
    loadDishes()
  }
}

/** 定制物料按商品中心配置展示：尺寸 / 二维码 / 菜品名称，数量与定制内容固定展示 */
function pkgSizeError(g: ShopGoods, s: PkgLine): string {
  if (!hasCtext(g, '尺寸')) return ''
  const width = s.width === '' ? null : Number(s.width)
  const height = s.height === '' ? null : Number(s.height)
  return checkSize('宽度', g.widthOp, g.widthMm, width) || checkSize('高度', g.heightOp, g.heightMm, height)
}

function pkgCustomText(s: PkgLine): string {
  const parts = [s.content.trim()]
  if (s.width || s.height) {
    parts.push(`尺寸:${s.width || 0}x${s.height || 0}mm`)
  }
  const dishParts = s.dishes
    .filter(d => d.query.trim())
    .map(d => d.query.trim() + (d.price ? ' ¥' + d.price : ''))
  if (dishParts.length) parts.push('菜品:' + dishParts.join('、'))
  return parts.filter(Boolean).join('；')
}

function onPkgQrFile(g: ShopGoods, event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files && input.files[0] ? input.files[0] : null
  input.value = ''
  if (!file) return
  const line = pkgSel.value[g.id]
  line.qrBusy = true
  error.value = ''
  uploadShopImage(file)
    .then(result => {
      line.qrFile = result
    })
    .catch(e => {
      error.value = e instanceof Error ? e.message : '二维码上传失败'
    })
    .finally(() => {
      line.qrBusy = false
    })
}

async function submitPkg() {
  if (!pkg.value) return
  const items: CartLine[] = []
  for (const g of pkg.value.goods) {
    const s = pkgSel.value[g.id]
    if (!s || !s.selected) continue
    if (g.goodsType === 'custom') {
      if (!s.content.trim()) {
        error.value = `定制物料「${g.goodsName}」需填写定制内容`
        return
      }
      if (!s.qty || s.qty < 1) {
        error.value = `定制物料「${g.goodsName}」数量至少为 1`
        return
      }
      const se = pkgSizeError(g, s)
      if (se) {
        error.value = `定制物料「${g.goodsName}」${se}`
        return
      }
    }
    items.push({
      goodsId: g.id,
      qty: s.qty,
      width: s.width === '' ? null : Number(s.width),
      height: s.height === '' ? null : Number(s.height),
      customText: g.goodsType === 'custom' ? pkgCustomText(s) : null,
      fileKey: s.qrFile?.objectKey ?? null
    })
  }
  if (!items.length) {
    error.value = '请至少选择一个商品'
    return
  }
  pkgBusy.value = true
  try {
    await addCartBatch(items)
    pkg.value = null
    await load()
    showTip(`已整包加入 ${items.length} 个商品`)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加入失败'
  } finally {
    pkgBusy.value = false
  }
}

function priceText(v: number | null | undefined) {
  return v === null || v === undefined ? '-' : Number(v).toFixed(2)
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>我要报货</h1>
          <div class="page-sub">按模式、物料类型、物料标签与使用区域筛选可报货物料</div>
        </div>
      </div>
      <button class="btn btn-ghost" type="button" @click="goCart">购物车（{{ cartCount }}）</button>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <section class="card filter-card">
      <div class="filter-row">
        <div class="fld">
          <label>物料名称</label>
          <input v-model="keyword" class="filter-input" placeholder="输入物料名称 / 编码" />
        </div>
        <div v-for="key in (['mode', 'area', 'tag'] as const)" :key="key" class="fld ms-fld">
          <label>{{ key === 'mode' ? '模式' : key === 'area' ? '使用区域' : '物料标签' }}</label>
          <div class="ms">
            <button type="button" class="ms-trigger" :class="{ has: msRef(key).value.length }" @click.stop="toggleMs(key)">
              <span class="ms-txt">{{ msText(key) }}</span><span class="ms-caret">▾</span>
            </button>
            <div v-if="openMs === key" class="ms-panel" @click.stop>
              <input v-model="msKw[key]" class="ms-search" :placeholder="'搜索' + (key === 'mode' ? '模式' : key === 'area' ? '区域' : '标签')" />
              <div class="ms-list">
                <button
                  v-for="o in filteredMsOptions(key)"
                  :key="o"
                  type="button"
                  class="ms-opt"
                  :class="{ on: msRef(key).value.includes(o) }"
                  @click="toggleMsValue(key, o)"
                >
                  <span class="ms-box">{{ msRef(key).value.includes(o) ? '✓' : '' }}</span>
                  <span>{{ o }}</span>
                </button>
              </div>
              <div class="ms-foot">
                <button type="button" class="link" @click="msClear(key)">清空</button>
                <button type="button" class="btn btn-primary btn-sm" @click="openMs = ''">确定</button>
              </div>
            </div>
          </div>
        </div>
        <div class="fld">
          <label>物料类型</label>
          <select v-model="typeSel" class="filter-input">
            <option value="全部">全部</option>
            <option value="regular">常规物料</option>
            <option value="custom">定制物料</option>
          </select>
        </div>
      </div>
      <div class="filter-foot">
        <span class="fl-lbl">已选条件</span>
        <template v-if="activeChips.length">
          <button v-for="c in activeChips" :key="c.key" class="chip" type="button" @click="removeChip(c.key)">
            <span>{{ c.label }}</span><span class="chip-x">×</span>
          </button>
        </template>
        <span v-else class="res-count">未设置条件，显示全部可报货物料</span>
        <span class="res-count">
          共 {{ filteredGoods.length }} 条结果{{ packages.length ? ' · 含 ' + packages.length + ' 个已上架推荐包' : '' }}
        </span>
        <div class="fl-btns">
          <button class="btn btn-ghost btn-sm" type="button" @click="goCart">购物车（{{ cartCount }}）</button>
          <button class="btn btn-ghost btn-sm" type="button" @click="resetFilters">重置</button>
          <button class="btn btn-primary btn-sm" type="button" @click="load">查询</button>
        </div>
      </div>
    </section>

    <div v-if="loading" class="empty">加载中...</div>
    <template v-else-if="filteredGoods.length || packages.length">
      <div class="goods-grid">
        <div v-for="p in packages" :key="'pkg-' + p.id" class="goods pkg-goods">
          <div class="goods-img">
            <span class="goods-kind pkg-badge">推荐包</span>
            <span class="gi">包</span>
          </div>
          <div class="goods-body">
            <div class="goods-name">{{ p.name }}</div>
            <div class="goods-meta">{{ p.tags.map(t => '#' + t).join(' ') }} · {{ p.goodsCount }} 个商品</div>
            <div class="goods-area">商品中心已上架推荐包 · 支持整包报货，可自选商品加入购物车</div>
            <div class="goods-tags"><span v-for="t in p.tags" :key="t">{{ t }}</span></div>
            <div class="goods-foot">
              <span class="goods-price"><i>¥</i>{{ priceText(p.refPrice) }}<em>起</em></span>
              <button class="btn btn-sm btn-primary" type="button" @click="openPkg(p)">+ 整包加入</button>
            </div>
          </div>
        </div>

        <div v-for="g in filteredGoods" :key="g.id" class="goods">
          <div class="goods-img">
            <span class="goods-kind" :class="{ custom: g.goodsType === 'custom' }">
              {{ g.goodsType === 'custom' ? '定制' : '常规' }}
            </span>
            <img v-if="g.imageUrl" :src="g.imageUrl" alt="样图" />
            <span v-else class="gi">物</span>
          </div>
          <div class="goods-body">
            <div class="goods-name">{{ g.goodsName }}</div>
            <div class="goods-meta">{{ g.goodsNo }} · {{ g.mode || '—' }}</div>
            <div class="goods-area" :title="'使用区域：' + g.area.join('、')">
              使用区域：{{ g.area.join('、') || '—' }}
            </div>
            <div v-if="g.children.length" class="goods-subs" @click="openSub(g)">
              <b>主物料</b> · 含 {{ g.children.length }} 个子物料（点击加入分项报货）
            </div>
            <div class="goods-tags"><span v-for="t in g.tags" :key="t">{{ t }}</span></div>
            <div class="goods-foot">
              <span class="goods-price"><i>¥</i>{{ priceText(g.price) }}<em>/{{ g.unit }}</em></span>
              <button v-if="g.inCart" class="btn btn-sm btn-cancel" type="button" @click="uncart(g)">× 取消</button>
              <button v-else-if="g.goodsType === 'custom'" class="btn btn-sm btn-soft" type="button" @click="openCustom(g)">
                + 加入
              </button>
              <button v-else class="btn btn-sm btn-soft" type="button" @click="quickAdd(g)">+ 加入</button>
            </div>
          </div>
        </div>
      </div>
    </template>
    <div v-else class="card">
      <div class="empty">没有符合条件的物料，试试减少已选条件或更换筛选</div>
    </div>

    <!-- 定制物料弹窗 -->
    <div v-if="customGoods" class="mask" @click.self="customGoods = null">
      <div class="cmodal">
        <header class="cm-head">
          <div>
            <h3>定制物料 · {{ customGoods.goodsName }}</h3>
            <p>{{ customGoods.goodsNo }} · {{ customGoods.mode || '—' }} · ¥{{ priceText(customGoods.price) }}/{{ customGoods.unit }}</p>
          </div>
          <button class="close" type="button" @click="customGoods = null">×</button>
        </header>
        <div class="cm-body">
          <div v-if="customError" class="form-error" style="margin-bottom: 10px">{{ customError }}</div>
          <p class="cm-req">
            定制数量与定制内容为必填；该物料已配置定制文案
            <span v-if="customGoods.ctexts.length">「{{ customGoods.ctexts.join('」「') }}」</span>。
          </p>
          <div class="frow">
            <label>数量 *</label>
            <div class="stepper">
              <button type="button" @click="customForm.qty = Math.max(1, customForm.qty - 1)">−</button>
              <input v-model.number="customForm.qty" type="number" min="1" />
              <button type="button" @click="customForm.qty = customForm.qty + 1">+</button>
            </div>
          </div>
          <div class="frow col">
            <label>定制内容 *</label>
            <textarea v-model="customForm.content" rows="3" placeholder="请输入定制内容" />
          </div>
          <div v-if="hasCtext(customGoods, '尺寸')" class="frow col">
            <label>定制尺寸<span v-if="sizeReqText(customGoods)" class="size-req">（要求：{{ sizeReqText(customGoods) }}）</span></label>
            <div class="dim2">
              <input v-model="customForm.width" type="number" placeholder="宽度 mm" />
              <span>×</span>
              <input v-model="customForm.height" type="number" placeholder="高度 mm" />
            </div>
          </div>
          <div v-if="hasCtext(customGoods, '二维码')" class="frow col">
            <label>二维码图片</label>
            <div class="qr-row">
              <label class="qr-upload">
                <input type="file" accept="image/png,image/jpeg" :disabled="customForm.qrBusy" @change="onQrFile" />
                {{ customForm.qrBusy ? '上传中...' : customForm.qrFile ? '重新上传' : '点击上传二维码图片' }}
              </label>
              <div v-if="customForm.qrFile" class="qr-prev">
                <img :src="customForm.qrFile.url" alt="二维码" />
                <button type="button" class="qr-del" @click="removeQr">移除</button>
              </div>
            </div>
          </div>
          <div v-if="hasCtext(customGoods, '菜品名称')" class="frow col">
            <label>菜品名称（从菜品管理选择，可多条）</label>
            <div class="dish-rows">
              <div v-for="(row, i) in customForm.dishes" :key="i" class="dish-row">
                <div class="dish-wrap">
                  <input
                    v-model="row.query"
                    class="dish-input"
                    placeholder="输入菜品名称模糊搜索"
                    @focus="row.open = true"
                    @input="row.open = true"
                    @blur="closeDish(row)"
                  />
                  <div v-if="row.open && filteredDishes(row).length" class="dish-sug">
                    <button
                      v-for="d in filteredDishes(row)"
                      :key="d.id"
                      type="button"
                      @mousedown.prevent="pickDish(row, d)"
                    >
                      <b>{{ d.nameCn }}</b>
                      <span>{{ d.nameEn || '—' }} · {{ d.storeNo }} {{ d.storeName || '' }} · ¥{{ d.price ?? '—' }}</span>
                    </button>
                  </div>
                </div>
                <input v-model="row.price" class="dish-price" type="number" placeholder="菜品价格" />
                <button type="button" class="dish-del" @click="removeDish(i)">删除</button>
              </div>
              <button type="button" class="dish-add" @click="addDish">+ 添加菜品</button>
            </div>
          </div>
          <div class="frow col">
            <label>备注</label>
            <input v-model="customForm.remark" placeholder="选填" />
          </div>
        </div>
        <footer class="cm-foot">
          <button class="btn btn-ghost" type="button" @click="customGoods = null">取消</button>
          <button class="btn btn-primary" type="button" :disabled="customBusy" @click="submitCustom">
            {{ customBusy ? '加入中...' : '确定加入' }}
          </button>
        </footer>
      </div>
    </div>

    <!-- 子物料清单弹窗 -->
    <div v-if="subGoods" class="mask" @click.self="subGoods = null">
      <div class="cmodal">
        <header class="cm-head">
          <div>
            <h3>主物料 · {{ subGoods.goodsName }}</h3>
            <p>{{ subGoods.goodsNo }} · 共 {{ subGoods.children.length }} 个子物料，支持分项报货</p>
          </div>
          <button class="close" type="button" @click="subGoods = null">×</button>
        </header>
        <div class="cm-body">
          <div v-for="c in subGoods.children" :key="c.id" class="sub-row">
            <input v-model="subSel[c.id].selected" type="checkbox" />
            <div class="sub-main">
              <div class="sub-name">{{ c.goodsName }} <span v-if="c.goodsType === 'custom'" class="tag">定制</span></div>
              <div class="sub-meta">{{ c.goodsNo }} · ¥{{ priceText(c.price) }}/{{ c.unit }}</div>
            </div>
            <input v-model.number="subSel[c.id].qty" class="qty-input" type="number" min="1" />
            <input
              v-if="c.goodsType === 'custom'"
              v-model="subSel[c.id].content"
              class="sub-content"
              placeholder="定制内容 *"
            />
          </div>
        </div>
        <footer class="cm-foot">
          <button class="btn btn-ghost" type="button" @click="subGoods = null">取消</button>
          <button class="btn btn-primary" type="button" :disabled="subBusy" @click="submitSub">
            {{ subBusy ? '加入中...' : '完成' }}
          </button>
        </footer>
      </div>
    </div>

    <!-- 整包加入弹窗 -->
    <div v-if="pkg" class="mask" @click.self="pkg = null">
      <div class="cmodal wide">
        <header class="cm-head">
          <div>
            <h3>{{ pkg.name }} · 整包报货</h3>
            <p>共 {{ pkg.goods.length }} 个商品 · 勾选后整包加入购物车，定制商品需填写定制内容</p>
          </div>
          <button class="close" type="button" @click="pkg = null">×</button>
        </header>
        <div class="cm-body">
          <div v-for="g in pkg.goods" :key="g.id" class="pkg-line" :class="{ off: !pkgSel[g.id].selected }">
            <div class="pkg-line-head">
              <input v-model="pkgSel[g.id].selected" type="checkbox" />
              <div class="sub-main">
                <div class="sub-name">
                  {{ g.goodsName }}
                  <span v-if="g.goodsType === 'custom'" class="tag">定制</span>
                </div>
                <div class="sub-meta">{{ g.goodsNo }} · ¥{{ priceText(g.price) }}/{{ g.unit }}</div>
              </div>
              <div class="pkg-qty">
                <label>数量</label>
                <input v-model.number="pkgSel[g.id].qty" class="qty-input" type="number" min="1" />
              </div>
            </div>
            <div v-if="g.goodsType === 'custom'" class="pkg-kit">
              <div class="frow col">
                <label>定制内容 *</label>
                <textarea v-model="pkgSel[g.id].content" rows="2" placeholder="请输入定制内容" />
              </div>
              <div v-if="hasCtext(g, '尺寸')" class="frow col">
                <label>
                  定制尺寸
                  <span v-if="sizeReqText(g)" class="size-req">（要求：{{ sizeReqText(g) }}）</span>
                </label>
                <div class="dim2">
                  <input v-model="pkgSel[g.id].width" type="number" placeholder="宽度 mm" />
                  <span>×</span>
                  <input v-model="pkgSel[g.id].height" type="number" placeholder="高度 mm" />
                </div>
              </div>
              <div v-if="hasCtext(g, '二维码')" class="frow col">
                <label>二维码图片</label>
                <div class="qr-row">
                  <label class="qr-upload">
                    <input
                      type="file"
                      accept="image/png,image/jpeg"
                      :disabled="pkgSel[g.id].qrBusy"
                      @change="onPkgQrFile(g, $event)"
                    />
                    {{
                      pkgSel[g.id].qrBusy
                        ? '上传中...'
                        : pkgSel[g.id].qrFile
                          ? '重新上传'
                          : '点击上传二维码图片'
                    }}
                  </label>
                  <div v-if="pkgSel[g.id].qrFile" class="qr-prev">
                    <img :src="pkgSel[g.id].qrFile?.url" alt="二维码" />
                    <button type="button" class="qr-del" @click="pkgSel[g.id].qrFile = null">移除</button>
                  </div>
                </div>
              </div>
              <div v-if="hasCtext(g, '菜品名称')" class="frow col">
                <label>菜品名称（从菜品管理选择，可多条）</label>
                <div class="dish-rows">
                  <div v-for="(row, i) in pkgSel[g.id].dishes" :key="i" class="dish-row">
                    <div class="dish-wrap">
                      <input
                        v-model="row.query"
                        class="dish-input"
                        placeholder="输入菜品名称模糊搜索"
                        @focus="row.open = true"
                        @input="row.open = true"
                        @blur="closeDish(row)"
                      />
                      <div v-if="row.open && filteredDishes(row).length" class="dish-sug">
                        <button
                          v-for="d in filteredDishes(row)"
                          :key="d.id"
                          type="button"
                          @mousedown.prevent="pickDish(row, d)"
                        >
                          <b>{{ d.nameCn }}</b>
                          <span>
                            {{ d.nameEn || '—' }} · {{ d.storeNo }} {{ d.storeName || '' }} · ¥{{ d.price ?? '—' }}
                          </span>
                        </button>
                      </div>
                    </div>
                    <input v-model="row.price" class="dish-price" type="number" placeholder="菜品价格" />
                    <button type="button" class="dish-del" @click="pkgSel[g.id].dishes.splice(i, 1)">删除</button>
                  </div>
                  <button
                    type="button"
                    class="dish-add"
                    @click="pkgSel[g.id].dishes.push({ query: '', price: '', open: false })"
                  >
                    + 添加菜品
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>
        <footer class="cm-foot">
          <button class="btn btn-ghost" type="button" @click="pkg = null">取消</button>
          <button class="btn btn-primary" type="button" :disabled="pkgBusy" @click="submitPkg">
            {{ pkgBusy ? '加入中...' : '确认加入' }}
          </button>
        </footer>
      </div>
    </div>

    <div v-if="tip" class="toast">{{ tip }}</div>
  </div>
</template>

<style scoped>
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.filter-card {
  margin-bottom: 16px;
  padding: 14px 16px 6px;
}

.filter-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 14px;
  margin-bottom: 10px;
}

.fld {
  display: flex;
  flex-direction: column;
  gap: 5px;
  min-width: 0;
}

.fld > label {
  font-size: 10.5px;
  color: var(--muted);
}

.filter-input {
  height: 32px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
  color: var(--t2);
  font-size: 12px;
  min-width: 150px;
}

.filter-input:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.ms {
  position: relative;
}

.ms-trigger {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  min-width: 150px;
  height: 32px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
  color: var(--t3);
  font-size: 12px;
}

.ms-trigger.has {
  border-color: var(--brand-mid);
  color: var(--brand);
  background: var(--brand-pale2);
}

.ms-txt {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ms-caret {
  color: var(--muted2);
  font-size: 10px;
}

.ms-panel {
  position: absolute;
  top: calc(100% + 6px);
  left: 0;
  z-index: 50;
  width: 260px;
  padding: 8px;
  border: 1px solid var(--line);
  border-radius: 9px;
  background: #fff;
  box-shadow: 0 16px 40px -12px rgba(20, 84, 58, 0.28);
}

.ms-search {
  width: 100%;
  height: 30px;
  margin-bottom: 6px;
  padding: 0 8px;
  border: 1px solid var(--line);
  border-radius: 6px;
  font-size: 12px;
}

.ms-list {
  max-height: 220px;
  overflow-y: auto;
}

.ms-opt {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 6px 8px;
  border-radius: 6px;
  color: var(--t3);
  font-size: 12px;
  text-align: left;
}

.ms-opt:hover {
  background: #f5faf7;
}

.ms-opt.on {
  color: var(--brand);
  font-weight: 600;
}

.ms-box {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 15px;
  height: 15px;
  border: 1px solid var(--line);
  border-radius: 4px;
  font-size: 10px;
  color: var(--brand);
}

.ms-opt.on .ms-box {
  border-color: var(--brand-mid);
  background: var(--brand-pale);
}

.ms-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid var(--line-2);
}

.ms-foot .link {
  color: var(--muted);
  font-size: 11.5px;
}

.filter-foot {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  padding: 10px 0;
  border-top: 1px solid var(--line-2);
}

.fl-lbl {
  color: var(--muted);
  font-size: 11px;
}

.chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 8px;
  border: 1px solid var(--brand-mid);
  border-radius: 12px;
  background: var(--brand-pale);
  color: var(--brand);
  font-size: 11px;
}

.chip-x {
  font-size: 12px;
  line-height: 1;
}

.res-count {
  color: var(--muted);
  font-size: 11px;
}

.fl-btns {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.goods-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.goods {
  display: flex;
  flex-direction: column;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fff;
  overflow: hidden;
  transition: 0.16s;
}

.goods:hover {
  box-shadow: 0 12px 30px -16px rgba(20, 84, 58, 0.3);
  transform: translateY(-1px);
}

.goods-img {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 120px;
  background: var(--brand-pale2);
}

.goods-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.gi {
  font-size: 26px;
  color: var(--brand-mid);
  opacity: 0.5;
}

.goods-kind {
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 1px 7px;
  border-radius: 4px;
  background: var(--brand);
  color: #fff;
  font-size: 10px;
  font-weight: 600;
}

.goods-kind.custom {
  background: #d9a23c;
}

.pkg-badge {
  background: #7a5cc0;
}

.goods-body {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 12px 14px 14px;
}

.goods-name {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--t1);
}

.goods-meta {
  font-size: 10.5px;
  color: var(--muted2);
}

.goods-area {
  font-size: 11px;
  color: var(--muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.goods-subs {
  font-size: 11px;
  color: var(--brand);
  background: var(--brand-pale2);
  border-radius: 6px;
  padding: 4px 8px;
  cursor: pointer;
}

.goods-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.goods-tags span {
  padding: 0 6px;
  border-radius: 4px;
  background: #f0f4f1;
  color: var(--t3);
  font-size: 10px;
  line-height: 17px;
}

.goods-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 4px;
}

.goods-price {
  color: var(--brand);
  font-size: 18px;
  font-weight: 700;
}

.goods-price i {
  font-size: 12px;
  font-style: normal;
}

.goods-price em {
  font-size: 10px;
  font-style: normal;
  color: var(--muted);
}

.btn-soft {
  background: var(--brand-pale);
  color: var(--brand);
}

.btn-cancel {
  background: #fff;
  border: 1px solid #f0d3ce;
  color: var(--danger);
}

/* 弹窗 */
.mask {
  position: fixed;
  inset: 0;
  z-index: 200;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgba(20, 35, 27, 0.45);
}

.cmodal {
  display: flex;
  flex-direction: column;
  width: 600px;
  max-width: 100%;
  max-height: 88vh;
  border-radius: var(--r-l);
  background: #fff;
  box-shadow: 0 24px 64px -20px rgba(20, 84, 58, 0.4);
}

.cmodal.wide {
  width: 760px;
}

.cm-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 18px 22px 14px;
  border-bottom: 1px solid var(--line);
}

.cm-head h3 {
  margin: 0 0 3px;
  font-size: 16px;
  font-weight: 700;
  color: var(--t1);
}

.cm-head p {
  margin: 0;
  color: var(--muted);
  font-size: 11.5px;
}

.close {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  color: var(--muted);
  font-size: 20px;
  line-height: 1;
}

.close:hover {
  background: var(--bg);
}

.cm-body {
  flex: 1;
  overflow-y: auto;
  padding: 16px 22px 20px;
}

.cm-req {
  margin: 0 0 14px;
  padding: 8px 10px;
  border-radius: 7px;
  background: var(--brand-pale2);
  color: var(--t3);
  font-size: 11.5px;
  line-height: 1.6;
}

.frow {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.frow.col {
  flex-direction: column;
  align-items: stretch;
  gap: 5px;
}

.frow.col > label {
  flex: 0 0 auto;
}

.size-req {
  color: var(--muted2);
  font-size: 10.5px;
  font-weight: 400;
}

.qr-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.qr-upload {
  display: inline-flex;
  align-items: center;
  padding: 7px 14px;
  border: 1px dashed var(--brand-mid);
  border-radius: 7px;
  background: var(--brand-pale2);
  color: var(--brand);
  font-size: 12px;
  cursor: pointer;
}

.qr-upload input {
  display: none;
}

.qr-prev {
  display: flex;
  align-items: center;
  gap: 8px;
}

.qr-prev img {
  width: 52px;
  height: 52px;
  object-fit: cover;
  border: 1px solid var(--line);
  border-radius: 8px;
}

.qr-del {
  color: var(--danger);
  font-size: 11.5px;
}

.dish-rows {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.dish-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.dish-wrap {
  position: relative;
  flex: 1;
}

.dish-input {
  width: 100%;
}

.dish-sug {
  position: absolute;
  top: calc(100% + 4px);
  left: 0;
  right: 0;
  z-index: 20;
  max-height: 200px;
  overflow-y: auto;
  padding: 4px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #fff;
  box-shadow: 0 16px 40px -12px rgba(20, 84, 58, 0.28);
}

.dish-sug button {
  display: flex;
  flex-direction: column;
  gap: 2px;
  width: 100%;
  padding: 6px 8px;
  border-radius: 6px;
  text-align: left;
}

.dish-sug button:hover {
  background: #f5faf7;
}

.dish-sug b {
  color: var(--t2);
  font-size: 12px;
}

.dish-sug span {
  color: var(--muted2);
  font-size: 10.5px;
}

.dish-price {
  width: 110px;
}

.dish-del {
  flex: 0 0 auto;
  color: var(--danger);
  font-size: 11.5px;
}

.dish-add {
  align-self: flex-start;
  padding: 5px 12px;
  border: 1px dashed var(--brand-mid);
  border-radius: 7px;
  background: var(--brand-pale2);
  color: var(--brand);
  font-size: 12px;
}

/* 整包报货 · 单商品块：头部一行 + 定制项按商品中心配置展开 */
.pkg-line {
  padding: 10px 0;
  border-bottom: 1px solid var(--line-2);
}

.pkg-line:last-child {
  border-bottom: 0;
}

.pkg-line.off {
  opacity: 0.55;
}

.pkg-line-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.pkg-line-head .sub-main {
  flex: 1;
  min-width: 0;
}

.pkg-qty {
  display: flex;
  align-items: center;
  gap: 6px;
  flex: 0 0 auto;
}

.pkg-qty label {
  color: var(--muted);
  font-size: 11px;
}

.pkg-kit {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin: 8px 0 2px 28px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #fbfdfc;
  border: 1px solid var(--line-2);
}

.pkg-kit .frow > label {
  flex: 0 0 88px;
}

.frow > label {
  flex: 0 0 72px;
  color: var(--t3);
  font-size: 12px;
}

.frow input,
.frow textarea {
  height: 34px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  font-size: 12.5px;
  font-family: inherit;
}

.frow textarea {
  height: auto;
  padding: 8px 10px;
  resize: vertical;
}

.frow input:focus,
.frow textarea:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.stepper {
  display: flex;
  align-items: center;
  gap: 4px;
}

.stepper button {
  width: 30px;
  height: 32px;
  border: 1px solid var(--line);
  border-radius: 6px;
  background: #fff;
  font-size: 16px;
  color: var(--t2);
}

.stepper input {
  width: 64px;
  text-align: center;
}

.dim2 {
  display: flex;
  align-items: center;
  gap: 8px;
}

.dim2 input {
  width: 120px;
}

.sub-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 4px;
  border-bottom: 1px dashed var(--line-2);
}

.sub-main {
  flex: 1;
  min-width: 0;
}

.sub-name {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--t2);
}

.sub-meta {
  font-size: 10.5px;
  color: var(--muted2);
  margin-top: 2px;
}

.qty-input {
  width: 60px;
  height: 30px;
  padding: 0 8px;
  border: 1px solid var(--line);
  border-radius: 6px;
  font-size: 12px;
}

.sub-content {
  flex: 0 0 180px;
  height: 30px;
  padding: 0 8px;
  border: 1px solid var(--line);
  border-radius: 6px;
  font-size: 11.5px;
}

.cm-foot {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  padding: 12px 22px;
  border-top: 1px solid var(--line);
  background: #fcfdfc;
  border-radius: 0 0 var(--r-l) var(--r-l);
}

.toast {
  position: fixed;
  top: 76px;
  left: 50%;
  z-index: 300;
  transform: translateX(-50%);
  padding: 8px 16px;
  border-radius: 8px;
  background: #1f2e27;
  color: #fff;
  font-size: 12px;
  box-shadow: 0 8px 20px -8px rgba(0, 0, 0, 0.45);
}
</style>
