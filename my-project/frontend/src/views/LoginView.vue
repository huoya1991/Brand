<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const form = reactive({ username: '', password: '' })
const loading = ref(false)
const error = ref('')

async function onSubmit() {
  if (!form.username.trim() || !form.password) {
    error.value = '请输入账号和密码'
    return
  }
  loading.value = true
  error.value = ''
  try {
    await auth.login(form.username.trim(), form.password)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
    await router.replace(redirect)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '登录失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <section class="brand-panel">
      <div class="brand-top">
        <span class="brand-mark">老乡鸡</span>
        <span class="brand-en">LAUSANJEE</span>
      </div>
      <h1>老乡鸡品牌物料管理系统</h1>
      <p class="slogan">通用物料报货 · 从门店申请到对账开票的全流程线上化</p>
      <ul class="feature-list">
        <li>门店报货与推荐包整包下单</li>
        <li>供应商生产、发货与门店签收</li>
        <li>设计部、媒介采购部与财务协同对账</li>
      </ul>
      <div class="decor" />
    </section>

    <section class="form-panel">
      <div class="form-card">
        <div class="form-head">
          <h2>账号登录</h2>
          <p>请使用企业分配的账号登录系统</p>
        </div>

        <form @submit.prevent="onSubmit">
          <div class="field">
            <label for="username">账号</label>
            <input id="username" v-model="form.username" autocomplete="username" placeholder="请输入账号" />
          </div>
          <div class="field">
            <label for="password">密码</label>
            <input
              id="password"
              v-model="form.password"
              type="password"
              autocomplete="current-password"
              placeholder="请输入密码"
            />
          </div>
          <div v-if="error" class="form-error">{{ error }}</div>
          <button class="btn btn-primary submit" type="submit" :disabled="loading">
            {{ loading ? '登录中...' : '登 录' }}
          </button>
        </form>

        <p class="foot">建议使用 Chrome / Edge 浏览器访问</p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login-page {
  display: flex;
  min-height: 100%;
  background: var(--bg);
}

.brand-panel {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: center;
  width: 46%;
  max-width: 640px;
  overflow: hidden;
  padding: 56px 64px;
  background: linear-gradient(150deg, #1a7148 0%, #14543a 58%, #0f4430 100%);
  color: #fff;
}

.brand-top {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 36px;
}

.brand-mark {
  padding: 4px 9px;
  border-radius: 5px;
  background: rgba(255, 255, 255, 0.16);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 1px;
}

.brand-en {
  color: rgba(255, 255, 255, 0.62);
  font-size: 10px;
  letter-spacing: 3px;
}

.brand-panel h1 {
  margin: 0 0 14px;
  font-size: 30px;
  font-weight: 700;
  line-height: 1.35;
  letter-spacing: 0.5px;
}

.slogan {
  margin: 0 0 34px;
  color: rgba(255, 255, 255, 0.72);
  font-size: 13px;
  line-height: 1.8;
}

.feature-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.feature-list li {
  position: relative;
  padding-left: 18px;
  color: rgba(255, 255, 255, 0.86);
  font-size: 12.5px;
}

.feature-list li::before {
  content: '';
  position: absolute;
  top: 7px;
  left: 0;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #8fd0ac;
}

.decor {
  position: absolute;
  right: -120px;
  bottom: -120px;
  width: 360px;
  height: 360px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 50%;
}

.decor::after {
  content: '';
  position: absolute;
  top: 60px;
  left: 60px;
  width: 240px;
  height: 240px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 50%;
}

.form-panel {
  display: flex;
  flex: 1;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
}

.form-card {
  width: 360px;
  padding: 32px;
  border: 1px solid var(--line);
  border-radius: var(--r-l);
  background: #fff;
  box-shadow: var(--sh);
}

.form-head {
  margin-bottom: 24px;
}

.form-head h2 {
  margin: 0 0 6px;
  font-size: 20px;
  font-weight: 700;
  color: var(--t1);
}

.form-head p {
  margin: 0;
  color: var(--muted);
  font-size: 12px;
}

.submit {
  width: 100%;
  height: 42px;
  margin-top: 4px;
  font-size: 14px;
  letter-spacing: 3px;
}

.foot {
  margin: 18px 0 0;
  color: var(--muted2);
  font-size: 10.5px;
  text-align: center;
}

@media (max-width: 900px) {
  .brand-panel {
    display: none;
  }
}
</style>
