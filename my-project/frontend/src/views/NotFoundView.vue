<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <div class="not-found">
    <div class="code">404</div>
    <p>页面不存在或已被移除</p>
    <button class="btn btn-primary" type="button" @click="router.replace('/dashboard')">返回数据看板</button>
  </div>
</template>

<style scoped>
.not-found {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  height: 100%;
  background: var(--bg);
}

.code {
  color: var(--brand);
  font-size: 64px;
  font-weight: 700;
  letter-spacing: 2px;
}

p {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
}
</style>
