<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import {
  createDish,
  deleteDish,
  fetchDishDetail,
  fetchDishes,
  fetchDishStoreOptions,
  updateDish,
  type DishRow,
  type StoreOption
} from '@/api/dishes'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()

const query = reactive({
  keyword: '',
  storeNo: ''
})

const rows = ref<DishRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const error = ref('')

const storeOptions = ref<StoreOption[]>([])

const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const formLoading = ref(false)
const saving = ref(false)

const form = reactive({
  storeNo: '',
  nameCn: '',
  nameEn: '',
  price: '',
  archiveKey: ''
})

const deleting = ref<DishRow | null>(null)
const deletingBusy = ref(false)

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))
const activeFilters = computed(() => {
  let count = 0
  if (query.keyword.trim()) count += 1
  if (query.storeNo) count += 1
  return count
})
const isEdit = computed(() => editingId.value !== null)
const modalTitle = computed(() => (isEdit.value ? '编辑菜品' : '新增菜品'))

async function loadStores() {
  try {
    storeOptions.value = await fetchDishStoreOptions()
  } catch {
    storeOptions.value = []
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await fetchDishes({
      page: page.value,
      size: size.value,
      keyword: query.keyword.trim() || undefined,
      storeNo: query.storeNo || undefined
    })
    rows.value = result.list
    total.value = result.total
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载菜品失败'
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
  query.storeNo = ''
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
  resetForm()
  modalVisible.value = true
}

async function openEdit(row: DishRow) {
  editingId.value = row.id
  resetForm()
  modalVisible.value = true
  await loadDetail(row.id)
}

function resetForm() {
  form.storeNo = ''
  form.nameCn = ''
  form.nameEn = ''
  form.price = ''
  form.archiveKey = ''
  error.value = ''
}

async function loadDetail(id: number) {
  formLoading.value = true
  error.value = ''
  try {
    const detail = await fetchDishDetail(id)
    Object.assign(form, {
      storeNo: detail.storeNo,
      nameCn: detail.nameCn,
      nameEn: detail.nameEn ?? '',
      price: detail.price !== null ? String(detail.price) : '',
      archiveKey: detail.archiveKey ?? ''
    })
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载菜品详情失败'
  } finally {
    formLoading.value = false
  }
}

function nullable(value: string) {
  const text = value.trim()
  return text === '' ? null : text
}

async function submit() {
  if (!form.storeNo.trim()) {
    error.value = '请选择门店'
    return
  }
  if (!form.nameCn.trim()) {
    error.value = '菜品中文名称不能为空'
    return
  }
  if (form.price === '' || isNaN(Number(form.price)) || Number(form.price) < 0) {
    error.value = '菜品价格不能为空且不能为负数'
    return
  }
  saving.value = true
  error.value = ''
  try {
    const payload = {
      storeNo: form.storeNo.trim(),
      nameCn: form.nameCn.trim(),
      nameEn: nullable(form.nameEn),
      price: Number(form.price),
      archiveKey: nullable(form.archiveKey)
    }
    if (editingId.value === null) {
      await createDish(payload)
    } else {
      await updateDish(editingId.value, payload)
    }
    modalVisible.value = false
    await load()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '保存失败'
  } finally {
    saving.value = false
  }
}

async function confirmDelete() {
  if (!deleting.value) {
    return
  }
  deletingBusy.value = true
  error.value = ''
  try {
    await deleteDish(deleting.value.id)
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

function priceText(row: DishRow) {
  return row.price === null || row.price === undefined ? '-' : `¥${Number(row.price).toFixed(2)}`
}

function dateOf(value: string | null) {
  if (!value) {
    return '-'
  }
  return value.includes('T') ? value.replace('T', ' ').slice(0, 16) : value
}

function storeLabel(no: string) {
  const s = storeOptions.value.find(o => o.storeNo === no)
  return s ? s.storeName : ''
}

onMounted(() => {
  loadStores()
  load()
})
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>菜品管理</h1>
          <div class="page-sub">定制物料「菜品名称」数据源，维护门店菜品中英文名称、价格与制作档案卡</div>
        </div>
      </div>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <section class="card filter-card">
      <div class="filters">
        <div class="fld">
          <label>关键字</label>
          <input
            v-model="query.keyword"
            class="filter-input wide"
            placeholder="搜索菜品中文名称 / 英文名称"
            @keyup.enter="search"
          />
        </div>
        <div class="fld">
          <label>门店</label>
          <select v-model="query.storeNo" class="filter-input">
            <option value="">全部门店</option>
            <option v-for="s in storeOptions" :key="s.storeNo" :value="s.storeNo">
              {{ s.storeNo }} · {{ s.storeName }}
            </option>
          </select>
        </div>
      </div>
      <div class="filter-foot">
        <button class="btn btn-primary btn-sm" type="button" @click="search">查询</button>
        <button class="btn btn-ghost btn-sm" type="button" @click="reset">重置</button>
        <button
          v-if="auth.hasPerm('dish:create')"
          class="btn btn-primary btn-sm"
          type="button"
          @click="openCreate"
        >
          + 新增菜品
        </button>
        <span class="fcount">已选 {{ activeFilters }} 个条件 · 共 {{ total }} 条菜品</span>
      </div>
    </section>

    <section class="card">
      <div class="card-head">
        <div>
          <h3>菜品列表</h3>
          <div class="desc">
            门店（编码与名称）、菜品中文名称、菜品英文名称、菜品价格、菜品制作档案卡 · 共 {{ total }} 条
          </div>
        </div>
      </div>
      <div class="card-body">
        <div class="table-wrap">
          <table class="table dish-table">
            <thead>
              <tr>
                <th>门店</th>
                <th>菜品中文名称</th>
                <th>菜品英文名称</th>
                <th class="right">菜品价格</th>
                <th>菜品制作档案卡</th>
                <th class="right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in rows" :key="row.id">
                <td>
                  <span class="mono">{{ row.storeNo }}</span>
                  <span class="store-name">{{ row.storeName || '-' }}</span>
                </td>
                <td class="strong">{{ row.nameCn }}</td>
                <td>{{ row.nameEn || '-' }}</td>
                <td class="right price">{{ priceText(row) }}</td>
                <td class="muted-cell">{{ row.archiveKey || '-' }}</td>
                <td class="right nowrap">
                  <div class="row-actions">
                    <button
                      v-if="auth.hasPerm('dish:edit')"
                      class="btn btn-sm btn-ghost"
                      type="button"
                      @click="openEdit(row)"
                    >
                      编辑
                    </button>
                    <button
                      v-if="auth.hasPerm('dish:delete')"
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
        <div v-else-if="rows.length === 0" class="empty">暂无符合条件的菜品</div>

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

    <!-- 新增/编辑弹窗 -->
    <div v-if="modalVisible" class="mask" @click.self="modalVisible = false">
      <div class="modal">
        <header class="modal-head">
          <div>
            <h3>{{ modalTitle }}</h3>
            <p>维护门店菜品信息，供定制物料报货时选取</p>
          </div>
          <button class="close" type="button" @click="modalVisible = false">×</button>
        </header>

        <div class="modal-body">
          <div v-if="formLoading" class="empty">加载中...</div>
          <template v-else>
            <div v-if="error" class="form-error">{{ error }}</div>

            <div class="grid">
              <label class="field span-2">
                <span>门店 *</span>
                <select v-model="form.storeNo">
                  <option value="">请选择门店</option>
                  <option v-for="s in storeOptions" :key="s.storeNo" :value="s.storeNo">
                    {{ s.storeNo }} · {{ s.storeName }}
                  </option>
                </select>
              </label>
              <label class="field">
                <span>菜品中文名称 *</span>
                <input v-model="form.nameCn" maxlength="128" placeholder="如：老母鸡汤" />
              </label>
              <label class="field">
                <span>菜品英文名称</span>
                <input v-model="form.nameEn" maxlength="128" placeholder="如：Signature Chicken Soup" />
              </label>
              <label class="field">
                <span>菜品价格 *</span>
                <input v-model="form.price" type="number" min="0" step="0.01" placeholder="单位：元" />
              </label>
              <label class="field">
                <span>菜品制作档案卡</span>
                <input v-model="form.archiveKey" maxlength="255" placeholder="如：老母鸡汤制作档案卡.pdf" />
              </label>
            </div>
            <p class="hint">菜品制作档案卡为文件标识，后续可接入文件上传服务。</p>
          </template>
        </div>

        <footer class="modal-foot">
          <button class="btn btn-ghost" type="button" @click="modalVisible = false">取消</button>
          <button class="btn btn-primary" type="button" :disabled="saving || formLoading" @click="submit">
            {{ saving ? '保存中...' : '保存' }}
          </button>
        </footer>
      </div>
    </div>

    <!-- 删除确认 -->
    <div v-if="deleting" class="mask" @click.self="deleting = null">
      <div class="confirm">
        <h3>删除菜品</h3>
        <p>确认删除菜品「{{ deleting.nameCn }}」（门店：{{ deleting.storeNo }} {{ deleting.storeName }}）？删除后不可恢复。</p>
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

.dish-table {
  min-width: 900px;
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

.store-name {
  display: block;
  color: var(--t2);
  font-size: 12px;
}

.strong {
  font-weight: 600;
  color: var(--t2);
}

.price {
  font-weight: 600;
  color: var(--brand);
}

.muted-cell {
  color: var(--muted);
  font-size: 11px;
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
  width: 640px;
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
  margin: 0 0 3px;
  font-size: 16px;
  font-weight: 700;
  color: var(--t1);
}

.modal-head p {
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
  padding: 18px 22px 22px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px 14px;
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

.field input,
.field select {
  height: 34px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
  font-size: 12.5px;
  transition: 0.15s;
}

.field input:focus,
.field select:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.span-2 {
  grid-column: span 2;
}

.hint {
  margin: 14px 0 0;
  color: var(--muted);
  font-size: 11px;
}

.modal-foot {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  padding: 12px 22px;
  border-top: 1px solid var(--line);
  background: #fcfdfc;
  border-radius: 0 0 var(--r-l) var(--r-l);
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
