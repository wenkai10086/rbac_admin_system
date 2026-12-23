import { defineStore } from 'pinia'
import { authApi } from '../api'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem('user') || 'null')
  } catch (e) {
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    user: readUser()
  }),
  getters: {
    roles: (state) => state.user?.roles || [],
    permissions: (state) => state.user?.permissions || [],
    isLoggedIn: (state) => !!state.token,
    displayName: (state) => state.user?.nickname || state.user?.username || ''
  },
  actions: {
    has(permission) {
      return this.permissions.includes(permission)
    },
    hasAny(permissions) {
      return permissions.some((p) => this.has(p))
    },
    saveSession(token, user) {
      this.token = token
      this.user = user
      localStorage.setItem('token', token)
      localStorage.setItem('user', JSON.stringify(user))
    },
    async login(form) {
      const res = await authApi.login(form)
      this.saveSession(res.data.token, res.data.user)
      return res.data
    },
    async refreshMe() {
      const res = await authApi.me()
      this.user = res.data
      localStorage.setItem('user', JSON.stringify(res.data))
      return res.data
    },
    async logout() {
      try {
        await authApi.logout()
      } catch (e) {
        // 即使服务端返回异常也要清理本地状态
      }
      this.clear()
    },
    clear() {
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
  }
})
