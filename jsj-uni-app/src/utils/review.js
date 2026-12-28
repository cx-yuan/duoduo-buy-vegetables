/**
 * 商品评价展示工具
 */
export const REVIEW_STATUS_MAP = {
  0: { text: '已隐藏', className: 'hidden' },
  1: { text: '展示中', className: 'visible' }
}

export function reviewStatusText(status) {
  const item = REVIEW_STATUS_MAP[Number(status)]
  return item ? item.text : '未知状态'
}

export function reviewStatusClass(status) {
  const item = REVIEW_STATUS_MAP[Number(status)]
  return item ? item.className : ''
}

/**
 * 评分转为星级字符串（实心★/空心☆）
 */
export function reviewStars(score) {
  const n = Math.max(0, Math.min(5, Number(score) || 0))
  return '★★★★★'.slice(0, n) + '☆☆☆☆☆'.slice(0, 5 - n)
}
