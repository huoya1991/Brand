<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createTagType,
  createTagValue,
  deleteTagValue,
  fetchTagTypes,
  fetchTagValues,
  updateTagType,
  updateTagTypeStatus,
  updateTagValue,
  updateTagValueStatus,
  type TagTypeView,
  type TagValueView
} from '@/api/tags'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()

const types = ref<TagTypeView[]>([])
const selectedTypeId = ref<number | null>(null)
const tags = ref<TagValueView[]>([])
const keyword = ref('')
const statusFilter = ref('')
const loadingTags = ref(false)
const error = ref('')

const typeModal = reactive({
  visible: false,
  id: null as number | null,
  typeCode: '',
  typeName: '',
  ownerRole: '',
  sort: 0,
  saving: false
})

const tagModal = reactive({
  visible: false,
  id: null as number | null,
  tagName: '',
  saving: false
})

const deletingTag = ref<TagValueView | null>(null)
const deletingBusy = ref(false)

const selectedType = computed(() => types.value.find(item => item.id === selectedTypeId.value) ?? null)
const enabledTypeCount = computed(() => types.value.filter(item => item.status === 'enabled').length)

async function loadTypes(keepSelection = true) {
  try {
    const list = await fetchTagTypes()
    types.value = list
    const stillExists = keepSelection && list.some(item => item.id === selectedTypeId.value)
    if (!stillExists) {
      selectedTypeId.value = list.length > 0 ? list[0].id : null
    }
    if (selectedTypeId.value !== null) {
      await loadTags()
    } else {
      tags.value = []
    }
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载标签类型失败'
  }
}

async function loadTags() {
  if (selectedTypeId.value === null) {
    tags.value = []
    return
  }
  loadingTags.value = true
  error.value = ''
  try {
    tags.value = await fetchTagValues({
      typeId: selectedTypeId.value,
      keyword: keyword.value || undefined,
      status: statusFilter.value || undefined
    })
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载标签失败'
    tags.value = []
  } finally {
    loadingTags.value = false
  }
}

function selectType(id: number) {
  if (selectedTypeId.value === id) {
    return
  }
  selectedTypeId.value = id
  keyword.value = ''
  statusFilter.value = ''
  loadTags()
}

function openCreateType() {
  Object.assign(typeModal, { visible: true, id: null, typeCode: '', typeName: '', ownerRole: '', sort: 0 })
}

function openEditType(type: TagTypeView) {
  Object.assign(typeModal, {
    visible: true,
    id: type.id,
    typeCode: type.typeCode,
    typeName: type.typeName,
    ownerRole: type.ownerRole ?? '',
    sort: type.sort
  })
}

async function saveType() {
  if (!typeModal.typeCode.trim() || !typeModal.typeName.trim()) {
    error.value = '类型编码和类型名称不能为空'
    return
  }
  if (!/^[a-z][a-z0-9_]*$/.test(typeModal.typeCode.trim())) {
    error.value = '类型编码仅支持小写字母、数字和下划线，且以字母开头'
    return
  }
  typeModal.saving = true
  error.value = ''
  try {
    const payload = {
      typeCode: typeModal.typeCode.trim(),
      typeName: typeModal.typeName.trim(),
      ownerRole: typeModal.ownerRole.trim() || null,
      sort: Number(typeModal.sort) || 0
    }
    if (typeModal.id === null) {
      await createTagType(payload)
    } else {
      await updateTagType(typeModal.id, payload)
    }
    typeModal.visible = false
    await loadTypes()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '保存类型失败'
  } finally {
    typeModal.saving = false
  }
}

async function toggleType(type: TagTypeView) {
  try {
    await updateTagTypeStatus(type.id, type.status === 'enabled' ? 'disabled' : 'enabled')
    await loadTypes()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '更新类型状态失败'
  }
}

function openCreateTag() {
  if (selectedTypeId.value === null) {
    error.value = '请先创建标签类型'
    return
  }
  Object.assign(tagModal, { visible: true, id: null, tagName: '' })
}

function openEditTag(tag: TagValueView) {
  Object.assign(tagModal, { visible: true, id: tag.id, tagName: tag.tagName })
}

async function saveTag() {
  if (selectedTypeId.value === null) {
    return
  }
  if (!tagModal.tagName.trim()) {
    error.value = '标签名称不能为空'
    return
  }
  tagModal.saving = true
  error.value = ''
  try {
    const payload = { typeId: selectedTypeId.value, tagName: tagModal.tagName.trim() }
    if (tagModal.id === null) {
      await createTagValue(payload)
    } else {
      await updateTagValue(tagModal.id, payload)
    }
    tagModal.visible = false
    await loadTypes()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '保存标签失败'
  } finally {
    tagModal.saving = false
  }
}

async function toggleTag(tag: TagValueView) {
  try {
    await updateTagValueStatus(tag.id, tag.status === 'enabled' ? 'disabled' : 'enabled')
    await loadTypes()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '更新标签状态失败'
  }
}

async function confirmDeleteTag() {
  if (!deletingTag.value) {
    return
  }
  deletingBusy.value = true
  try {
    await deleteTagValue(deletingTag.value.id)
    deletingTag.value = null
    await loadTypes()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '删除失败'
  } finally {
    deletingBusy.value = false
  }
}

function dateOf(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '-'
}

onMounted(() => loadTypes(false))
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>标签管理</h1>
          <div class="page-sub">物料标签、门店类型、开业阶段、物料偏好</div>
        </div>
      </div>
      <button v-if="auth.hasPerm('tag:create')" class="btn btn-primary" type="button" @click="openCreateType">
        + 新增标签类型
      </button>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <div class="layout">
      <section class="card type-card">
        <div class="card-head">
          <div>
            <h3>标签类型</h3>
            <div class="desc">启用 {{ enabledTypeCount }} / 共 {{ types.length }}</div>
          </div>
        </div>
        <div class="type-list">
          <button
            v-for="type in types"
            :key="type.id"
            class="type-item"
            :class="{ active: type.id === selectedTypeId }"
            type="button"
            @click="selectType(type.id)"
          >
            <div class="type-main">
              <div class="type-name">
                {{ type.typeName }}
                <span v-if="type.status === 'disabled'" class="tag tag-gray">已停用</span>
              </div>
              <div class="type-code">{{ type.typeCode }}</div>
            </div>
            <span class="type-count">{{ type.tagCount }}</span>
            <span class="type-actions" @click.stop>
              <button
                v-if="auth.hasPerm('tag:edit')"
                class="link"
                type="button"
                @click="openEditType(type)"
              >
                编辑
              </button>
              <button
                v-if="auth.hasPerm('tag:edit')"
                class="link"
                :class="{ danger: type.status === 'enabled' }"
                type="button"
                @click="toggleType(type)"
              >
                {{ type.status === 'enabled' ? '停用' : '启用' }}
              </button>
            </span>
          </button>

          <div v-if="types.length === 0" class="empty">暂无标签类型</div>
        </div>
      </section>

      <section class="card">
        <div class="card-head">
          <div>
            <h3>{{ selectedType ? selectedType.typeName : '标签值' }}</h3>
            <div class="desc">
              {{ selectedType ? `类型编码 ${selectedType.typeCode} · 共 ${tags.length} 个标签` : '请选择左侧标签类型' }}
            </div>
          </div>
          <div class="head-actions">
            <input v-model="keyword" class="filter-input" placeholder="搜索标签名称" @keyup.enter="loadTags" />
            <select v-model="statusFilter" class="filter-input" @change="loadTags">
              <option value="">全部状态</option>
              <option value="enabled">启用</option>
              <option value="disabled">停用</option>
            </select>
            <button v-if="auth.hasPerm('tag:create')" class="btn btn-primary btn-sm" type="button" @click="openCreateTag">
              + 新增标签
            </button>
          </div>
        </div>

        <div class="card-body">
          <div class="table-wrap">
            <table class="table">
              <thead>
                <tr>
                  <th>标签名称</th>
                  <th>状态</th>
                  <th>创建时间</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="tag in tags" :key="tag.id">
                  <td>{{ tag.tagName }}</td>
                  <td>
                    <span class="tag" :class="{ 'tag-gray': tag.status !== 'enabled' }">
                      {{ tag.status === 'enabled' ? '启用' : '停用' }}
                    </span>
                  </td>
                  <td>{{ dateOf(tag.createdAt) }}</td>
                  <td>
                    <div class="row-actions">
                      <button v-if="auth.hasPerm('tag:edit')" class="link" type="button" @click="openEditTag(tag)">编辑</button>
                      <button v-if="auth.hasPerm('tag:edit')" class="link" type="button" @click="toggleTag(tag)">
                        {{ tag.status === 'enabled' ? '停用' : '启用' }}
                      </button>
                      <button
                        v-if="auth.hasPerm('tag:delete')"
                        class="link danger"
                        type="button"
                        @click="deletingTag = tag"
                      >
                        删除
                      </button>
                    </div>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <div v-if="loadingTags" class="empty">加载中...</div>
          <div v-else-if="tags.length === 0" class="empty">该类型下暂无标签</div>
        </div>
      </section>
    </div>

    <div v-if="typeModal.visible" class="mask" @click.self="typeModal.visible = false">
      <div class="dialog">
        <h3>{{ typeModal.id === null ? '新增标签类型' : '编辑标签类型' }}</h3>
        <div class="field">
          <span>类型编码 *</span>
          <input v-model="typeModal.typeCode" maxlength="32" placeholder="如 goods_tag" />
        </div>
        <div class="field">
          <span>类型名称 *</span>
          <input v-model="typeModal.typeName" maxlength="64" placeholder="如 物料标签" />
        </div>
        <div class="field">
          <span>维护角色</span>
          <input v-model="typeModal.ownerRole" maxlength="64" placeholder="选填，如 市场部" />
        </div>
        <div class="field">
          <span>排序</span>
          <input v-model.number="typeModal.sort" type="number" min="0" />
        </div>
        <div class="dialog-actions">
          <button class="btn btn-ghost" type="button" @click="typeModal.visible = false">取消</button>
          <button class="btn btn-primary" type="button" :disabled="typeModal.saving" @click="saveType">
            {{ typeModal.saving ? '保存中...' : '保存' }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="tagModal.visible" class="mask" @click.self="tagModal.visible = false">
      <div class="dialog small">
        <h3>{{ tagModal.id === null ? `新增标签 · ${selectedType?.typeName ?? ''}` : '编辑标签' }}</h3>
        <div class="field">
          <span>标签名称 *</span>
          <input v-model="tagModal.tagName" maxlength="64" placeholder="请输入标签名称" @keyup.enter="saveTag" />
        </div>
        <div class="dialog-actions">
          <button class="btn btn-ghost" type="button" @click="tagModal.visible = false">取消</button>
          <button class="btn btn-primary" type="button" :disabled="tagModal.saving" @click="saveTag">
            {{ tagModal.saving ? '保存中...' : '保存' }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="deletingTag" class="mask" @click.self="deletingTag = null">
      <div class="dialog small">
        <h3>删除标签</h3>
        <p class="confirm-text">确认删除标签「{{ deletingTag.tagName }}」？已被门店或商品使用的标签无法删除，请改为停用。</p>
        <div class="dialog-actions">
          <button class="btn btn-ghost" type="button" @click="deletingTag = null">取消</button>
          <button class="btn btn-danger" type="button" :disabled="deletingBusy" @click="confirmDeleteTag">
            {{ deletingBusy ? '删除中...' : '确认删除' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.layout {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 14px;
  align-items: start;
}

.type-card {
  box-shadow: none;
}

.type-list {
  padding: 0 8px 10px;
}

.type-item {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 9px 10px;
  border-radius: 8px;
  text-align: left;
  transition: 0.14s;
}

.type-item:hover {
  background: var(--brand-pale2);
}

.type-item.active {
  background: var(--brand-pale);
}

.type-main {
  flex: 1;
  min-width: 0;
}

.type-name {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--t2);
}

.type-item.active .type-name {
  color: var(--brand);
}

.type-code {
  margin-top: 1px;
  color: var(--muted2);
  font-size: 10px;
}

.type-count {
  min-width: 22px;
  padding: 1px 6px;
  border-radius: 9px;
  background: #f1f5f3;
  color: var(--muted);
  font-size: 10.5px;
  text-align: center;
}

.type-actions {
  display: flex;
  gap: 8px;
  opacity: 0;
  transition: opacity 0.14s;
}

.type-item:hover .type-actions {
  opacity: 1;
}

.head-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.filter-input {
  height: 30px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
  font-size: 12px;
}

.filter-input:focus {
  border-color: var(--brand-mid);
}

.link {
  color: var(--brand);
  font-size: 11.5px;
}

.link:hover {
  text-decoration: underline;
}

.link.danger {
  color: var(--danger);
}

.row-actions {
  display: flex;
  gap: 10px;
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

.dialog {
  width: 440px;
  padding: 22px;
  border-radius: var(--r-l);
  background: #fff;
  box-shadow: 0 24px 64px -20px rgba(20, 84, 58, 0.4);
}

.dialog.small {
  width: 400px;
}

.dialog h3 {
  margin: 0 0 16px;
  font-size: 16px;
  color: var(--t1);
}

.dialog .field {
  display: flex;
  flex-direction: column;
  gap: 5px;
  margin-bottom: 12px;
}

.dialog .field span {
  color: var(--t3);
  font-size: 11.5px;
}

.dialog .field input {
  height: 34px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  font-size: 12.5px;
}

.dialog .field input:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.confirm-text {
  margin: 0 0 18px;
  color: var(--t3);
  font-size: 12.5px;
  line-height: 1.7;
}

.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 8px;
}

.btn-danger {
  background: var(--danger);
  color: #fff;
}

.btn-danger:hover:not(:disabled) {
  background: #9c3a34;
}

@media (max-width: 1100px) {
  .layout {
    grid-template-columns: 1fr;
  }
}
</style>
