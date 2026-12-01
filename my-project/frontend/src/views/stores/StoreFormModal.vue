<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import {
  createStore,
  fetchStoreDetail,
  updateStore,
  type StoreOptions,
  type StoreSavePayload
} from '@/api/stores'
import { PROVINCES, areasOf, citiesOf, type RegionOption } from '@/constants/regions'
import { FRANCHISE_TYPE, STORE_MODE, STORE_STATUS, STORE_TEAM, STORE_TYPE, selectOptions } from '@/constants/store'

const props = defineProps<{
  visible: boolean
  storeId: number | null
  options: StoreOptions
}>()

const emit = defineEmits<{ close: []; saved: [] }>()

const form = reactive({
  storeNo: '',
  storeName: '',
  storeStatus: 'OPEN',
  storeMode: STORE_MODE[0].value,
  storeType: '',
  franchiseType: '',
  province: '',
  city: '',
  district: '',
  team: '',
  opArea: '',
  ownerName: '',
  ownerPhone: '',
  evaluatorName: '',
  evaluatorPhone: '',
  address: '',
  supplierId: null as number | null
})

const preservedOpenAt = ref<string | null>(null)
const preservedRemark = ref<string | null>(null)
const loading = ref(false)
const saving = ref(false)
const error = ref('')

const isEdit = computed(() => props.storeId !== null)
const title = computed(() => (isEdit.value ? '编辑门店' : '新增门店'))

const cityOptions = computed(() => withCurrent(citiesOf(form.province), form.city))
const areaOptions = computed(() => withCurrent(areasOf(form.province, form.city), form.district))

function withCurrent(options: RegionOption[], current: string) {
  if (!current || options.some(item => item.name === current)) {
    return options
  }
  return [...options, { code: current, name: current }]
}

function resetForm() {
  Object.assign(form, {
    storeNo: '',
    storeName: '',
    storeStatus: 'OPEN',
    storeMode: STORE_MODE[0].value,
    storeType: '',
    franchiseType: '',
    province: '',
    city: '',
    district: '',
    team: '',
    opArea: '',
    ownerName: '',
    ownerPhone: '',
    evaluatorName: '',
    evaluatorPhone: '',
    address: '',
    supplierId: null
  })
  preservedOpenAt.value = null
  preservedRemark.value = null
  error.value = ''
}

async function loadDetail(id: number) {
  loading.value = true
  try {
    const detail = await fetchStoreDetail(id)
    Object.assign(form, {
      storeNo: detail.storeNo,
      storeName: detail.storeName,
      storeStatus: detail.storeStatus,
      storeMode: detail.storeMode,
      storeType: detail.storeType ?? '',
      franchiseType: detail.franchiseType ?? '',
      province: detail.province ?? '',
      city: detail.city ?? '',
      district: detail.district ?? '',
      team: detail.team ?? '',
      opArea: detail.opArea ?? '',
      ownerName: detail.ownerName ?? '',
      ownerPhone: detail.ownerPhone ?? '',
      evaluatorName: detail.evaluatorName ?? '',
      evaluatorPhone: detail.evaluatorPhone ?? '',
      address: detail.address ?? '',
      supplierId: detail.supplierId
    })
    preservedOpenAt.value = detail.openAt
    preservedRemark.value = detail.remark
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载门店详情失败'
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
    if (props.storeId !== null) {
      await loadDetail(props.storeId)
    }
  }
)

function onProvinceChange() {
  form.city = ''
  form.district = ''
}

function onCityChange() {
  form.district = ''
}

function nullable(value: string) {
  const text = value.trim()
  return text === '' ? null : text
}

function buildPayload(): StoreSavePayload {
  return {
    storeNo: form.storeNo.trim(),
    storeName: form.storeName.trim(),
    storeStatus: form.storeStatus,
    storeMode: form.storeMode,
    storeType: nullable(form.storeType),
    franchiseType: nullable(form.franchiseType),
    province: nullable(form.province),
    city: nullable(form.city),
    district: nullable(form.district),
    team: nullable(form.team),
    opArea: nullable(form.opArea),
    ownerName: nullable(form.ownerName),
    ownerPhone: nullable(form.ownerPhone),
    evaluatorName: nullable(form.evaluatorName),
    evaluatorPhone: nullable(form.evaluatorPhone),
    address: nullable(form.address),
    supplierId: form.supplierId,
    openAt: preservedOpenAt.value,
    remark: preservedRemark.value
  }
}

async function submit() {
  if (!form.storeNo.trim() || !form.storeName.trim()) {
    error.value = '店铺编号和店铺名称不能为空'
    return
  }
  saving.value = true
  error.value = ''
  try {
    if (props.storeId === null) {
      await createStore(buildPayload())
    } else {
      await updateStore(props.storeId, buildPayload())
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
          <p>门店档案基础信息，配置项通过列表「更多」维护</p>
        </div>
        <button class="close" type="button" @click="emit('close')">×</button>
      </header>

      <div class="modal-body">
        <div v-if="loading" class="empty">加载中...</div>
        <template v-else>
          <div v-if="error" class="form-error">{{ error }}</div>
          <div class="grid">
            <label class="field">
              <span>店铺编号 *</span>
              <input v-model="form.storeNo" maxlength="32" :disabled="isEdit" placeholder="如：1A001" />
            </label>
            <label class="field">
              <span>店铺名称 *</span>
              <input v-model="form.storeName" maxlength="128" placeholder="请输入店铺名称" />
            </label>
            <label class="field">
              <span>省份</span>
              <select v-model="form.province" @change="onProvinceChange">
                <option value="">请选择省份</option>
                <option v-for="item in withCurrent(PROVINCES, form.province)" :key="item.code" :value="item.name">
                  {{ item.name }}
                </option>
              </select>
            </label>
            <label class="field">
              <span>城市</span>
              <select v-model="form.city" :disabled="!form.province" @change="onCityChange">
                <option value="">请选择城市</option>
                <option v-for="item in cityOptions" :key="item.code" :value="item.name">{{ item.name }}</option>
              </select>
            </label>
            <label class="field">
              <span>区 / 县</span>
              <select v-model="form.district" :disabled="!form.city">
                <option value="">请选择区 / 县</option>
                <option v-for="item in areaOptions" :key="item.code" :value="item.name">{{ item.name }}</option>
              </select>
            </label>
            <label class="field">
              <span>店铺状态 *</span>
              <select v-model="form.storeStatus">
                <option v-for="item in STORE_STATUS" :key="item.value" :value="item.value">{{ item.label }}</option>
              </select>
            </label>
            <label class="field">
              <span>店铺模式 *</span>
              <select v-model="form.storeMode">
                <option v-for="item in selectOptions(STORE_MODE, form.storeMode)" :key="item.value" :value="item.value">
                  {{ item.label }}
                </option>
              </select>
            </label>
            <label class="field">
              <span>店铺类型</span>
              <select v-model="form.storeType">
                <option value="">未设置</option>
                <option v-for="item in selectOptions(STORE_TYPE, form.storeType)" :key="item.value" :value="item.value">
                  {{ item.label }}
                </option>
              </select>
            </label>
            <label class="field">
              <span>门店类型</span>
              <select v-model="form.franchiseType">
                <option value="">未设置</option>
                <option v-for="item in FRANCHISE_TYPE" :key="item.value" :value="item.value">{{ item.label }}</option>
              </select>
            </label>
            <label class="field">
              <span>区域（战队）</span>
              <select v-model="form.team">
                <option value="">请选择战队</option>
                <option v-for="item in selectOptions(STORE_TEAM, form.team)" :key="item.value" :value="item.value">
                  {{ item.label }}
                </option>
              </select>
            </label>
            <label class="field">
              <span>营运区域</span>
              <input v-model="form.opArea" maxlength="64" placeholder="如：安徽一区" />
            </label>
            <label class="field">
              <span>店铺负责人</span>
              <input v-model="form.ownerName" maxlength="64" placeholder="姓名" />
            </label>
            <label class="field">
              <span>负责人电话</span>
              <input v-model="form.ownerPhone" maxlength="20" placeholder="手机号" />
            </label>
            <label class="field">
              <span>评估员</span>
              <input v-model="form.evaluatorName" maxlength="64" placeholder="姓名" />
            </label>
            <label class="field">
              <span>评估员电话</span>
              <input v-model="form.evaluatorPhone" maxlength="20" placeholder="手机号" />
            </label>
            <label class="field">
              <span>负责供应商</span>
              <select v-model="form.supplierId">
                <option :value="null">暂未配置</option>
                <option v-for="item in options.suppliers" :key="item.id" :value="item.id">{{ item.name }}</option>
              </select>
            </label>
            <label class="field span-2">
              <span>店铺地址</span>
              <input v-model="form.address" maxlength="255" placeholder="详细地址" />
            </label>
          </div>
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
  width: 760px;
  max-width: 100%;
  max-height: 90vh;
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

.field input:focus,
.field select:focus,
.field textarea:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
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
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  padding: 12px 22px;
  border-top: 1px solid var(--line);
  background: #fcfdfc;
  border-radius: 0 0 var(--r-l) var(--r-l);
}
</style>
