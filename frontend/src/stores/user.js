import { defineStore } from 'pinia'
import { authApi } from '../api'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('hw_token') || '',
    user: JSON.parse(localStorage.getItem('hw_user') || 'null'),
    unread: 0
  }),
  getters: {
    role: (state) => state.user?.role || '',
    isLogin: (state) => !!state.token,
    displayName: (state) => state.user?.name || '未登录',
    isStudent: (state) => state.user?.role === 'STUDENT',
    isTeacher: (state) => state.user?.role === 'TEACHER',
    isAdmin: (state) => state.user?.role === 'ADMIN'
  },
  actions: {
    async login(payload) {
      const data = await authApi.login(payload)
      this.token = data.token
      this.user = data.user
      localStorage.setItem('hw_token', data.token)
      localStorage.setItem('hw_user', JSON.stringify(data.user))
      return data.user
    },
    async refreshProfile() {
      const user = await authApi.profile()
      this.user = user
      localStorage.setItem('hw_user', JSON.stringify(user))
      return user
    },
    setUnread(value) {
      this.unread = value || 0
    },
    logout() {
      this.token = ''
      this.user = null
      this.unread = 0
      localStorage.removeItem('hw_token')
      localStorage.removeItem('hw_user')
    }
  }
})
