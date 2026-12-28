import { defineStore } from 'pinia'
import { getToken, setToken, clearAuth, getUserInfo, setUserInfo } from '@/utils/auth'
import { phoneLogin, getCurrentUser, logout as logoutApi } from '@/api/auth'
import { getProfile } from '@/api/user'
import { connect as connectIm, disconnect as disconnectIm } from '@/utils/websocket'

const normalizeUserId = (value) => (value === undefined || value === null || value === '' ? '' : String(value))

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken(),
    userInfo: getUserInfo(),
    // 退出登录进行中标记，避免重复触发退出流程
    loggingOut: false,
    // 登录请求序号：并发登录或退出时使旧登录响应失效
    loginSeq: 0
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    nickname: (state) => state.userInfo?.nickname || '',
    avatar: (state) => state.userInfo?.avatar || '',
    currentUserId: (state) => normalizeUserId(state.userInfo?.userId)
  },

  actions: {
    /**
     * 清除内存中的登录状态（401 统一处理 / 退出登录时调用）
     * 不删除按 userId 隔离的未确认订单暂存
     */
    resetState() {
      this.token = ''
      this.userInfo = null
    },

    /**
     * 记录当前登录身份（Token + 用户ID），供异步请求返回时校验是否仍为同一会话/同一账号
     */
    captureIdentity() {
      return {
        token: this.token || getToken(),
        userId: this.currentUserId
      }
    },

    /**
     * 校验异步响应是否仍属于发起请求时的会话与账号
     * @param {{token?: string, userId?: string}} identity 发起请求时的身份
     * @param {string|number} [responseUserId] 响应中的用户ID（可选，传入时需与身份一致）
     */
    isIdentityCurrent(identity, responseUserId) {
      if (!identity || !identity.token) return false
      if (!this.token || this.token !== identity.token || getToken() !== identity.token) return false
      const currentUserId = this.currentUserId
      if (identity.userId && currentUserId !== String(identity.userId)) return false
      const respId = normalizeUserId(responseUserId)
      if (respId) {
        if (identity.userId && respId !== String(identity.userId)) return false
        if (!identity.userId && currentUserId && respId !== currentUserId) return false
      }
      return true
    },

    /**
     * 应用最新个人资料到 Pinia 与本地存储（整份替换，避免旧账号字段残留）
     * 统一数据归属校验：必须存在当前有效会话，且不允许覆盖为其他用户ID
     */
    setProfile(profile) {
      if (!profile || typeof profile !== 'object') return false
      const currentToken = getToken()
      if (!this.token || !currentToken || this.token !== currentToken) return false
      const incomingId = normalizeUserId(profile.userId)
      if (!incomingId) return false
      const currentId = this.currentUserId
      if (currentId && currentId !== incomingId) return false
      this.userInfo = { ...profile }
      setUserInfo(this.userInfo)
      return true
    },

    async login(phone, code) {
      const seq = ++this.loginSeq
      const res = await phoneLogin(phone, code)
      // 并发登录或期间发生退出时，旧登录响应直接丢弃，不影响当前状态
      if (seq !== this.loginSeq) return null
      if (!res || !res.token) {
        throw { msg: '登录失败，请稍后重试' }
      }
      // 登录前先断开可能残留的旧账号 IM 连接
      try { disconnectIm() } catch (e) { /* ignore */ }
      this.token = res.token
      setToken(res.token)
      // 先清空旧账号资料，再写入新账号资料，避免短暂残留其他账号信息
      this.userInfo = null
      this.setProfile({
        userId: res.userId,
        nickname: res.nickname,
        avatar: res.avatar
      })
      // 仅当前仍为本次登录会话时建立 IM 长连接
      if (this.isIdentityCurrent({ token: res.token, userId: normalizeUserId(res.userId) })) {
        try { connectIm() } catch (e) { /* ignore */ }
      }
      return res
    },

    /**
     * 拉取当前登录用户信息；若请求期间登录身份已变化（重新登录/退出/401 清理），丢弃旧响应
     */
    async fetchUser() {
      const identity = this.captureIdentity()
      if (!identity.token) return null
      const res = await getCurrentUser()
      if (!this.isIdentityCurrent(identity, res && res.userId)) {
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
      const identity = this.captureIdentity()
      if (!identity.token) return null
      const res = await getProfile()
      if (!this.isIdentityCurrent(identity, res && res.userId)) {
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
      const requestToken = this.token || getToken()
      this.loggingOut = true
      // 使进行中的登录响应失效，避免退出后被旧登录响应重新写入登录态
      this.loginSeq += 1
      try {
        // 退出接口已设置 skipAuthHandler，Token 已失效时不会触发全局 401 跳转，避免循环 401 与重复提示
        try { await logoutApi() } catch (e) { /* ignore */ }
        // 退出请求期间若已切换/重新登录为新账号，或 401 处理已清理并跳转，不得重复清理或重复跳转
        const currentToken = this.token || ''
        const storedToken = getToken() || ''
        if (requestToken) {
          if (currentToken !== requestToken || storedToken !== requestToken) {
            return
          }
        } else if (currentToken || storedToken) {
          return
        }
        try { disconnectIm() } catch (e) { /* ignore */ }
        this.resetState()
        // 仅清理 Token 与当前用户资料；按 userId 隔离的未确认订单暂存保留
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
      const identity = this.captureIdentity()
      try {
        const res = await this.fetchUser()
        // 仅当仍为同一登录身份时建立 IM 连接，避免旧会话异步结果影响新账号
        if (res && this.isIdentityCurrent(identity, res.userId)) {
          connectIm()
        }
      } catch (e) {
        // 会话失效时 request.js 统一清理本地登录态并跳转登录页；网络异常保留本地状态
      }
    }
  }
})
