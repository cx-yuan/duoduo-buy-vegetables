import { get, post } from '@/utils/request'
import config from '@/config'
import { getToken } from '@/utils/auth'

// 退款申请页信息（订单摘要、实付/可退金额、是否可申请及原因）
export const getRefundApplyInfo = (orderId) => get('/api/refund/apply-info/' + orderId)

// 提交退款申请（整单全额退款；金额由服务端计算）
export const applyRefund = (data) => post('/api/refund/apply', data, { skipErrorToast: true })

// 我的售后记录分页列表（status 为空表示全部）
export const getRefundList = (params) => get('/api/refund/list', params || {})

// 售后详情（仅本人退款记录）
export const getRefundDetail = (refundId) => get('/api/refund/' + refundId)

/**
 * 上传售后凭证图片（multipart/form-data，带登录 Token）
 * @param {string} filePath 本地临时文件路径
 * @returns {Promise<{path: string}>}
 */
export const uploadRefundProof = (filePath) => {
  return new Promise((resolve, reject) => {
    const token = getToken()
    const header = token ? { Authorization: 'Bearer ' + token } : {}
    uni.uploadFile({
      url: config.baseUrl + '/api/refund/proof/upload',
      filePath,
      name: 'file',
      header,
      success: (res) => {
        try {
          const raw = typeof res.data === 'string' ? res.data : JSON.stringify(res.data || {})
          const data = JSON.parse(raw)
          if (data && data.code === 200) {
            resolve(data.data || {})
          } else if (data && data.code === 401) {
            reject({ code: 401, msg: '登录已失效，请重新登录' })
          } else {
            reject({ code: data && data.code, msg: (data && data.msg) || '凭证上传失败' })
          }
        } catch (e) {
          reject({ msg: '凭证上传响应异常，请重试' })
        }
      },
      fail: (err) => {
        reject({ errMsg: (err && err.errMsg) || 'upload fail', msg: '网络异常，凭证上传失败' })
      }
    })
  })
}

/**
 * 通过受控预览接口下载本人售后凭证图片并返回本地临时路径（凭证不作为公开静态资源）
 */
export const loadRefundProofTempPath = (path) => {
  return new Promise((resolve, reject) => {
    const token = getToken()
    const header = token ? { Authorization: 'Bearer ' + token } : {}
    uni.downloadFile({
      url: config.baseUrl + '/api/refund/proof?path=' + encodeURIComponent(path),
      header,
      success: (res) => {
        if (res.statusCode === 200 && res.tempFilePath) {
          resolve(res.tempFilePath)
        } else {
          reject({ msg: '凭证图片加载失败' })
        }
      },
      fail: () => {
        reject({ msg: '凭证图片加载失败' })
      }
    })
  })
}
