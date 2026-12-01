<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import {
  deleteStorePointImage,
  fetchStoreDetail,
  saveStoreDimension,
  saveStoreGoods,
  saveStoreInfo,
  saveStoreTags,
  uploadStorePointImage,
  type PointImage,
  type StoreDetail,
  type StoreOptions
} from '@/api/stores'

type ConfigMode = 'tags' | 'dims' | 'info' | 'points' | 'goods'

const props = defineProps<{
  visible: boolean
  mode: string
  storeId: number | null
  options: StoreOptions
}>()

const emit = defineEmits<{ close: []; saved: [] }>()

const detail = ref<StoreDetail | null>(null)
const loading = ref(false)
const saving = ref(false)
const uploading = ref(false)
const error = ref('')

const tagIds = ref<number[]>([])
const dims = reactive({ price: '', door: '', poster: '', note: '' })
const info = reactive({
  supplierId: null as number | null,
  renovationDays: '' as string,
  enterAt: '',
  handoverAt: '',
  openAt: '',
  infoMsg: ''
})
const selectedGoods = ref<number[]>([])
const goodsKeyword = ref('')

const currentMode = computed(() => props.mode as ConfigMode)
const storeLabel = computed(() => (detail.value ? `【${detail.value.storeNo}】${detail.value.storeName}` : ''))

const titles: Record<ConfigMode, string> = {
  tags: '门店标签',
  dims: '特殊尺寸',
  info: '店铺其他信息',
  points: '店铺点位',
  goods: '关联商品'
}

const subtitles: Record<ConfigMode, string> = {
  tags: '从标签管理选取标签 · 决定门店可见物料范围与推荐包命中',
  dims: '价格牌、门贴、海报等特殊尺寸，报货与制作时按此校验',
  info: '负责供应商与装修工期节点 · 保存后同步到门店档案',
  points: '上传门店点位图 · 供设计部与供应商制作排版参考，支持多张',
  goods: '门店仅能看到已关联商品 · 与商品中心关联门店互为补充'
}

const goodsPool = computed(() => {
  const keyword = goodsKeyword.value.trim()
  if (!keyword) {
    return props.options.goods
  }
  return props.options.goods.filter(item => item.goodsName.includes(keyword) || item.goodsNo.includes(keyword))
})

const selectedGoodsRows = computed(() => {
  const map = new Map<number, { id: number; goodsNo: string; goodsName: string }>()
  for (const item of props.options.goods) {
    map.set(item.id, { id: item.id, goodsNo: item.goodsNo, goodsName: item.goodsName })
  }
  for (const item of detail.value?.goods ?? []) {
    map.set(item.id, { id: item.id, goodsNo: item.goodsNo, goodsName: item.goodsName })
  }
  return selectedGoods.value.map(id => map.get(id)).filter(Boolean) as { id: number; goodsNo: string; goodsName: string }[]
})

async function loadDetail(id: number) {
  loading.value = true
  error.value = ''
  try {
    const data = await fetchStoreDetail(id)
    detail.value = data
    tagIds.value = [...data.tagIds]
    dims.price = data.dimension.price ?? ''
    dims.door = data.dimension.door ?? ''
    dims.poster = data.dimension.poster ?? ''
    dims.note = data.dimension.note ?? ''
    info.supplierId = data.supplierId
    info.renovationDays = data.renovationDays === null ? '' : String(data.renovationDays)
    info.enterAt = data.enterAt ?? ''
    info.handoverAt = data.handoverAt ?? ''
    info.openAt = data.openAt ?? ''
    info.infoMsg = data.infoMsg ?? ''
    selectedGoods.value = data.goods.map(item => item.id)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载配置失败'
  } finally {
    loading.value = false
  }
}

watch(
  () => props.visible,
  async visible => {
    if (!visible) {
      return
    }
    detail.value = null
    error.value = ''
    goodsKeyword.value = ''
    if (props.storeId !== null) {
      await loadDetail(props.storeId)
    }
  }
)

function toggleTag(id: number) {
  if (tagIds.value.includes(id)) {
    tagIds.value = tagIds.value.filter(item => item !== id)
  } else {
    tagIds.value = [...tagIds.value, id]
  }
}

function addGoods(id: number) {
  if (!selectedGoods.value.includes(id)) {
    selectedGoods.value = [...selectedGoods.value, id]
  }
}

function removeGoods(id: number) {
  selectedGoods.value = selectedGoods.value.filter(item => item !== id)
}

function nullable(value: string) {
  const text = value.trim()
  return text === '' ? null : text
}

async function save() {
  if (props.storeId === null) {
    return
  }
  if (currentMode.value === 'info' && info.supplierId === null) {
    error.value = '请选择负责供应商'
    return
  }
  saving.value = true
  error.value = ''
  try {
    if (currentMode.value === 'tags') {
      await saveStoreTags(props.storeId, tagIds.value)
    } else if (currentMode.value === 'dims') {
      await saveStoreDimension(props.storeId, {
        price: nullable(dims.price),
        door: nullable(dims.door),
        poster: nullable(dims.poster),
        note: nullable(dims.note)
      })
    } else if (currentMode.value === 'info') {
      await saveStoreInfo(props.storeId, {
        supplierId: info.supplierId,
        renovationDays: info.renovationDays === '' ? null : Number(info.renovationDays),
        enterAt: nullable(info.enterAt),
        handoverAt: nullable(info.handoverAt),
        openAt: nullable(info.openAt),
        infoMsg: nullable(info.infoMsg)
      })
    } else if (currentMode.value === 'goods') {
      await saveStoreGoods(props.storeId, selectedGoods.value)
    }
    emit('saved')
  } catch (e) {
    error.value = e instanceof Error ? e.message : '保存失败'
  } finally {
    saving.value = false
  }
}

async function onFiles(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  input.value = ''
  if (files.length === 0 || props.storeId === null) {
    return
  }
  uploading.value = true
  error.value = ''
  try {
    for (const file of files) {
      const image = await uploadStorePointImage(props.storeId, file)
      if (detail.value) {
        detail.value.pointImages = [...detail.value.pointImages, image]
      }
    }
  } catch (e) {
    error.value = e instanceof Error ? e.message : '上传失败'
  } finally {
    uploading.value = false
  }
}

async function removeImage(image: PointImage) {
  if (props.storeId === null) {
    return
  }
  error.value = ''
  try {
    await deleteStorePointImage(props.storeId, image.id)
    if (detail.value) {
      detail.value.pointImages = detail.value.pointImages.filter(item => item.id !== image.id)
    }
  } catch (e) {
    error.value = e instanceof Error ? e.message : '删除图片失败'
  }
}

function close() {
  emit('close')
}
</script>

<template>
  <div v-if="visible" class="mask" @click.self="close">
    <div class="modal" :class="{ wide: currentMode === 'goods' }">
      <header class="modal-head">
        <div>
          <h3>{{ titles[currentMode] }} · {{ storeLabel }}</h3>
          <p>{{ subtitles[currentMode] }}</p>
        </div>
        <button class="close" type="button" @click="close">×</button>
      </header>

      <div class="modal-body">
        <div v-if="loading" class="empty">加载中...</div>
        <template v-else>
          <div v-if="error" class="form-error">{{ error }}</div>

          <div v-if="currentMode === 'tags'" class="tag-groups">
            <div v-for="group in options.tagGroups" :key="group.typeId" class="tag-group">
              <div class="group-name">{{ group.typeName }}</div>
              <div class="tag-list">
                <button
                  v-for="tag in group.tags"
                  :key="tag.id"
                  class="chip"
                  :class="{ active: tagIds.includes(tag.id) }"
                  type="button"
                  @click="toggleTag(tag.id)"
                >
                  {{ tag.name }}
                </button>
                <span v-if="group.tags.length === 0" class="muted">该类型暂无标签值</span>
              </div>
            </div>
            <div v-if="options.tagGroups.length === 0" class="empty">暂无可用标签，请先在标签管理中维护</div>
          </div>

          <div v-else-if="currentMode === 'dims'" class="grid">
            <label class="field">
              <span>价格牌尺寸(mm)</span>
              <input v-model="dims.price" maxlength="64" placeholder="如：280×80" />
            </label>
            <label class="field">
              <span>门贴尺寸(mm)</span>
              <input v-model="dims.door" maxlength="64" placeholder="如：600×900" />
            </label>
            <label class="field">
              <span>海报尺寸(mm)</span>
              <input v-model="dims.poster" maxlength="64" placeholder="如：420×594" />
            </label>
            <label class="field span-2">
              <span>其他特殊备注</span>
              <input v-model="dims.note" maxlength="500" placeholder="其他需要说明的特殊尺寸信息" />
            </label>
          </div>

          <div v-else-if="currentMode === 'info'" class="grid">
            <label class="field">
              <span>负责供应商 *</span>
              <select v-model="info.supplierId">
                <option :value="null">请选择供应商</option>
                <option v-for="item in options.suppliers" :key="item.id" :value="item.id">{{ item.name }}</option>
              </select>
            </label>
            <label class="field">
              <span>装修总工期（天）</span>
              <input v-model="info.renovationDays" type="number" min="0" placeholder="如：45" />
            </label>
            <label class="field">
              <span>进场时间</span>
              <input v-model="info.enterAt" type="date" />
            </label>
            <label class="field">
              <span>完工交接时间</span>
              <input v-model="info.handoverAt" type="date" />
            </label>
            <label class="field">
              <span>开业时间</span>
              <input v-model="info.openAt" type="date" />
            </label>
            <label class="field span-2">
              <span>与时消息</span>
              <textarea v-model="info.infoMsg" rows="3" maxlength="500" placeholder="记录门店装修、开业等补充信息" />
            </label>
          </div>

          <div v-else-if="currentMode === 'points'" class="points">
            <label class="upload-btn">
              <input type="file" accept="image/jpeg,image/png" multiple :disabled="uploading" @change="onFiles" />
              {{ uploading ? '上传中...' : '+ 上传点位图' }}
            </label>
            <span class="tip">支持 JPG / PNG，单张不超过 10MB，可多选</span>
            <div class="point-grid">
              <div v-for="image in detail?.pointImages ?? []" :key="image.id" class="point-item">
                <img :src="image.url" :alt="image.fileName" />
                <div class="point-meta">
                  <span :title="image.fileName">{{ image.fileName }}</span>
                  <button class="point-remove" type="button" @click="removeImage(image)">移除</button>
                </div>
              </div>
              <div v-if="(detail?.pointImages ?? []).length === 0 && !uploading" class="empty">
                暂无点位图，请上传
              </div>
            </div>
          </div>

          <div v-else class="goods">
            <div class="goods-panel">
              <div class="panel-head">
                <span>商品库</span>
                <input v-model="goodsKeyword" class="mini-input" placeholder="搜索商品名称 / 编号" />
              </div>
              <div class="panel-body">
                <button
                  v-for="item in goodsPool"
                  :key="item.id"
                  class="goods-row"
                  type="button"
                  :disabled="selectedGoods.includes(item.id)"
                  @click="addGoods(item.id)"
                >
                  <span>{{ item.goodsName }}</span>
                  <span class="mono">{{ item.goodsNo }}</span>
                </button>
                <div v-if="goodsPool.length === 0" class="empty">暂无可选商品</div>
              </div>
            </div>
            <div class="goods-panel">
              <div class="panel-head"><span>已关联商品（{{ selectedGoodsRows.length }}）</span></div>
              <div class="panel-body">
                <button
                  v-for="item in selectedGoodsRows"
                  :key="item.id"
                  class="goods-row selected"
                  type="button"
                  @click="removeGoods(item.id)"
                >
                  <span>{{ item.goodsName }}</span>
                  <span class="mono">移除</span>
                </button>
                <div v-if="selectedGoodsRows.length === 0" class="empty">暂未关联商品</div>
              </div>
            </div>
          </div>
        </template>
      </div>

      <footer class="modal-foot">
        <button class="btn btn-ghost" type="button" @click="close">
          {{ currentMode === 'points' ? '关闭' : '取消' }}
        </button>
        <button
          v-if="currentMode !== 'points'"
          class="btn btn-primary"
          type="button"
          :disabled="saving || loading"
          @click="save"
        >
          {{ saving ? '保存中...' : '保存' }}
        </button>
      </footer>
    </div>
  </div>
</template>

<style scoped>
.mask {
  position: fixed;
  inset: 0;
  z-index: 210;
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

.modal.wide {
  width: 820px;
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
.field select,
.field textarea {
  height: 34px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  font-size: 12.5px;
  background: #fff;
}

.field textarea {
  height: auto;
  padding: 8px 10px;
  resize: vertical;
}

.field input:focus,
.field select:focus,
.field textarea:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.span-2 {
  grid-column: span 2;
}

.tag-groups {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.group-name {
  margin-bottom: 6px;
  font-size: 12px;
  font-weight: 600;
  color: var(--t2);
}

.tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.chip {
  padding: 5px 12px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: #fff;
  color: var(--t3);
  font-size: 12px;
}

.chip:hover {
  border-color: var(--brand-mid);
  color: var(--brand);
}

.chip.active {
  border-color: var(--brand);
  background: var(--brand-pale2);
  color: var(--brand);
}

.muted {
  color: var(--muted);
  font-size: 11.5px;
}

.points {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.upload-btn {
  display: inline-flex;
  align-items: center;
  height: 34px;
  padding: 0 14px;
  border: 1px dashed var(--brand-mid);
  border-radius: 7px;
  color: var(--brand);
  font-size: 12.5px;
  cursor: pointer;
}

.upload-btn input {
  display: none;
}

.tip {
  color: var(--muted);
  font-size: 11px;
}

.point-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  width: 100%;
  margin-top: 6px;
}

.point-item {
  border: 1px solid var(--line);
  border-radius: 8px;
  overflow: hidden;
  background: #fbfdfb;
}

.point-item img {
  display: block;
  width: 100%;
  height: 110px;
  object-fit: cover;
}

.point-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  padding: 6px 8px;
  font-size: 11px;
  color: var(--muted);
}

.point-meta span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.point-remove {
  color: var(--danger);
  font-size: 11px;
}

.goods {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.goods-panel {
  display: flex;
  flex-direction: column;
  border: 1px solid var(--line);
  border-radius: 8px;
  overflow: hidden;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 8px 12px;
  background: #f7faf8;
  border-bottom: 1px solid var(--line);
  font-size: 12px;
  font-weight: 600;
  color: var(--t2);
}

.mini-input {
  height: 26px;
  padding: 0 8px;
  border: 1px solid var(--line);
  border-radius: 6px;
  font-size: 11.5px;
  width: 160px;
}

.panel-body {
  max-height: 340px;
  overflow-y: auto;
  padding: 6px;
}

.goods-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  width: 100%;
  padding: 7px 10px;
  border-radius: 6px;
  color: var(--t2);
  font-size: 12px;
  text-align: left;
}

.goods-row:hover:not(:disabled) {
  background: var(--brand-pale2);
  color: var(--brand);
}

.goods-row:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.goods-row.selected {
  color: var(--brand);
}

.mono {
  font-family: 'JetBrains Mono', Consolas, monospace;
  font-size: 11px;
  color: var(--muted);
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
</style>
