<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import {
  createSupplier,
  fetchSupplierDetail,
  updateSupplier,
  type SupplierSavePayload
} from '@/api/suppliers'
import { COOP_STATUS, SUPPLIER_CATEGORY } from '@/constants/supplier'

const props = defineProps<{
  visible: boolean
  supplierId: number | null
}>()

const emit = defineEmits<{ close: []; saved: [] }>()

const form = reactive({
  fullName: '',
  shortName: '',
  category: SUPPLIER_CATEGORY[0],
  contactName: '',
  contactPhone: '',
  coopStatus: 'cooperating',
  coopStart: '',
  coopEnd: '',
  address: '',
  remark: ''
})

const supplierNo = ref('')
const loading = ref(false)
const saving = ref(false)
const error = ref('')

const isEdit = computed(() => props.supplierId !== null)
const title = computed(() => (isEdit.value ? '编辑供应商' : '新增供应商'))

function resetForm() {
  Object.assign(form, {
    fullName: '',
    shortName: '',
    category: SUPPLIER_CATEGORY[0],
    contactName: '',
    contactPhone: '',
    coopStatus: 'cooperating',
    coopStart: '',
    coopEnd: '',
    address: '',
    remark: ''
  })
  supplierNo.value = ''
  error.value = ''
}

async function loadDetail(id: number) {
  loading.value = true
  error.value = ''
  try {
    const detail = await fetchSupplierDetail(id)
    supplierNo.value = detail.supplierNo
    Object.assign(form, {
      fullName: detail.fullName,
      shortName: detail.shortName,
      category: detail.category ?? SUPPLIER_CATEGORY[0],
      contactName: detail.contactName ?? '',
      contactPhone: detail.contactPhone ?? '',
      coopStatus: detail.coopStatus || 'cooperating',
      coopStart: detail.coopStart ?? '',
      coopEnd: detail.coopEnd ?? '',
      address: detail.address ?? '',
      remark: detail.remark ?? ''
    })
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载供应商详情失败'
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
    resetForm()
    if (props.supplierId !== null) {
      await loadDetail(props.supplierId)
    }
  }
)

function nullable(value: string) {
  const text = value.trim()
  return text === '' ? null : text
}

function buildPayload(): SupplierSavePayload {
  return {
    fullName: form.fullName.trim(),
    shortName: form.shortName.trim(),
    category: nullable(form.category),
    contactName: nullable(form.contactName),
    contactPhone: nullable(form.contactPhone),
    address: nullable(form.address),
    coopStatus: form.coopStatus,
    coopStart: nullable(form.coopStart),
    coopEnd: nullable(form.coopEnd),
    licenseKey: null,
    remark: nullable(form.remark)
  }
}

async function submit() {
  if (!form.category.trim() || !form.fullName.trim() || !form.shortName.trim()) {
    error.value = '品类、供应商全称和简称不能为空'
    return
  }
  if (form.coopStart && form.coopEnd && form.coopEnd < form.coopStart) {
    error.value = '合作结束日期不能早于起始日期'
    return
  }
  saving.value = true
  error.value = ''
  try {
    const payload = buildPayload()
    if (props.supplierId === null) {
      await createSupplier(payload)
    } else {
      await updateSupplier(props.supplierId, payload)
    }
    emit('saved')
  } catch (e) {
    error.value = e instanceof Error ? e.message : '保存失败'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div v-if="visible" class="mask" @click.self="emit('close')">
    <div class="modal">
      <header class="modal-head">
        <div>
          <h3>{{ title }}</h3>
          <p>供应商准入需资质审核，编号自动生成</p>
        </div>
        <button class="close" type="button" @click="emit('close')">×</button>
      </header>

      <div class="modal-body">
        <div v-if="loading" class="empty">加载中...</div>
        <template v-else>
          <div v-if="error" class="form-error">{{ error }}</div>

          <div class="grid">
            <label class="field">
              <span>供应商编号</span>
              <input :value="isEdit ? supplierNo : '保存后自动生成（GYS-XXXX）'" disabled />
            </label>
            <label class="field">
              <span>品类 *</span>
              <select v-model="form.category">
                <option v-for="item in SUPPLIER_CATEGORY" :key="item" :value="item">{{ item }}</option>
              </select>
            </label>
            <label class="field">
              <span>供应商名称（全称）*</span>
              <input v-model="form.fullName" maxlength="255" placeholder="请输入企业全称" />
            </label>
            <label class="field">
              <span>供应商简称 *</span>
              <input v-model="form.shortName" maxlength="64" placeholder="如：合肥儒雅" />
            </label>
            <label class="field">
              <span>联系人</span>
              <input v-model="form.contactName" maxlength="64" placeholder="姓名" />
            </label>
            <label class="field">
              <span>联系方式</span>
              <input v-model="form.contactPhone" maxlength="20" placeholder="手机号" />
            </label>
            <label class="field">
              <span>合作起始日期</span>
              <input v-model="form.coopStart" type="date" />
            </label>
            <label class="field">
              <span>合作结束日期</span>
              <input v-model="form.coopEnd" type="date" />
            </label>
            <label class="field">
              <span>合作状态</span>
              <select v-model="form.coopStatus">
                <option v-for="item in COOP_STATUS" :key="item.value" :value="item.value">{{ item.label }}</option>
              </select>
            </label>
            <label class="field span-2">
              <span>地址</span>
              <input v-model="form.address" maxlength="255" placeholder="省 / 市 / 区 详细地址" />
            </label>
            <label class="field span-2">
              <span>营业执照</span>
              <input value="文件服务接入后支持上传（M20）" disabled />
            </label>
            <label class="field span-2">
              <span>备注</span>
              <textarea v-model="form.remark" rows="2" maxlength="500" />
            </label>
          </div>
          <p class="hint">新增供应商默认启用；启停请在列表中使用「是否启用」开关。</p>
        </template>
      </div>

      <footer class="modal-foot">
        <button class="btn btn-ghost" type="button" @click="emit('close')">取消</button>
        <button class="btn btn-primary" type="button" :disabled="saving || loading" @click="submit">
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
  background: #fff;
  font-size: 12.5px;
  transition: 0.15s;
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

.field input:disabled {
  background: #f5f8f6;
  color: var(--muted);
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
</style>
