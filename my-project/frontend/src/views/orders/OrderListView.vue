<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchOrderDetail, fetchOrderFilterOptions, fetchOrders, type OrderDetail, type OrderRow } from '@/api/orders'
import {
  FRANCHISE_TYPES,
  ORDER_KINDS,
  ORDER_STATUS,
  PROJECT_TYPES,
  STORE_STATUS,
  labelOf,
  statusIndex,
  statusTone
} from '@/constants/order'
import { useAuthStore } from '@/stores/auth'
import AppIcon from '@/components/AppIcon.vue'

type MultiKey = 'projectTypes' | 'statuses' | 'teams' | 'franchiseTypes' | 'suppliers'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const form = reactive({
  storeKeyword: '',
  projectTypes: [] as string[],
  statuses: [] as string[],
  teams: [] as string[],
  franchiseTypes: [] as string[],
  suppliers: [] as string[],
  orderKind: '',
  needInstall: '',
  ordererKeyword: '',
  goodsKeyword: '',
  createdFrom: '',
  createdTo: ''
})

// 战队来自门店数据，供应商来自供应商管理，由后端 filter-options 统一提供
const filterOptions = reactive({
  teams: [] as string[],
  suppliers: [] as Array<{ id: number; name: string }>
})

const multiFilters = computed<Array<{ key: MultiKey; label: string; options: Array<{ value: string; label: string }> }>>(() => [
  { key: 'projectTypes', label: '项目类型（多选）', options: PROJECT_TYPES },
  { key: 'statuses', label: '订单状态（多选）', options: ORDER_STATUS },
  {
    key: 'franchiseTypes',
    label: '门店类型（多选）',
    options: FRANCHISE_TYPES
  },
  {
    key: 'teams',
    label: '战队（多选）',
    options: filterOptions.teams.map(team => ({ value: team, label: team }))
  },
  {
    key: 'suppliers',
    label: '供应商名称（多选）',
    options: filterOptions.suppliers.map(item => ({ value: String(item.id), label: item.name }))
  }
])

const rows = ref<OrderRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const error = ref('')
const openFilter = ref('')
const highlightId = ref<number | null>(null)

const detail = ref<OrderDetail | null>(null)
const detailLoading = ref(false)

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))
const activeFilters = computed(() => {
  let count = 0
  if (form.storeKeyword.trim()) count += 1
  if (form.projectTypes.length) count += 1
  if (form.statuses.length) count += 1
  if (form.teams.length) count += 1
  if (form.franchiseTypes.length) count += 1
  if (form.suppliers.length) count += 1
  if (form.orderKind) count += 1
  if (form.needInstall) count += 1
  if (form.ordererKeyword.trim()) count += 1
  if (form.goodsKeyword.trim()) count += 1
  if (form.createdFrom) count += 1
  if (form.createdTo) count += 1
  return count
})

function multiLabel(key: MultiKey) {
  const values = form[key]
  if (!values.length) {
    return `全部${multiFilters.value.find(item => item.key === key)?.label.replace('（多选）', '') ?? ''}`
  }
  const options = multiFilters.value.find(item => item.key === key)?.options ?? []
  const first = options.find(option => option.value === values[0])?.label ?? values[0]
  return values.length === 1 ? first : `${first} 等 ${values.length} 项`
}

function toggleFilter(key: string) {
  openFilter.value = openFilter.value === key ? '' : key
}

function toggleValue(key: MultiKey, value: string) {
  const list = form[key]
  const index = list.indexOf(value)
  if (index >= 0) {
    list.splice(index, 1)
  } else {
    list.push(value)
  }
}

function clearFilter(key: MultiKey) {
  form[key] = []
}

function money(value: number | null | undefined) {
  return '¥' + Number(value ?? 0).toFixed(2)
}

function qtyText(value: number | null | undefined) {
  return Number(value ?? 0)
}

function dateTime(value: string | null) {
  if (!value) {
    return '-'
  }
  return value.replace('T', ' ').slice(0, 16)
}

function storeStatusLabel(value: string | null) {
  return labelOf(STORE_STATUS, value)
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await fetchOrders({
      page: page.value,
      size: size.value,
      storeKeyword: form.storeKeyword.trim() || undefined,
      projectTypes: form.projectTypes.length ? form.projectTypes : undefined,
      statuses: form.statuses.length ? form.statuses : undefined,
      teams: form.teams.length ? form.teams : undefined,
      franchiseTypes: form.franchiseTypes.length ? form.franchiseTypes : undefined,
      supplierIds: form.suppliers.length ? form.suppliers : undefined,
      orderKind: form.orderKind || undefined,
      needInstall: form.needInstall ? form.needInstall === 'yes' : undefined,
      ordererKeyword: form.ordererKeyword.trim() || undefined,
      goodsKeyword: form.goodsKeyword.trim() || undefined,
      createdFrom: form.createdFrom || undefined,
      createdTo: form.createdTo || undefined
    })
    rows.value = result.list
    total.value = result.total
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载订单失败'
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  openFilter.value = ''
  page.value = 1
  load()
}

function reset() {
  form.storeKeyword = ''
  form.projectTypes = []
  form.statuses = []
  form.teams = []
  form.franchiseTypes = []
  form.suppliers = []
  form.orderKind = ''
  form.needInstall = ''
  form.ordererKeyword = ''
  form.goodsKeyword = ''
  form.createdFrom = ''
  form.createdTo = ''
  highlightId.value = null
  search()
}

function changePage(next: number) {
  if (next < 1 || next > totalPages.value || next === page.value) {
    return
  }
  page.value = next
  load()
}

async function openDetail(id: number) {
  detailLoading.value = true
  error.value = ''
  try {
    detail.value = await fetchOrderDetail(id)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载订单详情失败'
  } finally {
    detailLoading.value = false
  }
}

function closeDetail() {
  detail.value = null
}

function goShop() {
  router.push('/shop')
}

function onDocumentClick() {
  openFilter.value = ''
}

onMounted(async () => {
  document.addEventListener('click', onDocumentClick)
  try {
    const options = await fetchOrderFilterOptions()
    filterOptions.teams = options.teams
    filterOptions.suppliers = options.suppliers
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载筛选项失败'
  }
  const orderId = Number(route.query.orderId)
  highlightId.value = Number.isFinite(orderId) && orderId > 0 ? orderId : null
  await load()
  if (highlightId.value) {
    await openDetail(highlightId.value)
    router.replace({ path: '/orders' })
  }
})

onBeforeUnmount(() => document.removeEventListener('click', onDocumentClick))
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>订单中心</h1>
          <div class="page-sub">报货生成的订单统一在此查询，包含门店信息、项目名称、状态、费用与需求人</div>
        </div>
      </div>
      <div class="head-actions">
        <button v-if="auth.hasPerm('order:create')" class="btn btn-primary" type="button" @click="goShop">
          + 新建报货
        </button>
      </div>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <section class="card filter-card">
      <div class="filter-grid">
        <div v-for="filter in multiFilters" :key="filter.key" class="fld">
          <label>{{ filter.label }}</label>
          <div class="oms" :class="{ open: openFilter === filter.key }">
            <button
              type="button"
              class="oms-trigger"
              :class="{ has: form[filter.key].length }"
              @click.stop="toggleFilter(filter.key)"
            >
              <span class="oms-txt">{{ multiLabel(filter.key) }}</span>
              <AppIcon name="chevron" :size="12" class="oms-caret" />
            </button>
            <div v-if="openFilter === filter.key" class="oms-panel" @click.stop>
              <div class="oms-list">
                <button
                  v-for="option in filter.options"
                  :key="option.value"
                  type="button"
                  class="oms-opt"
                  :class="{ on: form[filter.key].includes(option.value) }"
                  @click="toggleValue(filter.key, option.value)"
                >
                  <span class="oms-box">{{ form[filter.key].includes(option.value) ? '✓' : '' }}</span>
                  <span>{{ option.label }}</span>
                </button>
              </div>
              <div class="oms-foot">
                <button type="button" class="btn-link" @click="clearFilter(filter.key)">清空</button>
                <button type="button" class="btn btn-primary btn-sm" @click="openFilter = ''">确定</button>
              </div>
            </div>
          </div>
        </div>

        <div class="fld">
          <label>店名</label>
          <input
            v-model="form.storeKeyword"
            class="filter-input"
            placeholder="输入门店名称 / 店号"
            @keyup.enter="search"
          />
        </div>
        <div class="fld">
          <label>订单类型</label>
          <select v-model="form.orderKind" class="filter-input">
            <option value="">全部</option>
            <option v-for="item in ORDER_KINDS" :key="item.value" :value="item.value">{{ item.label }}</option>
          </select>
        </div>
        <div class="fld">
          <label>是否需要安装</label>
          <select v-model="form.needInstall" class="filter-input">
            <option value="">全部</option>
            <option value="yes">是</option>
            <option value="no">否</option>
          </select>
        </div>
        <div class="fld">
          <label>下单人</label>
          <input v-model="form.ordererKeyword" class="filter-input" placeholder="输入下单人姓名" @keyup.enter="search" />
        </div>
        <div class="fld">
          <label>商品名称</label>
          <input v-model="form.goodsKeyword" class="filter-input" placeholder="输入商品名称查询" @keyup.enter="search" />
        </div>
        <div class="fld wide">
          <label>订单创建时间</label>
          <div class="range2">
            <input v-model="form.createdFrom" type="date" class="filter-input" />
            <span>至</span>
            <input v-model="form.createdTo" type="date" class="filter-input" />
          </div>
        </div>
      </div>
      <div class="filter-foot">
        <button class="btn btn-primary btn-sm" type="button" @click="search">查询</button>
        <button class="btn btn-ghost btn-sm" type="button" @click="reset">重置</button>
        <span class="fcount">
          已选 {{ activeFilters }} 个条件 · 共 {{ total }} 笔订单 · 运费规则：材料费＜¥35 收 ¥13，≥ ¥35 免运费
        </span>
      </div>
    </section>

    <section class="card">
      <div class="card-head">
        <div>
          <h3>订单列表</h3>
          <div class="desc">门店信息 / 项目名称 / 订单状态 / 下单人 / 要求到店时间 / 费用(元) / 需求人</div>
        </div>
      </div>
      <div class="card-body">
        <div class="table-wrap">
          <table class="table order-table">
            <thead>
              <tr>
                <th>门店信息</th>
                <th>项目名称</th>
                <th>订单状态</th>
                <th>下单人</th>
                <th>要求到店时间</th>
                <th class="right">费用(元)</th>
                <th>需求人</th>
                <th class="right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="row in rows"
                :key="row.id"
                :class="{ 'new-row': highlightId === row.id }"
              >
                <td class="store-cell">
                  <div class="strong">{{ row.storeName || '-' }}</div>
                  <div class="meta">
                    <span class="mono">{{ row.storeNo }}</span>
                    <span v-if="row.team"> · {{ row.team }}</span>
                    <span v-if="row.opArea"> · {{ row.opArea }}</span>
                  </div>
                  <span class="st" :class="row.storeStatus === 'OPEN' ? 'st-done' : 'st-gray'">
                    {{ storeStatusLabel(row.storeStatus) }}
                  </span>
                  <span v-if="row.franchiseType" class="st st-gray">
                    {{ labelOf(FRANCHISE_TYPES, row.franchiseType) }}
                  </span>
                </td>
                <td class="project-cell">
                  <div class="chips">
                    <span class="tag tag-gray">{{ labelOf(PROJECT_TYPES, row.projectType) }}</span>
                    <span v-if="row.orderKind && row.orderKind !== 'normal'" class="tag tag-gold">
                      {{ labelOf(ORDER_KINDS, row.orderKind) }}
                    </span>
                  </div>
                  <div class="strong name">{{ row.orderName }}</div>
                  <button type="button" class="btn-link" @click="openDetail(row.id)">
                    查看物料详情（{{ row.itemCount }} 种 / {{ qtyText(row.totalQty) }} 件）
                  </button>
                </td>
                <td>
                  <span class="st" :class="'st-' + statusTone(row.status)">
                    {{ labelOf(ORDER_STATUS, row.status) }}
                  </span>
                </td>
                <td class="orderer-cell">
                  <div class="strong">{{ row.ordererName || '-' }}</div>
                  <div class="meta">{{ dateTime(row.createdAt) }}</div>
                </td>
                <td class="nowrap">{{ row.arriveDate || '-' }}</td>
                <td class="right nowrap">
                  <div class="meta">材料费 {{ money(row.materialFee) }}</div>
                  <div class="meta">运费 {{ money(row.shipFee) }}</div>
                  <div class="amount">总计 {{ money(row.totalFee) }}</div>
                </td>
                <td class="req-cell">
                  <div class="strong">{{ row.reqStoreName || row.storeName || '-' }}</div>
                  <div class="meta">{{ row.reqName || '-' }}</div>
                </td>
                <td class="right nowrap">
                  <button class="btn btn-sm btn-ghost" type="button" @click="openDetail(row.id)">详情</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-if="loading" class="empty">加载中...</div>
        <div v-else-if="rows.length === 0" class="empty">暂无符合条件的订单</div>

        <div v-if="total > 0" class="pager">
          <span>共 {{ total }} 条 · 第 {{ page }} / {{ totalPages }} 页</span>
          <div class="pager-btns">
            <button class="btn btn-ghost btn-sm" type="button" :disabled="page <= 1" @click="changePage(page - 1)">
              上一页
            </button>
            <button
              class="btn btn-ghost btn-sm"
              type="button"
              :disabled="page >= totalPages"
              @click="changePage(page + 1)"
            >
              下一页
            </button>
          </div>
        </div>
      </div>
    </section>

    <div v-if="detail || detailLoading" class="mask" @click.self="closeDetail">
      <div class="drawer">
        <div class="drawer-head">
          <div>
            <h3>订单详情</h3>
            <div class="desc">
              <template v-if="detail">{{ detail.orderNo }} · {{ labelOf(PROJECT_TYPES, detail.projectType) }}</template>
            </div>
          </div>
          <button class="drawer-close" type="button" @click="closeDetail">×</button>
        </div>

        <div v-if="detailLoading" class="empty">加载中...</div>

        <div v-else-if="detail" class="drawer-body">
          <section class="panel">
            <div class="panel-head">
              <h4>履约进度</h4>
              <span class="st" :class="'st-' + statusTone(detail.status)">
                {{ labelOf(ORDER_STATUS, detail.status) }}
              </span>
            </div>
            <div class="timeline">
              <div
                v-for="(step, index) in ORDER_STATUS"
                :key="step.value"
                class="tl-step"
                :class="{ done: index < statusIndex(detail.status), cur: index === statusIndex(detail.status) }"
              >
                <span class="tl-dot" />
                <span class="tl-name">{{ step.label }}</span>
              </div>
            </div>
          </section>

          <section class="panel">
            <div class="panel-head"><h4>订单信息</h4></div>
            <div class="info-grid">
              <div class="info-item"><label>订单号</label><b>{{ detail.orderNo }}</b></div>
              <div class="info-item"><label>项目类型</label><b>{{ labelOf(PROJECT_TYPES, detail.projectType) }}</b></div>
              <div class="info-item"><label>订单名称</label><b>{{ detail.orderName }}</b></div>
              <div class="info-item"><label>报货门店</label><b>{{ detail.storeName || '-' }}</b></div>
              <div class="info-item"><label>店号</label><b>{{ detail.storeNo }}</b></div>
              <div class="info-item"><label>战队 / 区域</label><b>{{ [detail.team, detail.opArea].filter(Boolean).join(' · ') || '-' }}</b></div>
              <div class="info-item"><label>店状态</label><b>{{ storeStatusLabel(detail.storeStatus) }}</b></div>
              <div class="info-item"><label>门店类型</label><b>{{ labelOf(FRANCHISE_TYPES, detail.franchiseType) }}</b></div>
              <div class="info-item"><label>供应商</label><b>{{ detail.supplierName || '-' }}</b></div>
              <div class="info-item"><label>下单人</label><b>{{ detail.ordererName || '-' }}</b></div>
              <div class="info-item"><label>下单时间</label><b>{{ dateTime(detail.createdAt) }}</b></div>
              <div class="info-item"><label>订单类型</label><b>{{ labelOf(ORDER_KINDS, detail.orderKind) }}</b></div>
              <div class="info-item"><label>是否需要安装</label><b>{{ detail.needInstall ? '是' : '否' }}</b></div>
              <div class="info-item"><label>要求到店时间</label><b>{{ detail.arriveDate || '-' }}</b></div>
              <div class="info-item"><label>材料费 / 运费</label><b>{{ money(detail.materialFee) }} / {{ money(detail.shipFee) }}</b></div>
              <div class="info-item"><label>总计</label><b class="amount">{{ money(detail.totalFee) }}</b></div>
              <div class="info-item"><label>需求人门店</label><b>{{ detail.reqStoreName || detail.storeName || '-' }}</b></div>
              <div class="info-item"><label>需求人</label><b>{{ detail.reqName || '-' }}</b></div>
              <div class="info-item"><label>物料种类 / 总数量</label><b>{{ detail.itemCount }} 种 / {{ qtyText(detail.totalQty) }} 件</b></div>
              <div class="info-item"><label>订单备注</label><b>{{ detail.remark || '-' }}</b></div>
            </div>
          </section>

          <section class="panel">
            <div class="panel-head"><h4>物料明细</h4></div>
            <div class="table-wrap">
              <table class="table detail-table">
                <thead>
                  <tr>
                    <th>样图</th>
                    <th>物料名称</th>
                    <th>尺寸(mm)</th>
                    <th class="right">单价</th>
                    <th class="right">数量</th>
                    <th class="right">小计</th>
                    <th>定制内容 / 备注</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="item in detail.items" :key="item.goodsId + '-' + item.goodsName">
                    <td>
                      <div class="pic-th">
                        <img v-if="item.imageUrl" :src="item.imageUrl" alt="样图" />
                        <span v-else class="p">物</span>
                      </div>
                    </td>
                    <td>
                      <div class="strong">{{ item.goodsName || '-' }}</div>
                      <div class="meta">{{ item.goodsNo || '' }}</div>
                    </td>
                    <td class="nowrap">
                      {{ item.widthMm && item.heightMm ? item.widthMm + ' × ' + item.heightMm : '—' }}
                    </td>
                    <td class="right nowrap">{{ money(item.price) }}<span class="meta">/{{ item.unit || '件' }}</span></td>
                    <td class="right nowrap">{{ qtyText(item.qty) }}</td>
                    <td class="right nowrap">{{ money(item.subtotal) }}</td>
                    <td class="meta">{{ item.customText || item.remark || '-' }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </section>
        </div>

        <div class="drawer-foot">
          <button class="btn btn-ghost" type="button" @click="closeDetail">关闭</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.head-actions {
  display: flex;
  gap: 8px;
}

.filter-card {
  margin-bottom: 14px;
  padding: 14px 16px 6px;
}

.filter-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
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
  width: 100%;
}

.filter-input:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.range2 {
  display: flex;
  align-items: center;
  gap: 6px;
}

.range2 span {
  color: var(--muted2);
  font-size: 11px;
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

/* 多选下拉 */
.oms {
  position: relative;
}

.oms-trigger {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  width: 100%;
  height: 32px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
  color: var(--muted);
  font-size: 12px;
}

.oms-trigger.has {
  color: var(--brand);
  border-color: var(--brand-mid);
  background: var(--brand-pale2);
}

.oms-txt {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.oms-caret {
  flex: 0 0 12px;
  transform: rotate(0);
  transition: transform 0.16s;
}

.oms.open .oms-caret {
  transform: rotate(180deg);
}

.oms-panel {
  position: absolute;
  top: calc(100% + 4px);
  left: 0;
  z-index: 40;
  width: 240px;
  padding: 6px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fff;
  box-shadow: 0 16px 40px -16px rgba(20, 84, 58, 0.35);
}

.oms-list {
  max-height: 240px;
  overflow-y: auto;
}

.oms-opt {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 6px 8px;
  border-radius: 6px;
  color: var(--t3);
  font-size: 11.5px;
  text-align: left;
}

.oms-opt:hover {
  background: var(--brand-pale2);
}

.oms-opt.on {
  color: var(--brand);
  font-weight: 600;
}

.oms-box {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 14px;
  height: 14px;
  flex: 0 0 14px;
  border: 1px solid var(--line);
  border-radius: 4px;
  font-size: 10px;
  color: var(--brand);
}

.oms-opt.on .oms-box {
  border-color: var(--brand);
  background: var(--brand-pale);
}

.oms-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 6px;
  padding-top: 6px;
  border-top: 1px solid var(--line-2);
}

.btn-link {
  color: var(--brand);
  font-size: 11.5px;
}

/* 列表 */
.order-table {
  min-width: 1240px;
}

.store-cell .meta,
.project-cell .meta,
.orderer-cell .meta,
.req-cell .meta {
  font-size: 10.5px;
  color: var(--muted);
  margin-top: 2px;
}

.store-cell .st {
  margin-top: 5px;
}

.project-cell .chips {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.project-cell .name {
  margin: 4px 0 3px;
  line-height: 1.35;
}

.project-cell .btn-link {
  padding: 0;
  font-size: 11px;
}

.amount {
  margin-top: 2px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--t1);
}

.strong {
  font-weight: 600;
  color: var(--t2);
}

.mono {
  font-family: 'JetBrains Mono', Consolas, monospace;
}

.meta {
  color: var(--muted);
  font-size: 10.5px;
}

.right {
  text-align: right;
}

.nowrap {
  white-space: nowrap;
}

.new-row {
  background: var(--brand-pale2);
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

/* 状态胶囊 */
.st {
  display: inline-flex;
  align-items: center;
  padding: 1px 8px;
  border-radius: 10px;
  font-size: 10.5px;
  font-weight: 500;
  white-space: nowrap;
}

.st-wait {
  background: var(--gold-bg);
  color: var(--gold);
}

.st-doing {
  background: var(--brand-pale);
  color: var(--brand);
}

.st-ship {
  background: var(--info-bg);
  color: var(--info);
}

.st-after {
  background: var(--danger-bg);
  color: var(--danger);
}

.st-done {
  background: var(--brand-pale);
  color: var(--brand);
}

.st-gray {
  background: #f2f4f3;
  color: var(--muted);
}

/* 详情抽屉 */
.mask {
  position: fixed;
  inset: 0;
  z-index: 220;
  display: flex;
  justify-content: flex-end;
  background: rgba(20, 35, 27, 0.42);
}

.drawer {
  display: flex;
  flex-direction: column;
  width: 760px;
  max-width: 92vw;
  height: 100%;
  background: var(--bg);
  box-shadow: -20px 0 60px -24px rgba(20, 84, 58, 0.45);
}

.drawer-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 16px 20px;
  background: #fff;
  border-bottom: 1px solid var(--line);
}

.drawer-head h3 {
  margin: 0;
  font-size: 16px;
  color: var(--t1);
}

.drawer-head .desc {
  margin-top: 3px;
  color: var(--muted);
  font-size: 11px;
}

.drawer-close {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  color: var(--muted);
  font-size: 18px;
  line-height: 1;
}

.drawer-close:hover {
  background: var(--brand-pale2);
  color: var(--brand);
}

.drawer-body {
  flex: 1;
  overflow-y: auto;
  padding: 14px 20px;
}

.drawer-foot {
  display: flex;
  justify-content: flex-end;
  padding: 12px 20px;
  background: #fff;
  border-top: 1px solid var(--line);
}

.panel {
  margin-bottom: 14px;
  padding: 14px 16px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--r-l);
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.panel-head h4 {
  margin: 0;
  font-size: 13.5px;
  color: var(--t1);
}

.timeline {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 10px;
}

.tl-step {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 3px 8px;
  border-radius: 12px;
  background: #f4f7f5;
  color: var(--muted2);
  font-size: 10.5px;
}

.tl-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #cbd5ce;
}

.tl-step.done {
  background: var(--brand-pale);
  color: var(--brand);
}

.tl-step.done .tl-dot {
  background: var(--brand);
}

.tl-step.cur {
  background: var(--brand);
  color: #fff;
  font-weight: 600;
}

.tl-step.cur .tl-dot {
  background: #fff;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 18px;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.info-item label {
  color: var(--muted);
  font-size: 10.5px;
}

.info-item b {
  color: var(--t2);
  font-size: 12px;
  font-weight: 600;
  word-break: break-all;
}

.detail-table {
  min-width: 660px;
}

.pic-th {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: 6px;
  background: var(--brand-pale2);
  overflow: hidden;
}

.pic-th img {
  width: 30px;
  height: 30px;
  object-fit: cover;
}

.pic-th .p {
  color: var(--brand);
  font-size: 10px;
}
</style>
