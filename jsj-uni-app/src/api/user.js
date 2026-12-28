import { get, put } from '@/utils/request'
import { handleUnauthorized } from '@/utils/request'
import config from '@/config'
import { getToken, getUserInfo } from '@/utils/auth'
import { getClientType } from '@/utils/platform'

const normalizeUserId = (value) => (value === undefined || value === null || value === '' ? '' : String(value))

/** 记录发起请求时的会话与用户身份，用于响应返回时校验是否仍为同一账号 */
const captureIdentity = () => {
  const token = getToken()
  const info = getUserInfo()
  return {
    token,
    userId: normalizeUserId(info && info.userId)
  }
}

const isSameIdentity = (identity) => {
  if (!identity || !identity.token) return false
  if (getToken() !== identity.token) return false
  const info = getUserInfo()
  const currentUserId = normalizeUserId(info && info.userId)
  if (identity.userId && currentUserId !== identity.userId) return false
  return true
}

const staleError = () => ({ stale: true, msg: '登录状态已变化' })

const isResponseIdentityMatched = (identity, data) => {
  if (!isSameIdentity(identity)) return false
  const respId = normalizeUserId(data && data.userId)
  if (respId && identity.userId && respId !== identity.userId) return false
  return true
}

// 当前登录消费者个人资料（含脱敏手机号）
export const getProfile = () => {
  const identity = captureIdentity()
  return get('/api/user/profile').then((res) => {
    if (!isResponseIdentityMatched(identity, res)) {
      return Promise.reject(staleError())
    }
    return res
  })
}

// 修改个人资料（仅昵称、个人简介）
export const updateProfile = (data) => {
  const identity = captureIdentity()
  return put('/api/user/profile', data).then((res) => {
    if (!isResponseIdentityMatched(identity, res)) {
      return Promise.reject(staleError())
    }
    return res
  })
}

/**
 * 上传头像（multipart/form-data）
 * 不走统一 request，需自行携带登录 Token 并处理 401 与业务错误；
 * 同时记录发起时的身份，旧账号的响应/401 不会影响新账号，也不会向新账号弹窗或跳转。
 * @param {string} filePath 本地临时图片路径
 */
export const uploadAvatar = (filePath) => new Promise((resolve, reject) => {
  const identity = captureIdentity()
  const header = {
    'X-Client-Type': getClientType(),
    'X-App-Version': config.appVersion
  }
  if (identity.token) {
    header.Authorization = `Bearer ${identity.token}`
  }
  uni.uploadFile({
    url: config.baseUrl + '/api/user/avatar',
    filePath,
    name: 'file',
    header,
    success: (res) => {
      let data = res && res.data
      if (typeof data === 'string') {
        try {
          data = JSON.parse(data)
        } catch (e) {
          data = null
        }
      }
      const sameIdentity = isSameIdentity(identity)
      if (res && res.statusCode === 401) {
        // 仅当当前仍为发起请求的会话时才会处理 401；旧会话 401 被忽略
        handleUnauthorized(identity.token)
        reject(sameIdentity ? (data || { msg: '登录已失效，请重新登录' }) : staleError())
        return
      }
      if (!sameIdentity) {
        // 响应返回前已切换账号/重新登录：静默丢弃旧账号结果，不提示、不修改任何状态
        reject(staleError())
        return
      }
      if (data && data.code === 401) {
        handleUnauthorized(identity.token)
        reject(data)
        return
      }
      if (res && res.statusCode === 200 && data && data.code === 200) {
        if (!isResponseIdentityMatched(identity, data.data)) {
          reject(staleError())
          return
        }
        resolve(data.data)
        return
      }
      const msg = (data && data.msg) || '头像上传失败，请稍后重试'
      uni.showToast({ title: msg, icon: 'none' })
      reject(data || { msg })
    },
    fail: (err) => {
      if (!isSameIdentity(identity)) {
        reject(staleError())
        return
      }
      uni.showToast({ title: '网络异常', icon: 'none' })
      reject(err && typeof err === 'object' ? err : { msg: '网络异常' })
    }
  })
})
