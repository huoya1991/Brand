<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createMenu,
  deleteMenu,
  fetchMenuTree,
  updateMenu,
  type MenuRow,
  type MenuSavePayload
} from '@/api/systemAdmin'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()

const tree = ref<MenuRow[]>([])
const loading = ref(false)
const error = ref('')
const collapsed = ref<Set<number>>(new Set())

const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({
  parentId: 0,
  menuCode: '',
  menuName: '',
  menuType: 'menu' as 'menu' | 'button',
  path: '',
  permCode: '',
  sort: 0,
  visible: 1
})
const saving = ref(false)
const formError = ref('')

const deleteTarget = ref<MenuRow | null>(null)
const deleteBusy = ref(false)

const flatRows = computed(() => flatten(tree.value))
const parentOptions = computed(() =>
  flatten(tree.value)
    .filter(item => item.node.menuType === 'menu' && item.node.id !== editingId.value)
    .map(item => ({ id: item.node.id, label: `${'　'.repeat(item.depth)}${item.node.menuName}` }))
)

function flatten(nodes: MenuRow[], depth = 0): { node: MenuRow; depth: number }[] {
  return nodes.flatMap(node => {
    const current = { node, depth }
    if (collapsed.value.has(node.id)) {
      return [current]
    }
    return [current, ...flatten(node.children, depth + 1)]
  })
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    tree.value = await fetchMenuTree()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载菜单失败'
  } finally {
    loading.value = false
  }
}

function toggle(node: MenuRow) {
  if (node.children.length === 0) {
    return
  }
  const next = new Set(collapsed.value)
  if (next.has(node.id)) {
    next.delete(node.id)
  } else {
    next.add(node.id)
  }
  collapsed.value = next
}

function openCreate(parent?: MenuRow) {
  editingId.value = null
  Object.assign(form, {
    parentId: parent?.id ?? 0,
    menuCode: '',
    menuName: '',
    menuType: parent ? 'button' : 'menu',
    path: '',
    permCode: '',
    sort: 0,
    visible: 1
  })
  formError.value = ''
  modalVisible.value = true
}

function openEdit(node: MenuRow) {
  editingId.value = node.id
  Object.assign(form, {
    parentId: node.parentId,
    menuCode: node.menuCode,
    menuName: node.menuName,
    menuType: node.menuType,
    path: node.path ?? '',
    permCode: node.permCode ?? '',
    sort: node.sort,
    visible: node.visible
  })
  formError.value = ''
  modalVisible.value = true
}

function nullable(value: string) {
  const text = value.trim()
  return text === '' ? null : text
}

function buildPayload(): MenuSavePayload {
  return {
    parentId: form.parentId,
    menuCode: form.menuCode.trim(),
    menuName: form.menuName.trim(),
    menuType: form.menuType,
    path: form.menuType === 'menu' ? nullable(form.path) : null,
    permCode: nullable(form.permCode),
    sort: Number(form.sort) || 0,
    visible: form.menuType === 'menu' ? form.visible : 1
  }
}

async function submit() {
  if (!form.menuCode.trim() || !form.menuName.trim()) {
    formError.value = '菜单编码与名称不能为空'
    return
  }
  if (form.menuType === 'button' && !form.parentId) {
    formError.value = '按钮必须挂在菜单下'
    return
  }
  saving.value = true
  formError.value = ''
  try {
    if (editingId.value === null) {
      await createMenu(buildPayload())
    } else {
      await updateMenu(editingId.value, buildPayload())
    }
    modalVisible.value = false
    await load()
  } catch (e) {
    formError.value = e instanceof Error ? e.message : '保存失败'
  } finally {
    saving.value = false
  }
}

async function confirmDelete() {
  if (!deleteTarget.value) {
    return
  }
  deleteBusy.value = true
  error.value = ''
  try {
    await deleteMenu(deleteTarget.value.id)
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
          <h1>菜单管理</h1>
          <div class="page-sub">维护菜单目录、页面路由与按钮权限标识，按钮级权限在角色管理中授权</div>
        </div>
      </div>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <section class="card">
      <div class="card-head">
        <div>
          <h3>菜单与按钮</h3>
          <div class="desc">共 {{ flatRows.length }} 个节点 · 权限标识用于后端接口与前端按钮控制</div>
        </div>
        <button v-if="auth.hasPerm('menu:create')" class="btn btn-primary" type="button" @click="openCreate()">
          + 新增菜单
        </button>
      </div>
      <div class="card-body">
        <div class="table-wrap">
          <table class="table">
            <thead>
              <tr>
                <th>菜单名称</th>
                <th>类型</th>
                <th>权限标识</th>
                <th>路由地址</th>
                <th>排序</th>
                <th>显示</th>
                <th class="right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in flatRows" :key="item.node.id">
                <td>
                  <div class="menu-name" :style="{ paddingLeft: `${item.depth * 18}px` }">
                    <button
                      class="caret"
                      type="button"
                      :class="{ invisible: item.node.children.length === 0 }"
                      @click="toggle(item.node)"
                    >
                      {{ collapsed.has(item.node.id) ? '▸' : '▾' }}
                    </button>
                    <span :class="item.node.menuType === 'button' ? 'sub' : 'strong'">
                      {{ item.node.menuName }}
                    </span>
                    <span class="code">{{ item.node.menuCode }}</span>
                  </div>
                </td>
                <td>
                  <span :class="item.node.menuType === 'button' ? 'tag tag-gray' : 'tag'">
                    {{ item.node.menuType === 'button' ? '按钮' : '菜单' }}
                  </span>
                </td>
                <td class="mono">{{ item.node.permCode || '-' }}</td>
                <td class="mono">{{ item.node.path || '-' }}</td>
                <td>{{ item.node.sort }}</td>
                <td>
                  <span v-if="item.node.menuType === 'button'" class="sub">-</span>
                  <span v-else :class="item.node.visible === 1 ? 'tag' : 'tag tag-gray'">
                    {{ item.node.visible === 1 ? '显示' : '隐藏' }}
                  </span>
                </td>
                <td class="right">
                  <div class="row-actions">
                    <button
                      v-if="auth.hasPerm('menu:create') && item.node.menuType === 'menu'"
                      class="link"
                      type="button"
                      @click="openCreate(item.node)"
                    >
                      新增按钮
                    </button>
                    <button v-if="auth.hasPerm('menu:edit')" class="link" type="button" @click="openEdit(item.node)">
                      编辑
                    </button>
                    <button
                      v-if="auth.hasPerm('menu:delete')"
                      class="link danger"
                      type="button"
                      @click="deleteTarget = item.node"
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
        <div v-else-if="flatRows.length === 0" class="empty">暂无菜单</div>
      </div>
    </section>

    <div v-if="modalVisible" class="mask" @click.self="modalVisible = false">
      <div class="modal">
        <header class="modal-head">
          <div>
            <h3>{{ editingId === null ? '新增菜单/按钮' : '编辑菜单/按钮' }}</h3>
            <p>按钮权限标识示例：user:create、supplier:edit</p>
          </div>
          <button class="close" type="button" @click="modalVisible = false">×</button>
        </header>
        <div class="modal-body">
          <div v-if="formError" class="form-error">{{ formError }}</div>
          <div class="grid">
            <label class="field">
              <span>类型 *</span>
              <select v-model="form.menuType">
                <option value="menu">菜单</option>
                <option value="button">按钮</option>
              </select>
            </label>
            <label class="field">
              <span>上级菜单</span>
              <select v-model="form.parentId" :disabled="form.menuType === 'button' && editingId === null">
                <option :value="0">无（根菜单）</option>
                <option v-for="item in parentOptions" :key="item.id" :value="item.id">{{ item.label }}</option>
              </select>
            </label>
            <label class="field">
              <span>菜单名称 *</span>
              <input v-model="form.menuName" maxlength="64" placeholder="展示名称" />
            </label>
            <label class="field">
              <span>菜单编码 *</span>
              <input v-model="form.menuCode" maxlength="64" placeholder="唯一编码，如 user:create" />
            </label>
            <label v-if="form.menuType === 'menu'" class="field">
              <span>路由地址</span>
              <input v-model="form.path" maxlength="128" placeholder="/system/users" />
            </label>
            <label class="field">
              <span>权限标识</span>
              <input v-model="form.permCode" maxlength="64" placeholder="user:view / user:create" />
            </label>
            <label class="field">
              <span>排序</span>
              <input v-model.number="form.sort" type="number" min="0" />
            </label>
            <label v-if="form.menuType === 'menu'" class="field">
              <span>是否显示</span>
              <select v-model.number="form.visible">
                <option :value="1">显示</option>
                <option :value="0">隐藏</option>
              </select>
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

    <div v-if="deleteTarget" class="mask" @click.self="deleteTarget = null">
      <div class="confirm">
        <h3>删除菜单/按钮</h3>
        <p>确认删除「{{ deleteTarget.menuName }}」？存在下级节点或已授权给角色时无法删除。</p>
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

.sub {
  color: var(--muted);
  font-size: 12px;
}

.mono {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 11.5px;
}

.code {
  color: var(--muted2);
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 10px;
}

.right {
  text-align: right;
}

.menu-name {
  display: flex;
  align-items: center;
  gap: 6px;
}

.caret {
  width: 16px;
  color: var(--muted);
  font-size: 10px;
}

.caret.invisible {
  visibility: hidden;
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
  width: 640px;
  max-width: 100%;
  max-height: 90vh;
  border-radius: var(--r-l);
  background: #fff;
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
  padding: 18px 22px;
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

.field select:disabled {
  background: #f5f8f6;
  color: var(--muted);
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
