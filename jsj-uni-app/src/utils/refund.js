/**
 * 售后退款状态与展示工具（与后端 RefundConstants 保持一致）
 */
export const REFUND_STATUS_MAP = {
  0: { text: '待审核', className: 'pending' },
  1: { text: '待退款', className: 'processing' },
  2: { text: '审核拒绝', className: 'rejected' },
  3: { text: '已退款', className: 'refunded' }
}

export const REFUND_STATUS_TABS = [
  { label: '全部', value: null },
  { label: '待审核', value: 0 },
  { label: '待退款', value: 1 },
  { label: '审核拒绝', value: 2 },
  { label: '已退款', value: 3 }
]

export const REFUND_REASONS = [
  '商品缺货',
  '商品破损',
  '商品质量问题',
  '不再需要',
  '其他原因'
]

export function refundStatusText(status) {
  const item = REFUND_STATUS_MAP[Number(status)]
  return item ? item.text : '未知状态'
}

export function refundStatusClass(status) {
  const item = REFUND_STATUS_MAP[Number(status)]
  return item ? item.className : ''
}

export function isActiveRefundStatus(status) {
  const s = Number(status)
  return s === 0 || s === 1
}
