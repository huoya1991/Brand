<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createDept,
  deleteDept,
  fetchDepts,
  updateDept,
  type DeptNode,
  type DeptSavePayload
} from '@/api/systemAdmin'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()

const tree = ref<DeptNode[]>([])
const loading = ref(false)
const error = ref('')
const collapsed = ref<Set<number>>(new Set())

const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({
  parentId: 0,
  deptCode: '',
  deptName: '',
  leader: '',
  phone: '',
  sort: 0,
  status: 'enabled',
  remark: ''
})
const saving = ref(false)
const formError = ref('')

const deleteTarget = ref<DeptNode | null>(null)
const deleteBusy = ref(false)

const flatRows = computed(() => flatten(tree.value))

const parentOptions = computed(() =>
  flatten(tree.value)
    .filter(item => item.node.id !== editingId.value)
    .map(item => ({ id: item.node.id, label: `${'　'.repeat(item.depth)}${item.node.deptName}` }))
)

function flatten(nodes: DeptNode[], depth = 0): { node: DeptNode; depth: number }[] {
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
    tree.value = await fetchDepts()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载组织架构失败'
  } finally {
    loading.value = false
  }
}

function toggle(node: DeptNode) {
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

function openCreate(parent?: DeptNode) {
  editingId.value = null
  Object.assign(form, {
    parentId: parent?.id ?? 0,
    deptCode: '',
    deptName: '',
    leader: '',
    phone: '',
    sort: 0,
    status: 'enabled',
    remark: ''
  })
  formError.value = ''
  modalVisible.value = true
}

function openEdit(node: DeptNode) {
  editingId.value = node.id
  Object.assign(form, {
    parentId: node.parentId,
    deptCode: node.deptCode ?? '',
    deptName: node.deptName,
    leader: node.leader ?? '',
    phone: node.phone ?? '',
    sort: node.sort,
    status: node.status,
    remark: node.remark ?? ''
  })
  formError.value = ''
  modalVisible.value = true
}

function nullable(value: string) {
  const text = value.trim()
  return text === '' ? null : text
}

function buildPayload(): DeptSavePayload {
  return {
    parentId: form.parentId,
    deptCode: nullable(form.deptCode),
    deptName: form.deptName.trim(),
    leader: nullable(form.leader),
    phone: nullable(form.phone),
    sort: Number(form.sort) || 0,
    status: form.status,
    remark: nullable(form.remark)
  }
}

async function submit() {
  if (!form.deptName.trim()) {
    formError.value = '部门名称不能为空'
    return
  }
  saving.value = true
  formError.value = ''
  try {
    if (editingId.value === null) {
      await createDept(buildPayload())
    } else {
      await updateDept(editingId.value, buildPayload())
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
    await deleteDept(deleteTarget.value.id)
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
          <h1>组织管理</h1>
          <div class="page-sub">维护部门层级与负责人，用户归属部门后可按组织查看数据</div>
        </div>
      </div>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <section class="card">
      <div class="card-head">
        <div>
          <h3>组织架构</h3>
          <div class="desc">共 {{ flatRows.length }} 个部门节点</div>
        </div>
        <button
          v-if="auth.hasPerm('dept:create')"
          class="btn btn-primary"
          type="button"
          @click="openCreate()"
        >
          + 新增部门
        </button>
      </div>
      <div class="card-body">
        <div class="table-wrap">
          <table class="table">
            <thead>
              <tr>
                <th>部门名称</th>
                <th>部门编码</th>
                <th>负责人</th>
                <th>联系电话</th>
                <th>用户数</th>
                <th>排序</th>
                <th>状态</th>
                <th>备注</th>
                <th class="right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in flatRows" :key="item.node.id">
                <td>
                  <div class="dept-name" :style="{ paddingLeft: `${item.depth * 18}px` }">
                    <button
                      class="caret"
                      type="button"
                      :class="{ invisible: item.node.children.length === 0 }"
                      @click="toggle(item.node)"
                    >
                      {{ collapsed.has(item.node.id) ? '▸' : '▾' }}
                    </button>
                    <span class="strong">{{ item.node.deptName }}</span>
                  </div>
                </td>
                <td class="mono">{{ item.node.deptCode || '-' }}</td>
                <td>{{ item.node.leader || '-' }}</td>
                <td>{{ item.node.phone || '-' }}</td>
                <td>{{ item.node.userCount }}</td>
                <td>{{ item.node.sort }}</td>
                <td>
                  <span :class="item.node.status === 'enabled' ? 'tag' : 'tag tag-gray'">
                    {{ item.node.status === 'enabled' ? '启用' : '停用' }}
                  </span>
                </td>
                <td class="sub">{{ item.node.remark || '-' }}</td>
                <td class="right">
                  <div class="row-actions">
                    <button
                      v-if="auth.hasPerm('dept:create')"
                      class="link"
                      type="button"
                      @click="openCreate(item.node)"
                    >
                      新增下级
                    </button>
                    <button v-if="auth.hasPerm('dept:edit')" class="link" type="button" @click="openEdit(item.node)">
                      编辑
                    </button>
                    <button
                      v-if="auth.hasPerm('dept:delete')"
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
        <div v-else-if="flatRows.length === 0" class="empty">暂无部门，请先新增部门</div>
      </div>
    </section>

    <div v-if="modalVisible" class="mask" @click.self="modalVisible = false">
      <div class="modal">
        <header class="modal-head">
          <div>
            <h3>{{ editingId === null ? '新增部门' : '编辑部门' }}</h3>
            <p>支持多级组织，删除前需先清空下级与用户</p>
          </div>
          <button class="close" type="button" @click="modalVisible = false">×</button>
        </header>
        <div class="modal-body">
          <div v-if="formError" class="form-error">{{ formError }}</div>
          <div class="grid">
            <label class="field">
              <span>上级部门</span>
              <select v-model="form.parentId">
                <option :value="0">无（根部门）</option>
                <option v-for="item in parentOptions" :key="item.id" :value="item.id">{{ item.label }}</option>
              </select>
            </label>
            <label class="field">
              <span>部门名称 *</span>
              <input v-model="form.deptName" maxlength="64" placeholder="如：设计部" />
            </label>
            <label class="field">
              <span>部门编码</span>
              <input v-model="form.deptCode" maxlength="64" placeholder="可选，唯一" />
            </label>
            <label class="field">
              <span>负责人</span>
              <input v-model="form.leader" maxlength="64" placeholder="负责人姓名" />
            </label>
            <label class="field">
              <span>联系电话</span>
              <input v-model="form.phone" maxlength="20" placeholder="联系电话" />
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
              <input v-model="form.remark" maxlength="255" placeholder="备注信息" />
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
        <h3>删除部门</h3>
        <p>确认删除部门「{{ deleteTarget.deptName }}」？存在下级部门或用户时无法删除。</p>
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

.dept-name {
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
