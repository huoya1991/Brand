<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createUser,
  deleteUser,
  fetchUserOptions,
  fetchUsers,
  resetUserPassword,
  updateUser,
  updateUserStatus,
  type DeptNode,
  type UserOptions,
  type UserRow,
  type UserSavePayload
} from '@/api/systemAdmin'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()

const rows = ref<UserRow[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const error = ref('')
const options = ref<UserOptions>({ roles: [], depts: [], suppliers: [], stores: [] })

const query = reactive({
  keyword: '',
  status: '',
  roleCode: '',
  deptId: null as number | null
})

const formVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({
  username: '',
  realName: '',
  phone: '',
  password: '',
  roleCode: '',
  deptId: null as number | null,
  supplierId: null as number | null,
  storeNo: '',
  status: 'enabled',
  remark: ''
})
const saving = ref(false)
const formError = ref('')

const passwordVisible = ref(false)
const passwordTarget = ref<UserRow | null>(null)
const newPassword = ref('')
const passwordSaving = ref(false)
const passwordError = ref('')

const statusTarget = ref<UserRow | null>(null)
const statusBusy = ref(false)
const deleteTarget = ref<UserRow | null>(null)
const deleteBusy = ref(false)

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / size.value)))
const flatDepts = computed(() => flattenDepts(options.value.depts))

const requiresSupplier = computed(() => ['supplier', 'factory'].includes(form.roleCode))
const requiresStore = computed(() => form.roleCode === 'store')

function flattenDepts(nodes: DeptNode[], depth = 0): { id: number; label: string }[] {
  return nodes.flatMap(node => [
    { id: node.id, label: `${'　'.repeat(depth)}${node.deptName}` },
    ...flattenDepts(node.children, depth + 1)
  ])
}

async function loadOptions() {
  try {
    options.value = await fetchUserOptions()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载下拉数据失败'
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await fetchUsers({
      page: page.value,
      size: size.value,
      keyword: query.keyword.trim() || undefined,
      status: query.status || undefined,
      roleCode: query.roleCode || undefined,
      deptId: query.deptId
    })
    rows.value = result.list
    total.value = result.total
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载用户失败'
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
  query.status = ''
  query.roleCode = ''
  query.deptId = null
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
  Object.assign(form, {
    username: '',
    realName: '',
    phone: '',
    password: '',
    roleCode: options.value.roles[0]?.roleCode ?? '',
    deptId: null,
    supplierId: null,
    storeNo: '',
    status: 'enabled',
    remark: ''
  })
  formError.value = ''
  formVisible.value = true
}

function openEdit(row: UserRow) {
  editingId.value = row.id
  Object.assign(form, {
    username: row.username,
    realName: row.realName,
    phone: row.phone ?? '',
    password: '',
    roleCode: row.roleCode,
    deptId: row.deptId,
    supplierId: row.supplierId,
    storeNo: row.storeNo ?? '',
    status: row.status,
    remark: ''
  })
  formError.value = ''
  formVisible.value = true
}

function buildPayload(): UserSavePayload {
  return {
    username: form.username.trim(),
    realName: form.realName.trim(),
    phone: nullable(form.phone),
    password: form.password || undefined,
    roleCode: form.roleCode,
    deptId: form.deptId,
    supplierId: requiresSupplier.value ? form.supplierId : null,
    storeNo: requiresStore.value ? nullable(form.storeNo) : null,
    status: form.status,
    remark: nullable(form.remark)
  }
}

function nullable(value: string) {
  const text = value.trim()
  return text === '' ? null : text
}

async function submit() {
  if (!form.username.trim() || !form.realName.trim() || !form.roleCode) {
    formError.value = '请填写登录账号、姓名与角色'
    return
  }
  if (editingId.value === null && form.password.length < 8) {
    formError.value = '初始密码长度需为 8-32 位'
    return
  }
  if (requiresSupplier.value && form.supplierId === null) {
    formError.value = '供应商/工厂账号必须关联供应商'
    return
  }
  if (requiresStore.value && !form.storeNo.trim()) {
    formError.value = '门店账号必须关联门店'
    return
  }
  saving.value = true
  formError.value = ''
  try {
    if (editingId.value === null) {
      await createUser(buildPayload())
    } else {
      await updateUser(editingId.value, buildPayload())
    }
    formVisible.value = false
    await load()
  } catch (e) {
    formError.value = e instanceof Error ? e.message : '保存失败'
  } finally {
    saving.value = false
  }
}

function openPassword(row: UserRow) {
  passwordTarget.value = row
  newPassword.value = ''
  passwordError.value = ''
  passwordVisible.value = true
}

async function submitPassword() {
  if (!passwordTarget.value) {
    return
  }
  if (newPassword.value.length < 8 || newPassword.value.length > 32) {
    passwordError.value = '密码长度需为 8-32 位'
    return
  }
  passwordSaving.value = true
  passwordError.value = ''
  try {
    await resetUserPassword(passwordTarget.value.id, newPassword.value)
    passwordVisible.value = false
  } catch (e) {
    passwordError.value = e instanceof Error ? e.message : '重置密码失败'
  } finally {
    passwordSaving.value = false
  }
}

async function confirmStatus() {
  if (!statusTarget.value) {
    return
  }
  statusBusy.value = true
  error.value = ''
  try {
    await updateUserStatus(
      statusTarget.value.id,
      statusTarget.value.status === 'enabled' ? 'disabled' : 'enabled'
    )
    statusTarget.value = null
    await load()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '操作失败'
  } finally {
    statusBusy.value = false
  }
}

async function confirmDelete() {
  if (!deleteTarget.value) {
    return
  }
  deleteBusy.value = true
  error.value = ''
  try {
    await deleteUser(deleteTarget.value.id)
    deleteTarget.value = null
    if (rows.value.length === 1 && page.value > 1) {
      page.value -= 1
    }
    await load()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '删除失败'
  } finally {
    deleteBusy.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadOptions(), load()])
})
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>用户管理</h1>
          <div class="page-sub">维护系统账号、所属部门与角色，账号权限由角色菜单/按钮授权决定</div>
        </div>
      </div>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <section class="card filter-card">
      <div class="filters">
        <input
          v-model="query.keyword"
          class="filter-input wide"
          placeholder="搜索账号 / 姓名 / 手机号"
          @keyup.enter="search"
        />
        <select v-model="query.status" class="filter-input">
          <option value="">全部状态</option>
          <option value="enabled">启用</option>
          <option value="disabled">停用</option>
        </select>
        <select v-model="query.roleCode" class="filter-input">
          <option value="">全部角色</option>
          <option v-for="role in options.roles" :key="role.roleCode" :value="role.roleCode">
            {{ role.roleName }}
          </option>
        </select>
        <select v-model="query.deptId" class="filter-input">
          <option :value="null">全部部门</option>
          <option v-for="dept in flatDepts" :key="dept.id" :value="dept.id">{{ dept.label }}</option>
        </select>
        <div class="filter-actions">
          <button class="btn btn-ghost" type="button" @click="reset">重置</button>
          <button class="btn btn-primary" type="button" @click="search">查询</button>
          <button v-if="auth.hasPerm('user:create')" class="btn btn-primary" type="button" @click="openCreate">
            + 新增用户
          </button>
        </div>
      </div>
    </section>

    <section class="card">
      <div class="card-head">
        <div>
          <h3>账号列表</h3>
          <div class="desc">共 {{ total }} 个账号</div>
        </div>
      </div>
      <div class="card-body">
        <div class="table-wrap">
          <table class="table">
            <thead>
              <tr>
                <th>账号</th>
                <th>姓名 / 手机号</th>
                <th>所属部门</th>
                <th>角色</th>
                <th>数据关联</th>
                <th>状态</th>
                <th>最后登录</th>
                <th class="right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in rows" :key="row.id">
                <td>
                  <div class="strong mono">{{ row.username }}</div>
                  <div class="sub">创建于 {{ row.createdAt?.slice(0, 10) || '-' }}</div>
                </td>
                <td>
                  <div class="strong">{{ row.realName }}</div>
                  <div class="sub">{{ row.phone || '-' }}</div>
                </td>
                <td>{{ row.deptName || '-' }}</td>
                <td>{{ row.roleName }}</td>
                <td>
                  <span v-if="row.supplierName">{{ row.supplierName }}</span>
                  <span v-else-if="row.storeNo">门店 {{ row.storeNo }}</span>
                  <span v-else class="sub">-</span>
                </td>
                <td>
                  <span :class="row.status === 'enabled' ? 'tag' : 'tag tag-gray'">
                    {{ row.status === 'enabled' ? '启用' : '停用' }}
                  </span>
                </td>
                <td class="sub">{{ row.lastLoginAt || '-' }}</td>
                <td class="right">
                  <div class="row-actions">
                    <button v-if="auth.hasPerm('user:edit')" class="link" type="button" @click="openEdit(row)">
                      编辑
                    </button>
                    <button v-if="auth.hasPerm('user:reset')" class="link" type="button" @click="openPassword(row)">
                      重置密码
                    </button>
                    <button
                      v-if="auth.hasPerm('user:status')"
                      class="link"
                      type="button"
                      @click="statusTarget = row"
                    >
                      {{ row.status === 'enabled' ? '停用' : '启用' }}
                    </button>
                    <button
                      v-if="auth.hasPerm('user:delete')"
                      class="link danger"
                      type="button"
                      @click="deleteTarget = row"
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
        <div v-else-if="rows.length === 0" class="empty">暂无用户数据</div>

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

    <div v-if="formVisible" class="mask" @click.self="formVisible = false">
      <div class="modal">
        <header class="modal-head">
          <div>
            <h3>{{ editingId === null ? '新增用户' : '编辑用户' }}</h3>
            <p>账号所属角色决定其菜单与按钮权限</p>
          </div>
          <button class="close" type="button" @click="formVisible = false">×</button>
        </header>
        <div class="modal-body">
          <div v-if="formError" class="form-error">{{ formError }}</div>
          <div class="grid">
            <label class="field">
              <span>登录账号 *</span>
              <input v-model="form.username" maxlength="64" :disabled="editingId !== null" placeholder="字母/数字" />
            </label>
            <label class="field">
              <span>姓名 *</span>
              <input v-model="form.realName" maxlength="64" placeholder="真实姓名" />
            </label>
            <label class="field">
              <span>手机号</span>
              <input v-model="form.phone" maxlength="20" placeholder="手机号" />
            </label>
            <label class="field">
              <span>{{ editingId === null ? '初始密码 *' : '密码' }}</span>
              <input
                v-model="form.password"
                type="password"
                maxlength="32"
                :placeholder="editingId === null ? '8-32 位' : '编辑时不修改密码'"
                :disabled="editingId !== null"
              />
            </label>
            <label class="field">
              <span>角色 *</span>
              <select v-model="form.roleCode">
                <option v-for="role in options.roles" :key="role.roleCode" :value="role.roleCode">
                  {{ role.roleName }}（{{ role.roleCode }}）
                </option>
              </select>
            </label>
            <label class="field">
              <span>所属部门</span>
              <select v-model="form.deptId">
                <option :value="null">未分配</option>
                <option v-for="dept in flatDepts" :key="dept.id" :value="dept.id">{{ dept.label }}</option>
              </select>
            </label>
            <label v-if="requiresSupplier" class="field">
              <span>关联供应商 *</span>
              <select v-model="form.supplierId">
                <option :value="null">请选择供应商</option>
                <option v-for="item in options.suppliers" :key="item.id" :value="item.id">{{ item.name }}</option>
              </select>
            </label>
            <label v-if="requiresStore" class="field">
              <span>关联门店 *</span>
              <select v-model="form.storeNo">
                <option value="">请选择门店</option>
                <option v-for="item in options.stores" :key="item.id" :value="item.storeNo">
                  {{ item.storeNo }} {{ item.storeName }}
                </option>
              </select>
            </label>
            <label class="field">
              <span>状态</span>
              <select v-model="form.status">
                <option value="enabled">启用</option>
                <option value="disabled">停用</option>
              </select>
            </label>
            <label class="field span-2">
              <span>备注</span>
              <input v-model="form.remark" maxlength="500" placeholder="备注信息" />
            </label>
          </div>
        </div>
        <footer class="modal-foot">
          <button class="btn btn-ghost" type="button" @click="formVisible = false">取消</button>
          <button class="btn btn-primary" type="button" :disabled="saving" @click="submit">
            {{ saving ? '保存中...' : '保存' }}
          </button>
        </footer>
      </div>
    </div>

    <div v-if="passwordVisible" class="mask" @click.self="passwordVisible = false">
      <div class="modal small">
        <header class="modal-head">
          <div>
            <h3>重置密码</h3>
            <p>账号：{{ passwordTarget?.username }}</p>
          </div>
          <button class="close" type="button" @click="passwordVisible = false">×</button>
        </header>
        <div class="modal-body">
          <div v-if="passwordError" class="form-error">{{ passwordError }}</div>
          <label class="field">
            <span>新密码</span>
            <input v-model="newPassword" type="password" maxlength="32" placeholder="8-32 位" />
          </label>
        </div>
        <footer class="modal-foot">
          <button class="btn btn-ghost" type="button" @click="passwordVisible = false">取消</button>
          <button class="btn btn-primary" type="button" :disabled="passwordSaving" @click="submitPassword">
            {{ passwordSaving ? '提交中...' : '确认重置' }}
          </button>
        </footer>
      </div>
    </div>

    <div v-if="statusTarget" class="mask" @click.self="statusTarget = null">
      <div class="confirm">
        <h3>{{ statusTarget.status === 'enabled' ? '停用账号' : '启用账号' }}</h3>
        <p>
          确认{{ statusTarget.status === 'enabled' ? '停用' : '启用' }}账号「{{ statusTarget.username }}」？
          {{ statusTarget.status === 'enabled' ? '停用后该账号将无法登录。' : '' }}
        </p>
        <div class="confirm-actions">
          <button class="btn btn-ghost" type="button" @click="statusTarget = null">取消</button>
          <button class="btn btn-primary" type="button" :disabled="statusBusy" @click="confirmStatus">
            确认
          </button>
        </div>
      </div>
    </div>

    <div v-if="deleteTarget" class="mask" @click.self="deleteTarget = null">
      <div class="confirm">
        <h3>删除用户</h3>
        <p>删除后账号「{{ deleteTarget.username }}」将无法登录，确认删除？</p>
        <div class="confirm-actions">
          <button class="btn btn-ghost" type="button" @click="deleteTarget = null">取消</button>
          <button class="btn btn-danger" type="button" :disabled="deleteBusy" @click="confirmDelete">
            {{ deleteBusy ? '删除中...' : '确认删除' }}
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
  min-width: 130px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
  font-size: 12.5px;
}

.filter-input.wide {
  width: 220px;
}

.filter-actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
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

.mono {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 12px;
}

.right {
  text-align: right;
}

.row-actions {
  display: inline-flex;
  align-items: center;
  gap: 9px;
}

.link {
  color: var(--brand);
  font-size: 12px;
  white-space: nowrap;
}

.link.danger {
  color: var(--danger);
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

.mask {
  position: fixed;
  inset: 0;
  z-index: 220;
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
  max-height: 90vh;
  border-radius: var(--r-l);
  background: #fff;
}

.modal.small {
  width: 420px;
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
  color: var(--muted);
  font-size: 20px;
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
  font-size: 12.5px;
  background: #fff;
}

.field input:disabled,
.field select:disabled {
  background: #f5f8f6;
  color: var(--muted);
}

.span-2 {
  grid-column: span 2;
}

.modal-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 12px 22px;
  border-top: 1px solid var(--line);
  background: #fcfdfc;
}

.confirm {
  width: 420px;
  padding: 22px;
  border-radius: var(--r-l);
  background: #fff;
}

.confirm h3 {
  margin: 0 0 10px;
  font-size: 16px;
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

.btn-danger {
  background: var(--danger);
  color: #fff;
}
</style>
