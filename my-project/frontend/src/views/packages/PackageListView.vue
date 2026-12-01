<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  createPackage,
  fetchPackageDetail,
  fetchPackagePool,
  fetchPackages,
  shelfPackage,
  updatePackage,
  type PackageDetail,
  type PackageGoodsView,
  type PackageRow
} from '@/api/packages'
import AppIcon from '@/components/AppIcon.vue'
import { PKG_TAGS, SHOP_MODES, TEAM_NAMES } from '@/constants/package'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const router = useRouter()

const loading = ref(false)
const error = ref('')
const tip = ref('')
const packages = ref<PackageRow[]>([])

const formVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({
  name: '',
  tags: [] as string[],
  teamCodes: [] as string[],
  storeModes: [] as string[],
  goodsIds: [] as number[]
})
const selectedGoods = ref<PackageGoodsView[]>([])
const formError = ref('')
const saving = ref(false)
const formTitle = computed(() => (editingId.value === null ? '新建推荐包' : '编辑推荐包'))

const pool = ref<PackageGoodsView[]>([])
const pickerVisible = ref(false)
const pickerMode = ref('')
const pickerKw = ref('')
const pickerSel = ref<number[]>([])
const pickerFold = ref<Record<number, boolean>>({})

const detailVisible = ref(false)
const detail = ref<PackageDetail | null>(null)

const modeOptions = computed(() => {
  const set = new Set<string>()
  pool.value.forEach(g => {
    if (g.mode) set.add(g.mode)
  })
  return Array.from(set)
})
const mainPool = computed(() => pool.value.filter(g => !g.parentId))
const childrenOf = (parentId: number) => pool.value.filter(g => g.parentId === parentId)
const kw = computed(() => pickerKw.value.trim().toLowerCase())
const pickerList = computed(() =>
  mainPool.value.filter(g => {
    if (pickerMode.value && g.mode !== pickerMode.value) return false
    if (!kw.value) return true
    return hit(g) || childrenOf(g.id).some(hit)
  })
)
const detailGoods = computed(() => detail.value?.goods ?? [])
const detailTotal = computed(() => detailGoods.value.reduce((s, g) => s + Number(g.price || 0), 0))
const customCount = computed(() => detailGoods.value.filter(g => g.goodsType === 'custom').length)

function hit(g: PackageGoodsView) {
  return (g.goodsName + ' ' + g.goodsNo).toLowerCase().includes(kw.value)
}

function childHit(g: PackageGoodsView) {
  return Boolean(kw.value) && childrenOf(g.id).some(hit)
}

function foldedOpen(g: PackageGoodsView) {
  if (!childrenOf(g.id).length) return false
  return pickerFold.value[g.id] || childHit(g) || childrenOf(g.id).some(c => pickerSel.value.includes(c.id))
}

function toggleFold(id: number) {
  pickerFold.value[id] = !pickerFold.value[id]
}

function showTip(text: string) {
  tip.value = text
  window.setTimeout(() => {
    tip.value = ''
  }, 2000)
}

function toggle(arr: string[], value: string) {
  const i = arr.indexOf(value)
  if (i >= 0) {
    arr.splice(i, 1)
  } else {
    arr.push(value)
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    packages.value = await fetchPackages()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载推荐包失败'
  } finally {
    loading.value = false
  }
}

async function loadPool() {
  if (pool.value.length) {
    return
  }
  try {
    pool.value = await fetchPackagePool()
  } catch {
    pool.value = []
  }
}

function resetForm() {
  form.name = ''
  form.tags = []
  form.teamCodes = []
  form.storeModes = []
  form.goodsIds = []
  selectedGoods.value = []
  formError.value = ''
}

async function openCreate() {
  editingId.value = null
  resetForm()
  formVisible.value = true
  await loadPool()
}

async function openEdit(row: PackageRow) {
  editingId.value = row.id
  resetForm()
  formVisible.value = true
  await loadPool()
  try {
    const d = await fetchPackageDetail(row.id)
    form.name = d.name
    form.tags = d.tags.slice()
    form.teamCodes = d.teamCodes.slice()
    form.storeModes = d.storeModes.slice()
    form.goodsIds = d.goods.map(g => g.id)
    selectedGoods.value = d.goods.slice()
  } catch (e) {
    showTip(e instanceof Error ? e.message : '加载详情失败')
  }
}

function openPicker() {
  pickerMode.value = ''
  pickerKw.value = ''
  pickerSel.value = form.goodsIds.slice()
  pickerFold.value = {}
  pickerVisible.value = true
  loadPool()
}

function togglePick(id: number) {
  const i = pickerSel.value.indexOf(id)
  if (i >= 0) {
    pickerSel.value.splice(i, 1)
  } else {
    pickerSel.value.push(id)
  }
}

function pickConfirm() {
  form.goodsIds = pickerSel.value.slice()
  selectedGoods.value = pool.value.filter(g => pickerSel.value.includes(g.id))
  pickerVisible.value = false
}

function removeGoods(id: number) {
  form.goodsIds = form.goodsIds.filter(x => x !== id)
  selectedGoods.value = selectedGoods.value.filter(g => g.id !== id)
}

async function save() {
  if (!form.name.trim()) {
    formError.value = '请输入推荐包名称'
    return
  }
  if (!form.goodsIds.length) {
    formError.value = '请至少选择一个商品'
    return
  }
  saving.value = true
  formError.value = ''
  try {
    const payload = {
      name: form.name.trim(),
      tags: form.tags.slice(),
      teamCodes: form.teamCodes.slice(),
      storeModes: form.storeModes.slice(),
      goodsIds: form.goodsIds.slice()
    }
    if (editingId.value === null) {
      await createPackage(payload)
    } else {
      await updatePackage(editingId.value, payload)
    }
    formVisible.value = false
    await load()
    showTip('保存成功')
  } catch (e) {
    formError.value = e instanceof Error ? e.message : '保存失败'
  } finally {
    saving.value = false
  }
}

async function shelf(row: PackageRow, on: boolean) {
  try {
    await shelfPackage(row.id, on)
    await load()
    showTip(on ? '已上架，门店可在我要报货整包报货' : '已下架，我要报货已同步移除')
  } catch (e) {
    showTip(e instanceof Error ? e.message : '操作失败')
  }
}

async function shelfInDetail(on: boolean) {
  if (!detail.value) return
  try {
    await shelfPackage(detail.value.id, on)
    await load()
    detail.value = await fetchPackageDetail(detail.value.id)
    showTip(on ? '已上架，门店可在我要报货整包报货' : '已下架，我要报货已同步移除')
  } catch (e) {
    showTip(e instanceof Error ? e.message : '操作失败')
  }
}

function editFromDetail() {
  const id = detail.value?.id
  detailVisible.value = false
  const row = packages.value.find(p => p.id === id)
  if (row) {
    void openEdit(row)
  }
}

function goShop() {
  router.push('/shop')
}

async function openDetail(row: PackageRow) {
  try {
    detail.value = await fetchPackageDetail(row.id)
    detailVisible.value = true
  } catch (e) {
    showTip(e instanceof Error ? e.message : '加载详情失败')
  }
}

function money(v: number) {
  return '¥' + Number(v || 0).toFixed(2)
}

function sizeText(g: PackageGoodsView) {
  return g.widthMm && g.heightMm ? g.widthMm + ' × ' + g.heightMm : '—'
}

function dateOf(v: string | null) {
  if (!v) return '-'
  return v.includes('T') ? v.replace('T', ' ').slice(0, 16) : v
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>推荐包管理</h1>
          <div class="page-sub">把商品中心的常用商品组合成包，上架后门店可在我要报货整包报货</div>
        </div>
      </div>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <section class="card">
      <div class="card-head">
        <div>
          <h3>推荐包列表</h3>
          <div class="desc">共 {{ packages.length }} 个推荐包 · 点击卡片查看推荐包详情</div>
        </div>
        <button v-if="auth.hasPerm('package:create')" class="btn btn-sm btn-primary" type="button" @click="openCreate">
          + 新建推荐包
        </button>
      </div>
      <div class="card-body">
        <div v-if="loading" class="empty">加载中...</div>
        <div v-else-if="packages.length" class="pkg-grid">
          <div v-for="p in packages" :key="p.id" class="pkg-card" @click="openDetail(p)">
            <div class="pkg-img">
              <span class="pkg-count">{{ p.items }} 个商品</span>
              <span class="pkg-more">查看详情 ›</span>
              <span class="gi">包</span>
            </div>
            <div class="pkg-body">
              <div class="pkg-name">{{ p.name }}</div>
              <div class="pkg-meta">
                {{ p.tags.length ? p.tags.map(t => '#' + t).join(' ') : '未设置标签' }} · 创建：{{ p.creatorName || '—' }}
              </div>
              <div class="pkg-status">
                <span class="st st-gray">{{ dateOf(p.createdAt) }}</span>
                <span :class="p.shelf === 'onshelf' ? 'st st-done' : 'st st-gray'">
                  {{ p.shelf === 'onshelf' ? '已上架' : '未上架' }}
                </span>
              </div>
              <div class="pkg-foot" @click.stop>
                <template v-if="auth.hasPerm('package:edit')">
                  <button class="btn btn-sm btn-ghost" type="button" @click="openEdit(p)">编辑</button>
                  <button
                    v-if="auth.hasPerm('package:shelf')"
                    class="btn btn-sm"
                    :class="p.shelf === 'onshelf' ? 'btn-ghost' : 'btn-soft'"
                    type="button"
                    @click="shelf(p, p.shelf !== 'onshelf')"
                  >
                    {{ p.shelf === 'onshelf' ? '下架' : '上架' }}
                  </button>
                </template>
                <template v-else>
                  <button
                    v-if="p.shelf === 'onshelf'"
                    class="btn btn-sm btn-soft"
                    type="button"
                    @click="goShop"
                  >
                    <AppIcon name="cart" :size="13" /> 去报货
                  </button>
                  <span v-else class="st st-gray">未上架</span>
                </template>
              </div>
            </div>
          </div>
        </div>
        <div v-else class="empty">暂无推荐包，点击「新建推荐包」开始组合商品</div>
      </div>
    </section>

    <!-- 新建/编辑弹窗 -->
    <div v-if="formVisible" class="mask" @click.self="formVisible = false">
      <div class="modal-box">
        <header class="mbox-head">
          <div>
            <h3>{{ formTitle }}</h3>
            <p>从商品中心组合常用商品，保存后可上架供门店整包报货</p>
          </div>
          <button class="close" type="button" @click="formVisible = false">×</button>
        </header>
        <div class="mbox-body">
          <div v-if="formError" class="form-error">{{ formError }}</div>
          <label class="field">
            <span>推荐包名称 *</span>
            <input v-model="form.name" maxlength="128" placeholder="如：超级会员开业推荐包" />
          </label>
          <div class="chips-block">
            <label>适用标签（多选）</label>
            <div class="chips">
              <button
                v-for="t in PKG_TAGS"
                :key="t"
                type="button"
                class="chip"
                :class="{ on: form.tags.includes(t) }"
                @click="toggle(form.tags, t)"
              >
                {{ t }}
              </button>
            </div>
          </div>
          <div class="chips-block">
            <label>战队（多选）</label>
            <div class="chips">
              <button
                v-for="t in TEAM_NAMES"
                :key="t"
                type="button"
                class="chip"
                :class="{ on: form.teamCodes.includes(t) }"
                @click="toggle(form.teamCodes, t)"
              >
                {{ t }}
              </button>
            </div>
          </div>
          <div class="chips-block">
            <label>店模式（多选）</label>
            <div class="chips">
              <button
                v-for="t in SHOP_MODES"
                :key="t"
                type="button"
                class="chip"
                :class="{ on: form.storeModes.includes(t) }"
                @click="toggle(form.storeModes, t)"
              >
                {{ t }}
              </button>
            </div>
          </div>
          <div class="goods-block">
            <div class="goods-block-head">
              <label>包含商品 *</label>
              <button class="btn btn-sm btn-primary" type="button" @click="openPicker">+ 选择商品</button>
            </div>
            <div class="sel-goods">
              <div v-for="g in selectedGoods" :key="g.id" class="sel-row">
                <span class="nm">{{ g.goodsName }}</span>
                <span class="meta">{{ g.goodsNo }} · ¥{{ g.price }}/{{ g.unit }}</span>
                <button class="del" type="button" @click="removeGoods(g.id)">×</button>
              </div>
              <div v-if="selectedGoods.length === 0" class="empty-sel">
                尚未选择商品，点击「选择商品」从商品中心添加
              </div>
            </div>
          </div>
        </div>
        <footer class="mbox-foot">
          <button class="btn btn-ghost" type="button" @click="formVisible = false">取消</button>
          <button class="btn btn-primary" type="button" :disabled="saving" @click="save">
            {{ saving ? '保存中...' : '保存' }}
          </button>
        </footer>
      </div>
    </div>

    <!-- 商品选择弹窗 -->
    <div v-if="pickerVisible" class="mask" @click.self="pickerVisible = false">
      <div class="modal-box picker">
        <header class="mbox-head">
          <div>
            <h3>商品中心 · 选择商品</h3>
            <p>仅展示已上架商品 · 任意商品均可单独勾选加入推荐包</p>
          </div>
          <button class="close" type="button" @click="pickerVisible = false">×</button>
        </header>
        <div class="picker-filter">
          <select v-model="pickerMode">
            <option value="">全部模式</option>
            <option v-for="m in modeOptions" :key="m" :value="m">{{ m }}</option>
          </select>
          <input v-model="pickerKw" placeholder="输入商品名称 / 编码" />
          <span class="pcount">已选 {{ pickerSel.length }} 个</span>
        </div>
        <div class="picker-list">
          <div class="pick-tip">
            共 {{ pickerList.length }} 个已上架商品 · 左侧箭头可展开查看该商品下的其它商品，同样可勾选加入推荐包
          </div>
          <div v-for="g in pickerList" :key="g.id" class="pick-group">
            <label class="pick-row" :class="{ on: pickerSel.includes(g.id) }">
              <button
                v-if="childrenOf(g.id).length"
                class="fold"
                :class="{ open: foldedOpen(g) }"
                type="button"
                :title="foldedOpen(g) ? '收起子商品' : '展开子商品'"
                @click.prevent.stop="toggleFold(g.id)"
              >
                <AppIcon name="chevron" :size="13" />
              </button>
              <span v-else class="fold none" />
              <input type="checkbox" :checked="pickerSel.includes(g.id)" @change="togglePick(g.id)" />
              <span class="thumb">
                <AppIcon :name="g.goodsType === 'custom' ? 'packages' : 'materials'" :size="14" />
              </span>
              <span class="pi">
                <span class="nm">
                  {{ g.goodsName }}
                  <em v-if="childrenOf(g.id).length">另有 {{ childrenOf(g.id).length }} 项</em>
                </span>
                <span class="meta">
                  {{ g.goodsNo }} · {{ g.goodsType === 'custom' ? '定制' : '常规' }} · {{ g.mode || '—' }}
                </span>
                <span class="attr">材质：{{ g.material || '—' }} · 尺寸：{{ sizeText(g) }}</span>
              </span>
              <span class="pr">¥{{ g.price ?? '—' }}<i>/{{ g.unit }}</i></span>
            </label>
            <div v-if="foldedOpen(g)" class="pick-kids">
              <label
                v-for="c in childrenOf(g.id)"
                :key="c.id"
                class="pick-row kid"
                :class="{ on: pickerSel.includes(c.id) }"
              >
                <span class="rail">└</span>
                <input type="checkbox" :checked="pickerSel.includes(c.id)" @change="togglePick(c.id)" />
                <span class="thumb sm"><AppIcon name="materials" :size="12" /></span>
                <span class="pi">
                  <span class="nm">{{ c.goodsName }}</span>
                  <span class="meta">{{ c.goodsNo }}</span>
                  <span class="attr">材质：{{ c.material || '—' }} · 尺寸：{{ sizeText(c) }}</span>
                </span>
                <span class="pr">¥{{ c.price ?? '—' }}<i>/{{ c.unit }}</i></span>
              </label>
            </div>
          </div>
          <div v-if="pickerList.length === 0" class="empty">未找到匹配商品，请调整模式或名称后重新查询</div>
        </div>
        <footer class="mbox-foot">
          <span class="pcount">已选 {{ pickerSel.length }} 个商品</span>
          <button class="btn btn-ghost" type="button" @click="pickerVisible = false">取消</button>
          <button class="btn btn-primary" type="button" @click="pickConfirm">确定</button>
        </footer>
      </div>
    </div>

    <!-- 详情抽屉 -->
    <div v-if="detailVisible && detail" class="mask" @click.self="detailVisible = false">
      <div class="drawer">
        <header class="drawer-head">
          <div>
            <h3>推荐包详情</h3>
            <p>{{ detail.name }}</p>
          </div>
          <button class="close" type="button" @click="detailVisible = false">×</button>
        </header>
        <div class="drawer-body">
          <div class="pkgd-top">
            <span class="sub-thumb"><AppIcon name="packages" :size="22" /></span>
            <div class="pkgd-main">
              <h3>{{ detail.name }}</h3>
              <div class="pkgd-tags">
                <span v-if="!detail.tags.length" class="pkgd-tag muted">未设置标签</span>
                <span v-for="t in detail.tags" :key="t" class="pkgd-tag">#{{ t }}</span>
                <span :class="detail.shelf === 'onshelf' ? 'st st-done' : 'st st-gray'">
                  {{ detail.shelf === 'onshelf' ? '已上架' : '未上架' }}
                </span>
              </div>
              <div class="pkgd-sum">
                {{ detailGoods.length }} 个商品 · 参考总价 <b>{{ money(detailTotal) }}</b>
              </div>
            </div>
          </div>

          <div class="stat-strip">
            <span class="ss"><b>{{ detailGoods.length }}</b>商品数</span>
            <span class="ss"><b>{{ detailGoods.length - customCount }}</b>常规商品</span>
            <span class="ss"><b>{{ customCount }}</b>定制商品</span>
            <span class="ss"><b>{{ money(detailTotal) }}</b>参考总价</span>
            <span class="ss"><b>{{ detail.creatorName || '—' }}</b>创建人</span>
            <span class="ss"><b>{{ dateOf(detail.createdAt) }}</b>创建时间</span>
          </div>

          <div class="d-scope">
            适用战队：{{ detail.teamCodes.length ? detail.teamCodes.join('、') : '全部可见' }} ｜
            适用店模式：{{ detail.storeModes.length ? detail.storeModes.join('、') : '全部可见' }}
          </div>

          <div class="d-sec-head">
            <span>包含商品</span>
            <em>合计 {{ money(detailTotal) }}</em>
          </div>
          <div v-if="detail.goods.length" class="d-scroll">
            <div class="d-table">
              <div class="d-row head">
                <span>样图</span><span>商品名称</span><span>编码</span><span>模式</span>
                <span>类型</span><span>材质</span><span>尺寸(mm)</span><span>单价</span>
              </div>
              <div v-for="g in detail.goods" :key="g.id" class="d-row">
                <span class="d-thumb">
                  <AppIcon :name="g.goodsType === 'custom' ? 'packages' : 'materials'" :size="14" />
                </span>
                <span class="d-name">{{ g.goodsName }}</span>
                <span class="d-code">{{ g.goodsNo }}</span>
                <span>{{ g.mode || '—' }}</span>
                <span>
                  <span :class="g.goodsType === 'custom' ? 'st st-wait' : 'st st-gray'">
                    {{ g.goodsType === 'custom' ? '定制' : '常规' }}
                  </span>
                </span>
                <span class="muted">{{ g.material || '—' }}</span>
                <span class="num">{{ sizeText(g) }}</span>
                <span class="d-price">¥{{ g.price ?? '—' }}<i>/{{ g.unit }}</i></span>
              </div>
            </div>
          </div>
          <div v-else class="tbl-empty">该推荐包暂无商品，点击「编辑」从商品中心添加</div>
        </div>
        <footer class="drawer-foot">
          <button class="btn btn-ghost" type="button" @click="detailVisible = false">关闭</button>
          <template v-if="auth.hasPerm('package:edit')">
            <button class="btn btn-ghost" type="button" @click="editFromDetail">编辑</button>
            <button
              v-if="auth.hasPerm('package:shelf')"
              class="btn"
              :class="detail.shelf === 'onshelf' ? 'btn-soft' : 'btn-primary'"
              type="button"
              @click="shelfInDetail(detail.shelf !== 'onshelf')"
            >
              {{ detail.shelf === 'onshelf' ? '下架' : '上架' }}
            </button>
          </template>
          <button
            v-else-if="detail.shelf === 'onshelf'"
            class="btn btn-primary"
            type="button"
            @click="goShop"
          >
            去报货
          </button>
        </footer>
      </div>
    </div>

    <div v-if="tip" class="toast">{{ tip }}</div>
  </div>
</template>

<style scoped>
.pkg-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

.pkg-card {
  border: 1px solid var(--line);
  border-radius: 12px;
  background: #fff;
  overflow: hidden;
  cursor: pointer;
  transition: 0.16s;
}

.pkg-card:hover {
  box-shadow: 0 12px 30px -16px rgba(20, 84, 58, 0.3);
  transform: translateY(-1px);
}

.pkg-img {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 92px;
  background: var(--brand-pale2);
}

.pkg-img .gi {
  font-size: 26px;
  color: var(--brand-mid);
  opacity: 0.5;
}

.pkg-count {
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 1px 8px;
  border-radius: 4px;
  background: #7a5cc0;
  color: #fff;
  font-size: 10px;
  font-weight: 600;
}

.pkg-more {
  position: absolute;
  top: 8px;
  right: 10px;
  color: var(--brand);
  font-size: 10.5px;
}

.pkg-body {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 12px 14px 14px;
}

.pkg-name {
  font-size: 14px;
  font-weight: 700;
  color: var(--t1);
}

.pkg-meta {
  font-size: 10.5px;
  color: var(--muted2);
}

.pkg-status {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.pkg-foot {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
  margin-top: 4px;
}

.btn-soft {
  background: var(--brand-pale);
  color: var(--brand);
}

/* 弹窗通用 */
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

.modal-box {
  display: flex;
  flex-direction: column;
  width: 640px;
  max-width: 100%;
  max-height: 88vh;
  border-radius: var(--r-l);
  background: #fff;
  box-shadow: 0 24px 64px -20px rgba(20, 84, 58, 0.4);
}

.modal-box.picker {
  width: 780px;
}

.mbox-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 18px 22px 14px;
  border-bottom: 1px solid var(--line);
}

.mbox-head h3 {
  margin: 0 0 3px;
  font-size: 16px;
  font-weight: 700;
  color: var(--t1);
}

.mbox-head p {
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

.mbox-body {
  flex: 1;
  overflow-y: auto;
  padding: 16px 22px 20px;
}

.mbox-foot {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  padding: 12px 22px;
  border-top: 1px solid var(--line);
  background: #fcfdfc;
  border-radius: 0 0 var(--r-l) var(--r-l);
}

.field {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.field span {
  color: var(--t3);
  font-size: 11.5px;
}

.field input {
  height: 34px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  font-size: 12.5px;
}

.field input:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.chips-block {
  margin-top: 14px;
}

.chips-block > label {
  display: block;
  margin-bottom: 6px;
  color: var(--t3);
  font-size: 11.5px;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.chip {
  padding: 5px 12px;
  border: 1px solid var(--line);
  border-radius: 15px;
  background: #fff;
  color: var(--t3);
  font-size: 12px;
  transition: 0.14s;
}

.chip.on {
  border-color: var(--brand-mid);
  background: var(--brand-pale);
  color: var(--brand);
  font-weight: 600;
}

.goods-block {
  margin-top: 16px;
}

.goods-block-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.goods-block-head > label {
  color: var(--t3);
  font-size: 11.5px;
}

.sel-goods {
  border: 1px solid var(--line);
  border-radius: 9px;
  max-height: 200px;
  overflow-y: auto;
  padding: 6px;
}

.sel-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border-radius: 6px;
  font-size: 12px;
}

.sel-row:hover {
  background: #f5faf7;
}

.sel-row .nm {
  color: var(--t2);
  font-weight: 600;
}

.sel-row .meta {
  color: var(--muted2);
  font-size: 10.5px;
}

.sel-row .del {
  margin-left: auto;
  color: var(--danger);
  font-size: 15px;
}

.empty-sel {
  padding: 22px 0;
  text-align: center;
  color: var(--muted2);
  font-size: 11.5px;
}

/* 选择商品 */
.picker-filter {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 22px;
  border-bottom: 1px solid var(--line-2);
}

.picker-filter select,
.picker-filter input {
  height: 32px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  font-size: 12px;
}

.picker-filter input {
  flex: 1;
}

.pcount {
  color: var(--muted);
  font-size: 11.5px;
}

.picker-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px 16px 14px;
  max-height: 52vh;
}

.pick-tip {
  padding: 4px 6px 8px;
  color: var(--muted2);
  font-size: 11px;
}

.pick-group {
  border-bottom: 1px solid var(--line-2);
}

.pick-group:last-child {
  border-bottom: 0;
}

.pick-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  border-radius: 7px;
  cursor: pointer;
  font-size: 12px;
}

.pick-row:hover {
  background: #f5faf7;
}

.pick-row.on {
  background: var(--brand-pale);
}

.pick-row input {
  accent-color: var(--brand);
}

.fold {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  flex: none;
  color: var(--muted);
  border-radius: 4px;
  transition: 0.15s;
}

.fold.open :deep(svg) {
  transform: rotate(180deg);
}

.fold:not(.nofold):hover {
  background: var(--brand-pale);
  color: var(--brand);
}

.fold.none {
  visibility: hidden;
}

.pick-row .thumb {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  flex: none;
  border-radius: 6px;
  background: var(--brand-pale2);
  color: var(--brand-mid);
}

.pick-row .thumb.sm {
  width: 24px;
  height: 24px;
}

.pick-row .pi {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
  flex: 1;
}

.pick-row .nm {
  color: var(--t2);
  font-weight: 600;
}

.pick-row .nm em {
  margin-left: 6px;
  padding: 0 6px;
  border-radius: 8px;
  background: var(--brand-pale);
  color: var(--brand);
  font-size: 10px;
  font-style: normal;
  font-weight: 500;
}

.pick-row .meta {
  color: var(--muted2);
  font-size: 10.5px;
}

.pick-row .attr {
  color: var(--muted);
  font-size: 10.5px;
}

.pick-row .pr {
  margin-left: auto;
  flex: none;
  color: var(--brand);
  font-weight: 600;
}

.pick-row .pr i {
  font-style: normal;
  color: var(--muted2);
  font-size: 10px;
  font-weight: 400;
}

.pick-kids {
  padding: 0 0 6px 26px;
}

.pick-row.kid {
  background: #fbfdfc;
}

.pick-row.kid .rail {
  color: var(--line);
  font-size: 12px;
}

/* 详情抽屉 */
.drawer {
  position: absolute;
  top: 0;
  right: 0;
  bottom: 0;
  width: 780px;
  max-width: 100%;
  display: flex;
  flex-direction: column;
  background: #fff;
  box-shadow: -12px 0 40px -18px rgba(20, 84, 58, 0.4);
}

.drawer-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 18px 20px 14px;
  border-bottom: 1px solid var(--line);
}

.drawer-head h3 {
  margin: 0 0 3px;
  font-size: 16px;
  color: var(--t1);
}

.drawer-head p {
  margin: 0;
  color: var(--muted);
  font-size: 11.5px;
}

.drawer-body {
  flex: 1;
  overflow-y: auto;
  padding: 16px 20px 20px;
}

.pkgd-top {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.sub-thumb {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  flex: none;
  border-radius: 10px;
  background: var(--brand-pale2);
  color: var(--brand-mid);
}

.pkgd-main {
  min-width: 0;
}

.pkgd-main h3 {
  margin: 0 0 4px;
  font-size: 16px;
  color: var(--t1);
}

.pkgd-tags {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.pkgd-tag {
  padding: 1px 8px;
  border-radius: 10px;
  background: #f3eefc;
  color: #7a5cc0;
  font-size: 10.5px;
}

.pkgd-tag.muted {
  background: var(--bg);
  color: var(--muted2);
}

.pkgd-sum {
  margin-top: 6px;
  color: var(--t3);
  font-size: 11.5px;
}

.pkgd-sum b {
  color: var(--brand);
  font-size: 14px;
}

.stat-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 22px;
  margin: 14px 0;
  padding: 10px 14px;
  border: 1px solid var(--line-2);
  border-radius: 9px;
  background: #fbfdfc;
}

.stat-strip .ss {
  display: flex;
  flex-direction: column;
  gap: 1px;
  color: var(--muted2);
  font-size: 10.5px;
}

.stat-strip .ss b {
  color: var(--t1);
  font-size: 13px;
}

.d-scope {
  margin-bottom: 10px;
  color: var(--muted);
  font-size: 11px;
}

.d-sec-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.d-sec-head span {
  color: var(--t1);
  font-size: 13px;
  font-weight: 700;
}

.d-sec-head em {
  color: var(--brand);
  font-size: 11.5px;
  font-style: normal;
}

.d-scroll {
  overflow-x: auto;
  border: 1px solid var(--line);
  border-radius: 9px;
}

.d-table {
  min-width: 820px;
}

.d-row {
  display: grid;
  grid-template-columns: 44px 1.5fr 88px 108px 62px 120px 96px 92px;
  gap: 6px;
  padding: 8px 10px;
  align-items: center;
  border-bottom: 1px solid var(--line-2);
  color: var(--t2);
  font-size: 11px;
}

.d-row:last-child {
  border-bottom: 0;
}

.d-row.head {
  background: var(--brand-pale2);
  color: var(--muted);
  font-size: 10.5px;
}

.d-thumb {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  border-radius: 5px;
  background: #f5faf7;
  color: var(--brand-mid);
}

.d-name {
  display: flex;
  flex-direction: column;
  color: var(--t2);
  font-weight: 600;
}

.d-code {
  color: var(--muted);
  font-size: 10.5px;
}

.d-price {
  color: var(--brand);
  font-weight: 600;
  white-space: nowrap;
}

.d-price i {
  color: var(--muted2);
  font-size: 10px;
  font-style: normal;
  font-weight: 400;
}

.muted {
  color: var(--muted);
}

.num {
  font-variant-numeric: tabular-nums;
}

.tbl-empty {
  padding: 26px 0;
  text-align: center;
  color: var(--muted2);
  font-size: 11.5px;
}

.drawer-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 12px 20px;
  border-top: 1px solid var(--line);
  background: #fcfdfc;
}

/* 状态徽标 */
.st {
  display: inline-flex;
  align-items: center;
  padding: 1px 7px;
  border-radius: 4px;
  font-size: 10px;
  font-weight: 600;
}

.st-gray {
  background: var(--bg);
  color: var(--muted);
}

.st-done {
  background: var(--brand-pale);
  color: var(--brand);
}

.st-wait {
  background: #fdf3e3;
  color: #b57a1d;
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
