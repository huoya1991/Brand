<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import {
  createGoods,
  fetchGoodsDetail,
  updateGoods,
  uploadGoodsImage,
  type GoodsImageRow,
  type GoodsOptions,
  type GoodsSavePayload
} from '@/api/goods'
import {
  GOODS_AREAS,
  GOODS_BELONGS,
  GOODS_COLORS,
  GOODS_CTEXT_OPTS,
  GOODS_MODES,
  GOODS_TYPE_OPTIONS,
  GOODS_UNITS,
  SIZE_OP_OPTIONS
} from '@/constants/goods'

const props = defineProps<{
  visible: boolean
  goodsId: number | null
  options: GoodsOptions
}>()

const emit = defineEmits<{ close: []; saved: [] }>()

const form = reactive({
  name: '',
  mode: '',
  area: '',
  tags: '',
  goodsType: 'regular',
  mat: '',
  craft: '',
  fmat: '',
  fcraft: '',
  width: '' as string | number,
  widthOp: 'EQ',
  height: '' as string | number,
  heightOp: 'EQ',
  weight: '' as string | number,
  price: '',
  unit: '张',
  moq: '1',
  days: '0',
  disc: '',
  color: '',
  install: false,
  superVip: false,
  chk: false,
  param: '',
  belong: '国内',
  ctexts: [] as string[],
  cfile: false,
  remark: ''
})

const goodsNo = ref('')
const images = ref<GoodsImageRow[]>([])
const uploading = ref(false)
const loading = ref(false)
const saving = ref(false)
const error = ref('')

const isEdit = computed(() => props.goodsId !== null)
const isCustom = computed(() => form.goodsType === 'custom')
const title = computed(() => (isEdit.value ? '编辑物料' : '新增物料'))

function resetForm() {
  Object.assign(form, {
    name: '', mode: '', area: '', tags: '', goodsType: 'regular',
    mat: '', craft: '', fmat: '', fcraft: '', width: '', widthOp: 'EQ', height: '', heightOp: 'EQ', weight: '',
    price: '', unit: '张', moq: '1', days: '0', disc: '', color: '',
    install: false, superVip: false, chk: false, param: '', belong: '国内',
    ctexts: [], cfile: false, remark: ''
  })
  goodsNo.value = ''
  images.value = []
  error.value = ''
}

function toggleCtext(opt: string) {
  const i = form.ctexts.indexOf(opt)
  if (i >= 0) {
    form.ctexts.splice(i, 1)
  } else {
    form.ctexts.push(opt)
  }
}

async function onImages(event: Event) {
  const input = event.target as HTMLInputElement
  const files = Array.from(input.files ?? [])
  input.value = ''
  if (files.length === 0) {
    return
  }
  uploading.value = true
  error.value = ''
  try {
    for (const file of files) {
      const image = await uploadGoodsImage(file)
      images.value = [...images.value, image]
    }
  } catch (e) {
    error.value = e instanceof Error ? e.message : '上传失败'
  } finally {
    uploading.value = false
  }
}

function removeImage(index: number) {
  images.value = images.value.filter((_, i) => i !== index)
}

async function loadDetail(id: number) {
  loading.value = true
  error.value = ''
  try {
    const d = await fetchGoodsDetail(id)
    goodsNo.value = d.goodsNo
    images.value = (d.images ?? []).slice()
    Object.assign(form, {
      name: d.goodsName,
      mode: d.mode ?? '',
      area: d.area ?? '',
      tags: d.tags ?? '',
      goodsType: d.goodsType || 'regular',
      mat: d.material ?? '',
      craft: d.craft ?? '',
      fmat: d.factoryMaterial ?? '',
      fcraft: d.factoryCraft ?? '',
      width: d.widthMm ?? '',
      widthOp: d.widthOp || 'EQ',
      height: d.heightMm ?? '',
      heightOp: d.heightOp || 'EQ',
      weight: d.weightG ?? '',
      price: d.price !== null ? String(d.price) : '',
      unit: d.unit || '张',
      moq: d.minQty !== null ? String(d.minQty) : '1',
      days: d.arriveExtendDays !== null ? String(d.arriveExtendDays) : '0',
      disc: d.discountRate !== null ? String(d.discountRate) : '',
      color: d.specialColor ?? '',
      install: d.needInstall,
      superVip: d.superMember,
      chk: d.checkCode === '是',
      param: d.productParams ?? '',
      belong: d.belong || '国内',
      ctexts: d.ctexts ?? [],
      cfile: d.needUpload,
      remark: d.remark ?? ''
    })
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载物料详情失败'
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
    if (props.goodsId !== null) {
      await loadDetail(props.goodsId)
    }
  }
)

function nullable(value: string) {
  const text = value.trim()
  return text === '' ? null : text
}

function numOrNull(value: string | number) {
  if (value === '' || value === null || value === undefined) {
    return null
  }
  const n = Number(value)
  return Number.isNaN(n) ? null : n
}

function buildPayload(): GoodsSavePayload {
  return {
    name: form.name.trim(),
    mode: nullable(form.mode),
    area: nullable(form.area),
    tags: nullable(form.tags),
    goodsType: form.goodsType,
    mat: nullable(form.mat),
    craft: nullable(form.craft),
    fmat: nullable(form.fmat),
    fcraft: nullable(form.fcraft),
    width: numOrNull(form.width),
    height: numOrNull(form.height),
    widthOp: isCustom.value ? form.widthOp : 'EQ',
    heightOp: isCustom.value ? form.heightOp : 'EQ',
    weight: numOrNull(form.weight),
    price: Number(form.price) || 0,
    unit: form.unit.trim() || '个',
    moq: numOrNull(form.moq),
    days: numOrNull(form.days),
    disc: numOrNull(form.disc),
    color: nullable(form.color),
    install: form.install,
    superVip: form.superVip,
    chk: form.chk,
    param: nullable(form.param),
    belong: nullable(form.belong),
    ctexts: form.ctexts.slice(),
    cfile: form.cfile,
    remark: nullable(form.remark),
    images: images.value.map(i => i.objectKey)
  }
}

async function submit() {
  if (!form.name.trim()) {
    error.value = '物料名称不能为空'
    return
  }
  if (form.price === '' || Number.isNaN(Number(form.price)) || Number(form.price) < 0) {
    error.value = '请填写正确的价格'
    return
  }
  if (!form.unit.trim()) {
    error.value = '单位不能为空'
    return
  }
  saving.value = true
  error.value = ''
  try {
    const payload = buildPayload()
    if (props.goodsId === null) {
      await createGoods(payload)
    } else {
      await updateGoods(props.goodsId, payload)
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
          <p>保存后进入「待审核」，由媒介采购部审核，通过后由设计部上架</p>
        </div>
        <button class="close" type="button" @click="emit('close')">×</button>
      </header>

      <div class="modal-body">
        <div v-if="loading" class="empty">加载中...</div>
        <template v-else>
          <div v-if="error" class="form-error">{{ error }}</div>

          <div class="sec">基础信息</div>
          <div class="grid">
            <label class="field">
              <span>模式</span>
              <select v-model="form.mode">
                <option value="">请选择</option>
                <option v-for="m in GOODS_MODES" :key="m" :value="m">{{ m }}</option>
              </select>
            </label>
            <label class="field">
              <span>使用区域</span>
              <select v-model="form.area">
                <option value="">请选择</option>
                <option v-for="a in GOODS_AREAS" :key="a" :value="a">{{ a }}</option>
              </select>
            </label>
            <label class="field">
              <span>物料标签</span>
              <select v-model="form.tags">
                <option value="">请选择</option>
                <option v-for="t in props.options.tags" :key="t" :value="t">{{ t }}</option>
              </select>
            </label>
            <label class="field">
              <span>物料名称 *</span>
              <input v-model="form.name" maxlength="128" placeholder="如：超级会员海报-全国版" />
            </label>
            <label class="field">
              <span>物料编码</span>
              <input :value="isEdit ? goodsNo : '保存后自动生成（WL-XXXX）'" disabled />
            </label>
            <label class="field">
              <span>物料类型</span>
              <select v-model="form.goodsType">
                <option v-for="t in GOODS_TYPE_OPTIONS" :key="t.value" :value="t.value">{{ t.label }}</option>
              </select>
            </label>
          </div>

          <div class="sec">规格与工艺</div>
          <div class="grid">
            <label class="field">
              <span>材质</span>
              <input v-model="form.mat" maxlength="64" placeholder="如：157g铜版纸覆哑膜" />
            </label>
            <label class="field">
              <span>工艺</span>
              <input v-model="form.craft" maxlength="64" placeholder="如：四色印刷" />
            </label>
            <label class="field">
              <span>工厂材质</span>
              <input v-model="form.fmat" maxlength="64" placeholder="工厂侧口径" />
            </label>
            <label class="field">
              <span>工厂工艺</span>
              <input v-model="form.fcraft" maxlength="64" placeholder="工厂侧口径" />
            </label>
            <label class="field">
              <span>宽度（mm）</span>
              <div v-if="isCustom" class="op-input">
                <select v-model="form.widthOp">
                  <option v-for="o in SIZE_OP_OPTIONS" :key="o.value" :value="o.value">{{ o.label }}</option>
                </select>
                <input v-model="form.width" type="number" min="0" placeholder="物料宽度" />
              </div>
              <input v-else v-model="form.width" type="number" min="0" placeholder="0" />
            </label>
            <label class="field">
              <span>高度（mm）</span>
              <div v-if="isCustom" class="op-input">
                <select v-model="form.heightOp">
                  <option v-for="o in SIZE_OP_OPTIONS" :key="o.value" :value="o.value">{{ o.label }}</option>
                </select>
                <input v-model="form.height" type="number" min="0" placeholder="物料高度" />
              </div>
              <input v-else v-model="form.height" type="number" min="0" placeholder="0" />
            </label>
            <label class="field">
              <span>重量（g）</span>
              <input v-model="form.weight" type="number" min="0" placeholder="0" />
            </label>
          </div>

          <div class="sec">价格与起订</div>
          <div class="grid">
            <label class="field">
              <span>价格（元）*</span>
              <input v-model="form.price" type="number" min="0" step="0.01" placeholder="0.00" />
            </label>
            <label class="field">
              <span>单位 *</span>
              <select v-model="form.unit">
                <option v-for="u in GOODS_UNITS" :key="u" :value="u">{{ u }}</option>
              </select>
            </label>
            <label class="field">
              <span>起订量 *</span>
              <input v-model="form.moq" type="number" min="0" step="0.001" placeholder="1" />
            </label>
            <label class="field">
              <span>到店延长天数 *</span>
              <input v-model="form.days" type="number" min="0" placeholder="0" />
            </label>
            <label class="field">
              <span>折扣率</span>
              <input v-model="form.disc" type="number" min="0" step="0.01" placeholder="如：0.95" />
            </label>
            <label class="field">
              <span>专用色</span>
              <select v-model="form.color">
                <option value="">请选择</option>
                <option v-for="c in GOODS_COLORS" :key="c" :value="c">{{ c }}</option>
              </select>
            </label>
          </div>

          <div class="sec">服务与归属</div>
          <div class="grid">
            <label class="field">
              <span>归属</span>
              <select v-model="form.belong">
                <option v-for="b in GOODS_BELONGS" :key="b" :value="b">{{ b }}</option>
              </select>
            </label>
            <label class="field">
              <span>是否安装</span>
              <select v-model="form.install">
                <option :value="false">否</option>
                <option :value="true">是</option>
              </select>
            </label>
            <label class="field">
              <span>超级会员</span>
              <select v-model="form.superVip">
                <option :value="false">否</option>
                <option :value="true">是</option>
              </select>
            </label>
            <label class="field">
              <span>门店报货检查码</span>
              <select v-model="form.chk">
                <option :value="false">否</option>
                <option :value="true">是</option>
              </select>
            </label>
            <label class="field span-2">
              <span>产品参数</span>
              <input v-model="form.param" maxlength="500" placeholder="如：耐候级 / 阻燃 B1" />
            </label>
          </div>

          <div class="sec">样图</div>
          <div class="upload-row">
            <label class="upload-btn" :class="{ disabled: uploading }">
              <input type="file" accept="image/jpeg,image/png" multiple :disabled="uploading" @change="onImages" />
              {{ uploading ? '上传中...' : '+ 上传样图' }}
            </label>
            <span class="upload-tip">支持 JPG / PNG，单张不超过 5MB，可上传多张</span>
          </div>
          <div v-if="images.length > 0" class="thumb-grid">
            <div v-for="(img, idx) in images" :key="img.objectKey" class="thumb-item">
              <img :src="img.url" alt="样图" />
              <button class="thumb-remove" type="button" @click="removeImage(idx)">×</button>
            </div>
          </div>

          <template v-if="isCustom">
            <div class="sec custom">定制信息 · 物料类型 = 定制物料时填写</div>
            <div class="field">
              <span>定制文案（多选，决定报货时需填写的定制字段）</span>
              <div class="chips">
                <button
                  v-for="opt in GOODS_CTEXT_OPTS"
                  :key="opt"
                  type="button"
                  class="chip"
                  :class="{ on: form.ctexts.includes(opt) }"
                  @click="toggleCtext(opt)"
                >
                  {{ opt }}
                </button>
              </div>
            </div>
            <div class="grid" style="margin-top: 12px">
              <label class="field">
                <span>是否上传文件</span>
                <select v-model="form.cfile">
                  <option :value="false">否</option>
                  <option :value="true">是</option>
                </select>
              </label>
            </div>
            <label class="field" style="margin-top: 12px">
              <span>备注</span>
              <textarea v-model="form.remark" rows="2" maxlength="500" placeholder="定制要求、生产注意事项等" />
            </label>
          </template>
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
  padding: 16px 22px 22px;
}

.sec {
  margin: 14px 0 10px;
  padding-left: 9px;
  border-left: 3px solid var(--brand);
  color: var(--t2);
  font-size: 12.5px;
  font-weight: 600;
}

.sec:first-child {
  margin-top: 0;
}

.sec.custom {
  border-color: #d9a23c;
  color: #a8762a;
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
  color: var(--t2);
  transition: 0.15s;
}

.field textarea {
  height: auto;
  padding: 8px 10px;
  resize: vertical;
  font-family: inherit;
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

.op-input {
  display: flex;
  gap: 6px;
}

.op-input select {
  flex: 0 0 auto;
  width: 96px;
}

.op-input input {
  flex: 1;
  min-width: 0;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.upload-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.upload-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 14px;
  border: 1px dashed var(--brand-mid);
  border-radius: 7px;
  background: var(--brand-pale2);
  color: var(--brand);
  font-size: 12px;
  cursor: pointer;
}

.upload-btn.disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.upload-btn input {
  display: none;
}

.upload-tip {
  color: var(--muted2);
  font-size: 10.5px;
}

.thumb-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 10px;
}

.thumb-item {
  position: relative;
  width: 84px;
  height: 84px;
  border: 1px solid var(--line);
  border-radius: 8px;
  overflow: hidden;
  background: #f5f8f6;
}

.thumb-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.thumb-remove {
  position: absolute;
  top: 2px;
  right: 2px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.55);
  color: #fff;
  font-size: 12px;
  line-height: 1;
}

.chip {
  padding: 5px 12px;
  border: 1px solid var(--line);
  border-radius: 15px;
  background: #fff;
  color: var(--t3);
  font-size: 12px;
  transition: 0.14s;
}

.chip.on {
  border-color: var(--brand-mid);
  background: var(--brand-pale);
  color: var(--brand);
  font-weight: 600;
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
