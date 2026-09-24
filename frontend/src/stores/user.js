import { defineStore } from 'pinia'
import { login as apiLogin, logout as apiLogout, getUserInfo } from '@/api/auth'
import { getAccessToken, setTokens, clearTokens } from '@/api/request'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getAccessToken() || '',
    userInfo: null
  }),
  getters: {
    roles: (s) => s.userInfo?.roles || [],
    perms: (s) => s.userInfo?.perms || [],
    routers: (s) => s.userInfo?.routers || [],
    realName: (s) => s.userInfo?.realName || s.userInfo?.username || ''
  },
  actions: {
    async login(form) {
      const { data } = await apiLogin(form)
      setTokens(data.accessToken, data.refreshToken)
      this.token = data.accessToken
    },
    async fetchUserInfo() {
      const { data } = await getUserInfo()
      this.userInfo = data
      return data
    },
    async logout() {
      try {
        await apiLogout()
      } catch (e) {
        // 忽略登出接口异常
      }
      clearTokens()
      this.token = ''
      this.userInfo = null
    }
  }
})
