import { defineStore } from 'pinia'
import { getToken, setToken, clearAuth, getUserInfo, setUserInfo } from '@/utils/auth'
import { phoneLogin, getCurrentUser, logout as logoutApi } from '@/api/auth'
import { getProfile } from '@/api/user'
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
    nickname: (state) => state.userInfo?.nickname || '',
    avatar: (state) => state.userInfo?.avatar || ''
  },

  actions: {
    /**
     * 清除内存中的登录状态（401 统一处理 / 退出登录时调用）
     */
    resetState() {
      this.token = ''
      this.userInfo = null
    },

    /**
     * 应用最新个人资料到 Pinia 与本地存储（整份替换，避免旧账号字段残留）
     */
    setProfile(profile) {
      if (!profile || typeof profile !== 'object') return
      this.userInfo = { ...profile }
      setUserInfo(this.userInfo)
    },

    async login(phone, code) {
      const res = await phoneLogin(phone, code)
      if (!res || !res.token) {
        throw { msg: '登录失败，请稍后重试' }
      }
      // 登录前先断开可能残留的旧账号 IM 连接
      try { disconnectIm() } catch (e) { /* ignore */ }
      this.token = res.token
      setToken(res.token)
      this.setProfile({
        userId: res.userId,
        nickname: res.nickname,
        avatar: res.avatar
      })
      // 登录成功建立 IM 长连接
      try { connectIm() } catch (e) { /* ignore */ }
      return res
    },

    /**
     * 拉取当前登录用户信息；若请求期间登录身份已变化（重新登录/退出/401 清理），丢弃旧响应
     */
    async fetchUser() {
      const requestToken = this.token || getToken()
      if (!requestToken) return null
      const res = await getCurrentUser()
      if (this.token !== requestToken || getToken() !== requestToken) {
        return null
      }
      if (res) {
        this.setProfile(res)
      }
      return res
    },

    /**
     * 刷新个人中心资料（C15），带登录身份变化保护
     */
    async refreshProfile() {
      const requestToken = this.token || getToken()
      if (!requestToken) return null
      const res = await getProfile()
      if (this.token !== requestToken || getToken() !== requestToken) {
        return null
      }
      if (res) {
        this.setProfile(res)
      }
      return res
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
        // 清理本地 Token、用户信息及按账号隔离的缓存（含待确认订单请求）
        clearAuth()
        uni.reLaunch({ url: '/pages/login/index' })
      } finally {
        this.loggingOut = false
      }
    },

    /**
     * 应用启动时调用：若已有本地 token，向后端校验当前登录会话并同步最新用户资料
     */
    async bootstrap() {
      const token = this.token || getToken()
      if (!token) return
      if (this.token !== token) {
        this.token = token
      }
      try {
        const res = await this.fetchUser()
        // 仅当仍为同一登录身份时建立 IM 连接，避免旧会话异步结果影响新账号
        if (res && this.token === token && getToken() === token) {
          connectIm()
        }
      } catch (e) {
        // 会话失效时 request.js 统一清理本地登录态并跳转登录页；网络异常保留本地状态
      }
    }
  }
})
