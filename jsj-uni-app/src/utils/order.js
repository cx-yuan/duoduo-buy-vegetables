/**
 * 订单状态与展示工具（与后端 OrderConstants 保持一致）
 */
export const ORDER_STATUS_MAP = {
  0: { text: '待支付', className: 'pending-pay' },
  1: { text: '待配送', className: 'pending-delivery' },
  2: { text: '配送中', className: 'delivering' },
  3: { text: '待自提', className: 'pending-pickup' },
  4: { text: '已完成', className: 'completed' },
  5: { text: '已取消', className: 'canceled' },
  6: { text: '已退款', className: 'refunded' }
}

export const PAY_STATUS_MAP = {
  0: '未支付',
  1: '已支付',
  2: '已退款'
}

export function orderStatusText(status) {
  const item = ORDER_STATUS_MAP[Number(status)]
  return item ? item.text : '未知状态'
}

export function orderStatusClass(status) {
  const item = ORDER_STATUS_MAP[Number(status)]
  return item ? item.className : ''
}

export function payStatusText(status) {
  return PAY_STATUS_MAP[Number(status)] || '未知状态'
}

export function isPendingPayOrder(order) {
  return !!order && Number(order.orderStatus) === 0 && Number(order.payStatus) === 0
}

/**
 * 完整提货码仅对本人已支付且「待自提」的有效订单展示（与后端 OrderConstants.canShowPickupCode 保持一致）；
 * 已完成订单不再展示可使用的完整提货码，改为展示已提货及核销时间
 */
export function canShowPickupCode(order) {
  if (!order) return false
  return Number(order.orderStatus) === 3 && Number(order.payStatus) === 1
}

/**
 * 订单提交异常分类（明确区分：登录失效、需要重新确认、业务拒绝、网络故障、结果未知）
 * 仅依据后端业务状态码/HTTP状态码/网络错误类型判断，不通过中文错误提示内容判断
 */
export const ORDER_SUBMIT_ERROR = {
  UNAUTHORIZED: 'UNAUTHORIZED',
  CONFIRM_REQUIRED: 'CONFIRM_REQUIRED',
  BUSINESS_REJECTED: 'BUSINESS_REJECTED',
  ORDER_CONFLICT: 'ORDER_CONFLICT',
  NETWORK_FAILURE: 'NETWORK_FAILURE',
  RESULT_UNKNOWN: 'RESULT_UNKNOWN'
}

// 后端下单明确业务拒绝状态码（服务端确认未创建订单：参数/库存/商品状态等）
export const ORDER_CREATE_REJECTED_CODE = 422
// 请求标识已关联已有订单状态码（订单可能已创建，不可按明确未创建处理）
export const ORDER_REQUEST_CONFLICT_CODE = 423

export function classifyOrderSubmitError(e) {
  if (!e) return ORDER_SUBMIT_ERROR.RESULT_UNKNOWN
  // 响应解析异常/空响应/非标准响应：无法确认订单是否创建，按结果未知处理
  if (e.resultUnknown === true) {
    return ORDER_SUBMIT_ERROR.RESULT_UNKNOWN
  }
  const hasBizCode = e.code !== undefined && e.code !== null && e.code !== ''
  const bizCode = hasBizCode ? Number(e.code) : 0
  const statusCode = e.statusCode !== undefined && e.statusCode !== null ? Number(e.statusCode) : 0
  // 登录失效：保留原请求，重新登录后恢复
  if (bizCode === 401 || statusCode === 401) {
    return ORDER_SUBMIT_ERROR.UNAUTHORIZED
  }
  // 需要重新确认（服务端明确返回订单信息变化，未创建订单）
  if (bizCode === 409) {
    return ORDER_SUBMIT_ERROR.CONFIRM_REQUIRED
  }
  // 请求标识已关联已有订单：不可误判为明确未创建并清除原暂存请求
  if (bizCode === ORDER_REQUEST_CONFLICT_CODE) {
    return ORDER_SUBMIT_ERROR.ORDER_CONFLICT
  }
  // 后端业务响应：仅 422 表示明确业务拒绝且确认未创建订单；其他业务码（含 500/未知码）一律按结果未知保留原请求
  if (hasBizCode) {
    if (bizCode === ORDER_CREATE_REJECTED_CODE) {
      return ORDER_SUBMIT_ERROR.BUSINESS_REJECTED
    }
    return ORDER_SUBMIT_ERROR.RESULT_UNKNOWN
  }
  // HTTP 层异常：408 超时与 5xx 结果未知；其余 4xx（400/403/404/405/413/415/429 等）为请求被拒绝，未创建订单
  if (statusCode) {
    if (statusCode >= 400 && statusCode < 500 && statusCode !== 408) {
      return ORDER_SUBMIT_ERROR.BUSINESS_REJECTED
    }
    return ORDER_SUBMIT_ERROR.RESULT_UNKNOWN
  }
  // 网络层异常：超时结果未知；其余网络失败归类为网络故障，二者均保留原请求安全重试
  const errMsg = typeof e.errMsg === 'string' ? e.errMsg.toLowerCase() : ''
  if (errMsg) {
    return errMsg.includes('timeout') ? ORDER_SUBMIT_ERROR.RESULT_UNKNOWN : ORDER_SUBMIT_ERROR.NETWORK_FAILURE
  }
  return ORDER_SUBMIT_ERROR.RESULT_UNKNOWN
}

// ==================== 未确认订单请求的本地暂存与恢复 ====================

const PENDING_ORDER_KEY_PREFIX = 'ddmc_order_pending_'

/** 从用户信息中解析用于隔离本地暂存的用户标识 */
export function resolvePendingOrderUserId(userStore) {
  const info = userStore && userStore.userInfo
  if (!info || info.userId === undefined || info.userId === null || info.userId === '') {
    return ''
  }
  return String(info.userId)
}

function pendingStorageKey(userId) {
  const uid = userId === undefined || userId === null ? '' : String(userId)
  return uid ? PENDING_ORDER_KEY_PREFIX + uid : ''
}

/**
 * 读取当前用户尚未确认提交结果的订单请求
 * 结构：{ clientRequestId, payload, display, createdAt }
 */
export function loadPendingOrderRequest(userId) {
  const key = pendingStorageKey(userId)
  if (!key) return null
  try {
    const raw = uni.getStorageSync(key)
    if (!raw) return null
    const data = typeof raw === 'string' ? JSON.parse(raw) : raw
    if (!data || !data.clientRequestId || !data.payload) return null
    return data
  } catch (e) {
    return null
  }
}

export function savePendingOrderRequest(userId, data) {
  const key = pendingStorageKey(userId)
  if (!key || !data) return
  try {
    uni.setStorageSync(key, JSON.stringify(data))
  } catch (e) {
    // 本地暂存失败不影响本次提交，页面内仍保留 pendingRequest
  }
}

/**
 * 按 userId + clientRequestId 精确清理未确认订单暂存：
 * 仅当当前本地暂存仍属于同一订单请求（clientRequestId 匹配）时才删除，
 * 防止同一消费者旧请求的延迟响应误清新的订单请求。
 *
 * @returns {boolean} 是否实际删除了对应暂存
 */
export function clearPendingOrderRequest(userId, clientRequestId) {
  const key = pendingStorageKey(userId)
  if (!key) return false
  const requestId = clientRequestId === undefined || clientRequestId === null ? '' : String(clientRequestId).trim()
  if (!requestId) return false
  try {
    const raw = uni.getStorageSync(key)
    if (!raw) return false
    const data = typeof raw === 'string' ? JSON.parse(raw) : raw
    if (!data || String(data.clientRequestId || '') !== requestId) {
      return false
    }
    uni.removeStorageSync(key)
    return true
  } catch (e) {
    return false
  }
}

/**
 * 构建原始请求的展示快照（商品、金额、自提点、备注），
 * 用于在确认页/购物车/我的订单中按原请求内容展示与重试，避免把当前购物车数据误认为原订单内容
 */
export function buildPendingOrderDisplay(preview, remark) {
  const data = preview || {}
  const point = data.pickupPoint || {}
  const items = (data.items || []).map(item => ({
    skuId: item.skuId,
    spuName: item.spuName || '商品',
    skuName: item.skuName || '',
    specText: item.specText || '默认',
    unitName: item.unitName || '',
    imageUrl: item.imageUrl || '',
    unitPriceCent: String(item.unitPriceCent === null || item.unitPriceCent === undefined ? '0' : item.unitPriceCent),
    quantity: Number(item.quantity || 0),
    amountCent: String(item.amountCent === null || item.amountCent === undefined ? '0' : item.amountCent)
  }))
  return {
    pickupPointName: point.pointName || '',
    pickupPointAddress: point.fullAddress || '',
    pickupContactName: point.contactName || '',
    pickupContactPhone: point.contactPhone || '',
    pickupDate: data.pickupDate || '',
    totalQuantity: Number(data.totalQuantity || 0),
    totalAmountCent: String(data.totalAmountCent === null || data.totalAmountCent === undefined ? '0' : data.totalAmountCent),
    remark: (remark || '').trim(),
    items
  }
}

/**
 * 获取待展示的原请求内容：优先使用保存的展示快照；兼容旧数据时从 payload 兜底还原（无商品名称/图片）
 */
export function resolvePendingOrderDisplay(pending) {
  if (!pending) return null
  if (pending.display && Array.isArray(pending.display.items)) {
    return pending.display
  }
  const payload = pending.payload || {}
  const items = (payload.items || []).map(item => ({
    skuId: item.skuId,
    spuName: '商品 ' + String(item.skuId || ''),
    skuName: '',
    specText: '默认',
    unitName: '',
    imageUrl: '',
    unitPriceCent: String(item.expectedUnitPriceCent === null || item.expectedUnitPriceCent === undefined ? '0' : item.expectedUnitPriceCent),
    quantity: Number(item.quantity || 0),
    amountCent: String(item.expectedAmountCent === null || item.expectedAmountCent === undefined ? '0' : item.expectedAmountCent)
  }))
  return {
    pickupPointName: payload.expectedPickupPointName || '',
    pickupPointAddress: payload.expectedPickupPointAddress || '',
    pickupContactName: payload.expectedPickupContactName || '',
    pickupContactPhone: payload.expectedPickupContactPhone || '',
    pickupDate: payload.expectedPickupDate || '',
    totalQuantity: Number(payload.expectedTotalQuantity || 0),
    totalAmountCent: String(payload.expectedTotalAmountCent === null || payload.expectedTotalAmountCent === undefined ? '0' : payload.expectedTotalAmountCent),
    remark: payload.remark || '',
    items
  }
}
