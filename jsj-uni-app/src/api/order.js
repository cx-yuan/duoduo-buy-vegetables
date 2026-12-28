import { get, post } from '@/utils/request'

// 订单确认预览（只读，不创建订单、不扣库存、不清空购物车）
export const getOrderPreview = () => get('/api/order/preview')

// 创建订单（幂等；409 表示价格/数量/自提点/提货日期变化需重新确认，由页面自行处理提示）
export const createOrder = (data) => post('/api/order', data, { skipErrorToast: true })

// 我的订单分页列表（status 为空表示全部）
export const getOrderList = (params) => get('/api/order/list', params || {})

// 订单详情（仅本人订单）
export const getOrderDetail = (orderId) => get('/api/order/' + orderId)

// 模拟支付（支付金额由服务端读取订单金额）
export const payOrder = (orderId) => post('/api/order/' + orderId + '/pay')

// 取消订单（仅待支付未支付订单）
export const cancelOrder = (orderId, data) => post('/api/order/' + orderId + '/cancel', data || {})
