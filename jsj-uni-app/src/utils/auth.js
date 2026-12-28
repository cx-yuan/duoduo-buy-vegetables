const TOKEN_KEY = 'jsj_token'
const USER_KEY = 'jsj_user_info'

export const getToken = () => uni.getStorageSync(TOKEN_KEY) || ''

export const setToken = (token) => uni.setStorageSync(TOKEN_KEY, token)

export const getUserInfo = () => {
  const raw = uni.getStorageSync(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch (e) {
    return null
  }
}

export const setUserInfo = (info) => {
  uni.setStorageSync(USER_KEY, JSON.stringify(info))
}

/**
 * 清理登录态（仅移除 Token 与当前用户资料）
 *
 * 注意：未确认结果的订单暂存（ddmc_order_pending_{userId}）按 userId 隔离保存，
 * 退出登录、Token 失效或切换账号时不得删除，需保留以便同一消费者重新登录后恢复原请求，
 * 且不同消费者之间互不读取、互不覆盖。
 */
export const clearAuth = () => {
  uni.removeStorageSync(TOKEN_KEY)
  uni.removeStorageSync(USER_KEY)
}

export const isLoggedIn = () => !!getToken()
