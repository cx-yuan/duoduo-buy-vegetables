import { get, put } from '@/utils/request'
import { handleUnauthorized } from '@/utils/request'
import config from '@/config'
import { getToken } from '@/utils/auth'
import { getClientType } from '@/utils/platform'

// 当前登录消费者个人资料（含脱敏手机号）
export const getProfile = () => get('/api/user/profile')

// 修改个人资料（仅昵称、个人简介）
export const updateProfile = (data) => put('/api/user/profile', data)

/**
 * 上传头像（multipart/form-data）
 * 不走统一 request，需自行携带登录 Token 并处理 401 与业务错误
 * @param {string} filePath 本地临时图片路径
 */
export const uploadAvatar = (filePath) => new Promise((resolve, reject) => {
  const token = getToken()
  const header = {
    'X-Client-Type': getClientType(),
    'X-App-Version': config.appVersion
  }
  if (token) {
    header.Authorization = `Bearer ${token}`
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
      if (res && res.statusCode === 401) {
        handleUnauthorized(token || '')
        reject(data || { msg: '登录已失效，请重新登录' })
        return
      }
      if (res && res.statusCode === 200 && data && data.code === 200) {
        resolve(data.data)
        return
      }
      if (data && data.code === 401) {
        handleUnauthorized(token || '')
        reject(data)
        return
      }
      const msg = (data && data.msg) || '头像上传失败，请稍后重试'
      uni.showToast({ title: msg, icon: 'none' })
      reject(data || { msg })
    },
    fail: (err) => {
      uni.showToast({ title: '网络异常', icon: 'none' })
      reject(err && typeof err === 'object' ? err : { msg: '网络异常' })
    }
  })
})
