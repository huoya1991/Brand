<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const menu = computed(() => auth.menus.find(item => item.path === route.path))
const isReadonly = computed(() => menu.value?.permLevel === 'view')
</script>

<template>
  <div>
    <div class="page-head">
      <div class="page-title">
        <i />
        <div>
          <h1>{{ menu?.menuName || '功能页面' }}</h1>
          <div class="page-sub">路由 {{ route.path }}</div>
        </div>
      </div>
      <span class="tag" :class="{ 'tag-gray': isReadonly }">
        {{ isReadonly ? '仅查看' : '可操作' }}
      </span>
    </div>

    <section class="card">
      <div class="card-head">
        <div>
          <h3>{{ menu?.menuName || '功能页面' }}</h3>
          <div class="desc">模块建设中</div>
        </div>
      </div>
      <div class="card-body">
        <div class="placeholder">
          <p>该模块页面尚未开发，当前为骨架占位页。</p>
          <p class="hint">页面将沿用统一的页头、筛选栏与卡片式内容布局。</p>
          <button class="btn btn-ghost btn-sm" type="button" @click="router.push('/dashboard')">
            返回数据看板
          </button>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.placeholder {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 10px;
  padding: 28px 8px;
}

.placeholder p {
  margin: 0;
  color: var(--t3);
  font-size: 12.5px;
}

.placeholder .hint {
  color: var(--muted);
  font-size: 11.5px;
}
</style>
