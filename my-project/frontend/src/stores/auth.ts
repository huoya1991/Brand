import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchMe, login as loginApi } from '@/api/auth'
import { fetchMenus } from '@/api/system'
import { tokenStorage } from '@/api/http'
import type { MenuNode, UserInfo } from '@/types'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(tokenStorage.get())
  const user = ref<UserInfo | null>(null)
  const menus = ref<MenuNode[]>([])

  const isLoggedIn = computed(() => Boolean(token.value))
  const perms = computed(() => user.value?.perms ?? [])

  function hasPerm(code: string) {
    return perms.value.includes(code)
  }

  async function login(username: string, password: string) {
    const result = await loginApi({ username, password })
    token.value = result.token
    tokenStorage.set(result.token)
    user.value = result.user
    await loadMenus()
  }

  async function loadMenus() {
    menus.value = await fetchMenus()
  }

  async function ensureProfile() {
    if (!user.value) {
      user.value = await fetchMe()
    }
    if (menus.value.length === 0) {
      await loadMenus()
    }
  }

  function logout() {
    token.value = ''
    user.value = null
    menus.value = []
    tokenStorage.clear()
  }

  return { token, user, menus, isLoggedIn, perms, hasPerm, login, loadMenus, ensureProfile, logout }
})
