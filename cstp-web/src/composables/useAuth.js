import { ref, computed } from 'vue'

const TOKEN_KEY = 'cstp_token'
const PROFILE_KEY = 'cstp_profile'

// 模块级单例：各组件共享同一份响应式登录态
const token = ref(localStorage.getItem(TOKEN_KEY) || '')
const profile = ref(JSON.parse(localStorage.getItem(PROFILE_KEY) || 'null'))

export function useAuth() {
  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => profile.value && profile.value.role === 1)

  function setSession(t, p) {
    token.value = t
    profile.value = p || null
    localStorage.setItem(TOKEN_KEY, t)
    if (p) localStorage.setItem(PROFILE_KEY, JSON.stringify(p))
    else localStorage.removeItem(PROFILE_KEY)
  }

  function clearSession() {
    token.value = ''
    profile.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(PROFILE_KEY)
  }

  return { token, profile, isLoggedIn, isAdmin, setSession, clearSession }
}
