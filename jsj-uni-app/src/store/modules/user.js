import { defineStore } from 'pinia'
import { getToken, setToken, clearAuth, getUserInfo, setUserInfo } from '@/utils/auth'
import { phoneLogin, getCurrentUser, logout as logoutApi } from '@/api/auth'
import { connect as connectIm, disconnect as disconnectIm } from '@/utils/websocket'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken(),
    userInfo: getUserInfo()
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    nickname: (state) => state.userInfo?.nickname || ''
  },

  actions: {
    async login(phone, code) {
      const res = await phoneLogin(phone, code)
      this.token = res.token
      this.userInfo = res
      setToken(res.token)
      setUserInfo(res)
      // 登录成功建立 IM 长连接
      try { connectIm() } catch (e) { /* ignore */ }
      return res
    },

    async fetchUser() {
      const res = await getCurrentUser()
      this.userInfo = res
      setUserInfo(res)
    },

    async logout() {
      try { await logoutApi() } catch (e) { /* ignore */ }
      try { disconnectIm() } catch (e) { /* ignore */ }
      this.token = ''
      this.userInfo = null
      clearAuth()
      uni.reLaunch({ url: '/pages/login/index' })
    },

    /**
     * 应用启动时调用：若已有本地 token，尝试拉当前用户并建立 IM 连接
     */
    async bootstrap() {
      if (!this.token) return
      try {
        await this.fetchUser()
        connectIm()
      } catch (e) {
        // 拉用户失败（可能 token 过期），request.js 已处理跳转
      }
    }
  }
})
