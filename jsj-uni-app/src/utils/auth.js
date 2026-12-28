const TOKEN_KEY = 'jsj_token'
const USER_KEY = 'jsj_user_info'
// 按当前登录身份隔离的本地缓存前缀（如待确认订单请求按 userId 存储，退出/失效时统一清理）
const USER_SCOPED_STORAGE_PREFIXES = ['ddmc_order_pending_']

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
 * 清理当前账号相关的本地缓存（仅清理带用户隔离前缀的键，不影响其他全局配置）
 */
export const clearUserScopedStorage = () => {
  try {
    const info = uni.getStorageInfoSync()
    const keys = (info && info.keys) || []
    keys.forEach((key) => {
      if (USER_SCOPED_STORAGE_PREFIXES.some((prefix) => key.indexOf(prefix) === 0)) {
        uni.removeStorageSync(key)
      }
    })
  } catch (e) {
    // 清理缓存失败不影响退出/失效主流程
  }
}

export const clearAuth = () => {
  uni.removeStorageSync(TOKEN_KEY)
  uni.removeStorageSync(USER_KEY)
  clearUserScopedStorage()
}

export const isLoggedIn = () => !!getToken()
