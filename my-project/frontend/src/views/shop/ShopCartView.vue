<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  batchDeleteCart,
  clearCart,
  createOrder,
  fetchCartItems,
  fetchCartRequisition,
  removeFromCart,
  updateCartItem,
  type CartItemRow,
  type CartRequisition
} from '@/api/shop'

const router = useRouter()

const loading = ref(false)
const error = ref('')
const tip = ref('')
const rows = ref<CartItemRow[]>([])
const requisition = ref<CartRequisition>({ fixed: false, stores: [], owner: '' })
const selected = ref<Record<number, boolean>>({})
const submitting = ref(false)

const reqForm = reactive({ owner: '', storeNo: '', arrive: '', remark: '' })

const selectedIds = computed(() => rows.value.filter(r => selected.value[r.goodsId]).map(r => r.goodsId))
const allSelected = computed(
  () => rows.value.length > 0 && selectedIds.value.length === rows.value.length
)
const qtySum = computed(() => rows.value.reduce((s, r) => s + Number(r.qty), 0))
const materialFee = computed(() =>
  rows.value.reduce((s, r) => s + Number(r.price || 0) * Number(r.qty), 0)
)
const shipFee = computed(() => (materialFee.value < 35 ? 13 : 0))
const totalFee = computed(() => materialFee.value + shipFee.value)
const fixed = computed(() => requisition.value.fixed)
const currentStore = computed(
  () => requisition.value.stores.find(s => s.storeNo === reqForm.storeNo) ?? null
)
const ownerOptions = computed(() => {
  const set = new Set<string>()
  requisition.value.stores.forEach(s => {
    if (s.ownerName) set.add(s.ownerName)
  })
  return Array.from(set)
})

function showTip(text: string) {
  tip.value = text
  window.setTimeout(() => {
    tip.value = ''
  }, 2000)
}

function money(v: number) {
  return '¥' + Number(v).toFixed(2)
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [items, req] = await Promise.all([fetchCartItems(), fetchCartRequisition()])
    rows.value = items
    requisition.value = req
    if (req.fixed) {
      const s = req.stores[0]
      reqForm.storeNo = s ? s.storeNo : ''
      reqForm.owner = req.owner || (s ? s.ownerName || '' : '')
    }
    selected.value = Object.fromEntries(
      rows.value.map(r => [r.goodsId, selected.value[r.goodsId] ?? false])
    )
    if (!reqForm.arrive) {
      reqForm.arrive = new Date().toISOString().slice(0, 10)
    }
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载购物车失败'
  } finally {
    loading.value = false
  }
}

function toggleAll() {
  const on = !allSelected.value
  const map: Record<number, boolean> = {}
  rows.value.forEach(r => {
    map[r.goodsId] = on
  })
  selected.value = map
}

function toggleOne(r: CartItemRow) {
  selected.value = { ...selected.value, [r.goodsId]: !selected.value[r.goodsId] }
}

async function changeQty(r: CartItemRow, delta: number) {
  const next = Math.max(1, Number(r.qty) + delta)
  if (next === Number(r.qty)) {
    return
  }
  r.qty = next
  try {
    await updateCartItem(r.goodsId, { qty: next, customText: r.customText ?? null })
  } catch (e) {
    showTip(e instanceof Error ? e.message : '数量更新失败')
  }
}

async function saveRemark(r: CartItemRow) {
  try {
    await updateCartItem(r.goodsId, { qty: Number(r.qty), customText: r.customText ?? null })
  } catch (e) {
    showTip(e instanceof Error ? e.message : '备注保存失败')
  }
}

async function del(r: CartItemRow) {
  try {
    await removeFromCart(r.goodsId)
    await load()
    showTip('已移除该物料')
  } catch (e) {
    showTip(e instanceof Error ? e.message : '删除失败')
  }
}

async function batchDel() {
  if (!selectedIds.value.length) {
    showTip('请先勾选要删除的物料')
    return
  }
  try {
    await batchDeleteCart(selectedIds.value)
    await load()
    showTip('已批量删除 ' + selectedIds.value.length + ' 项物料')
  } catch (e) {
    showTip(e instanceof Error ? e.message : '批量删除失败')
  }
}

async function doClear() {
  try {
    await clearCart()
    selected.value = {}
    await load()
    showTip('购物车已清空')
  } catch (e) {
    showTip(e instanceof Error ? e.message : '清空失败')
  }
}

function onStoreChange() {
  const s = currentStore.value
  if (s && s.ownerName) {
    reqForm.owner = s.ownerName
  }
}

function goShop() {
  router.push('/shop')
}

async function submit() {
  if (!rows.value.length) {
    showTip('购物车为空，无法生成订单')
    return
  }
  if (!reqForm.storeNo) {
    showTip('请选择门店')
    return
  }
  if (!reqForm.owner.trim()) {
    showTip('请选择需求人')
    return
  }
  if (!reqForm.arrive) {
    showTip('请选择到店日期')
    return
  }
  submitting.value = true
  error.value = ''
  try {
    const res = await createOrder({
      storeNo: reqForm.storeNo,
      reqName: reqForm.owner.trim(),
      arriveDate: reqForm.arrive,
      remark: reqForm.remark.trim() || null
    })
    showTip('订单已生成：' + res.orderName)
    router.push({ path: '/orders', query: { orderId: String(res.orderId) } })
  } catch (e) {
    error.value = e instanceof Error ? e.message : '生成订单失败'
  } finally {
    submitting.value = false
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
          <h1>购物车</h1>
          <div class="page-sub">确认物料清单与需求信息后生成订单</div>
        </div>
      </div>
    </div>

    <div v-if="error" class="form-error">{{ error }}</div>

    <div class="stack">
      <section class="card">
        <div class="card-head">
          <div>
            <h3>购物车物料清单</h3>
            <div class="desc">共 {{ rows.length }} 种物料 · {{ qtySum }} 件</div>
          </div>
          <div class="head-right">
            <span class="sel-cnt">已选 {{ selectedIds.length }} 项</span>
            <button class="btn-link" type="button" @click="doClear">清空</button>
          </div>
        </div>
        <div class="card-body">
          <div v-if="rows.length" class="table-wrap">
            <table class="table cart-table">
              <thead>
                <tr>
                  <th class="th-chk"><input type="checkbox" :checked="allSelected" @change="toggleAll" /></th>
                  <th>样图</th>
                  <th>商品名称</th>
                  <th>尺寸(mm)</th>
                  <th>单价(元)/计价单位</th>
                  <th class="center">数量</th>
                  <th>物料文件</th>
                  <th>物料备注</th>
                  <th class="right">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="r in rows" :key="r.goodsId" :class="{ 'sel-row': selected[r.goodsId] }">
                  <td class="th-chk">
                    <input type="checkbox" :checked="!!selected[r.goodsId]" @change="toggleOne(r)" />
                  </td>
                  <td>
                    <div class="pic-th">
                      <img v-if="r.imageUrl" :src="r.imageUrl" alt="样图" />
                      <span v-else class="p">物</span>
                    </div>
                  </td>
                  <td>
                    <div class="strong">{{ r.goodsName }}</div>
                    <div class="meta">
                      {{ r.goodsNo }} · {{ r.mode || '' }}
                      <span v-if="r.goodsType === 'custom'" class="custom-tag">定制</span>
                    </div>
                  </td>
                  <td class="nowrap">{{ r.widthMm && r.heightMm ? r.widthMm + ' × ' + r.heightMm : '—' }}</td>
                  <td class="nowrap">
                    <span class="price">¥{{ Number(r.price || 0).toFixed(2) }}</span>
                    <span class="muted">/{{ r.unit }}</span>
                  </td>
                  <td class="center">
                    <div class="qty">
                      <button type="button" @click="changeQty(r, -1)">−</button>
                      <span>{{ r.qty }}</span>
                      <button type="button" @click="changeQty(r, 1)">+</button>
                    </div>
                  </td>
                  <td>
                    <a v-if="r.fileUrl" class="file-chip" :href="r.fileUrl" target="_blank" rel="noreferrer">
                      <img :src="r.fileUrl" class="file-thumb" alt="二维码" />
                      <span>二维码</span>
                    </a>
                    <span v-else class="muted">—</span>
                  </td>
                  <td>
                    <textarea
                      v-model="r.customText"
                      class="cart-remark"
                      rows="2"
                      placeholder="定制物料请填写报货定制内容"
                      @blur="saveRemark(r)"
                    />
                  </td>
                  <td class="right">
                    <button class="btn btn-sm btn-danger-soft" type="button" @click="del(r)">× 删除</button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <div v-else class="empty cart-empty">
            <b>购物车为空</b>
            <p>点击「继续添加商品」前往我要报货挑选需要的品牌物料</p>
            <button class="btn btn-primary" type="button" @click="goShop">+ 继续添加商品</button>
          </div>
        </div>
      </section>

      <section class="card">
        <div class="card-head">
          <div>
            <h3>需求信息</h3>
            <div class="desc">
              {{ fixed ? '门店报货 · 自动带出当前登录人与所属门店' : '市场部报货 · 选择门店与店老板' }}
            </div>
          </div>
        </div>
        <div class="card-body">
          <div class="req-grid">
            <div class="fld">
              <label>需求人</label>
              <input v-if="fixed" :value="reqForm.owner" disabled />
              <select v-else v-model="reqForm.owner">
                <option value="">请选择需求人</option>
                <option v-for="o in ownerOptions" :key="o" :value="o">{{ o }}</option>
              </select>
            </div>
            <div class="fld">
              <label>门店（店号 + 店名）</label>
              <input
                v-if="fixed"
                :value="reqForm.storeNo ? reqForm.storeNo + ' · ' + (currentStore?.storeName || '') : ''"
                disabled
              />
              <select v-else v-model="reqForm.storeNo" @change="onStoreChange">
                <option value="">请选择门店</option>
                <option v-for="s in requisition.stores" :key="s.storeNo" :value="s.storeNo">
                  {{ s.storeNo }} · {{ s.storeName }}
                </option>
              </select>
            </div>
            <div class="fld">
              <label>到店日期 *</label>
              <input v-model="reqForm.arrive" type="date" />
            </div>
            <div class="fld">
              <label>需求类型</label>
              <input value="通用物料报货" disabled />
            </div>
          </div>
          <div class="fld full">
            <label>订单备注</label>
            <textarea v-model="reqForm.remark" rows="2" placeholder="如：物料需在到店日期前 2 天送达，包装按楼层分箱" />
          </div>
        </div>
      </section>
    </div>

    <div class="footbar">
      <button class="btn btn-ghost btn-sm" type="button" @click="toggleAll">
        {{ allSelected ? '取消全选' : '全选' }}
      </button>
      <button class="btn btn-danger btn-sm" type="button" :disabled="!selectedIds.length" @click="batchDel">
        批量删除
      </button>
      <button class="btn btn-primary btn-sm" type="button" @click="goShop">+ 继续添加商品</button>
      <span class="fee-line">
        材料费 {{ money(materialFee) }} + 运费
        <b>{{ money(shipFee) }}</b>
        <span class="fee-hint">（材料费＜¥35 收 ¥13，满 ¥35 免运费）</span>
        · 合计 <b class="total">{{ money(totalFee) }}</b> · <span>{{ qtySum }}</span> 件
      </span>
      <button class="btn btn-primary" type="button" :disabled="!rows.length || submitting" @click="submit">
        {{ submitting ? '生成中...' : '生成订单' }}
      </button>
    </div>

    <div v-if="tip" class="toast">{{ tip }}</div>
  </div>
</template>

<style scoped>
.stack {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.head-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.sel-cnt {
  color: var(--muted);
  font-size: 11.5px;
}

.btn-link {
  color: var(--danger);
  font-size: 11.5px;
}

.cart-table {
  min-width: 960px;
}

.th-chk {
  width: 34px;
  text-align: center;
}

.th-chk input {
  accent-color: var(--brand);
  width: 13px;
  height: 13px;
  cursor: pointer;
}

.sel-row {
  background: var(--brand-pale2);
}

.pic-th {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 6px;
  background: var(--brand-pale2);
  overflow: hidden;
}

.pic-th img {
  width: 28px;
  height: 28px;
  object-fit: cover;
}

.pic-th .p {
  color: var(--brand);
  font-size: 10px;
}

.strong {
  font-weight: 600;
  color: var(--t2);
}

.meta {
  font-size: 10px;
  color: var(--muted2);
  margin-top: 3px;
}

.custom-tag {
  margin-left: 4px;
  color: #a8762a;
  font-weight: 600;
}

.nowrap {
  white-space: nowrap;
}

.center {
  text-align: center;
}

.right {
  text-align: right;
}

.price {
  color: var(--brand);
  font-weight: 600;
}

.muted {
  color: var(--muted);
  font-size: 10.5px;
}

.qty {
  display: inline-flex;
  align-items: center;
  gap: 0;
  border: 1px solid var(--line);
  border-radius: 7px;
  overflow: hidden;
}

.qty button {
  width: 26px;
  height: 28px;
  background: #f7faf8;
  color: var(--t2);
  font-size: 15px;
}

.qty span {
  width: 36px;
  text-align: center;
  font-size: 12px;
  color: var(--t2);
}

.file-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 8px;
  border-radius: 5px;
  background: var(--brand-pale);
  color: var(--brand);
  font-size: 11px;
}

.file-thumb {
  width: 22px;
  height: 22px;
  object-fit: cover;
  border-radius: 4px;
  border: 1px solid var(--line);
}

.cart-remark {
  width: 100%;
  min-width: 150px;
  padding: 6px 8px;
  border: 1px solid var(--line);
  border-radius: 6px;
  font-size: 11.5px;
  font-family: inherit;
  resize: vertical;
}

.cart-remark:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.btn-danger-soft {
  border: 1px solid #f0d3ce;
  background: #fff;
  color: var(--danger);
}

.btn-danger-soft:hover {
  background: var(--danger-bg);
}

.cart-empty {
  padding: 50px 0;
}

.cart-empty b {
  display: block;
  font-size: 14px;
  color: var(--t2);
  margin-bottom: 6px;
}

.cart-empty p {
  margin: 0 0 14px;
  color: var(--muted);
  font-size: 12px;
}

.req-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px 16px;
}

.fld {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.fld.full {
  margin-top: 14px;
}

.fld > label {
  color: var(--t3);
  font-size: 11.5px;
}

.fld input,
.fld select,
.fld textarea {
  height: 34px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
  font-size: 12.5px;
  color: var(--t2);
  font-family: inherit;
}

.fld textarea {
  height: auto;
  padding: 8px 10px;
  resize: vertical;
}

.fld input:disabled {
  background: #f5f8f6;
  color: var(--muted);
}

.fld input:focus,
.fld select:focus,
.fld textarea:focus {
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.footbar {
  position: sticky;
  bottom: 0;
  z-index: 30;
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 16px;
  padding: 12px 16px;
  border: 1px solid var(--line);
  border-radius: var(--r-l);
  background: #fff;
  box-shadow: 0 -8px 24px -16px rgba(20, 84, 58, 0.3);
}

.fee-line {
  margin-left: auto;
  color: var(--muted);
  font-size: 12px;
}

.fee-line b {
  color: var(--t2);
}

.fee-hint {
  color: var(--muted2);
  font-size: 10.5px;
}

.total {
  font-size: 18px;
  color: var(--brand);
}

.btn-danger {
  background: var(--danger);
  color: #fff;
}

.btn-danger:hover:not(:disabled) {
  background: #9c3a34;
}

.toast {
  position: fixed;
  top: 76px;
  left: 50%;
  z-index: 300;
  transform: translateX(-50%);
  padding: 8px 16px;
  border-radius: 8px;
  background: #1f2e27;
  color: #fff;
  font-size: 12px;
  box-shadow: 0 8px 20px -8px rgba(0, 0, 0, 0.45);
}
</style>
