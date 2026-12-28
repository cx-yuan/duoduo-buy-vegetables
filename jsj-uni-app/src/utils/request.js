import { getToken, clearAuth } from './auth'
import { disconnect as disconnectIm } from './websocket'
import { getClientType } from './platform'
import { useUserStore } from '@/store/modules/user'
import config from '@/config'

// 全局重登录锁 — 多个并发 401 只会触发一次清理与 reLaunch
let isRelogin = false

/**
 * 统一请求封装
 * @param {object} options 请求参数
 * @param {boolean} [options.skipAuthHandler=false] 为 true 时不触发全局 401 处理（用于退出登录接口，避免重复跳转与循环 401）
 */
const request = (options) => {
  const { url, method = 'POST', data, header = {}, skipAuthHandler = false, skipErrorToast = false } = options

  const token = getToken()
  const defaultHeader = {
    'content-type': 'application/json',
    'X-Client-Type': getClientType(),
    'X-App-Version': config.appVersion
  }
  if (token) {
    // 统一采用 Authorization: Bearer xxx，与 admin-ui / mini-app 对齐
    defaultHeader['Authorization'] = `Bearer ${token}`
  }

  return new Promise((resolve, reject) => {
    uni.request({
      url: config.baseUrl + url,
      method,
      data,
      header: { ...defaultHeader, ...header },
      success: (res) => {
        try {
          if (!res || typeof res !== 'object') {
            reject({ errMsg: 'invalid response', resultUnknown: true })
            return
          }
          const { statusCode, data: resData } = res
          if (typeof statusCode !== 'number') {
            reject({ errMsg: 'invalid response', resultUnknown: true })
            return
          }
          if (statusCode === 200) {
            // 空响应/非标准响应（缺少业务码等）：无法确认服务端是否已处理，按结果未知拒绝，保证 Promise 正常结束
            if (!resData || typeof resData !== 'object' || Array.isArray(resData)
              || resData.code === undefined || resData.code === null || resData.code === '') {
              reject({ errMsg: 'invalid response', resultUnknown: true })
              return
            }
            if (resData.code === 200) {
              resolve(resData.data)
            } else if (resData.code === 401) {
              if (!skipAuthHandler) handleUnauthorized()
              reject(resData)
            } else {
              if (!skipErrorToast) {
                uni.showToast({ title: resData.msg || '请求失败', icon: 'none' })
              }
              reject(resData)
            }
          } else if (statusCode === 401) {
            if (!skipAuthHandler) handleUnauthorized()
            reject(res)
          } else {
            reject(res)
          }
        } catch (e) {
          // 响应解析异常：同样无法确认服务端处理结果，按结果未知拒绝，避免 Promise 悬挂
          reject({ errMsg: 'invalid response', resultUnknown: true })
        }
      },
      fail: (err) => {
        uni.showToast({ title: '网络异常', icon: 'none' })
        reject(err && typeof err === 'object' ? err : { errMsg: String(err || 'request fail') })
      }
    })
  })
}

/**
 * 401 统一处理 — 多接口并发 401 时只走一次
 * 统一清除本地 Token、用户信息及 Pinia 登录状态，断开失效的 IM 连接，提示后进入登录页
 */
function handleUnauthorized() {
  if (isRelogin) return
  isRelogin = true
  // 1. 清除本地 Token 与用户信息
  clearAuth()
  // 2. 清除 Pinia 登录状态（避免页面仍持有旧登录态）
  try {
    const userStore = useUserStore()
    userStore.resetState()
  } catch (e) { /* Pinia 尚未初始化时忽略 */ }
  // 3. 断开失效的 WebSocket 连接
  try { disconnectIm() } catch (e) { /* ignore */ }
  // 4. 明确提示并进入登录页
  uni.showToast({ title: '登录已失效，请重新登录', icon: 'none', duration: 2000 })
  uni.reLaunch({
    url: '/pages/login/index',
    complete: () => {
      // 延迟解锁，避免 reLaunch 过程中新请求又触发跳转
      setTimeout(() => { isRelogin = false }, 1500)
    }
  })
}

export const get = (url, data, options = {}) => request({ url, method: 'GET', data, ...options })
export const post = (url, data, options = {}) => request({ url, method: 'POST', data, ...options })
export const put = (url, data, options = {}) => request({ url, method: 'PUT', data, ...options })
export const del = (url, data, options = {}) => request({ url, method: 'DELETE', data, ...options })

export default request
