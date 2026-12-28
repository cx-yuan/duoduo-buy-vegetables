import { get, post } from '@/utils/request'

// 查询订单待评价商品及评价资格（后端判定资格与评价状态）
export const getOrderReviewInfo = (orderId) => get('/api/review/order/' + orderId)

// 提交指定订单明细评价（评分1-5，内容最多1000字符，允许仅评分）
export const submitReview = (data) => post('/api/review', data, { skipErrorToast: true })

// 我的评价分页列表（含被隐藏评价及展示状态）
export const getMyReviews = (params) => get('/api/review/my', params || {})

// 我的评价详情（仅本人评价）
export const getMyReviewDetail = (reviewId) => get('/api/review/my/' + reviewId)

// 商品公开评价分页（仅显示中评价）
export const getProductReviews = (spuId, params) => get('/api/review/product/' + spuId, params || {})
