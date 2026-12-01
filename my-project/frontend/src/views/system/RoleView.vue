<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createRole,
  deleteRole,
  fetchMenuTree,
  fetchRoleMenus,
  fetchRoles,
  saveRoleMenus,
  updateRole,
  type MenuRow,
  type RoleRow,
  type RoleSavePayload
} from '@/api/systemAdmin'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()

const rows = ref<RoleRow[]>([])
const loading = ref(false)
const error = ref('')

const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({
  roleCode: '',
  roleName: '',
  dataScope: 'all',
  sort: 0,
  status: 'enabled',
  remark: ''
})
const saving = ref(false)
const formError = ref('')

const menuTree = ref<MenuRow[]>([])
const permissionVisible = ref(false)
const permissionRole = ref<RoleRow | null>(null)
const checked = ref<Set<number>>(new Set())
const permissionLoading = ref(false)
const permissionSaving = ref(false)
const permissionError = ref('')

const deleteTarget = ref<RoleRow | null>(null)
const deleteBusy = ref(false)

const SCOPE_LABELS: Record<string, string> = {
  all: '全部数据',
  region: '区域数据',
  team: '战队数据',
  store: '本门店',
  supplier: '本供应商'
}

const menuRows = computed(() => flattenMenus(menuTree.value))
const parentMap = computed(() => {
  const map = new Map<number, number>()
  const walk = (nodes: MenuRow[]) => {
    nodes.forEach(node => {
      map.set(node.id, node.parentId)
      walk(node.children)
    })
  }
  walk(menuTree.value)
  return map
})

function flattenMenus(nodes: MenuRow[], depth = 0): { node: MenuRow; depth: number }[] {
  return nodes.flatMap(node => [
    { node, depth },
    ...flattenMenus(node.children, depth + 1)
  ])
}

function descendantIds(node: MenuRow): number[] {
  return [node.id, ...node.children.flatMap(descendantIds)]
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    rows.value = await fetchRoles()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载角色失败'
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, {
    roleCode: '',
    roleName: '',
    dataScope: 'all',
    sort: rows.value.length + 1,
    status: 'enabled',
    remark: ''
  })
  formError.value = ''
  modalVisible.value = true
}

function openEdit(row: RoleRow) {
  editingId.value = row.id
  Object.assign(form, {
    roleCode: row.roleCode,
    roleName: row.roleName,
    dataScope: row.dataScope,
    sort: row.sort,
    status: row.status,
    remark: row.remark ?? ''
  })
  formError.value = ''
  modalVisible.value = true
}

function buildPayload(): RoleSavePayload {
  return {
    roleCode: form.roleCode.trim(),
    roleName: form.roleName.trim(),
    dataScope: form.dataScope,
    sort: Number(form.sort) || 0,
    status: form.status,
    remark: form.remark.trim() || null
  }
}

async function submit() {
  if (!form.roleCode.trim() || !form.roleName.trim()) {
    formError.value = '角色编码与名称不能为空'
    return
  }
  saving.value = true
  formError.value = ''
  try {
    if (editingId.value === null) {
      await createRole(buildPayload())
    } else {
      await updateRole(editingId.value, buildPayload())
    }
    modalVisible.value = false
    await load()
  } catch (e) {
    formError.value = e instanceof Error ? e.message : '保存失败'
  } finally {
    saving.value = false
  }
}

async function openPermission(row: RoleRow) {
  permissionRole.value = row
  permissionError.value = ''
  permissionVisible.value = true
  permissionLoading.value = true
  try {
    if (menuTree.value.length === 0) {
      menuTree.value = await fetchMenuTree()
    }
    const ids = await fetchRoleMenus(row.id)
    checked.value = new Set(ids)
  } catch (e) {
    permissionError.value = e instanceof Error ? e.message : '加载权限失败'
  } finally {
    permissionLoading.value = false
  }
}

function isChecked(id: number) {
  return checked.value.has(id)
}

function toggle(node: MenuRow) {
  const next = new Set(checked.value)
  const ids = descendantIds(node)
  if (next.has(node.id)) {
    ids.forEach(id => next.delete(id))
  } else {
    ids.forEach(id => next.add(id))
    let parentId = parentMap.value.get(node.id) ?? 0
    while (parentId) {
      next.add(parentId)
      parentId = parentMap.value.get(parentId) ?? 0
    }
  }
  checked.value = next
}

async function savePermission() {
  if (!permissionRole.value) {
    return
  }
  permissionSaving.value = true
  permissionError.value = ''
  try {
    await saveRoleMenus(permissionRole.value.id, [...checked.value])
    permissionVisible.value = false
    await load()
  } catch (e) {
    permissionError.value = e instanceof Error ? e.message : '保存权限失败'
  } finally {
    permissionSaving.value = false
  }
}

async function confirmDelete() {
  if (!deleteTarget.value) {
    return
  }
  deleteBusy.value = true
  error.value = ''
  try {
    await deleteRole(deleteTarget.value.id)
    deleteTarget.value = null
    await load()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '删除失败'
  } finally {
    deleteBusy.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>角色管理</h1>
          <div class="page-sub">角色决定数据范围与菜单/按钮权限，权限保存后即时生效</div>
        </div>
      </div>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <section class="card">
      <div class="card-head">
        <div>
          <h3>角色列表</h3>
          <div class="desc">共 {{ rows.length }} 个角色 · 系统管理员角色权限已锁定</div>
        </div>
        <button v-if="auth.hasPerm('role:create')" class="btn btn-primary" type="button" @click="openCreate">
          + 新增角色
        </button>
      </div>
      <div class="card-body">
        <div class="table-wrap">
          <table class="table">
            <thead>
              <tr>
                <th>角色编码</th>
                <th>角色名称</th>
                <th>数据范围</th>
                <th>用户数</th>
                <th>已授权菜单/按钮</th>
                <th>状态</th>
                <th>备注</th>
                <th class="right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in rows" :key="row.id">
                <td class="mono">{{ row.roleCode }}</td>
                <td class="strong">{{ row.roleName }}</td>
                <td><span class="tag tag-gray">{{ SCOPE_LABELS[row.dataScope] || row.dataScope }}</span></td>
                <td>{{ row.userCount }}</td>
                <td>{{ row.menuCount }}</td>
                <td>
                  <span :class="row.status === 'enabled' ? 'tag' : 'tag tag-gray'">
                    {{ row.status === 'enabled' ? '启用' : '停用' }}
                  </span>
                </td>
                <td class="sub">{{ row.remark || '-' }}</td>
                <td class="right">
                  <div class="row-actions">
                    <button
                      v-if="auth.hasPerm('role:assign')"
                      class="link"
                      type="button"
                      :disabled="row.roleCode === 'admin'"
                      :title="row.roleCode === 'admin' ? '系统管理员权限已锁定' : '配置菜单与按钮权限'"
                      @click="openPermission(row)"
                    >
                      权限配置
                    </button>
                    <button v-if="auth.hasPerm('role:edit')" class="link" type="button" @click="openEdit(row)">
                      编辑
                    </button>
                    <button
                      v-if="auth.hasPerm('role:delete')"
                      class="link danger"
                      type="button"
                      :disabled="row.roleCode === 'admin'"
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
        <div v-else-if="rows.length === 0" class="empty">暂无角色</div>
      </div>
    </section>

    <div v-if="modalVisible" class="mask" @click.self="modalVisible = false">
      <div class="modal">
        <header class="modal-head">
          <div>
            <h3>{{ editingId === null ? '新增角色' : '编辑角色' }}</h3>
            <p>数据范围控制用户可见的数据边界</p>
          </div>
          <button class="close" type="button" @click="modalVisible = false">×</button>
        </header>
        <div class="modal-body">
          <div v-if="formError" class="form-error">{{ formError }}</div>
          <div class="grid">
            <label class="field">
              <span>角色编码 *</span>
              <input v-model="form.roleCode" maxlength="32" :disabled="editingId !== null" placeholder="小写字母/数字" />
            </label>
            <label class="field">
              <span>角色名称 *</span>
              <input v-model="form.roleName" maxlength="64" placeholder="如：区域市场部" />
            </label>
            <label class="field">
              <span>数据范围 *</span>
              <select v-model="form.dataScope">
                <option v-for="(label, value) in SCOPE_LABELS" :key="value" :value="value">{{ label }}</option>
              </select>
            </label>
            <label class="field">
              <span>排序</span>
              <input v-model.number="form.sort" type="number" min="0" />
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
              <input v-model="form.remark" maxlength="255" placeholder="角色职责说明" />
            </label>
          </div>
        </div>
        <footer class="modal-foot">
          <button class="btn btn-ghost" type="button" @click="modalVisible = false">取消</button>
          <button class="btn btn-primary" type="button" :disabled="saving" @click="submit">
            {{ saving ? '保存中...' : '保存' }}
          </button>
        </footer>
      </div>
    </div>

    <div v-if="permissionVisible" class="mask" @click.self="permissionVisible = false">
      <div class="modal wide">
        <header class="modal-head">
          <div>
            <h3>配置权限 · {{ permissionRole?.roleName }}</h3>
            <p>勾选菜单与按钮，按钮权限用于控制页面内新增/编辑/删除等操作；保存后即时生效</p>
          </div>
          <button class="close" type="button" @click="permissionVisible = false">×</button>
        </header>
        <div class="modal-body">
          <div v-if="permissionError" class="form-error">{{ permissionError }}</div>
          <div v-if="permissionLoading" class="empty">加载中...</div>
          <div v-else class="perm-list">
            <div
              v-for="item in menuRows"
              :key="item.node.id"
              class="perm-row"
              :style="{ paddingLeft: `${item.depth * 20}px` }"
            >
              <label class="perm-check">
                <input type="checkbox" :checked="isChecked(item.node.id)" @change="toggle(item.node)" />
                <span class="perm-name">{{ item.node.menuName }}</span>
                <span class="perm-type" :class="{ button: item.node.menuType === 'button' }">
                  {{ item.node.menuType === 'button' ? '按钮' : '菜单' }}
                </span>
                <span v-if="item.node.permCode" class="perm-code">{{ item.node.permCode }}</span>
              </label>
            </div>
            <div v-if="menuRows.length === 0" class="empty">暂无菜单数据</div>
          </div>
        </div>
        <footer class="modal-foot">
          <span class="perm-hint">已选 {{ checked.size }} 项</span>
          <button class="btn btn-ghost" type="button" @click="permissionVisible = false">取消</button>
          <button class="btn btn-primary" type="button" :disabled="permissionSaving" @click="savePermission">
            {{ permissionSaving ? '保存中...' : '保存权限' }}
          </button>
        </footer>
      </div>
    </div>

    <div v-if="deleteTarget" class="mask" @click.self="deleteTarget = null">
      <div class="confirm">
        <h3>删除角色</h3>
        <p>确认删除角色「{{ deleteTarget.roleName }}」？角色下存在用户时无法删除。</p>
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
.strong {
  font-weight: 600;
  color: var(--t2);
}

.mono {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 11.5px;
}

.sub {
  color: var(--muted);
  font-size: 11.5px;
}

.right {
  text-align: right;
}

.row-actions {
  display: inline-flex;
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

.link:disabled {
  color: var(--muted2);
  cursor: not-allowed;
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
  width: 620px;
  max-width: 100%;
  max-height: 90vh;
  border-radius: var(--r-l);
  background: #fff;
}

.modal.wide {
  width: 720px;
}

.modal-head {
  display: flex;
  justify-content: space-between;
  padding: 18px 22px 14px;
  border-bottom: 1px solid var(--line);
}

.modal-head h3 {
  margin: 0 0 3px;
  font-size: 16px;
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
  padding: 16px 22px;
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

.field input:disabled {
  background: #f5f8f6;
  color: var(--muted);
}

.span-2 {
  grid-column: span 2;
}

.perm-list {
  border: 1px solid var(--line);
  border-radius: 8px;
  max-height: 480px;
  overflow-y: auto;
  padding: 6px;
}

.perm-row {
  border-radius: 6px;
}

.perm-row:hover {
  background: #f7faf8;
}

.perm-check {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  cursor: pointer;
}

.perm-name {
  color: var(--t2);
  font-size: 12.5px;
}

.perm-type {
  padding: 0 5px;
  border-radius: 4px;
  background: var(--brand-pale2);
  color: var(--brand);
  font-size: 9.5px;
  line-height: 15px;
}

.perm-type.button {
  background: #f3f4f6;
  color: var(--muted);
}

.perm-code {
  color: var(--muted2);
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10.5px;
}

.perm-hint {
  margin-right: auto;
  color: var(--muted);
  font-size: 11.5px;
}

.modal-foot {
  display: flex;
  align-items: center;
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
