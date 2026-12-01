<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  fetchLeaderboard,
  fetchOrderEvaluations,
  fetchSupplierOrders,
  replyRating,
  submitRating,
  updateRating,
  type EvaluableOrderRow,
  type EvaluationRow,
  type LeaderboardRow
} from '@/api/ratings'
import { SUPPLIER_GRADE, gradeTone, labelOf } from '@/constants/supplier'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()

const ROLE_LABEL: Record<string, string> = {
  store: '门店',
  coach: '教练',
  rmkt: '区域市场部',
  gmkt: '集团市场部',
  design: '设计部',
  media: '媒介采购部',
  fin: '财务共享中心',
  supplier: '供应商',
  factory: '工厂',
  admin: '系统管理员'
}

const SATISFY_OPTIONS = [
  { value: 5, label: '非常满意' },
  { value: 4, label: '满意' },
  { value: 3, label: '一般' },
  { value: 2, label: '不满意' }
]

const lbKeyword = ref('')
const leaderboard = ref<LeaderboardRow[]>([])
const lbLoading = ref(false)
const selected = ref<LeaderboardRow | null>(null)
const pageError = ref('')

const orders = ref<EvaluableOrderRow[]>([])
const orderTotal = ref(0)
const orderPage = ref(1)
const orderSize = ref(10)
const orderKeyword = ref('')
const ordersLoading = ref(false)

const detailVisible = ref(false)
const activeOrder = ref<EvaluableOrderRow | null>(null)
const evaluations = ref<EvaluationRow[]>([])
const detailLoading = ref(false)

const myFormOpen = ref(false)
const formMode = ref<'create' | 'edit'>('create')
const form = reactive({
  overallScore: 5,
  deliveryScore: null as number | null,
  qualityScore: null as number | null,
  content: ''
})
const saving = ref(false)
const formError = ref('')

const replyOpenId = ref<number | null>(null)
const replyText = ref('')
const replyBusy = ref(false)

const orderPages = computed(() => Math.max(1, Math.ceil(orderTotal.value / orderSize.value)))
const myEvaluation = computed<EvaluationRow | null>(
  () => evaluations.value.find(e => e.evaluatorId === auth.user?.id) ?? null
)
const canSubmit = computed(() => Boolean(activeOrder.value) && !myEvaluation.value && auth.hasPerm('rating:submit'))
const canModify = computed(
  () => Boolean(myEvaluation.value) && (myEvaluation.value?.modifyCount ?? 0) < 1 && auth.hasPerm('rating:submit')
)

function starText(score?: number | null) {
  if (score === null || score === undefined) {
    return ''
  }
  const n = Math.round(Number(score))
  return '★'.repeat(n) + '☆'.repeat(Math.max(0, 5 - n))
}

function scoreText(score?: number | null) {
  return score === null || score === undefined ? '暂无评分' : Number(score).toFixed(2)
}

function gradeText(grade?: string | null) {
  return grade ? labelOf(SUPPLIER_GRADE, grade) : '暂无'
}

function money(value?: number | null) {
  return value === null || value === undefined ? '-' : `¥${Number(value).toFixed(2)}`
}

function dateOf(value?: string | null) {
  if (!value) {
    return '-'
  }
  return value.includes('T') ? value.replace('T', ' ').slice(0, 16) : value
}

function roleLabel(role: string) {
  return ROLE_LABEL[role] ?? role
}

function scoreOf(value?: number | null) {
  return value === null || value === undefined ? '-' : Number(value).toFixed(1)
}

async function loadLeaderboard(keepId?: number) {
  lbLoading.value = true
  pageError.value = ''
  try {
    leaderboard.value = await fetchLeaderboard(lbKeyword.value.trim() || undefined)
    const targetId = keepId ?? selected.value?.supplierId
    const target = leaderboard.value.find(x => x.supplierId === targetId) ?? leaderboard.value[0]
    if (target) {
      await selectSupplier(target)
    } else {
      selected.value = null
      orders.value = []
      orderTotal.value = 0
    }
  } catch (e) {
    pageError.value = e instanceof Error ? e.message : '加载供应商排行失败'
  } finally {
    lbLoading.value = false
  }
}

async function selectSupplier(row: LeaderboardRow) {
  selected.value = row
  orderPage.value = 1
  orderKeyword.value = ''
  await loadOrders()
}

async function loadOrders() {
  if (!selected.value) {
    return
  }
  ordersLoading.value = true
  try {
    const res = await fetchSupplierOrders(
      selected.value.supplierId,
      orderPage.value,
      orderSize.value,
      orderKeyword.value.trim() || undefined
    )
    orders.value = res.list
    orderTotal.value = res.total
  } catch (e) {
    pageError.value = e instanceof Error ? e.message : '加载订单失败'
    orders.value = []
    orderTotal.value = 0
  } finally {
    ordersLoading.value = false
  }
}

function searchOrders() {
  orderPage.value = 1
  loadOrders()
}

function changeOrderPage(next: number) {
  if (next < 1 || next > orderPages.value || next === orderPage.value) {
    return
  }
  orderPage.value = next
  loadOrders()
}

async function loadOrderEvaluations(orderId: number) {
  detailLoading.value = true
  try {
    evaluations.value = await fetchOrderEvaluations(orderId)
  } catch (e) {
    formError.value = e instanceof Error ? e.message : '加载评价明细失败'
  } finally {
    detailLoading.value = false
  }
}

async function openDetail(order: EvaluableOrderRow) {
  activeOrder.value = order
  detailVisible.value = true
  myFormOpen.value = false
  formError.value = ''
  replyOpenId.value = null
  await loadOrderEvaluations(order.orderId)
}

function resetForm() {
  form.overallScore = 5
  form.deliveryScore = null
  form.qualityScore = null
  form.content = ''
  formError.value = ''
}

function startCreate() {
  formMode.value = 'create'
  resetForm()
  myFormOpen.value = true
}

function startEdit() {
  const mine = myEvaluation.value
  if (!mine) {
    return
  }
  formMode.value = 'edit'
  form.overallScore = Number(mine.overallScore)
  form.deliveryScore = mine.deliveryScore
  form.qualityScore = mine.qualityScore
  form.content = mine.content
  formError.value = ''
  myFormOpen.value = true
}

async function submitForm() {
  if (!activeOrder.value) {
    return
  }
  if (!form.content.trim()) {
    formError.value = '请填写评价内容'
    return
  }
  saving.value = true
  formError.value = ''
  try {
    const payload = {
      orderId: activeOrder.value.orderId,
      overallScore: form.overallScore,
      deliveryScore: form.deliveryScore,
      qualityScore: form.qualityScore,
      content: form.content.trim()
    }
    if (formMode.value === 'edit' && myEvaluation.value) {
      await updateRating(myEvaluation.value.id, payload)
    } else {
      await submitRating(payload)
    }
    myFormOpen.value = false
    const keep = selected.value?.supplierId
    await loadOrderEvaluations(activeOrder.value.orderId)
    await loadLeaderboard(keep)
  } catch (e) {
    formError.value = e instanceof Error ? e.message : '保存评价失败'
  } finally {
    saving.value = false
  }
}

function toggleReply(evaluation: EvaluationRow) {
  if (replyOpenId.value === evaluation.id) {
    replyOpenId.value = null
    return
  }
  replyOpenId.value = evaluation.id
  replyText.value = evaluation.replyContent ?? ''
}

async function submitReply(evaluation: EvaluationRow) {
  if (!replyText.value.trim()) {
    return
  }
  replyBusy.value = true
  formError.value = ''
  try {
    await replyRating(evaluation.id, replyText.value.trim())
    replyOpenId.value = null
    if (activeOrder.value) {
      await loadOrderEvaluations(activeOrder.value.orderId)
    }
  } catch (e) {
    formError.value = e instanceof Error ? e.message : '回复失败'
  } finally {
    replyBusy.value = false
  }
}

onMounted(() => loadLeaderboard())
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>供应商评价</h1>
          <div class="page-sub">按综合评分排行供应商，查看各订单评价与供应商回复</div>
        </div>
      </div>
    </div>

    <div v-if="pageError" class="form-error">{{ pageError }}</div>

    <div class="layout">
      <!-- 左：排行榜 -->
      <section class="card lb-card">
        <div class="card-head">
          <div>
            <h3>供应商评价排行</h3>
            <div class="desc">综合评分由每笔评价简单平均计算，从高到低排序</div>
          </div>
        </div>
        <div class="card-body">
          <div class="lb-search">
            <input
              v-model="lbKeyword"
              placeholder="搜索供应商名称 / 编号"
              @keyup.enter="loadLeaderboard()"
            />
            <button class="btn btn-primary btn-sm" type="button" @click="loadLeaderboard()">搜索</button>
          </div>

          <div v-if="lbLoading" class="empty">加载中...</div>
          <ul v-else-if="leaderboard.length > 0" class="lb-list">
            <li
              v-for="(row, idx) in leaderboard"
              :key="row.supplierId"
              class="lb-item"
              :class="{ active: selected?.supplierId === row.supplierId }"
              @click="selectSupplier(row)"
            >
              <span class="rank" :class="`rank-${idx + 1}`">{{ idx + 1 }}</span>
              <div class="lb-main">
                <div class="lb-name">
                  <span>{{ row.supplierName }}</span>
                  <span class="mono">{{ row.supplierNo }}</span>
                </div>
                <div class="lb-sub">
                  <span class="stars">{{ starText(row.score) }}</span>
                  <span class="score">{{ scoreText(row.score) }}</span>
                  <span :class="gradeTone(row.grade)">{{ gradeText(row.grade) }}</span>
                </div>
              </div>
              <div class="lb-count">{{ row.evalCount }}<small>条</small></div>
            </li>
          </ul>
          <div v-else class="empty">暂无供应商</div>
        </div>
      </section>

      <!-- 右：评价明细 -->
      <section class="card detail-card">
        <template v-if="selected">
          <div class="card-head detail-head">
            <div>
              <h3>{{ selected.supplierName }} · 评价明细</h3>
              <div class="desc">{{ selected.fullName }}</div>
            </div>
            <div class="summary">
              <div class="sum-item">
                <span>综合评分</span>
                <b>{{ scoreText(selected.score) }}</b>
              </div>
              <div class="sum-item">
                <span>等级</span>
                <b><span :class="gradeTone(selected.grade)">{{ gradeText(selected.grade) }}</span></b>
              </div>
              <div class="sum-item">
                <span>评价数</span>
                <b>{{ selected.evalCount }}</b>
              </div>
            </div>
          </div>
          <div class="card-body">
            <div class="order-toolbar">
              <input
                v-model="orderKeyword"
                placeholder="搜索订单号 / 订单名称"
                @keyup.enter="searchOrders"
              />
              <button class="btn btn-primary btn-sm" type="button" @click="searchOrders">查询</button>
              <span class="toolbar-hint">展示已完结订单（含未评价），共 {{ orderTotal }} 笔</span>
            </div>

            <div class="table-wrap">
              <table class="table order-table">
                <thead>
                  <tr>
                    <th>订单</th>
                    <th>门店</th>
                    <th class="right">金额</th>
                    <th>完成时间</th>
                    <th class="center">评价状态</th>
                    <th class="right">操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="o in orders" :key="o.orderId">
                    <td>
                      <div class="strong">{{ o.orderName }}</div>
                      <div class="mono">{{ o.orderNo }}</div>
                    </td>
                    <td class="nowrap">{{ o.storeNo }} {{ o.storeName || '' }}</td>
                    <td class="right">{{ money(o.totalFee) }}</td>
                    <td class="muted-cell nowrap">{{ dateOf(o.completedAt) }}</td>
                    <td class="center nowrap">
                      <span v-if="o.evalCount > 0" class="tag">{{ o.evalCount }} 条评价</span>
                      <span v-else class="tag tag-gray">未评价</span>
                      <span v-if="o.myEvaluated" class="tag tag-gold">我已评</span>
                    </td>
                    <td class="right">
                      <button class="btn btn-sm btn-ghost" type="button" @click="openDetail(o)">
                        查看 / 评价
                      </button>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>

            <div v-if="ordersLoading" class="empty">加载中...</div>
            <div v-else-if="orders.length === 0" class="empty">该供应商暂无已完结订单</div>

            <div v-if="orderTotal > 0" class="pager">
              <span>共 {{ orderTotal }} 笔 · 第 {{ orderPage }} / {{ orderPages }} 页</span>
              <div class="pager-btns">
                <button
                  class="btn btn-ghost btn-sm"
                  type="button"
                  :disabled="orderPage <= 1"
                  @click="changeOrderPage(orderPage - 1)"
                >
                  上一页
                </button>
                <button
                  class="btn btn-ghost btn-sm"
                  type="button"
                  :disabled="orderPage >= orderPages"
                  @click="changeOrderPage(orderPage + 1)"
                >
                  下一页
                </button>
              </div>
            </div>
          </div>
        </template>
        <div v-else class="empty detail-empty">请选择左侧供应商查看评价明细</div>
      </section>
    </div>

    <!-- 订单评价详情弹窗 -->
    <div v-if="detailVisible && activeOrder" class="mask" @click.self="detailVisible = false">
      <div class="modal">
        <header class="modal-head">
          <div>
            <h3>{{ activeOrder.orderName }}</h3>
            <p class="modal-sub">
              <span class="mono">{{ activeOrder.orderNo }}</span>
              · 门店 {{ activeOrder.storeNo }} {{ activeOrder.storeName || '' }}
              · {{ money(activeOrder.totalFee) }}
            </p>
          </div>
          <button class="close" type="button" @click="detailVisible = false">×</button>
        </header>

        <div class="modal-body">
          <div v-if="formError" class="form-error">{{ formError }}</div>
          <div v-if="detailLoading" class="empty">加载中...</div>
          <template v-else>
            <h4 class="section-title">订单评价（{{ evaluations.length }}）</h4>
            <div v-if="evaluations.length === 0" class="empty small-empty">该订单暂无评价</div>
            <div v-for="e in evaluations" :key="e.id" class="eval-card">
              <div class="eval-head">
                <div class="eval-user">
                  <b>{{ e.evaluatorName || `用户${e.evaluatorId}` }}</b>
                  <span class="role-chip">{{ roleLabel(e.evaluatorRole) }}</span>
                </div>
                <div class="eval-meta">
                  <span class="stars">{{ starText(e.overallScore) }}</span>
                  <span class="eval-date">{{ dateOf(e.createdAt) }}</span>
                </div>
              </div>
              <div class="eval-scores">
                <span>总体 <b>{{ scoreOf(e.overallScore) }}</b></span>
                <span>交付及时性 <b>{{ scoreOf(e.deliveryScore) }}</b></span>
                <span>物料质量 <b>{{ scoreOf(e.qualityScore) }}</b></span>
              </div>
              <p class="eval-content">{{ e.content }}</p>
              <div v-if="e.replyContent" class="reply-box">
                <span class="reply-label">供应商回复</span>
                <p>{{ e.replyContent }}</p>
                <span class="reply-date">{{ dateOf(e.replyAt) }}</span>
              </div>

              <div v-if="auth.hasPerm('rating:reply')" class="reply-actions">
                <button class="btn btn-sm btn-ghost" type="button" @click="toggleReply(e)">
                  {{ e.replyContent ? '修改回复' : '回复' }}
                </button>
                <div v-if="replyOpenId === e.id" class="reply-form">
                  <textarea v-model="replyText" rows="2" maxlength="1000" placeholder="输入供应商回复内容" />
                  <button
                    class="btn btn-primary btn-sm"
                    type="button"
                    :disabled="replyBusy"
                    @click="submitReply(e)"
                  >
                    {{ replyBusy ? '提交中...' : '提交回复' }}
                  </button>
                </div>
              </div>
            </div>

            <!-- 我的评价 / 评价表单 -->
            <div class="my-eval">
              <template v-if="!myFormOpen">
                <div v-if="canSubmit">
                  <button class="btn btn-primary btn-sm" type="button" @click="startCreate">
                    我要评价该订单
                  </button>
                </div>
                <div v-else-if="myEvaluation" class="my-eval-hint">
                  <span>您已评价该订单</span>
                  <button
                    v-if="canModify"
                    class="btn btn-ghost btn-sm"
                    type="button"
                    @click="startEdit"
                  >
                    修改我的评价
                  </button>
                  <span v-else class="muted">（评价仅可修改一次，已使用修改机会）</span>
                </div>
                <div v-else class="my-eval-hint muted">当前角色无法评价该订单</div>
              </template>

              <template v-else>
                <div class="form-title">{{ formMode === 'edit' ? '修改评价' : '提交评价' }}</div>
                <div class="rating-form">
                  <div class="rf-row">
                    <span class="rf-label">总体评分 *</span>
                    <div class="stars-input">
                      <button
                        v-for="n in 5"
                        :key="n"
                        type="button"
                        class="star-btn"
                        :class="{ on: n <= form.overallScore }"
                        @click="form.overallScore = n"
                      >
                        ★
                      </button>
                      <span class="star-val">{{ form.overallScore }} 分</span>
                    </div>
                  </div>
                  <div class="rf-row">
                    <span class="rf-label">交付及时性</span>
                    <select v-model="form.deliveryScore" class="rf-select">
                      <option :value="null">未选择</option>
                      <option v-for="opt in SATISFY_OPTIONS" :key="opt.value" :value="opt.value">
                        {{ opt.label }}
                      </option>
                    </select>
                  </div>
                  <div class="rf-row">
                    <span class="rf-label">物料质量</span>
                    <select v-model="form.qualityScore" class="rf-select">
                      <option :value="null">未选择</option>
                      <option v-for="opt in SATISFY_OPTIONS" :key="opt.value" :value="opt.value">
                        {{ opt.label }}
                      </option>
                    </select>
                  </div>
                  <div class="rf-row">
                    <span class="rf-label">评价内容 *</span>
                    <textarea v-model="form.content" rows="3" maxlength="1000" placeholder="请填写评价内容" />
                  </div>
                  <div class="rf-actions">
                    <button class="btn btn-ghost btn-sm" type="button" @click="myFormOpen = false">
                      取消
                    </button>
                    <button
                      class="btn btn-primary btn-sm"
                      type="button"
                      :disabled="saving"
                      @click="submitForm"
                    >
                      {{ saving ? '保存中...' : '提交' }}
                    </button>
                  </div>
                </div>
              </template>
            </div>
          </template>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.layout {
  display: grid;
  grid-template-columns: 340px 1fr;
  gap: 16px;
  align-items: start;
}

.lb-card,
.detail-card {
  min-width: 0;
}

.lb-search {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.lb-search input,
.order-toolbar input {
  flex: 1;
  height: 32px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
  font-size: 12px;
  color: var(--t2);
}

.lb-search input:focus,
.order-toolbar input:focus,
.rf-select:focus,
.rating-form textarea:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.lb-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.lb-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 10px;
  border-radius: 9px;
  cursor: pointer;
  transition: 0.14s;
}

.lb-item:hover {
  background: #f5faf7;
}

.lb-item.active {
  background: var(--brand-pale);
}

.rank {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  flex: 0 0 22px;
  border-radius: 6px;
  background: #eef2ef;
  color: var(--muted);
  font-size: 11px;
  font-weight: 700;
}

.rank-1 {
  background: #f6e6b8;
  color: #9a7b1e;
}

.rank-2 {
  background: #e6ebf0;
  color: #5f7186;
}

.rank-3 {
  background: #f2e2d2;
  color: #a2713f;
}

.lb-main {
  flex: 1;
  min-width: 0;
}

.lb-name {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--t2);
}

.lb-name .mono {
  color: var(--muted2);
  font-size: 10px;
  font-weight: 400;
}

.lb-sub {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 3px;
}

.stars {
  color: var(--gold);
  font-size: 11px;
  letter-spacing: 0.5px;
}

.score {
  color: var(--t3);
  font-size: 11px;
  font-weight: 600;
}

.lb-count {
  color: var(--muted);
  font-size: 13px;
  font-weight: 700;
}

.lb-count small {
  font-size: 9px;
  font-weight: 400;
  margin-left: 1px;
}

.detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.summary {
  display: flex;
  gap: 18px;
}

.sum-item {
  display: flex;
  flex-direction: column;
  gap: 3px;
  align-items: flex-end;
}

.sum-item > span {
  color: var(--muted);
  font-size: 10.5px;
}

.sum-item b {
  font-size: 15px;
  color: var(--t1);
}

.order-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.order-toolbar input {
  max-width: 260px;
}

.toolbar-hint {
  margin-left: auto;
  color: var(--muted);
  font-size: 11px;
}

.order-table {
  min-width: 760px;
}

.right {
  text-align: right;
}

.center {
  text-align: center;
}

.nowrap {
  white-space: nowrap;
}

.mono {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10.5px;
  color: var(--muted2);
}

.strong {
  font-weight: 600;
  color: var(--t2);
}

.muted-cell {
  color: var(--muted);
  font-size: 11px;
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

.detail-empty {
  padding: 60px 0;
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

.modal {
  display: flex;
  flex-direction: column;
  width: 720px;
  max-width: 100%;
  max-height: 88vh;
  border-radius: var(--r-l);
  background: #fff;
  box-shadow: 0 24px 64px -20px rgba(20, 84, 58, 0.4);
}

.modal-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 18px 22px 14px;
  border-bottom: 1px solid var(--line);
}

.modal-head h3 {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 700;
  color: var(--t1);
}

.modal-sub {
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

.modal-body {
  flex: 1;
  overflow-y: auto;
  padding: 16px 22px 22px;
}

.section-title {
  margin: 0 0 10px;
  font-size: 13px;
  color: var(--t1);
}

.small-empty {
  padding: 14px 0;
  font-size: 11.5px;
}

.eval-card {
  padding: 12px 14px;
  margin-bottom: 10px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fcfdfc;
}

.eval-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.eval-user {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
  color: var(--t2);
}

.role-chip {
  padding: 0 6px;
  border-radius: 4px;
  background: var(--brand-light);
  color: var(--brand);
  font-size: 9.5px;
  line-height: 16px;
}

.eval-meta {
  display: flex;
  align-items: center;
  gap: 8px;
}

.eval-date {
  color: var(--muted2);
  font-size: 10.5px;
}

.eval-scores {
  display: flex;
  gap: 14px;
  margin: 8px 0;
  color: var(--muted);
  font-size: 11px;
}

.eval-scores b {
  color: var(--t2);
}

.eval-content {
  margin: 0;
  color: var(--t3);
  font-size: 12.5px;
  line-height: 1.7;
  white-space: pre-wrap;
}

.reply-box {
  margin-top: 10px;
  padding: 8px 10px;
  border-left: 3px solid var(--brand-mid);
  border-radius: 6px;
  background: var(--brand-pale2);
}

.reply-label {
  color: var(--brand);
  font-size: 10.5px;
  font-weight: 600;
}

.reply-box p {
  margin: 4px 0;
  color: var(--t3);
  font-size: 12px;
  line-height: 1.6;
}

.reply-date {
  color: var(--muted2);
  font-size: 10px;
}

.reply-actions {
  margin-top: 10px;
}

.reply-form {
  margin-top: 8px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.reply-form textarea,
.rating-form textarea {
  padding: 8px 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  font-size: 12.5px;
  resize: vertical;
  font-family: inherit;
}

.reply-form button {
  align-self: flex-end;
}

.my-eval {
  margin-top: 3px;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
}

.my-eval-hint {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: var(--t3);
}

.muted {
  color: var(--muted);
  font-size: 11.5px;
}

.form-title {
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 600;
  color: var(--t1);
}

.rating-form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.rf-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.rf-label {
  flex: 0 0 84px;
  padding-top: 4px;
  color: var(--t3);
  font-size: 12px;
}

.rf-row textarea {
  flex: 1;
}

.stars-input {
  display: flex;
  align-items: center;
  gap: 2px;
}

.star-btn {
  padding: 0 2px;
  color: #d7ddd9;
  font-size: 22px;
  line-height: 1;
  transition: 0.12s;
}

.star-btn.on {
  color: var(--gold);
}

.star-val {
  margin-left: 8px;
  color: var(--t3);
  font-size: 12px;
}

.rf-select {
  height: 32px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
  font-size: 12.5px;
  color: var(--t2);
}

.rf-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
