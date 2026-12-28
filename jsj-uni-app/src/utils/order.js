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
 * 提货码仅对「待自提 / 已完成」订单展示（与后端 OrderConstants.canShowPickupCode 保持一致）
 */
export function canShowPickupCode(order) {
  if (!order) return false
  const status = Number(order.orderStatus)
  return status === 3 || status === 4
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

export function clearPendingOrderRequest(userId) {
  const key = pendingStorageKey(userId)
  if (!key) return
  try {
    uni.removeStorageSync(key)
  } catch (e) {
    // ignore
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
