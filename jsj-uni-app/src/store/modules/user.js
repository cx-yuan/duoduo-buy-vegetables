import { defineStore } from 'pinia'
import { getToken, setToken, clearAuth, getUserInfo, setUserInfo } from '@/utils/auth'
import { phoneLogin, getCurrentUser, logout as logoutApi } from '@/api/auth'
import { connect as connectIm, disconnect as disconnectIm } from '@/utils/websocket'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken(),
    userInfo: getUserInfo(),
    // 退出登录进行中标记，避免重复触发退出流程
    loggingOut: false
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    nickname: (state) => state.userInfo?.nickname || ''
  },

  actions: {
    /**
     * 清除内存中的登录状态（401 统一处理 / 退出登录时调用）
     */
    resetState() {
      this.token = ''
      this.userInfo = null
    },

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
      // 防重复提交：退出进行中时直接忽略后续调用
      if (this.loggingOut) return
      this.loggingOut = true
      try {
        // 退出接口已设置 skipAuthHandler，Token 已失效时不会触发全局 401 跳转，避免循环 401 与重复提示
        try { await logoutApi() } catch (e) { /* ignore */ }
        try { disconnectIm() } catch (e) { /* ignore */ }
        this.resetState()
        clearAuth()
        uni.reLaunch({ url: '/pages/login/index' })
      } finally {
        this.loggingOut = false
      }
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
