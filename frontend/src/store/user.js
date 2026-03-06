import { defineStore } from 'pinia'
import { login, logout, getUserInfo } from '@/api/auth'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    userInfo: JSON.parse(localStorage.getItem('userInfo') || 'null')
  }),

  actions: {
    async login(loginForm) {
      const res = await login(loginForm)
      const data = res.data || res
      this.token = data.token
      localStorage.setItem('token', data.token)
      this.userInfo = {
        id: data.id,
        username: data.username,
        realName: data.realName,
        avatar: data.avatar,
        roles: data.roles || ['admin']
      }
      localStorage.setItem('userInfo', JSON.stringify(this.userInfo))
      return data
    },

    async getUserInfo() {
      const res = await getUserInfo()
      this.userInfo = res.data || res
      return this.userInfo
    },

    async logout() {
      try {
        await logout()
      } catch (e) {}
      this.token = ''
      this.userInfo = null
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
    }
  }
})
