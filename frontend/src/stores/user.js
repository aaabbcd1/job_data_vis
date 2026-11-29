import { defineStore } from 'pinia'
import { login as loginApi, refresh as refreshApi } from '@/api/auth'

const STORAGE_KEY = 'jobinsight_user'

export const useUserStore = defineStore('user', {
  state: () => ({
    accessToken: '',
    refreshToken: '',
    role: '',
    nickname: ''
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.accessToken),
    isAdmin: (state) => state.role === 'ADMIN'
  },
  actions: {
    async login(form) {
      const data = await loginApi(form)
      this.accessToken = data.accessToken
      this.refreshToken = data.refreshToken
      this.role = data.role
      this.nickname = data.nickname
      this.persist()
      return data
    },
    async refresh() {
      if (!this.refreshToken) throw new Error('no refresh token')
      const data = await refreshApi({ refreshToken: this.refreshToken })
      this.accessToken = data.accessToken
      this.refreshToken = data.refreshToken
      this.persist()
    },
    logout() {
      this.$reset()
      localStorage.removeItem(STORAGE_KEY)
    },
    persist() {
      localStorage.setItem(STORAGE_KEY, JSON.stringify({
        accessToken: this.accessToken,
        refreshToken: this.refreshToken,
        role: this.role,
        nickname: this.nickname
      }))
    },
    hydrate() {
      const raw = localStorage.getItem(STORAGE_KEY)
      if (!raw) return
      try {
        this.$patch(JSON.parse(raw))
      } catch {
        localStorage.removeItem(STORAGE_KEY)
      }
    }
  }
})
