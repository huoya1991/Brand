<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  acceptOrder,
  afterSaleShip,
  deleteOrder,
  fetchOrderDetail,
  fetchOrderFilterOptions,
  fetchOrderLogistics,
  fetchOrderProgress,
  fetchOrders,
  finishProduction,
  produceOrder,
  rejectOrder,
  shipOrder,
  signOrder,
  updateOrder,
  uploadReceipt,
  uploadReceiptFile,
  type OrderDetail,
  type OrderLogistics,
  type OrderProgress,
  type OrderRow
} from '@/api/orders'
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

// ---------- 履约操作 ----------
const RECON_STATUSES = [
  'PENDING_SUPPLIER_RECON',
  'PENDING_SUPPLIER_HANDLE',
  'PENDING_DESIGN_RECON',
  'PENDING_MEDIA_RECON',
  'PENDING_INVOICE',
  'PENDING_PUSH_FIN'
]
const notice = ref('')
let noticeTimer: ReturnType<typeof setTimeout> | null = null
const actionBusy = ref(false)

interface ConfirmState {
  title: string
  message: string
  danger?: boolean
  action: () => Promise<void>
}
const confirmState = ref<ConfirmState | null>(null)

const SF_TYPES = ['顺丰特快', '顺丰标快', '顺丰卡航', '顺丰卡航(D类)', '陆运包裹', '顺丰即日', '同城半日', '限时寄递', '跨城急件']
const shipTab = ref<'express' | 'merge'>('express')

const editRow = ref<OrderRow | null>(null)
const editForm = reactive({ reqName: '', arriveDate: '', remark: '' })

const shipRow = ref<OrderRow | null>(null)
const shipScene = ref<'ship' | 'afterSale'>('ship')
const shipForm = reactive({
  shipMode: 'express',
  sfType: '顺丰特快',
  trackingNo: '',
  pickupTime: '',
  remark: ''
})

const signRow = ref<OrderRow | null>(null)
const signChoice = ref<'pass' | 'reject'>('pass')
const rejectReason = ref('')

const receiptRow = ref<OrderRow | null>(null)
const receiptFile = ref<File | null>(null)

const logisticsRow = ref<OrderRow | null>(null)
const logisticsList = ref<OrderLogistics[]>([])
const logisticsLoading = ref(false)

const progressRow = ref<OrderRow | null>(null)
const progressList = ref<OrderProgress[]>([])
const progressLoading = ref(false)

function showNotice(text: string) {
  notice.value = text
  if (noticeTimer) {
    clearTimeout(noticeTimer)
  }
  noticeTimer = setTimeout(() => {
    notice.value = ''
  }, 3200)
}

function isReconPhase(status: string) {
  return RECON_STATUSES.includes(status)
}

const mergeCandidates = computed(() =>
  rows.value.filter(item => item.status === 'SHIPPED' && item.id !== shipRow.value?.id)
)

function notReady(name: string) {
  showNotice(`${name}将随对账与单据模块上线，当前版本暂未开放`)
}

function askConfirm(title: string, message: string, action: () => Promise<void>, danger = false) {
  confirmState.value = { title, message, danger, action }
}

async function confirmOk() {
  const current = confirmState.value
  if (!current) {
    return
  }
  confirmState.value = null
  await current.action()
}

async function runAction(row: OrderRow, action: 'accept' | 'produce' | 'productionComplete') {
  const labels = { accept: '接单', produce: '开始生产', productionComplete: '完成生产' }
  askConfirm(`确认${labels[action]}`, `是否确认${labels[action]}该订单？`, async () => {
    actionBusy.value = true
    try {
      if (action === 'accept') await acceptOrder(row.id)
      if (action === 'produce') await produceOrder(row.id)
      if (action === 'productionComplete') await finishProduction(row.id)
      showNotice(`${labels[action]}成功`)
      await load()
    } catch (e) {
      showNotice(e instanceof Error ? e.message : `${labels[action]}失败`)
    } finally {
      actionBusy.value = false
    }
  })
}

async function removeOrder(row: OrderRow) {
  askConfirm('删除订单', `删除后无法恢复，是否确认删除订单「${row.orderName}」？`, async () => {
    actionBusy.value = true
    try {
      await deleteOrder(row.id)
      showNotice('订单已删除')
      await load()
    } catch (e) {
      showNotice(e instanceof Error ? e.message : '删除失败')
    } finally {
      actionBusy.value = false
    }
  }, true)
}

function openSign(row: OrderRow) {
  signChoice.value = 'pass'
  rejectReason.value = ''
  signRow.value = row
}

async function submitSign() {
  if (!signRow.value) {
    return
  }
  if (signChoice.value === 'reject' && !rejectReason.value.trim()) {
    showNotice('请填写驳回原因')
    return
  }
  actionBusy.value = true
  try {
    if (signChoice.value === 'pass') {
      await signOrder(signRow.value.id)
      showNotice('签收通过，等待上传签收单')
    } else {
      await rejectOrder(signRow.value.id, rejectReason.value.trim())
      showNotice('已驳回，订单进入待售后确认')
    }
    signRow.value = null
    await load()
  } catch (e) {
    showNotice(e instanceof Error ? e.message : '签收操作失败')
  } finally {
    actionBusy.value = false
  }
}

async function openEdit(row: OrderRow) {
  editForm.reqName = row.reqName ?? ''
  editForm.arriveDate = row.arriveDate ?? ''
  editForm.remark = ''
  editRow.value = row
  try {
    const data = await fetchOrderDetail(row.id)
    editForm.reqName = data.reqName ?? ''
    editForm.arriveDate = data.arriveDate ?? ''
    editForm.remark = data.remark ?? ''
  } catch (e) {
    showNotice(e instanceof Error ? e.message : '订单信息加载失败')
  }
}

async function submitEdit() {
  if (!editRow.value) {
    return
  }
  actionBusy.value = true
  try {
    await updateOrder(editRow.value.id, {
      reqName: editForm.reqName.trim() || null,
      arriveDate: editForm.arriveDate || null,
      remark: editForm.remark.trim() || null
    })
    editRow.value = null
    showNotice('订单已更新')
    await load()
  } catch (e) {
    showNotice(e instanceof Error ? e.message : '保存失败')
  } finally {
    actionBusy.value = false
  }
}

function openShip(row: OrderRow, scene: 'ship' | 'afterSale') {
  shipScene.value = scene
  shipTab.value = 'express'
  shipForm.shipMode = 'express'
  shipForm.sfType = '顺丰特快'
  shipForm.trackingNo = ''
  shipForm.pickupTime = ''
  shipForm.remark = ''
  shipRow.value = row
}

async function submitShip() {
  if (!shipRow.value) {
    return
  }
  const payload = {
    shipMode: shipForm.shipMode as 'self' | 'express',
    expressCompany: shipForm.shipMode === 'express'
      ? `顺丰速运 · ${shipForm.sfType}`
      : null,
    trackingNo: shipForm.trackingNo.trim() || null,
    pickupTime: shipForm.pickupTime || null,
    remark: shipForm.remark.trim() || null
  }
  actionBusy.value = true
  try {
    if (shipScene.value === 'ship') {
      await shipOrder(shipRow.value.id, payload)
      showNotice('发货成功')
    } else {
      await afterSaleShip(shipRow.value.id, payload)
      showNotice('售后补发已登记')
    }
    shipRow.value = null
    await load()
  } catch (e) {
    showNotice(e instanceof Error ? e.message : '操作失败')
  } finally {
    actionBusy.value = false
  }
}

function openReceipt(row: OrderRow) {
  receiptFile.value = null
  receiptRow.value = row
}

function onReceiptFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  receiptFile.value = input.files?.[0] ?? null
}

async function submitReceipt() {
  if (!receiptRow.value || !receiptFile.value) {
    showNotice('请选择签收单文件')
    return
  }
  actionBusy.value = true
  try {
    const uploaded = await uploadReceiptFile(receiptFile.value)
    await uploadReceipt(receiptRow.value.id, uploaded.objectKey, uploaded.fileName || receiptFile.value.name)
    receiptRow.value = null
    showNotice('签收单已上传，订单进入对账环节')
    await load()
  } catch (e) {
    showNotice(e instanceof Error ? e.message : '签收单上传失败')
  } finally {
    actionBusy.value = false
  }
}

async function openLogistics(row: OrderRow) {
  logisticsRow.value = row
  logisticsList.value = []
  logisticsLoading.value = true
  try {
    logisticsList.value = await fetchOrderLogistics(row.id)
  } catch (e) {
    showNotice(e instanceof Error ? e.message : '物流信息加载失败')
  } finally {
    logisticsLoading.value = false
  }
}

async function openProgress(row: OrderRow) {
  progressRow.value = row
  progressList.value = []
  progressLoading.value = true
  try {
    progressList.value = await fetchOrderProgress(row.id)
  } catch (e) {
    showNotice(e instanceof Error ? e.message : '订单进度加载失败')
  } finally {
    progressLoading.value = false
  }
}

function goRating() {
  router.push('/rating')
}

function shipModeLabel(mode: string) {
  return mode === 'self' ? '自配送' : '快递配送'
}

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
    <div v-if="notice" class="notice-bar">{{ notice }}</div>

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
                <td class="right ops-cell">
                  <button class="btn btn-sm btn-ghost" type="button" @click="openDetail(row.id)">详情</button>
                  <button class="btn btn-sm btn-ghost" type="button" @click="openProgress(row)">进度</button>
                  <template v-if="['PENDING_ACCEPT', 'ACCEPTED'].includes(row.status)">
                    <button
                      v-if="auth.hasPerm('order:edit')"
                      class="btn btn-sm btn-ghost"
                      type="button"
                      @click="openEdit(row)"
                    >
                      编辑
                    </button>
                    <button
                      v-if="auth.hasPerm('order:delete')"
                      class="btn btn-sm btn-danger"
                      type="button"
                      @click="removeOrder(row)"
                    >
                      删除
                    </button>
                  </template>
                  <button
                    v-if="row.status === 'PENDING_ACCEPT' && auth.hasPerm('order:accept')"
                    class="btn btn-sm btn-primary"
                    type="button"
                    :disabled="actionBusy"
                    @click="runAction(row, 'accept')"
                  >
                    接单
                  </button>
                  <button
                    v-if="row.status === 'ACCEPTED' && auth.hasPerm('order:produce')"
                    class="btn btn-sm btn-primary"
                    type="button"
                    :disabled="actionBusy"
                    @click="runAction(row, 'produce')"
                  >
                    生产
                  </button>
                  <button
                    v-if="row.status === 'PRODUCING' && auth.hasPerm('order:produce')"
                    class="btn btn-sm btn-primary"
                    type="button"
                    :disabled="actionBusy"
                    @click="runAction(row, 'productionComplete')"
                  >
                    完成生产
                  </button>
                  <button
                    v-if="row.status === 'PENDING_SHIP' && auth.hasPerm('order:ship')"
                    class="btn btn-sm btn-primary"
                    type="button"
                    @click="openShip(row, 'ship')"
                  >
                    去发货
                  </button>
                  <template v-if="['SHIPPED', 'PENDING_SIGN'].includes(row.status)">
                    <button class="btn btn-sm btn-ghost" type="button" @click="openLogistics(row)">查看物流</button>
                    <button
                      v-if="auth.hasPerm('order:sign')"
                      class="btn btn-sm btn-primary"
                      type="button"
                      :disabled="actionBusy"
                      @click="openSign(row)"
                    >
                      签收
                    </button>
                  </template>
                  <button
                    v-if="row.status === 'PENDING_SIGN_RECEIPT' && auth.hasPerm('order:upload-receipt')"
                    class="btn btn-sm btn-primary"
                    type="button"
                    @click="openReceipt(row)"
                  >
                    上传签收单
                  </button>
                  <template v-if="['PENDING_AFTER_CONFIRM', 'PENDING_AFTER_HANDLE'].includes(row.status)">
                    <button class="btn btn-sm btn-ghost" type="button" @click="openLogistics(row)">查看物流</button>
                    <button
                      v-if="auth.hasPerm('order:add-logistics')"
                      class="btn btn-sm btn-soft"
                      type="button"
                      @click="openShip(row, 'afterSale')"
                    >
                      售后处理
                    </button>
                  </template>
                  <template v-if="isReconPhase(row.status)">
                    <button class="btn btn-sm btn-ghost" type="button" @click="notReady('箱唛')">箱唛</button>
                    <button class="btn btn-sm btn-ghost" type="button" @click="notReady('装箱单')">装箱单</button>
                    <button class="btn btn-sm btn-soft" type="button" @click="notReady('对账单')">对账单</button>
                    <button class="btn btn-sm btn-ghost" type="button" @click="openLogistics(row)">查看物流</button>
                  </template>
                  <button
                    v-if="(row.status === 'COMPLETED' || isReconPhase(row.status)) && auth.hasPerm('rating:view')"
                    class="btn btn-sm btn-soft"
                    type="button"
                    @click="goRating()"
                  >
                    评价供应商
                  </button>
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

    <!-- 编辑订单（接单前） -->
    <div v-if="editRow" class="mask" @click.self="editRow = null">
      <div class="drawer narrow">
        <div class="drawer-head">
          <div>
            <h3>编辑订单</h3>
            <div class="desc">{{ editRow.orderNo }} · {{ editRow.orderName }}</div>
          </div>
          <button class="drawer-close" type="button" @click="editRow = null">×</button>
        </div>
        <div class="drawer-body">
          <div class="dcard">
            <div class="dcard-head">
              <h4>订单信息</h4>
              <p>订单号、收货门店与下单人不可修改</p>
            </div>
            <div class="dcard-body">
              <div class="info-grid">
                <div class="info-item"><label>订单号</label><b>{{ editRow.orderNo }}</b></div>
                <div class="info-item"><label>收货门店</label><b>{{ editRow.storeName || '-' }}</b></div>
                <div class="info-item"><label>下单人</label><b>{{ editRow.ordererName || '-' }}</b></div>
                <div class="info-item"><label>订单状态</label><b>{{ labelOf(ORDER_STATUS, editRow.status) }}</b></div>
              </div>
            </div>
          </div>
          <div class="dcard">
            <div class="dcard-head">
              <h4>可修改信息</h4>
              <p>接单前可调整需求人、要求到店时间与备注</p>
            </div>
            <div class="dcard-body">
              <div class="dgrid">
                <label class="dfield">
                  <span>需求人</span>
                  <input v-model="editForm.reqName" class="filter-input" maxlength="64" placeholder="请输入需求人姓名" />
                </label>
                <label class="dfield">
                  <span>要求到店时间</span>
                  <input v-model="editForm.arriveDate" type="date" class="filter-input" />
                </label>
              </div>
              <label class="dfield">
                <span>订单备注</span>
                <textarea v-model="editForm.remark" class="filter-input area" maxlength="500" placeholder="请输入备注" />
              </label>
            </div>
          </div>
        </div>
        <div class="drawer-foot">
          <button class="btn btn-ghost" type="button" @click="editRow = null">取消</button>
          <button class="btn btn-primary" type="button" :disabled="actionBusy" @click="submitEdit">保存</button>
        </div>
      </div>
    </div>

    <!-- 去发货 / 售后处理 -->
    <div v-if="shipRow" class="mask" @click.self="shipRow = null">
      <div class="drawer narrow">
        <div class="drawer-head">
          <div>
            <h3>{{ shipScene === 'ship' ? '去发货' : '售后处理' }}</h3>
            <div class="desc">{{ shipRow.orderNo }} · {{ shipRow.orderName }}</div>
          </div>
          <button class="drawer-close" type="button" @click="shipRow = null">×</button>
        </div>
        <div class="drawer-body">
          <div class="ship-tabs">
            <div class="ship-tab" :class="{ active: shipTab === 'express' }" @click="shipTab = 'express'">
              <b>① 物流发货</b>
              <span>选择物流方式，预约上门取件时间</span>
            </div>
            <div class="ship-tab" :class="{ active: shipTab === 'merge' }" @click="shipTab = 'merge'">
              <b>② 合并物流</b>
              <span>与已发货未取件订单合并配送</span>
            </div>
          </div>
          <div v-if="shipTab === 'express'" class="dcard">
            <div class="dcard-head">
              <h4>物流发货</h4>
              <p>选择物流方式并预约上门取件时间，承运商将按预约时间上门揽收</p>
            </div>
            <div class="dcard-body">
              <div class="dgrid">
                <label class="dfield">
                  <span>物流方式</span>
                  <select v-model="shipForm.shipMode" class="filter-input">
                    <option value="express">顺丰速运</option>
                    <option value="self">自配送</option>
                  </select>
                </label>
                <label v-if="shipForm.shipMode === 'express'" class="dfield">
                  <span>顺丰产品类型</span>
                  <select v-model="shipForm.sfType" class="filter-input">
                    <option v-for="item in SF_TYPES" :key="item" :value="item">{{ item }}</option>
                  </select>
                </label>
              </div>
              <label v-if="shipForm.shipMode === 'express'" class="dfield">
                <span>运单号（选填，系统自动生成）</span>
                <input v-model="shipForm.trackingNo" class="filter-input" maxlength="64" placeholder="不填写时由系统生成" />
              </label>
              <label class="dfield">
                <span>{{ shipForm.shipMode === 'self' ? '配送时间' : '上门取件时间' }}</span>
                <input v-model="shipForm.pickupTime" type="datetime-local" step="1" class="filter-input" />
              </label>
              <label class="dfield">
                <span>物流备注</span>
                <input v-model="shipForm.remark" class="filter-input" maxlength="255" placeholder="选填" />
              </label>
            </div>
          </div>
          <div v-else class="dcard">
            <div class="dcard-head">
              <h4>合并物流</h4>
              <p>与「已发货未取件」订单合并配送，到店时间仅供参考</p>
            </div>
            <div class="dcard-body">
              <div v-if="mergeCandidates.length === 0" class="empty">暂无可合并的「已发货未取件」订单</div>
              <div v-for="item in mergeCandidates" :key="item.id" class="merge-row">
                <div class="merge-info">
                  <b>{{ item.orderName }}</b>
                  <span>{{ item.orderNo }} · {{ item.storeName || '-' }} · 到店 {{ item.arriveDate || '—' }}</span>
                </div>
                <button class="btn btn-sm btn-primary" type="button" @click="notReady('合并物流')">合并发货</button>
              </div>
            </div>
          </div>
        </div>
        <div class="drawer-foot">
          <button class="btn btn-ghost" type="button" @click="shipRow = null">取消</button>
          <button
            v-if="shipTab === 'express'"
            class="btn btn-primary"
            type="button"
            :disabled="actionBusy"
            @click="submitShip"
          >
            {{ shipScene === 'ship' ? '确认发货' : '确认补发' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 订单签收 -->
    <div v-if="signRow" class="mask" @click.self="signRow = null">
      <div class="drawer narrow">
        <div class="drawer-head">
          <div>
            <h3>订单签收</h3>
            <div class="desc">{{ signRow.orderNo }} · {{ signRow.orderName }}</div>
          </div>
          <button class="drawer-close" type="button" @click="signRow = null">×</button>
        </div>
        <div class="drawer-body">
          <div class="dcard">
            <div class="dcard-head">
              <h4>签收信息</h4>
              <span class="st" :class="statusTone(signRow.status)">{{ labelOf(ORDER_STATUS, signRow.status) }}</span>
            </div>
            <div class="dcard-body">
              <div class="info-grid">
                <div class="info-item"><label>订单号</label><b>{{ signRow.orderNo }}</b></div>
                <div class="info-item"><label>收货门店</label><b>{{ signRow.storeName || '-' }}</b></div>
                <div class="info-item"><label>要求到店时间</label><b>{{ signRow.arriveDate || '—' }}</b></div>
                <div class="info-item"><label>下单人</label><b>{{ signRow.ordererName || '-' }}</b></div>
                <div class="info-item"><label>物料数量</label><b>{{ signRow.totalQty }} 件</b></div>
                <div class="info-item"><label>订单类型</label><b>{{ labelOf(ORDER_KINDS, signRow.orderKind) }}</b></div>
              </div>
            </div>
          </div>
          <div class="dcard">
            <div class="dcard-head">
              <h4>签收结果</h4>
              <p>验收无误请选择「通过」；物料存在破损 / 缺件 / 错发等问题请选择「驳回」并填写原因</p>
            </div>
            <div class="dcard-body">
              <div class="sign-opts">
                <div class="sign-opt" :class="{ active: signChoice === 'pass' }" @click="signChoice = 'pass'">
                  <b>通过</b>
                  <span>物料验收无误，签收通过后进入「待上传签收单」环节</span>
                </div>
                <div class="sign-opt danger" :class="{ active: signChoice === 'reject' }" @click="signChoice = 'reject'">
                  <b>驳回</b>
                  <span>驳回后订单进入「待售后确认」，由供应商处理后重新发货</span>
                </div>
              </div>
              <label v-if="signChoice === 'reject'" class="dfield">
                <span>驳回原因 <i class="req">*</i></span>
                <textarea
                  v-model="rejectReason"
                  class="filter-input area"
                  maxlength="255"
                  placeholder="如：到货 4 张橱窗贴破损，与实物不符，申请补发"
                />
              </label>
            </div>
          </div>
        </div>
        <div class="drawer-foot">
          <button class="btn btn-ghost" type="button" @click="signRow = null">取消</button>
          <button
            class="btn"
            :class="signChoice === 'pass' ? 'btn-primary' : 'btn-danger'"
            type="button"
            :disabled="actionBusy"
            @click="submitSign"
          >
            {{ signChoice === 'pass' ? '确认签收（通过）' : '确认驳回' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 上传签收单 -->
    <div v-if="receiptRow" class="mask" @click.self="receiptRow = null">
      <div class="drawer narrow">
        <div class="drawer-head">
          <div>
            <h3>上传签收单</h3>
            <div class="desc">{{ receiptRow.orderNo }} · {{ receiptRow.orderName }}</div>
          </div>
          <button class="drawer-close" type="button" @click="receiptRow = null">×</button>
        </div>
        <div class="drawer-body">
          <div class="dcard">
            <div class="dcard-head">
              <h4>签收信息</h4>
              <span class="st" :class="statusTone(receiptRow.status)">{{ labelOf(ORDER_STATUS, receiptRow.status) }}</span>
            </div>
            <div class="dcard-body">
              <div class="info-grid">
                <div class="info-item"><label>订单号</label><b>{{ receiptRow.orderNo }}</b></div>
                <div class="info-item"><label>收货门店</label><b>{{ receiptRow.storeName || '-' }}</b></div>
                <div class="info-item"><label>下单人</label><b>{{ receiptRow.ordererName || '-' }}</b></div>
                <div class="info-item"><label>要求到店时间</label><b>{{ receiptRow.arriveDate || '—' }}</b></div>
              </div>
            </div>
          </div>
          <div class="dcard">
            <div class="dcard-head">
              <h4>签收单上传</h4>
              <p>支持 JPG / PNG / PDF，上传后订单进入「待供应商对账」</p>
            </div>
            <div class="dcard-body">
              <label class="upload-box">
                <input type="file" class="hidden-file" accept="image/*,.pdf" @change="onReceiptFileChange" />
                <span v-if="!receiptFile">点击上传签收单文件</span>
                <span v-else class="file-chip">{{ receiptFile.name }}</span>
              </label>
            </div>
          </div>
        </div>
        <div class="drawer-foot">
          <button class="btn btn-ghost" type="button" @click="receiptRow = null">取消</button>
          <button class="btn btn-primary" type="button" :disabled="actionBusy" @click="submitReceipt">确认上传</button>
        </div>
      </div>
    </div>

    <!-- 操作确认 -->
    <div v-if="confirmState" class="modal-mask" @click.self="confirmState = null">
      <div class="cmodal">
        <div class="cmodal-head">
          <h3>{{ confirmState.title }}</h3>
          <p>{{ confirmState.message }}</p>
        </div>
        <div class="cmodal-foot">
          <button class="btn btn-ghost" type="button" @click="confirmState = null">取消</button>
          <button
            class="btn"
            :class="confirmState.danger ? 'btn-danger' : 'btn-primary'"
            type="button"
            :disabled="actionBusy"
            @click="confirmOk"
          >
            确认
          </button>
        </div>
      </div>
    </div>

    <!-- 物流信息 -->
    <div v-if="logisticsRow" class="mask" @click.self="logisticsRow = null">
      <div class="drawer narrow">
        <div class="drawer-head">
          <div>
            <h3>物流信息</h3>
            <div class="desc">{{ logisticsRow.orderNo }} · {{ logisticsRow.storeName || '-' }}</div>
          </div>
          <button class="drawer-close" type="button" @click="logisticsRow = null">×</button>
        </div>
        <div class="drawer-body">
          <div v-if="logisticsLoading" class="empty">加载中...</div>
          <div v-else-if="logisticsList.length === 0" class="empty">暂无物流记录</div>
          <div v-for="item in logisticsList" :key="item.id" class="lg-card">
            <div class="lg-head">
              <span class="st st-ship">{{ shipModeLabel(item.shipMode) }}</span>
              <span class="meta">{{ dateTime(item.createdAt) }}</span>
            </div>
            <div class="lg-line">
              {{ item.shipMode === 'express' ? `${item.expressCompany || '-'} · ${item.trackingNo || '-'}` : '自配送' }}
            </div>
            <div v-if="item.pickupTime" class="meta">取件/配送时间：{{ dateTime(item.pickupTime) }}</div>
            <ul class="trace-list">
              <li v-for="(trace, index) in item.traces" :key="index">
                <span class="meta">{{ dateTime(trace.traceTime) }}</span>
                <span>{{ trace.content }}</span>
              </li>
            </ul>
          </div>
        </div>
      </div>
    </div>

    <!-- 订单进度 -->
    <div v-if="progressRow" class="mask" @click.self="progressRow = null">
      <div class="drawer narrow">
        <div class="drawer-head">
          <div>
            <h3>订单进度</h3>
            <div class="desc">{{ progressRow.orderNo }} · {{ progressRow.orderName }}</div>
          </div>
          <button class="drawer-close" type="button" @click="progressRow = null">×</button>
        </div>
        <div class="drawer-body">
          <div v-if="progressLoading" class="empty">加载中...</div>
          <div v-else-if="progressList.length === 0" class="empty">暂无进度记录</div>
          <div v-for="(item, index) in progressList" :key="index" class="progress-item">
            <span class="pg-dot" />
            <div class="pg-body">
              <div class="pg-title">
                {{ item.action || '状态变更' }}
                <span class="meta">{{ dateTime(item.createdAt) }}</span>
              </div>
              <div class="meta">
                {{ labelOf(ORDER_STATUS, item.fromStatus) }} → {{ labelOf(ORDER_STATUS, item.toStatus) }}
                <template v-if="item.operatorName"> · 操作人 {{ item.operatorName }}</template>
              </div>
              <div v-if="item.remark" class="meta">备注：{{ item.remark }}</div>
            </div>
          </div>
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

/* 操作列 */
.ops-cell {
  min-width: 220px;
  white-space: nowrap;
}

.ops-cell .btn + .btn {
  margin-left: 4px;
}

.notice-bar {
  margin-bottom: 12px;
  padding: 9px 14px;
  border: 1px solid var(--brand-mid);
  border-radius: var(--r-m);
  background: var(--brand-pale2);
  color: var(--brand);
  font-size: 12px;
}

/* 操作确认弹窗 */
.modal-mask {
  position: fixed;
  inset: 0;
  z-index: 230;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(20, 35, 27, 0.42);
}

.cmodal {
  width: 400px;
  max-width: 92vw;
  padding: 20px 22px 16px;
  border-radius: var(--r-l);
  background: #fff;
  box-shadow: 0 24px 60px -20px rgba(20, 84, 58, 0.4);
}

.cmodal-head h3 {
  margin: 0 0 6px;
  font-size: 14.5px;
  color: var(--t2);
}

.cmodal-head p {
  margin: 0;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.7;
}

.cmodal-foot {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 18px;
}

/* 抽屉内容卡片 */
.dcard {
  margin-bottom: 12px;
  border: 1px solid var(--line);
  border-radius: var(--r-m);
  background: #fff;
  overflow: hidden;
}

.dcard-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  padding: 12px 14px;
  border-bottom: 1px solid var(--line-2);
}

.dcard-head h4 {
  margin: 0;
  font-size: 12.5px;
  color: var(--t2);
}

.dcard-head p {
  margin: 4px 0 0;
  color: var(--muted);
  font-size: 10.5px;
  line-height: 1.6;
}

.dcard-body {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 12px 14px;
}

.dgrid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.dfield {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.dfield > span {
  color: var(--muted);
  font-size: 10.5px;
}

.dfield .req {
  color: var(--danger);
  font-style: normal;
}

.filter-input.area {
  min-height: 68px;
  padding: 8px 10px;
  resize: vertical;
  font-family: inherit;
}

/* 发货方式切换与签收选项 */
.ship-tabs,
.sign-opts {
  display: flex;
  gap: 10px;
  margin-bottom: 12px;
}

.ship-tab,
.sign-opt {
  flex: 1;
  padding: 11px 13px;
  border: 2px solid var(--line);
  border-radius: 10px;
  background: #fff;
  cursor: pointer;
}

.ship-tab.active,
.sign-opt.active {
  border-color: var(--brand);
  background: var(--brand-pale2);
}

.ship-tab b,
.sign-opt b {
  display: block;
  color: var(--t2);
  font-size: 12.5px;
}

.ship-tab span,
.sign-opt span {
  display: block;
  margin-top: 4px;
  color: var(--muted);
  font-size: 10.5px;
  line-height: 1.6;
}

.sign-opt.danger.active {
  border-color: var(--danger);
  background: #fdf2f2;
}

.merge-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 0;
  border-bottom: 1px dashed var(--line);
}

.merge-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.merge-info b {
  color: var(--t2);
  font-size: 12px;
}

.merge-info span {
  color: var(--muted);
  font-size: 10.5px;
}

/* 签收单上传 */
.hidden-file {
  display: none;
}

.upload-box {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 96px;
  border: 1px dashed var(--brand-mid);
  border-radius: var(--r-m);
  background: var(--brand-pale2);
  color: var(--brand);
  font-size: 12px;
  cursor: pointer;
}

.file-chip {
  padding: 5px 10px;
  border-radius: var(--r-s);
  background: #fff;
  color: var(--t2);
  font-size: 11.5px;
}

/* 物流与进度抽屉 */
.drawer.narrow {
  width: 520px;
}

.lg-card {
  margin-bottom: 12px;
  padding: 12px 14px;
  border: 1px solid var(--line);
  border-radius: var(--r-m);
  background: #fff;
}

.lg-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.lg-line {
  color: var(--t2);
  font-size: 12px;
  font-weight: 600;
  margin-bottom: 4px;
}

.trace-list {
  margin: 8px 0 0;
  padding: 8px 0 0;
  border-top: 1px dashed var(--line);
  list-style: none;
}

.trace-list li {
  display: flex;
  gap: 10px;
  padding: 3px 0;
  color: var(--t3);
  font-size: 11.5px;
}

.progress-item {
  display: flex;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px dashed var(--line-2);
}

.pg-dot {
  flex: 0 0 8px;
  width: 8px;
  height: 8px;
  margin-top: 5px;
  border-radius: 50%;
  background: var(--brand);
}

.pg-title {
  display: flex;
  align-items: baseline;
  gap: 8px;
  color: var(--t2);
  font-size: 12px;
  font-weight: 600;
}

.pg-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
</style>
