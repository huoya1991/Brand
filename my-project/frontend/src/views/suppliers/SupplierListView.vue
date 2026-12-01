<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  deleteSupplier,
  fetchSuppliers,
  updateSupplierEnabled,
  type SupplierRow
} from '@/api/suppliers'
import { COOP_STATUS, SUPPLIER_CATEGORY, SUPPLIER_GRADE, coopTone, gradeTone, labelOf } from '@/constants/supplier'
import { useAuthStore } from '@/stores/auth'
import SupplierFormModal from './SupplierFormModal.vue'

const auth = useAuthStore()

const query = reactive({
  keyword: '',
  category: '',
  coopStatus: ''
})

const rows = ref<SupplierRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const error = ref('')

const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const toggling = ref<SupplierRow | null>(null)
const toggleBusy = ref(false)
const deleting = ref<SupplierRow | null>(null)
const deletingBusy = ref(false)

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))
const activeFilters = computed(() => {
  let count = 0
  if (query.keyword.trim()) count += 1
  if (query.category) count += 1
  if (query.coopStatus) count += 1
  return count
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await fetchSuppliers({
      page: page.value,
      size: size.value,
      keyword: query.keyword.trim() || undefined,
      category: query.category || undefined,
      coopStatus: query.coopStatus || undefined
    })
    rows.value = result.list
    total.value = result.total
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载供应商失败'
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function reset() {
  query.keyword = ''
  query.category = ''
  query.coopStatus = ''
  search()
}

function changePage(next: number) {
  if (next < 1 || next > totalPages.value || next === page.value) {
    return
  }
  page.value = next
  load()
}

function openCreate() {
  editingId.value = null
  modalVisible.value = true
}

function openEdit(row: SupplierRow) {
  editingId.value = row.id
  modalVisible.value = true
}

function onSaved() {
  modalVisible.value = false
  load()
}

async function confirmToggle() {
  if (!toggling.value) {
    return
  }
  toggleBusy.value = true
  error.value = ''
  try {
    await updateSupplierEnabled(toggling.value.id, !toggling.value.enabled)
    toggling.value = null
    await load()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '状态更新失败'
  } finally {
    toggleBusy.value = false
  }
}

async function confirmDelete() {
  if (!deleting.value) {
    return
  }
  deletingBusy.value = true
  error.value = ''
  try {
    await deleteSupplier(deleting.value.id)
    deleting.value = null
    if (rows.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    await load()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '删除失败'
  } finally {
    deletingBusy.value = false
  }
}

function coopRange(row: SupplierRow) {
  if (!row.coopStart && !row.coopEnd) {
    return '-'
  }
  return `${row.coopStart || '-'} ~ ${row.coopEnd || '-'}`
}

function gradeText(row: SupplierRow) {
  return row.grade ? labelOf(SUPPLIER_GRADE, row.grade) : '-'
}

function scoreText(row: SupplierRow) {
  return row.score === null || row.score === undefined ? '' : Number(row.score).toFixed(2)
}

function dateOf(value: string | null) {
  if (!value) {
    return '-'
  }
  return value.includes('T') ? value.replace('T', ' ').slice(0, 16) : value
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>供应商管理</h1>
          <div class="page-sub">供应商主数据、合作状态与启用控制</div>
        </div>
      </div>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <section class="card filter-card">
      <div class="filters">
        <div class="fld">
          <label>供应商名称</label>
          <input
            v-model="query.keyword"
            class="filter-input wide"
            placeholder="输入供应商编号 / 全称 / 简称"
            @keyup.enter="search"
          />
        </div>
        <div class="fld">
          <label>品类</label>
          <select v-model="query.category" class="filter-input">
            <option value="">全部</option>
            <option v-for="item in SUPPLIER_CATEGORY" :key="item" :value="item">{{ item }}</option>
          </select>
        </div>
        <div class="fld">
          <label>合作状态</label>
          <select v-model="query.coopStatus" class="filter-input">
            <option value="">全部</option>
            <option v-for="item in COOP_STATUS" :key="item.value" :value="item.value">{{ item.label }}</option>
          </select>
        </div>
      </div>
      <div class="filter-foot">
        <button class="btn btn-primary btn-sm" type="button" @click="search">查询</button>
        <button class="btn btn-ghost btn-sm" type="button" @click="reset">重置</button>
        <button
          v-if="auth.hasPerm('supplier:create')"
          class="btn btn-primary btn-sm"
          type="button"
          @click="openCreate"
        >
          + 新增供应商
        </button>
        <span class="fcount">已选 {{ activeFilters }} 个条件 · 共 {{ total }} 家供应商</span>
      </div>
    </section>

    <section class="card">
      <div class="card-head">
        <div>
          <h3>供应商列表</h3>
          <div class="desc">
            供应商编号、全称、简称、联系人、联系方式、合作状态、地址、合作日期、启用开关 · 共 {{ total }} 家
          </div>
        </div>
      </div>
      <div class="card-body">
        <div class="table-wrap">
          <table class="table supplier-table">
            <thead>
              <tr>
                <th>供应商编号</th>
                <th>供应商名称（全称）</th>
                <th>简称</th>
                <th>品类</th>
                <th>联系人</th>
                <th>联系方式</th>
                <th>合作状态</th>
                <th class="center">评价等级</th>
                <th>地址</th>
                <th>合作日期（起始 ~ 结束）</th>
                <th class="center">是否启用</th>
                <th class="right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in rows" :key="row.id">
                <td class="mono">{{ row.supplierNo }}</td>
                <td class="strong">{{ row.fullName }}</td>
                <td>{{ row.shortName }}</td>
                <td>{{ row.category || '-' }}</td>
                <td>{{ row.contactName || '-' }}</td>
                <td>{{ row.contactPhone || '-' }}</td>
                <td><span :class="coopTone(row.coopStatus)">{{ labelOf(COOP_STATUS, row.coopStatus) }}</span></td>
                <td class="center">
                  <span :class="gradeTone(row.grade)">{{ gradeText(row) }}</span>
                  <div v-if="scoreText(row)" class="score">{{ scoreText(row) }}</div>
                </td>
                <td class="muted-cell">{{ row.address || '-' }}</td>
                <td class="muted-cell nowrap">{{ coopRange(row) }}</td>
                <td class="center">
                  <button
                    v-if="auth.hasPerm('supplier:enable')"
                    class="switch"
                    :class="{ on: row.enabled }"
                    type="button"
                    :title="row.enabled ? '点击停用' : '点击启用'"
                    @click="toggling = row"
                  />
                  <button
                    v-else
                    class="switch"
                    :class="{ on: row.enabled }"
                    type="button"
                    disabled
                    title="当前角色仅可查看"
                  />
                </td>
                <td class="right nowrap">
                  <div class="row-actions">
                    <button
                      v-if="auth.hasPerm('supplier:edit')"
                      class="btn btn-sm btn-ghost"
                      type="button"
                      @click="openEdit(row)"
                    >
                      编辑
                    </button>
                    <button
                      v-if="auth.hasPerm('supplier:delete')"
                      class="btn btn-sm btn-danger-soft"
                      type="button"
                      @click="deleting = row"
                    >
                      删除
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-if="loading" class="empty">加载中...</div>
        <div v-else-if="rows.length === 0" class="empty">暂无符合条件的供应商</div>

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

    <SupplierFormModal
      :visible="modalVisible"
      :supplier-id="editingId"
      @close="modalVisible = false"
      @saved="onSaved"
    />

    <div v-if="toggling" class="mask" @click.self="toggling = null">
      <div class="confirm">
        <h3>{{ toggling.enabled ? '停用供应商' : '启用供应商' }}</h3>
        <p v-if="toggling.enabled">
          确认停用「{{ toggling.shortName }}」（{{ toggling.supplierNo }}）？停用后该供应商不再参与新的报货与物料关联。
        </p>
        <p v-else>确认启用「{{ toggling.shortName }}」（{{ toggling.supplierNo }}）？</p>
        <div class="confirm-actions">
          <button class="btn btn-ghost" type="button" @click="toggling = null">取消</button>
          <button class="btn btn-primary" type="button" :disabled="toggleBusy" @click="confirmToggle">
            {{ toggleBusy ? '处理中...' : '确认' }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="deleting" class="mask" @click.self="deleting = null">
      <div class="confirm">
        <h3>删除供应商</h3>
        <p>
          确认删除「{{ deleting.shortName }}」（{{ deleting.supplierNo }}）？已被门店或账号引用的供应商不能删除，请改为停用。
        </p>
        <div class="confirm-actions">
          <button class="btn btn-ghost" type="button" @click="deleting = null">取消</button>
          <button class="btn btn-danger" type="button" :disabled="deletingBusy" @click="confirmDelete">
            {{ deletingBusy ? '删除中...' : '确认删除' }}
          </button>
        </div>
      </div>
    </div>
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
  min-width: 160px;
}

.filter-input.wide {
  width: 260px;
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

.supplier-table {
  min-width: 1280px;
}

.center {
  text-align: center;
}

.right {
  text-align: right;
}

.nowrap {
  white-space: nowrap;
}

.mono {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 11.5px;
  color: var(--t3);
}

.strong {
  font-weight: 600;
  color: var(--t2);
}

.muted-cell {
  color: var(--muted);
  font-size: 11px;
}

.score {
  margin-top: 2px;
  color: var(--gold);
  font-size: 11.5px;
  font-weight: 700;
}

.row-actions {
  display: inline-flex;
  justify-content: flex-end;
  gap: 8px;
}

.btn-danger-soft {
  border: 1px solid #f0d3ce;
  background: #fff;
  color: var(--danger);
}

.btn-danger-soft:hover {
  background: var(--danger-bg);
}

.switch {
  position: relative;
  display: inline-block;
  width: 34px;
  height: 19px;
  padding: 0;
  border: none;
  border-radius: 10px;
  background: #cbd5ce;
  vertical-align: middle;
  transition: background 0.2s;
}

.switch::after {
  content: '';
  position: absolute;
  top: 2px;
  left: 2px;
  width: 15px;
  height: 15px;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.25);
  transition: left 0.2s;
}

.switch.on {
  background: var(--brand);
}

.switch.on::after {
  left: 17px;
}

.switch:disabled {
  opacity: 0.6;
  cursor: not-allowed;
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

.btn-danger {
  background: var(--danger);
  color: #fff;
}

.btn-danger:hover:not(:disabled) {
  background: #9c3a34;
}

.mask {
  position: fixed;
  inset: 0;
  z-index: 220;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(20, 35, 27, 0.45);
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
</style>
