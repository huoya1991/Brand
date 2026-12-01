<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import AppIcon from '@/components/AppIcon.vue'

const auth = useAuthStore()
const router = useRouter()

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric',
  month: 'long',
  day: 'numeric',
  weekday: 'long'
})

const editableCount = computed(() => auth.menus.filter(item => item.permLevel === 'edit').length)
const readonlyCount = computed(() => auth.menus.filter(item => item.permLevel === 'view').length)
const quickMenus = computed(() => auth.menus.filter(item => item.path !== '/dashboard').slice(0, 8))

const kpis = computed(() => [
  { name: '可见菜单', value: auth.menus.length, unit: '个', tag: '已授权', type: 'up' },
  { name: '操作权限', value: auth.perms.length, unit: '项', tag: '按钮级', type: 'up' },
  { name: '可操作菜单', value: editableCount.value, unit: '个', tag: '可编辑', type: 'up' },
  { name: '只读菜单', value: readonlyCount.value, unit: '个', tag: '仅查看', type: 'flat' }
])
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>数据看板</h1>
          <div class="page-sub">{{ today }}</div>
        </div>
      </div>
    </div>

    <section class="hero">
      <div class="hero-l">
        <div class="hero-hello">
          <h2>{{ auth.user?.realName || auth.user?.username }}，欢迎回来</h2>
          <span class="hero-tag">{{ auth.user?.roleName }}</span>
        </div>
        <div class="hero-sub">
          通用物料报货全流程已接入，当前可访问 {{ auth.menus.length }} 个菜单。
        </div>
      </div>
      <div class="hero-stats">
        <div class="hero-stat">
          <b>{{ auth.menus.length }}</b>
          <span>可见菜单</span>
        </div>
        <div class="hero-stat">
          <b>{{ auth.perms.length }}</b>
          <span>操作权限</span>
        </div>
        <div class="hero-stat">
          <b>{{ editableCount }}</b>
          <span>可操作</span>
        </div>
      </div>
      <div class="hero-actions">
        <button class="btn btn-ghost btn-sm" type="button" @click="router.push('/todo')">我的待办</button>
        <button class="btn btn-primary btn-sm" type="button" @click="router.push('/shop')">去报货</button>
      </div>
    </section>

    <div class="kpi-row">
      <div v-for="kpi in kpis" :key="kpi.name" class="kpi">
        <div class="kpi-top">
          <span class="kpi-name">{{ kpi.name }}</span>
          <span class="kpi-chg" :class="kpi.type">{{ kpi.tag }}</span>
        </div>
        <div class="kpi-val">
          <b>{{ kpi.value }}</b>
          <span>{{ kpi.unit }}</span>
        </div>
      </div>
    </div>

    <div class="notice-bar">
      <span class="lb">系统提示</span>
      <p>当前为前端骨架阶段：登录、路由守卫、动态菜单已接入真实接口，业务页面将按模块逐步上线。</p>
      <time>v1.0 骨架</time>
    </div>

    <section class="card">
      <div class="card-head">
        <div>
          <h3>快捷入口</h3>
          <div class="desc">按当前角色权限展示可访问菜单</div>
        </div>
        <span class="tag">共 {{ quickMenus.length }} 个</span>
      </div>
      <div class="card-body">
        <div v-if="quickMenus.length" class="quick-grid">
          <button
            v-for="menu in quickMenus"
            :key="menu.id"
            class="quick-item"
            type="button"
            @click="router.push(menu.path)"
          >
            <span class="quick-icon">
              <AppIcon name="orders" :size="18" />
            </span>
            <span class="quick-body">
              <b>{{ menu.menuName }}</b>
              <small>{{ menu.permLevel === 'view' ? '仅查看' : '可操作' }}</small>
            </span>
            <AppIcon name="chevron" :size="12" class="quick-caret" />
          </button>
        </div>
        <p v-else class="empty">暂无可访问菜单，请联系管理员配置权限。</p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.hero-actions {
  position: relative;
  z-index: 1;
  display: flex;
  gap: 8px;
}

.hero-actions .btn-ghost {
  background: rgba(255, 255, 255, 0.85);
  border-color: rgba(26, 113, 72, 0.28);
  color: var(--brand);
}

.notice-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
  padding: 9px 14px;
  border: 1px solid var(--line);
  border-radius: var(--r-m);
  background: #fff;
}

.notice-bar .lb {
  flex: 0 0 auto;
  padding: 2px 7px;
  border-radius: 4px;
  background: var(--brand-pale);
  color: var(--brand);
  font-size: 10.5px;
  font-weight: 600;
}

.notice-bar p {
  flex: 1;
  overflow: hidden;
  margin: 0;
  color: var(--t3);
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-bar time {
  flex: 0 0 auto;
  color: var(--muted2);
  font-size: 10.5px;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 12px;
}

.quick-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border: 1px solid var(--line);
  border-radius: var(--r-m);
  background: #fff;
  text-align: left;
  transition: 0.15s;
}

.quick-item:hover {
  border-color: var(--brand-mid);
  background: var(--brand-pale2);
}

.quick-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  flex: 0 0 34px;
  border-radius: 8px;
  background: var(--brand-pale);
  color: var(--brand);
}

.quick-body {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
}

.quick-body b {
  overflow: hidden;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--t2);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.quick-body small {
  color: var(--muted);
  font-size: 10.5px;
}

.quick-caret {
  color: var(--muted2);
  transform: rotate(-90deg);
}
</style>
