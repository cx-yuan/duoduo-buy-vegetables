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
