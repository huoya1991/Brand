<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import AppIcon from '@/components/AppIcon.vue'
import type { MenuNode } from '@/types'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const GROUP_DEFS = [
  { name: '工作台与订单', paths: ['/dashboard', '/todo', '/orders', '/notices'] },
  { name: '报货入口', paths: ['/shop', '/cart'] },
  { name: '商品与供应商', paths: ['/materials', '/packages', '/suppliers', '/rating'] },
  { name: '对账结算', paths: ['/recon'] },
  { name: '门店与文件', paths: ['/stores', '/dishes', '/tags', '/files'] },
  { name: '系统管理', paths: ['/system/users', '/system/depts', '/system/roles', '/system/menus'] }
]

const ICON_BY_PATH: Record<string, string> = {
  '/dashboard': 'dashboard',
  '/todo': 'todo',
  '/orders': 'orders',
  '/notices': 'notice',
  '/shop': 'shop',
  '/cart': 'cart',
  '/materials': 'materials',
  '/packages': 'packages',
  '/suppliers': 'suppliers',
  '/rating': 'rating',
  '/recon': 'recon',
  '/stores': 'stores',
  '/dishes': 'dishes',
  '/tags': 'tags',
  '/files': 'files',
  '/system/users': 'user',
  '/system/depts': 'stores',
  '/system/roles': 'user',
  '/system/menus': 'menu'
}

const sidebarCollapsed = ref(false)
const closedGroups = ref<Record<string, boolean>>({})
const keyword = ref('')
const userMenuOpen = ref(false)
const tip = ref('')

const filteredMenus = computed(() => {
  const key = keyword.value.trim().toLowerCase()
  if (!key) {
    return auth.menus
  }
  return auth.menus.filter(item => item.menuName.toLowerCase().includes(key))
})

const groups = computed(() => {
  return GROUP_DEFS.map(def => ({
    name: def.name,
    items: filteredMenus.value.filter(item => def.paths.includes(item.path))
  })).filter(group => group.items.length > 0)
})

const avatarText = computed(() => (auth.user?.realName || auth.user?.username || '?').slice(0, 1))

const orgText = computed(() => {
  if (auth.user?.storeNo) {
    return `门店 ${auth.user.storeNo}`
  }
  return auth.user?.roleName ?? ''
})

function iconOf(menu: MenuNode) {
  return ICON_BY_PATH[menu.path] ?? 'files'
}

function go(menu: MenuNode) {
  if (route.path !== menu.path) {
    router.push(menu.path)
  }
}

function toggleGroup(name: string) {
  closedGroups.value[name] = !closedGroups.value[name]
}

function showTip(text: string) {
  tip.value = text
  window.setTimeout(() => {
    tip.value = ''
  }, 1800)
}

function onLogout() {
  userMenuOpen.value = false
  auth.logout()
  router.replace('/login')
}

function onDocumentClick() {
  userMenuOpen.value = false
}

onMounted(() => document.addEventListener('click', onDocumentClick))
onBeforeUnmount(() => document.removeEventListener('click', onDocumentClick))
</script>

<template>
  <div class="app">
    <header class="topbar">
      <div class="brand">
        <div class="brand-mark">老乡鸡</div>
        <div class="brand-div" />
        <div class="brand-txt">
          <b>老乡鸡品牌物料管理系统</b>
          <span>LAUSANJEE · BRAND MATERIAL SYSTEM</span>
        </div>
      </div>

      <div class="top-right">
        <div class="searchbox">
          <AppIcon name="search" :size="14" />
          <input v-model="keyword" type="text" placeholder="搜索菜单" />
        </div>

        <button class="icon-btn" type="button" title="消息通知" @click="showTip('暂无新消息')">
          <AppIcon name="bell" :size="17" />
        </button>

        <div class="role-switch">
          <button
            class="role-trigger"
            type="button"
            @click.stop="userMenuOpen = !userMenuOpen"
          >
            <span class="avatar">{{ avatarText }}</span>
            <span class="role-info">
              <span class="role-name">
                <span>{{ auth.user?.realName || auth.user?.username }}</span>
                <span class="role-chip">{{ auth.user?.roleName }}</span>
              </span>
              <span class="role-org">{{ orgText }}</span>
            </span>
            <AppIcon name="chevron" :size="12" class="caret" />
          </button>

          <div v-if="userMenuOpen" class="role-menu" @click.stop>
            <div class="role-menu-head">
              <b>当前账号</b>
              <span>{{ auth.user?.username }}</span>
            </div>
            <div class="role-meta">
              <span>数据范围</span>
              <b>{{ auth.user?.dataScope }}</b>
            </div>
            <button class="role-action" type="button" @click="onLogout">
              <AppIcon name="logout" :size="14" />
              退出登录
            </button>
          </div>
        </div>
      </div>
    </header>

    <div class="body">
      <nav class="sidebar" :class="{ collapsed: sidebarCollapsed }">
        <button class="nav-toggle" type="button" @click="sidebarCollapsed = !sidebarCollapsed">
          <AppIcon name="menu" :size="14" />
          <span class="nt-label">收起菜单</span>
        </button>

        <div v-for="group in groups" :key="group.name" class="nav-group" :class="{ closed: closedGroups[group.name] }">
          <button class="nav-group-label" type="button" @click="toggleGroup(group.name)">
            <span class="ng-txt">{{ group.name }}</span>
            <span class="ng-sum">{{ group.items.length }}</span>
            <AppIcon name="chevron" :size="12" class="ng-caret" />
          </button>

          <div class="nav-items">
            <button
              v-for="menu in group.items"
              :key="menu.id"
              class="nav-item"
              :class="{ active: route.path === menu.path }"
              type="button"
              :title="menu.menuName"
              @click="go(menu)"
            >
              <AppIcon :name="iconOf(menu)" :size="16" />
              <span>{{ menu.menuName }}</span>
              <span v-if="menu.permLevel === 'view'" class="nav-readonly">只读</span>
            </button>
          </div>
        </div>

        <div v-if="groups.length === 0" class="nav-empty">没有匹配的菜单</div>

        <div class="sidebar-foot">
          当前角色 <b>{{ auth.user?.roleName }}</b><br />
          可见菜单 {{ auth.menus.length }}
        </div>
      </nav>

      <main class="main">
        <router-view />
      </main>
    </div>

    <div v-if="tip" class="toast">{{ tip }}</div>
  </div>
</template>

<style scoped>
.app {
  display: flex;
  flex-direction: column;
  height: 100vh;
  min-width: 1100px;
}

/* 顶栏 */
.topbar {
  position: relative;
  z-index: 60;
  display: flex;
  align-items: center;
  gap: 16px;
  height: 64px;
  flex: 0 0 64px;
  padding: 0 24px;
  background: #fff;
  border-bottom: 1px solid var(--line);
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  flex: 0 0 auto;
}

.brand-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: var(--brand);
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.5px;
  line-height: 1.1;
  text-align: center;
  padding: 0 3px;
}

.brand-div {
  width: 1px;
  height: 26px;
  background: var(--line);
}

.brand-txt {
  display: flex;
  flex-direction: column;
}

.brand-txt b {
  font-size: 15px;
  font-weight: 700;
  color: var(--t1);
  letter-spacing: 0.2px;
  line-height: 1.25;
}

.brand-txt span {
  color: var(--muted2);
  font-size: 8.5px;
  font-weight: 500;
  letter-spacing: 0.9px;
}

.top-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 12px;
}

.searchbox {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 220px;
  height: 36px;
  padding: 0 12px;
  border: 1px solid transparent;
  border-radius: 8px;
  background: #f4f9f6;
  color: var(--muted2);
  transition: 0.16s;
}

.searchbox:focus-within {
  background: #fff;
  border-color: var(--brand-mid);
  box-shadow: 0 0 0 3px rgba(63, 153, 112, 0.12);
}

.searchbox input {
  width: 100%;
  border: none;
  background: none;
  font-size: 12.5px;
  color: var(--t2);
}

.searchbox input::placeholder {
  color: var(--muted2);
}

.icon-btn {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border-radius: 8px;
  background: #f4f9f6;
  color: #4e5f55;
  transition: 0.16s;
}

.icon-btn:hover {
  background: var(--brand-pale);
}

/* 角色切换 */
.role-switch {
  position: relative;
}

.role-trigger {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 5px 9px 5px 7px;
  border: 1px solid #c7ded1;
  border-radius: 10px;
  background: var(--brand-pale2);
  transition: 0.16s;
}

.role-trigger:hover {
  background: var(--brand-pale);
  border-color: var(--brand-mid);
}

.avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  flex: 0 0 30px;
  border-radius: 50%;
  background: var(--brand);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
}

.role-info {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
  text-align: left;
}

.role-name {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  font-weight: 600;
  color: var(--t2);
}

.role-chip {
  padding: 0 5px;
  border-radius: 4px;
  background: var(--brand-light);
  color: var(--brand);
  font-size: 9px;
  font-weight: 500;
  line-height: 15px;
}

.role-org {
  color: var(--muted);
  font-size: 10px;
}

.caret {
  color: var(--muted);
}

.role-menu {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  width: 240px;
  padding: 8px;
  border: 1px solid var(--line);
  border-radius: var(--r-l);
  background: #fff;
  box-shadow: 0 16px 40px -12px rgba(20, 84, 58, 0.28);
}

.role-menu-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 8px 8px;
}

.role-menu-head b {
  font-size: 12.5px;
}

.role-menu-head span {
  color: var(--muted2);
  font-size: 10px;
}

.role-meta {
  display: flex;
  justify-content: space-between;
  padding: 6px 8px;
  border-top: 1px solid var(--line-2);
  color: var(--muted);
  font-size: 11px;
}

.role-meta b {
  color: var(--t3);
  font-weight: 500;
}

.role-action {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  margin-top: 6px;
  padding: 8px;
  border-radius: 8px;
  color: var(--danger);
  font-size: 12px;
}

.role-action:hover {
  background: var(--danger-bg);
}

/* 主体 */
.body {
  display: flex;
  flex: 1;
  min-height: 0;
}

/* 侧栏 */
.sidebar {
  display: flex;
  flex-direction: column;
  width: 236px;
  flex: 0 0 236px;
  padding: 12px;
  overflow-x: hidden;
  overflow-y: auto;
  background: #fff;
  border-right: 1px solid var(--line);
  transition: width 0.18s ease, flex-basis 0.18s ease, padding 0.18s ease;
}

.nav-toggle {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 0 0 auto;
  height: 30px;
  margin-bottom: 4px;
  padding: 0 10px;
  border-radius: 7px;
  color: var(--muted2);
  font-size: 10.5px;
  font-weight: 500;
  letter-spacing: 0.3px;
  transition: 0.14s;
}

.nav-toggle:hover {
  background: #f5faf7;
  color: var(--brand);
}

.nt-label {
  flex: 1;
  text-align: left;
}

.nav-group {
  margin-bottom: 2px;
}

.nav-group-label {
  display: flex;
  align-items: center;
  gap: 6px;
  width: 100%;
  padding: 9px 8px 5px 12px;
  border-radius: 6px;
  color: var(--muted2);
  font-size: 10.5px;
  font-weight: 500;
  letter-spacing: 0.2px;
  text-align: left;
  transition: 0.14s;
}

.nav-group-label:hover {
  background: #f5faf7;
  color: var(--brand);
}

.ng-txt {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ng-sum {
  display: none;
  align-items: center;
  justify-content: center;
  min-width: 14px;
  height: 14px;
  padding: 0 4px;
  border-radius: 7px;
  background: var(--brand-light);
  color: var(--brand);
  font-size: 8.5px;
  font-weight: 700;
}

.ng-caret {
  flex: 0 0 12px;
  opacity: 0.52;
  transform: rotate(90deg);
  transition: transform 0.2s ease, opacity 0.14s;
}

.nav-group.closed .ng-caret {
  transform: rotate(0);
  opacity: 0.6;
}

.nav-group.closed .ng-sum {
  display: flex;
}

.nav-items {
  overflow: hidden;
  max-height: 300px;
  transition: max-height 0.22s ease;
}

.nav-group.closed .nav-items {
  max-height: 0;
}

.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  height: 36px;
  padding: 0 12px;
  border-radius: 8px;
  color: var(--t3);
  font-size: 12.5px;
  text-align: left;
  transition: 0.14s;
}

.nav-item:hover {
  background: #f5faf7;
}

.nav-item.active {
  background: var(--brand-pale);
  color: var(--brand);
  font-weight: 600;
}

.nav-readonly {
  margin-left: auto;
  padding: 0 5px;
  border: 1px solid var(--line);
  border-radius: 3px;
  color: var(--muted2);
  font-size: 8.5px;
  line-height: 14px;
}

.nav-empty {
  padding: 24px 12px;
  color: var(--muted2);
  font-size: 11.5px;
  text-align: center;
}

.sidebar-foot {
  margin-top: auto;
  padding: 10px 12px 2px;
  border-top: 1px solid var(--line-2);
  color: var(--muted2);
  font-size: 10px;
  line-height: 1.7;
}

.sidebar-foot b {
  color: var(--brand);
  font-weight: 600;
}

/* 收起态 */
.sidebar.collapsed {
  width: 62px;
  flex: 0 0 62px;
  padding: 10px 8px;
}

.sidebar.collapsed .nav-toggle {
  width: 30px;
  height: 30px;
  margin: 2px auto 10px;
  padding: 0;
  border-radius: 8px;
  background: #f4f9f6;
  color: var(--brand);
  justify-content: center;
}

.sidebar.collapsed .nt-label {
  display: none;
}

.sidebar.collapsed .nav-group-label {
  height: 26px;
  margin: 0;
  padding: 0;
  font-size: 0;
  color: transparent;
}

.sidebar.collapsed .nav-group-label::before {
  content: '';
  position: absolute;
  left: 5px;
  right: 5px;
  height: 1px;
  background: var(--line-2);
}

.sidebar.collapsed .nav-group-label {
  position: relative;
}

.sidebar.collapsed .ng-caret,
.sidebar.collapsed .ng-sum {
  display: none;
}

.sidebar.collapsed .nav-items {
  max-height: none;
}

.sidebar.collapsed .nav-item {
  justify-content: center;
  gap: 0;
  padding: 0;
  height: 40px;
}

.sidebar.collapsed .nav-item > span {
  display: none;
}

.sidebar.collapsed .sidebar-foot {
  display: none;
}

/* 主内容 */
.main {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  padding: 20px 24px 28px;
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
