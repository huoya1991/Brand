<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  auditGoods,
  batchOfflineGoods,
  batchPassGoods,
  batchPublishGoods,
  deleteGoods,
  downloadGoodsTemplate,
  fetchGoods,
  fetchGoodsDetail,
  fetchGoodsOptions,
  fetchGoodsStats,
  importGoodsExcel,
  offlineGoods,
  publishGoods,
  relateGoodsChildren,
  relateGoodsStores,
  type GoodsChildView,
  type GoodsImportResult,
  type GoodsOptions,
  type GoodsRow,
  type GoodsStats
} from '@/api/goods'
import {
  AUDIT_STATUS_OPTIONS,
  GOODS_MODES,
  GOODS_TYPE_OPTIONS,
  labelOf,
  goodsTypeLabel
} from '@/constants/goods'
import { useAuthStore } from '@/stores/auth'
import GoodsFormModal from './GoodsFormModal.vue'

const auth = useAuthStore()

const query = reactive({
  keyword: '',
  mode: '',
  goodsType: '',
  auditStatus: '',
  shelfStatus: ''
})

const rows = ref<GoodsRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const error = ref('')

const stats = ref<GoodsStats>({ total: 0, pending: 0, onShelf: 0, offShelf: 0, updatedAt: '' })
const options = ref<GoodsOptions>({ stores: [], tags: [], goodsPool: [] })

const expanded = ref<Record<number, boolean>>({})
const childrenMap = ref<Record<number, GoodsChildView[]>>({})

const formVisible = ref(false)
const editingId = ref<number | null>(null)

const auditTarget = ref<GoodsRow | null>(null)
const auditNote = ref('')
const auditBusy = ref(false)

const deleting = ref<GoodsRow | null>(null)
const deletingBusy = ref(false)
const batchBusy = ref(false)
const tip = ref('')

const importVisible = ref(false)
const importFile = ref<File | null>(null)
const importBusy = ref(false)
const importResult = ref<GoodsImportResult | null>(null)
const importError = ref('')

// 关联门店
const relStoreTarget = ref<GoodsRow | null>(null)
const relStoreSelected = ref<string[]>([])
const relStoreLeftChecked = ref<string[]>([])
const relStoreRightChecked = ref<string[]>([])
const relStoreKeyword = ref('')
const relStoreBusy = ref(false)

// 关联子物料
const relSubTarget = ref<GoodsRow | null>(null)
const relSubSelected = ref<number[]>([])
const relSubLeftChecked = ref<number[]>([])
const relSubRightChecked = ref<number[]>([])
const relSubKeyword = ref('')
const relSubBusy = ref(false)

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))
const activeFilters = computed(() => {
  let n = 0
  if (query.keyword.trim()) n += 1
  if (query.mode) n += 1
  if (query.goodsType) n += 1
  if (query.auditStatus) n += 1
  if (query.shelfStatus) n += 1
  return n
})

const relStoreLeft = computed(() =>
  options.value.stores.filter(
    s =>
      !relStoreSelected.value.includes(s.storeNo) &&
      (!relStoreKeyword.value.trim() ||
        (s.storeNo + s.storeName).toLowerCase().includes(relStoreKeyword.value.trim().toLowerCase()))
  )
)
const relStoreRight = computed(() =>
  options.value.stores.filter(s => relStoreSelected.value.includes(s.storeNo))
)
const relSubLeft = computed(() =>
  options.value.goodsPool.filter(
    g =>
      !relSubSelected.value.includes(g.id) &&
      (!relSubTarget.value || g.id !== relSubTarget.value.id) &&
      (!relSubKeyword.value.trim() || g.label.toLowerCase().includes(relSubKeyword.value.trim().toLowerCase()))
  )
)
const relSubRight = computed(() => options.value.goodsPool.filter(g => relSubSelected.value.includes(g.id)))

function showTip(text: string) {
  tip.value = text
  window.setTimeout(() => {
    tip.value = ''
  }, 2000)
}

async function loadStats() {
  try {
    stats.value = await fetchGoodsStats()
  } catch {
    // 统计失败不阻断列表
  }
}

async function loadOptions() {
  try {
    options.value = await fetchGoodsOptions()
  } catch {
    options.value = { stores: [], tags: [], goodsPool: [] }
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await fetchGoods({
      page: page.value,
      size: size.value,
      keyword: query.keyword.trim() || undefined,
      mode: query.mode || undefined,
      goodsType: query.goodsType || undefined,
      auditStatus: query.auditStatus || undefined,
      shelfStatus: query.shelfStatus || undefined
    })
    rows.value = result.list
    total.value = result.total
    expanded.value = {}
    childrenMap.value = {}
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载物料失败'
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

async function refreshAll() {
  await Promise.all([loadStats(), load()])
}

function search() {
  page.value = 1
  return load()
}

function reset() {
  query.keyword = ''
  query.mode = ''
  query.goodsType = ''
  query.auditStatus = ''
  query.shelfStatus = ''
  search()
}

function changePage(next: number) {
  if (next < 1 || next > totalPages.value || next === page.value) {
    return
  }
  page.value = next
  load()
}

async function toggleFold(row: GoodsRow) {
  if (row.childCount === 0) {
    return
  }
  if (expanded.value[row.id]) {
    expanded.value = { ...expanded.value, [row.id]: false }
    return
  }
  expanded.value = { ...expanded.value, [row.id]: true }
  if (!childrenMap.value[row.id]) {
    try {
      const d = await fetchGoodsDetail(row.id)
      childrenMap.value = { ...childrenMap.value, [row.id]: d.children }
    } catch {
      childrenMap.value = { ...childrenMap.value, [row.id]: [] }
    }
  }
}

function openCreate() {
  editingId.value = null
  formVisible.value = true
}

function openEdit(row: GoodsRow) {
  editingId.value = row.id
  formVisible.value = true
}

function onFormSaved() {
  formVisible.value = false
  refreshAll()
}

function statusPill(row: GoodsRow) {
  if (row.auditStatus === 'unaudited') {
    return row.rejected ? { cls: 'tag tag-danger', text: '已驳回' } : { cls: 'tag tag-gold', text: '待审核' }
  }
  if (row.shelfStatus === 'onshelf') {
    return { cls: 'tag', text: '已上架' }
  }
  return { cls: 'tag tag-gray', text: '已审核' }
}

function openAudit(row: GoodsRow) {
  auditTarget.value = row
  auditNote.value = ''
}

async function submitAudit(approve: boolean) {
  if (!auditTarget.value) {
    return
  }
  if (!approve && !auditNote.value.trim()) {
    showTip('请填写驳回原因')
    return
  }
  auditBusy.value = true
  try {
    await auditGoods(auditTarget.value.id, approve, auditNote.value.trim() || null)
    auditTarget.value = null
    showTip(approve ? '审核通过' : '已驳回')
    refreshAll()
  } catch (e) {
    showTip(e instanceof Error ? e.message : '操作失败')
  } finally {
    auditBusy.value = false
  }
}

async function doPublish(row: GoodsRow) {
  try {
    await publishGoods(row.id)
    showTip('已上架')
    refreshAll()
  } catch (e) {
    showTip(e instanceof Error ? e.message : '上架失败')
  }
}

async function doOffline(row: GoodsRow) {
  try {
    await offlineGoods(row.id)
    showTip('已下架')
    refreshAll()
  } catch (e) {
    showTip(e instanceof Error ? e.message : '下架失败')
  }
}

async function confirmDelete() {
  if (!deleting.value) {
    return
  }
  deletingBusy.value = true
  try {
    await deleteGoods(deleting.value.id)
    deleting.value = null
    if (rows.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    refreshAll()
  } catch (e) {
    showTip(e instanceof Error ? e.message : '删除失败')
  } finally {
    deletingBusy.value = false
  }
}

async function runBatch(kind: 'pass' | 'publish' | 'offline') {
  batchBusy.value = true
  try {
    let n = 0
    if (kind === 'pass') n = await batchPassGoods()
    else if (kind === 'publish') n = await batchPublishGoods()
    else n = await batchOfflineGoods()
    showTip(`已处理 ${n} 个物料`)
    refreshAll()
  } catch (e) {
    showTip(e instanceof Error ? e.message : '批量操作失败')
  } finally {
    batchBusy.value = false
  }
}

function openImport() {
  importVisible.value = true
  importFile.value = null
  importResult.value = null
  importError.value = ''
}

function onImportFile(event: Event) {
  const input = event.target as HTMLInputElement
  importFile.value = input.files && input.files[0] ? input.files[0] : null
  importResult.value = null
  importError.value = ''
}

async function downloadTemplate() {
  try {
    await downloadGoodsTemplate()
  } catch (e) {
    showTip(e instanceof Error ? e.message : '下载模板失败')
  }
}

async function submitImport() {
  if (!importFile.value) {
    importError.value = '请选择 Excel 文件'
    return
  }
  importBusy.value = true
  importError.value = ''
  try {
    importResult.value = await importGoodsExcel(importFile.value)
    refreshAll()
  } catch (e) {
    importError.value = e instanceof Error ? e.message : '导入失败'
  } finally {
    importBusy.value = false
  }
}

async function openRelStore(row: GoodsRow) {
  relStoreTarget.value = row
  relStoreSelected.value = []
  relStoreLeftChecked.value = []
  relStoreRightChecked.value = []
  relStoreKeyword.value = ''
  try {
    const d = await fetchGoodsDetail(row.id)
    relStoreSelected.value = d.storeNos.slice()
  } catch {
    relStoreSelected.value = []
  }
}

function addStores() {
  const add = relStoreLeftChecked.value.filter(no => !relStoreSelected.value.includes(no))
  relStoreSelected.value = [...relStoreSelected.value, ...add]
  relStoreLeftChecked.value = []
}

function removeStores() {
  relStoreSelected.value = relStoreSelected.value.filter(no => !relStoreRightChecked.value.includes(no))
  relStoreRightChecked.value = []
}

async function saveRelStore() {
  if (!relStoreTarget.value) {
    return
  }
  relStoreBusy.value = true
  try {
    await relateGoodsStores(relStoreTarget.value.id, relStoreSelected.value)
    relStoreTarget.value = null
    showTip('关联门店已保存')
    refreshAll()
  } catch (e) {
    showTip(e instanceof Error ? e.message : '保存失败')
  } finally {
    relStoreBusy.value = false
  }
}

async function openRelSub(row: GoodsRow) {
  relSubTarget.value = row
  relSubSelected.value = []
  relSubLeftChecked.value = []
  relSubRightChecked.value = []
  relSubKeyword.value = ''
  try {
    const d = await fetchGoodsDetail(row.id)
    relSubSelected.value = d.children.map(c => c.id)
  } catch {
    relSubSelected.value = []
  }
}

function addSubs() {
  const add = relSubLeftChecked.value.filter(id => !relSubSelected.value.includes(id))
  relSubSelected.value = [...relSubSelected.value, ...add]
  relSubLeftChecked.value = []
}

function removeSubs() {
  relSubSelected.value = relSubSelected.value.filter(id => !relSubRightChecked.value.includes(id))
  relSubRightChecked.value = []
}

async function saveRelSub() {
  if (!relSubTarget.value) {
    return
  }
  relSubBusy.value = true
  try {
    await relateGoodsChildren(relSubTarget.value.id, relSubSelected.value)
    relSubTarget.value = null
    showTip('关联子物料已保存')
    refreshAll()
  } catch (e) {
    showTip(e instanceof Error ? e.message : '保存失败')
  } finally {
    relSubBusy.value = false
  }
}

function money(v: number | null) {
  return v === null || v === undefined ? '-' : `¥${Number(v).toFixed(2)}`
}

function dim(row: { widthMm: number | null; heightMm: number | null }) {
  return row.widthMm && row.heightMm ? `${row.widthMm} × ${row.heightMm}` : '—'
}

function dateOf(v: string | null) {
  if (!v) return '-'
  return v.includes('T') ? v.replace('T', ' ').slice(0, 16) : v
}

onMounted(() => {
  loadOptions()
  refreshAll()
})
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>商品中心管理</h1>
          <div class="page-sub">物料主数据 · 审核与上下架维度 · 已上架物料门店端可见</div>
        </div>
      </div>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <section class="card filter-card">
      <div class="filters">
        <div class="fld">
          <label>模式</label>
          <select v-model="query.mode" class="filter-input">
            <option value="">全部</option>
            <option v-for="m in GOODS_MODES" :key="m" :value="m">{{ m }}</option>
          </select>
        </div>
        <div class="fld">
          <label>物料类型</label>
          <select v-model="query.goodsType" class="filter-input">
            <option value="">全部</option>
            <option v-for="t in GOODS_TYPE_OPTIONS" :key="t.value" :value="t.value">{{ t.label }}</option>
          </select>
        </div>
        <div class="fld">
          <label>是否审核</label>
          <select v-model="query.auditStatus" class="filter-input">
            <option value="">全部</option>
            <option v-for="a in AUDIT_STATUS_OPTIONS" :key="a.value" :value="a.value">{{ a.label }}</option>
          </select>
        </div>
        <div class="fld">
          <label>是否上架</label>
          <select v-model="query.shelfStatus" class="filter-input">
            <option value="">全部</option>
            <option value="onshelf">已上架</option>
            <option value="offshelf">已下架</option>
          </select>
        </div>
        <div class="fld">
          <label>物料名称</label>
          <input v-model="query.keyword" class="filter-input wide" placeholder="物料名称 / 编码" @keyup.enter="search" />
        </div>
      </div>
      <div class="filter-foot">
        <button class="btn btn-primary btn-sm" type="button" @click="search">查询</button>
        <button class="btn btn-ghost btn-sm" type="button" @click="reset">重置</button>
        <span class="fcount">已选 {{ activeFilters }} 个条件 · 共 {{ total }} 条物料</span>
      </div>
    </section>

    <section class="card">
      <div class="card-head">
        <div>
          <h3>物料列表</h3>
          <div class="desc">样图、价格、材质、尺寸与备注为门店端展示口径 · 共 {{ total }} 条</div>
        </div>
        <div class="head-actions">
          <button
            v-if="auth.hasPerm('goods:create')"
            class="btn btn-sm btn-primary"
            type="button"
            @click="openCreate"
          >
            + 新增物料
          </button>
          <button
            v-if="auth.hasPerm('goods:shelf')"
            class="btn btn-sm btn-soft"
            type="button"
            :disabled="batchBusy"
            @click="runBatch('publish')"
          >
            一键上架
          </button>
          <button
            v-if="auth.hasPerm('goods:shelf')"
            class="btn btn-sm btn-ghost"
            type="button"
            :disabled="batchBusy"
            @click="runBatch('offline')"
          >
            一键下架
          </button>
          <button
            v-if="auth.hasPerm('goods:audit')"
            class="btn btn-sm btn-primary"
            type="button"
            :disabled="batchBusy"
            @click="runBatch('pass')"
          >
            一键通过
          </button>
          <button
            v-if="auth.hasPerm('goods:import')"
            class="btn btn-sm btn-ghost"
            type="button"
            @click="openImport"
          >
            一键导入
          </button>
        </div>
      </div>

      <div class="card-body">
        <div class="stat-strip">
          <span class="ss"><b>{{ stats.total }}</b>总数量</span>
          <span class="ss"><i class="dot dot-gold" /><b>{{ stats.pending }}</b>待审核</span>
          <span class="ss"><i class="dot dot-green" /><b>{{ stats.onShelf }}</b>已上架</span>
          <span class="ss"><i class="dot dot-gray" /><b>{{ stats.offShelf }}</b>已下架</span>
          <span class="stat-time">数据更新于 {{ dateOf(stats.updatedAt) }}</span>
        </div>

        <div class="table-wrap">
          <table class="table goods-table">
            <thead>
              <tr>
                <th class="th-fold"></th>
                <th>样图</th>
                <th>物料名称</th>
                <th class="right">价格</th>
                <th>单位</th>
                <th>材质</th>
                <th>尺寸(mm)</th>
                <th>备注</th>
                <th class="right">操作</th>
              </tr>
            </thead>
            <tbody>
              <template v-for="row in rows" :key="row.id">
                <tr>
                  <td class="th-fold">
                    <button
                      v-if="row.childCount > 0"
                      class="fold-btn"
                      :class="{ open: expanded[row.id] }"
                      type="button"
                      :title="expanded[row.id] ? '收起' : `展开 ${row.childCount} 个子物料`"
                      @click="toggleFold(row)"
                    >
                      ›
                    </button>
                  </td>
                  <td>
                    <div v-if="row.firstImageUrl" class="pic-th">
                      <img :src="row.firstImageUrl" alt="样图" />
                    </div>
                    <div v-else class="pic-th"><span class="p">图</span></div>
                  </td>
                  <td>
                    <div class="name-line">
                      <span class="mat-name">{{ row.goodsName }}</span>
                      <span v-if="row.childCount > 0" class="kids-badge">含 {{ row.childCount }} 子物料</span>
                    </div>
                    <div class="meta-line">{{ row.goodsNo }} · {{ goodsTypeLabel(row.goodsType) }}<template v-if="row.mode"> · {{ row.mode }}</template></div>
                    <span
                      :class="statusPill(row).cls"
                      :title="row.rejected ? (row.rejectNote || '') : ''"
                    >{{ statusPill(row).text }}</span>
                  </td>
                  <td class="right num">{{ money(row.price) }}</td>
                  <td>{{ row.unit }}</td>
                  <td class="muted-cell">{{ row.material || '—' }}</td>
                  <td class="muted-cell">{{ dim(row) }}</td>
                  <td class="muted-cell remark-cell">{{ row.remark || '—' }}</td>
                  <td class="right nowrap">
                    <div class="row-actions">
                      <template v-if="row.auditStatus === 'unaudited'">
                        <button
                          v-if="auth.hasPerm('goods:edit')"
                          class="btn btn-sm btn-ghost"
                          type="button"
                          @click="openEdit(row)"
                        >
                          编辑
                        </button>
                        <button
                          v-if="auth.hasPerm('goods:relate-store')"
                          class="btn btn-sm btn-ghost"
                          type="button"
                          @click="openRelStore(row)"
                        >
                          关联门店
                        </button>
                        <button
                          v-if="auth.hasPerm('goods:audit')"
                          class="btn btn-sm btn-primary"
                          type="button"
                          @click="openAudit(row)"
                        >
                          审核
                        </button>
                      </template>
                      <template v-else>
                        <button
                          v-if="auth.hasPerm('goods:shelf')"
                          class="btn btn-sm"
                          :class="row.shelfStatus === 'onshelf' ? 'btn-ghost' : 'btn-primary'"
                          type="button"
                          @click="row.shelfStatus === 'onshelf' ? doOffline(row) : doPublish(row)"
                        >
                          {{ row.shelfStatus === 'onshelf' ? '下架' : '上架' }}
                        </button>
                        <button
                          v-if="auth.hasPerm('goods:relate-sub')"
                          class="btn btn-sm btn-ghost"
                          type="button"
                          @click="openRelSub(row)"
                        >
                          关联子物料<template v-if="row.childCount > 0">({{ row.childCount }})</template>
                        </button>
                      </template>
                      <button
                        v-if="auth.hasPerm('goods:delete') && row.shelfStatus !== 'onshelf'"
                        class="btn btn-sm btn-danger-soft"
                        type="button"
                        @click="deleting = row"
                      >
                        删除
                      </button>
                    </div>
                  </td>
                </tr>
                <template v-if="expanded[row.id]">
                  <tr v-for="child in childrenMap[row.id] || []" :key="`c-${child.id}`" class="sub-row">
                    <td />
                    <td><div class="pic-th"><span class="p">图</span></div></td>
                    <td>
                      <div class="sub-name">
                        <span class="rail">└</span>
                        <span class="mat-name">{{ child.goodsName }}</span>
                        <span class="tag">子物料</span>
                      </div>
                      <div class="meta-line">{{ child.goodsNo }} · {{ goodsTypeLabel(child.goodsType) }}</div>
                    </td>
                    <td class="right num">{{ money(child.price) }}</td>
                    <td>{{ child.unit }}</td>
                    <td class="muted-cell">{{ child.material || '—' }}</td>
                    <td class="muted-cell">{{ dim(child) }}</td>
                    <td class="muted-cell">主物料子项</td>
                    <td class="right muted-cell">随主物料报货</td>
                  </tr>
                </template>
              </template>
            </tbody>
          </table>
        </div>

        <div v-if="loading" class="empty">加载中...</div>
        <div v-else-if="rows.length === 0" class="empty">没有符合条件的物料</div>

        <div v-if="total > 0" class="pager">
          <span>共 {{ total }} 条 · 第 {{ page }} / {{ totalPages }} 页</span>
          <div class="pager-btns">
            <button class="btn btn-ghost btn-sm" type="button" :disabled="page <= 1" @click="changePage(page - 1)">上一页</button>
            <button class="btn btn-ghost btn-sm" type="button" :disabled="page >= totalPages" @click="changePage(page + 1)">下一页</button>
          </div>
        </div>
      </div>
    </section>

    <GoodsFormModal
      :visible="formVisible"
      :goods-id="editingId"
      :options="options"
      @close="formVisible = false"
      @saved="onFormSaved"
    />

    <!-- 审核弹窗 -->
    <div v-if="auditTarget" class="mask" @click.self="auditTarget = null">
      <div class="modal-box">
        <header class="mbox-head">
          <div>
            <h3>物料审核</h3>
            <p>{{ auditTarget.goodsNo }} · 待媒介采购部确认</p>
          </div>
          <button class="close" type="button" @click="auditTarget = null">×</button>
        </header>
        <div class="mbox-body">
          <div class="kv2">
            <div class="kv-row"><span>物料名称</span><b>{{ auditTarget.goodsName }}</b></div>
            <div class="kv-row"><span>物料编码</span><b>{{ auditTarget.goodsNo }}</b></div>
            <div class="kv-row"><span>模式</span><b>{{ auditTarget.mode || '—' }}</b></div>
            <div class="kv-row"><span>使用区域</span><b>{{ auditTarget.area || '—' }}</b></div>
            <div class="kv-row"><span>物料类型</span><b>{{ goodsTypeLabel(auditTarget.goodsType) }}</b></div>
            <div class="kv-row"><span>物料标签</span><b>{{ auditTarget.tags || '—' }}</b></div>
            <div class="kv-row"><span>材质</span><b>{{ auditTarget.material || '—' }}</b></div>
            <div class="kv-row"><span>尺寸</span><b>{{ dim(auditTarget) }} mm</b></div>
            <div class="kv-row"><span>价格</span><b>{{ money(auditTarget.price) }} / {{ auditTarget.unit }}</b></div>
            <div class="kv-row"><span>备注</span><b>{{ auditTarget.remark || '—' }}</b></div>
          </div>
          <label class="field" style="margin-top: 14px">
            <span>驳回原因（驳回时必填）</span>
            <textarea v-model="auditNote" rows="2" maxlength="500" placeholder="如：材质与工艺不符规范，请修改后重新提交" />
          </label>
        </div>
        <footer class="mbox-foot">
          <button class="btn btn-ghost" type="button" @click="auditTarget = null">取消</button>
          <button class="btn btn-danger" type="button" :disabled="auditBusy" @click="submitAudit(false)">驳回</button>
          <button class="btn btn-primary" type="button" :disabled="auditBusy" @click="submitAudit(true)">审核通过</button>
        </footer>
      </div>
    </div>

    <!-- 关联门店穿梭 -->
    <div v-if="relStoreTarget" class="mask" @click.self="relStoreTarget = null">
      <div class="modal-box wide">
        <header class="mbox-head">
          <div>
            <h3>配置【{{ relStoreTarget.goodsName }}】关联门店</h3>
            <p>{{ relStoreTarget.goodsNo }} · 门店可见范围，保存后门店端即时生效</p>
          </div>
          <button class="close" type="button" @click="relStoreTarget = null">×</button>
        </header>
        <div class="mbox-body">
          <div class="tf">
            <div class="tf-panel">
              <div class="tf-head">未关联门店列表<span class="cnt">{{ relStoreLeft.length }} 项</span></div>
              <div class="tf-search">
                <input v-model="relStoreKeyword" placeholder="门店名称 / 编号" />
              </div>
              <div class="tf-body">
                <label v-for="s in relStoreLeft" :key="s.storeNo" class="tf-row">
                  <input v-model="relStoreLeftChecked" type="checkbox" :value="s.storeNo" />
                  <span class="no">{{ s.storeNo }}</span>
                  <span class="nm">{{ s.storeName }}</span>
                </label>
                <div v-if="relStoreLeft.length === 0" class="tf-empty">没有符合条件的门店</div>
              </div>
            </div>
            <div class="tf-mid">
              <button class="tf-btn" type="button" @click="addStores">» 添加</button>
              <button class="tf-btn off" type="button" @click="removeStores">« 移除</button>
            </div>
            <div class="tf-panel">
              <div class="tf-head">已关联门店列表<span class="cnt">{{ relStoreRight.length }} 项</span></div>
              <div class="tf-body">
                <label v-for="s in relStoreRight" :key="s.storeNo" class="tf-row">
                  <input v-model="relStoreRightChecked" type="checkbox" :value="s.storeNo" />
                  <span class="no">{{ s.storeNo }}</span>
                  <span class="nm">{{ s.storeName }}</span>
                </label>
                <div v-if="relStoreRight.length === 0" class="tf-empty">暂未关联门店</div>
              </div>
            </div>
          </div>
        </div>
        <footer class="mbox-foot">
          <button class="btn btn-ghost" type="button" @click="relStoreTarget = null">取消</button>
          <button class="btn btn-primary" type="button" :disabled="relStoreBusy" @click="saveRelStore">保存关联</button>
        </footer>
      </div>
    </div>

    <!-- 关联子物料穿梭 -->
    <div v-if="relSubTarget" class="mask" @click.self="relSubTarget = null">
      <div class="modal-box wide">
        <header class="mbox-head">
          <div>
            <h3>{{ relSubTarget.goodsName }}</h3>
            <p>{{ relSubTarget.goodsNo }} · 子物料随主物料一起加入购物车</p>
          </div>
          <button class="close" type="button" @click="relSubTarget = null">×</button>
        </header>
        <div class="mbox-body">
          <div class="tf">
            <div class="tf-panel">
              <div class="tf-head">可选物料<span class="cnt">{{ relSubLeft.length }} 项</span></div>
              <div class="tf-search">
                <input v-model="relSubKeyword" placeholder="物料名称 / 编码" />
              </div>
              <div class="tf-body">
                <label v-for="g in relSubLeft" :key="g.id" class="tf-row alt">
                  <input v-model="relSubLeftChecked" type="checkbox" :value="g.id" />
                  <span class="nm">{{ g.label }}</span>
                </label>
                <div v-if="relSubLeft.length === 0" class="tf-empty">暂无可选物料</div>
              </div>
            </div>
            <div class="tf-mid">
              <button class="tf-btn" type="button" @click="addSubs">» 添加</button>
              <button class="tf-btn off" type="button" @click="removeSubs">« 移除</button>
            </div>
            <div class="tf-panel">
              <div class="tf-head">已选子物料<span class="cnt">{{ relSubRight.length }} 项</span></div>
              <div class="tf-body">
                <label v-for="g in relSubRight" :key="g.id" class="tf-row alt">
                  <input v-model="relSubRightChecked" type="checkbox" :value="g.id" />
                  <span class="nm">{{ g.label }}</span>
                </label>
                <div v-if="relSubRight.length === 0" class="tf-empty">暂未选择子物料</div>
              </div>
            </div>
          </div>
        </div>
        <footer class="mbox-foot">
          <button class="btn btn-ghost" type="button" @click="relSubTarget = null">取消</button>
          <button class="btn btn-primary" type="button" :disabled="relSubBusy" @click="saveRelSub">确定</button>
        </footer>
      </div>
    </div>

    <!-- 批量导入 -->
    <div v-if="importVisible" class="mask" @click.self="importVisible = false">
      <div class="modal-box">
        <header class="mbox-head">
          <div>
            <h3>批量导入物料</h3>
            <p>下载模板 → 按模板填写 → 上传 Excel 批量导入</p>
          </div>
          <button class="close" type="button" @click="importVisible = false">×</button>
        </header>
        <div class="mbox-body">
          <div class="import-row">
            <button class="btn btn-soft btn-sm" type="button" @click="downloadTemplate">下载导入模板</button>
            <span class="import-tip">支持 .xlsx / .xls，单次建议不超过 500 行</span>
          </div>
          <div class="import-row">
            <label class="upload-btn" :class="{ disabled: importBusy }">
              <input type="file" accept=".xlsx,.xls" :disabled="importBusy" @change="onImportFile" />
              {{ importFile ? importFile.name : '选择 Excel 文件' }}
            </label>
            <button
              class="btn btn-primary btn-sm"
              type="button"
              :disabled="importBusy || !importFile"
              @click="submitImport"
            >
              {{ importBusy ? '导入中...' : '开始导入' }}
            </button>
          </div>
          <div v-if="importError" class="form-error" style="margin-top: 10px">{{ importError }}</div>
          <div v-if="importResult" class="import-result">
            <div class="ir-line">
              导入完成：成功 <b class="ok">{{ importResult.success }}</b> 条，失败
              <b class="bad">{{ importResult.failed }}</b> 条。
            </div>
            <ul v-if="importResult.errors.length" class="ir-errors">
              <li v-for="(msg, i) in importResult.errors" :key="i">{{ msg }}</li>
            </ul>
          </div>
          <div class="import-hint">导入的物料统一进入「待审核」，需媒介采购部审核通过后才可由设计部上架。</div>
        </div>
        <footer class="mbox-foot">
          <button class="btn btn-ghost" type="button" @click="importVisible = false">关闭</button>
        </footer>
      </div>
    </div>

    <!-- 删除确认 -->
    <div v-if="deleting" class="mask" @click.self="deleting = null">
      <div class="confirm">
        <h3>删除物料</h3>
        <p>确认删除「{{ deleting.goodsName }}」（{{ deleting.goodsNo }}）？已上架物料需先下架。删除后不可恢复。</p>
        <div class="confirm-actions">
          <button class="btn btn-ghost" type="button" @click="deleting = null">取消</button>
          <button class="btn btn-danger" type="button" :disabled="deletingBusy" @click="confirmDelete">
            {{ deletingBusy ? '删除中...' : '确认删除' }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="tip" class="toast">{{ tip }}</div>
  </div>
</template>

<style scoped>
.filter-card {
  margin-bottom: 14px;
  padding: 14px 16px 6px;
}

.filters {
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
  letter-spacing: 0.2px;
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

.filter-input.wide {
  width: 220px;
}

.filter-input:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.filter-foot {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 0;
  border-top: 1px solid var(--line-2);
}

.fcount {
  margin-left: auto;
  color: var(--muted);
  font-size: 11px;
}

.head-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.stat-strip {
  display: flex;
  align-items: center;
  gap: 22px;
  padding: 10px 4px 14px;
  border-bottom: 1px solid var(--line-2);
  margin-bottom: 12px;
  font-size: 11.5px;
  color: var(--muted);
}

.ss {
  display: flex;
  align-items: center;
  gap: 6px;
}

.ss b {
  color: var(--t1);
  font-size: 15px;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}

.dot-gold {
  background: #d9a23c;
}

.dot-green {
  background: var(--brand);
}

.dot-gray {
  background: #9aaca1;
}

.stat-time {
  margin-left: auto;
  font-size: 10.5px;
  color: var(--muted2);
}

.goods-table {
  min-width: 1080px;
}

.th-fold {
  width: 30px;
  text-align: center;
}

.fold-btn {
  width: 20px;
  height: 20px;
  border-radius: 5px;
  color: var(--muted);
  font-size: 15px;
  transition: 0.15s;
}

.fold-btn.open {
  transform: rotate(90deg);
  color: var(--brand);
}

.pic-th {
  display: flex;
  gap: 4px;
}

.pic-th img {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  object-fit: cover;
  border: 1px solid var(--line);
}

.import-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.import-tip {
  color: var(--muted2);
  font-size: 10.5px;
}

.upload-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  max-width: 320px;
  padding: 7px 14px;
  border: 1px dashed var(--brand-mid);
  border-radius: 7px;
  background: var(--brand-pale2);
  color: var(--brand);
  font-size: 12px;
  cursor: pointer;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.upload-btn.disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.upload-btn input {
  display: none;
}

.import-result {
  margin-top: 12px;
  padding: 10px 12px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #fafcfa;
}

.ir-line {
  font-size: 12.5px;
  color: var(--t2);
}

.ir-line .ok {
  color: var(--brand);
}

.ir-line .bad {
  color: var(--danger);
}

.ir-errors {
  margin: 8px 0 0;
  padding-left: 18px;
  max-height: 160px;
  overflow-y: auto;
  color: var(--danger);
  font-size: 11.5px;
  line-height: 1.7;
}

.import-hint {
  margin-top: 12px;
  color: var(--muted);
  font-size: 11px;
}

.pic-th .p {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 6px;
  background: var(--brand-pale2);
  color: var(--brand);
  font-size: 10px;
}

.name-line {
  display: flex;
  align-items: center;
  gap: 6px;
}

.mat-name {
  font-weight: 600;
  color: var(--t2);
}

.kids-badge {
  padding: 0 5px;
  border-radius: 4px;
  background: var(--brand-light);
  color: var(--brand);
  font-size: 9px;
  line-height: 15px;
}

.meta-line {
  font-size: 10px;
  color: var(--muted2);
  margin: 3px 0 5px;
}

.right {
  text-align: right;
}

.nowrap {
  white-space: nowrap;
}

.num {
  font-variant-numeric: tabular-nums;
}

.muted-cell {
  color: var(--muted);
  font-size: 11.5px;
}

.remark-cell {
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.row-actions {
  display: inline-flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 6px;
}

.btn-danger-soft {
  border: 1px solid #f0d3ce;
  background: #fff;
  color: var(--danger);
}

.btn-danger-soft:hover {
  background: var(--danger-bg);
}

.btn-soft {
  background: var(--brand-pale);
  color: var(--brand);
}

.sub-row {
  background: #fafcfa;
}

.sub-name {
  display: flex;
  align-items: center;
  gap: 6px;
}

.rail {
  color: var(--muted2);
  font-family: monospace;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 14px;
  color: var(--muted);
  font-size: 11.5px;
}

.pager-btns {
  display: flex;
  gap: 8px;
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
  width: 560px;
  max-width: 100%;
  max-height: 88vh;
  border-radius: var(--r-l);
  background: #fff;
  box-shadow: 0 24px 64px -20px rgba(20, 84, 58, 0.4);
}

.modal-box.wide {
  width: 900px;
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

.kv2 {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px 18px;
}

.kv-row {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  padding: 6px 0;
  border-bottom: 1px dashed var(--line-2);
}

.kv-row span {
  color: var(--muted);
  font-size: 11.5px;
}

.kv-row b {
  color: var(--t2);
  font-size: 12px;
  font-weight: 600;
  text-align: right;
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

.field textarea {
  padding: 8px 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  font-size: 12.5px;
  resize: vertical;
  font-family: inherit;
}

.field textarea:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.btn-danger {
  background: var(--danger);
  color: #fff;
}

.btn-danger:hover:not(:disabled) {
  background: #9c3a34;
}

/* 穿梭 */
.tf {
  display: grid;
  grid-template-columns: 1fr 140px 1fr;
  gap: 12px;
}

.tf-panel {
  display: flex;
  flex-direction: column;
  border: 1px solid var(--line);
  border-radius: 9px;
  overflow: hidden;
}

.tf-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 10px;
  background: var(--brand-pale2);
  font-size: 11.5px;
  color: var(--t3);
}

.tf-head .cnt {
  color: var(--muted2);
  font-size: 10.5px;
}

.tf-search {
  padding: 6px 8px;
  border-bottom: 1px solid var(--line-2);
}

.tf-search input {
  width: 100%;
  height: 28px;
  padding: 0 8px;
  border: 1px solid var(--line);
  border-radius: 6px;
  font-size: 11.5px;
}

.tf-body {
  height: 260px;
  overflow-y: auto;
  padding: 4px;
}

.tf-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border-radius: 6px;
  cursor: pointer;
  font-size: 11.5px;
}

.tf-row:hover {
  background: #f5faf7;
}

.tf-row .no {
  color: var(--muted2);
  font-family: monospace;
  font-size: 10.5px;
}

.tf-row .nm {
  color: var(--t2);
}

.tf-empty {
  padding: 30px 0;
  text-align: center;
  color: var(--muted2);
  font-size: 11.5px;
}

.tf-mid {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 10px;
}

.tf-btn {
  padding: 8px 6px;
  border: 1px solid var(--brand-mid);
  border-radius: 7px;
  background: var(--brand-pale);
  color: var(--brand);
  font-size: 11.5px;
}

.tf-btn.off {
  border-color: var(--line);
  background: #fff;
  color: var(--t3);
}

.confirm {
  width: 400px;
  padding: 22px;
  border-radius: var(--r-l);
  background: #fff;
  box-shadow: 0 24px 64px -20px rgba(20, 84, 58, 0.4);
}

.confirm h3 {
  margin: 0 0 10px;
  font-size: 16px;
  color: var(--t1);
}

.confirm p {
  margin: 0 0 20px;
  color: var(--t3);
  font-size: 12.5px;
  line-height: 1.7;
}

.confirm-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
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
