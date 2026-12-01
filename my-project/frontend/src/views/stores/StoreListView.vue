<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import {
  deleteStore,
  fetchStoreOptions,
  fetchStores,
  type StoreOptions,
  type StoreRow
} from '@/api/stores'
import {
  FRANCHISE_TYPE,
  STORE_MODE,
  STORE_STATUS,
  STORE_TEAM,
  labelOf,
  modeLabel,
  statusTone,
  typeLabel
} from '@/constants/store'
import { useAuthStore } from '@/stores/auth'
import StoreConfigModal from './StoreConfigModal.vue'
import StoreFormModal from './StoreFormModal.vue'

type StoreConfigMode = 'tags' | 'dims' | 'info' | 'points' | 'goods'

const auth = useAuthStore()

const query = reactive({
  keyword: '',
  storeStatus: '',
  storeMode: '',
  franchiseType: '',
  team: ''
})

const rows = ref<StoreRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const error = ref('')
const options = ref<StoreOptions>({ suppliers: [], tagGroups: [], goods: [] })

const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const configVisible = ref(false)
const configMode = ref<StoreConfigMode>('tags')
const configStoreId = ref<number | null>(null)

const activeMore = ref<{ id: number; x: number; y: number } | null>(null)
const moreRow = computed(() => rows.value.find(row => row.id === activeMore.value?.id) ?? null)
const deleting = ref<StoreRow | null>(null)
const deletingBusy = ref(false)

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))

async function loadOptions() {
  try {
    options.value = await fetchStoreOptions()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载下拉数据失败'
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await fetchStores({
      page: page.value,
      size: size.value,
      keyword: query.keyword.trim() || undefined,
      storeStatus: query.storeStatus || undefined,
      storeMode: query.storeMode || undefined,
      franchiseType: query.franchiseType || undefined,
      team: query.team || undefined
    })
    rows.value = result.list
    total.value = result.total
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载门店失败'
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
  query.storeStatus = ''
  query.storeMode = ''
  query.franchiseType = ''
  query.team = ''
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

function openEdit(row: StoreRow) {
  editingId.value = row.id
  modalVisible.value = true
}

function openConfig(row: StoreRow, mode: StoreConfigMode) {
  activeMore.value = null
  configStoreId.value = row.id
  configMode.value = mode
  configVisible.value = true
}
function onSaved() {
  modalVisible.value = false
  load()
}

function onConfigSaved() {
  configVisible.value = false
  load()
}

const MENU_WIDTH = 132
const MENU_HEIGHT = 232

/**
 * 表格容器存在横向滚动，绝对定位弹层会被裁剪，因此统一使用 fixed 定位渲染到 body。
 */
function toggleMore(id: number, event: MouseEvent) {
  event.stopPropagation()
  if (activeMore.value?.id === id) {
    activeMore.value = null
    return
  }
  const rect = (event.currentTarget as HTMLElement).getBoundingClientRect()
  let left = rect.right - MENU_WIDTH
  let top = rect.bottom + 4
  if (left < 8) {
    left = 8
  }
  if (top + MENU_HEIGHT > window.innerHeight - 8) {
    top = Math.max(8, rect.top - MENU_HEIGHT - 4)
  }
  activeMore.value = { id, x: left, y: top }
}

function closeMore() {
  activeMore.value = null
}

function openMoreConfig(mode: StoreConfigMode) {
  if (moreRow.value) {
    openConfig(moreRow.value, mode)
  }
}

function deleteMoreRow() {
  if (moreRow.value) {
    deleting.value = moreRow.value
    closeMore()
  }
}

async function confirmDelete() {
  if (!deleting.value) {
    return
  }
  deletingBusy.value = true
  error.value = ''
  try {
    await deleteStore(deleting.value.id)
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

function regionOf(row: StoreRow) {
  return [row.province, row.city, row.district].filter(Boolean).join(' / ') || '-'
}

onMounted(async () => {
  document.addEventListener('click', closeMore)
  window.addEventListener('scroll', closeMore, true)
  window.addEventListener('resize', closeMore)
  await Promise.all([loadOptions(), load()])
})

onBeforeUnmount(() => {
  document.removeEventListener('click', closeMore)
  window.removeEventListener('scroll', closeMore, true)
  window.removeEventListener('resize', closeMore)
})
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>门店数据</h1>
          <div class="page-sub">维护门店档案与店铺配置，标签 / 特殊尺寸 / 点位 / 关联商品随门店生效</div>
        </div>
      </div>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <section class="card filter-card">
      <div class="filters">
        <input
          v-model="query.keyword"
          class="filter-input wide"
          placeholder="搜索店铺名称 / 编号"
          @keyup.enter="search"
        />
        <select v-model="query.storeStatus" class="filter-input">
          <option value="">全部状态</option>
          <option v-for="item in STORE_STATUS" :key="item.value" :value="item.value">{{ item.label }}</option>
        </select>
        <select v-model="query.storeMode" class="filter-input">
          <option value="">全部店铺模式</option>
          <option v-for="item in STORE_MODE" :key="item.value" :value="item.value">{{ item.label }}</option>
        </select>
        <select v-model="query.franchiseType" class="filter-input">
          <option value="">全部门店类型</option>
          <option v-for="item in FRANCHISE_TYPE" :key="item.value" :value="item.value">{{ item.label }}</option>
        </select>
        <select v-model="query.team" class="filter-input">
          <option value="">全部区域（战队）</option>
          <option v-for="item in STORE_TEAM" :key="item.value" :value="item.value">{{ item.label }}</option>
        </select>
        <div class="filter-actions">
          <button class="btn btn-ghost" type="button" @click="reset">重置</button>
          <button class="btn btn-primary" type="button" @click="search">查询</button>
          <button
            v-if="auth.hasPerm('store:create')"
            class="btn btn-primary"
            type="button"
            @click="openCreate"
          >
            + 新增门店
          </button>
        </div>
      </div>
    </section>

    <section class="card">
      <div class="card-head">
        <div>
          <h3>门店列表</h3>
          <div class="desc">共 {{ total }} 家门店 · 档案字段、特殊尺寸、店铺信息与点位配置</div>
        </div>
      </div>
      <div class="card-body">
        <div class="table-wrap">
          <table class="table store-table">
            <thead>
              <tr>
                <th class="store-col">店铺</th>
                <th>店铺状态</th>
                <th>店铺模式</th>
                <th>门店类型</th>
                <th>店铺类型</th>
                <th>区域（战队）</th>
                <th>店铺负责人</th>
                <th>评估员</th>
                <th>负责供应商</th>
                <th class="right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in rows" :key="row.id">
                <td class="store-cell">
                  <span class="store-no">{{ row.storeNo }}</span>
                  <span class="store-name">{{ row.storeName }}</span>
                  <span class="store-region">{{ regionOf(row) }}</span>
                  <span class="store-addr">{{ row.address || '-' }}</span>
                </td>
                <td><span :class="statusTone(row.storeStatus)">{{ labelOf(STORE_STATUS, row.storeStatus) }}</span></td>
                <td>{{ modeLabel(row.storeMode) }}</td>
                <td>{{ row.franchiseType ? labelOf(FRANCHISE_TYPE, row.franchiseType) : '-' }}</td>
                <td>{{ row.storeType ? typeLabel(row.storeType) : '-' }}</td>
                <td>
                  <div class="strong">{{ row.team || '-' }}</div>
                  <div class="sub">{{ row.opArea || '-' }}</div>
                </td>
                <td>
                  <div class="strong">{{ row.ownerName || '-' }}</div>
                  <div class="sub">{{ row.ownerPhone || '-' }}</div>
                </td>
                <td>
                  <div class="strong">{{ row.evaluatorName || '-' }}</div>
                  <div class="sub">{{ row.evaluatorPhone || '-' }}</div>
                </td>
                <td>{{ row.supplierName || '暂未配置' }}</td>
                <td class="right">
                  <div class="row-actions">
                    <button
                      v-if="auth.hasPerm('store:edit')"
                      class="link"
                      type="button"
                      @click="openEdit(row)"
                    >
                      编辑
                    </button>
                    <button
                      v-if="auth.hasPerm('store:edit')"
                      class="link"
                      type="button"
                      @click="toggleMore(row.id, $event)"
                    >
                      更多 ▾
                    </button>
                    <button
                      v-else-if="auth.hasPerm('store:delete')"
                      class="link danger"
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
        <div v-else-if="rows.length === 0" class="empty">暂无门店数据</div>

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

    <StoreFormModal
      :visible="modalVisible"
      :store-id="editingId"
      :options="options"
      @close="modalVisible = false"
      @saved="onSaved"
    />

    <StoreConfigModal
      :visible="configVisible"
      :mode="configMode"
      :store-id="configStoreId"
      :options="options"
      @close="configVisible = false"
      @saved="onConfigSaved"
    />

    <Teleport to="body">
      <div
        v-if="activeMore && moreRow"
        class="more-menu-fixed"
        :style="{ left: `${activeMore.x}px`, top: `${activeMore.y}px` }"
        @click.stop
      >
        <button type="button" @click="openMoreConfig('tags')">标签</button>
        <button type="button" @click="openMoreConfig('dims')">特殊尺寸</button>
        <button type="button" @click="openMoreConfig('info')">店铺其他信息</button>
        <button type="button" @click="openMoreConfig('points')">店铺点位</button>
        <button type="button" @click="openMoreConfig('goods')">关联商品</button>
        <button
          v-if="auth.hasPerm('store:delete')"
          class="danger"
          type="button"
          @click="deleteMoreRow"
        >
          删除
        </button>
      </div>
    </Teleport>

    <div v-if="deleting" class="mask" @click.self="deleting = null">
      <div class="confirm">
        <h3>删除门店</h3>
        <p>
          删除后该门店档案及其标签、特殊尺寸、点位图、关联商品配置将一并移除，且不可恢复。确认删除「{{ deleting.storeName }}」（{{ deleting.storeNo }}）？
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
  padding: 14px 16px;
  box-shadow: none;
}

.filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.filter-input {
  height: 34px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
  font-size: 12.5px;
  min-width: 140px;
}

.filter-input.wide {
  width: 220px;
}

.filter-input:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.filter-actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

.store-table {
  min-width: 1080px;
}

.store-col {
  width: 200px;
}

.store-cell {
  vertical-align: top;
}

.store-no {
  display: block;
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 11.5px;
  color: var(--muted);
}

.store-name {
  display: block;
  margin-top: 2px;
  font-weight: 600;
  color: var(--t2);
}

.store-region,
.store-addr {
  display: block;
  margin-top: 1px;
  color: var(--muted2);
  font-size: 11px;
  line-height: 1.4;
  max-width: 190px;
  white-space: normal;
}

.strong {
  font-weight: 600;
  color: var(--t2);
}

.sub {
  margin-top: 1px;
  color: var(--muted2);
  font-size: 11px;
}

.right {
  text-align: right;
}

.row-actions {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.link {
  color: var(--brand);
  font-size: 12px;
  white-space: nowrap;
}

.link:hover {
  text-decoration: underline;
}

.link.danger {
  color: var(--danger);
}

.more-menu-fixed {
  position: fixed;
  z-index: 160;
  min-width: 132px;
  padding: 5px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #fff;
  box-shadow: 0 12px 30px -10px rgba(20, 84, 58, 0.3);
}

.more-menu-fixed button {
  display: block;
  width: 100%;
  padding: 7px 10px;
  border-radius: 6px;
  color: var(--t2);
  font-size: 12px;
  text-align: left;
}

.more-menu-fixed button:hover {
  background: var(--brand-pale2);
  color: var(--brand);
}

.more-menu-fixed button.danger {
  color: var(--danger);
}

.more-menu-fixed button.danger:hover {
  background: var(--danger-bg);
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
  width: 430px;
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
