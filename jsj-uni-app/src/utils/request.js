import { getToken, clearAuth } from './auth'
import { disconnect as disconnectIm } from './websocket'
import { getClientType } from './platform'
import config from '@/config'

// 全局重登录锁 — 多个并发 401 只会触发一次 reLaunch / 清 token
let isRelogin = false

const request = (options) => {
  const { url, method = 'POST', data, header = {} } = options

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
        const { statusCode, data: resData } = res
        if (statusCode === 200) {
          if (resData.code === 200) {
            resolve(resData.data)
          } else if (resData.code === 401) {
            handleUnauthorized()
            reject(resData)
          } else {
            uni.showToast({ title: resData.msg || '请求失败', icon: 'none' })
            reject(resData)
          }
        } else if (statusCode === 401) {
          handleUnauthorized()
          reject(res)
        } else {
          reject(res)
        }
      },
      fail: (err) => {
        uni.showToast({ title: '网络异常', icon: 'none' })
        reject(err)
      }
    })
  })
}

/**
 * 401 统一处理 — 多接口并发 401 时只走一次
 */
function handleUnauthorized() {
  if (isRelogin) return
  isRelogin = true
  // 清理本地登录状态，断开 IM 连接并给出明确提示后进入登录页
  try { disconnectIm() } catch (e) { /* ignore */ }
  clearAuth()
  uni.showToast({ title: '登录已失效，请重新登录', icon: 'none', duration: 2000 })
  uni.reLaunch({
    url: '/pages/login/index',
    complete: () => {
      // 延迟解锁，避免 reLaunch 过程中新请求又触发跳转
      setTimeout(() => { isRelogin = false }, 1500)
    }
  })
}

export const get = (url, data) => request({ url, method: 'GET', data })
export const post = (url, data) => request({ url, method: 'POST', data })

export default request
