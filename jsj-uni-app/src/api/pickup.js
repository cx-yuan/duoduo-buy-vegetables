import { get, post } from '@/utils/request'

// 可选自提点列表（支持名称/地区/地址关键词搜索）
export const listPickupPoints = (keyword) => get('/api/pickup-point/list', keyword ? { keyword } : {})

// 当前已选常用自提点
export const getCurrentPickupPoint = () => get('/api/pickup-point/current')

// 选择/切换常用自提点
export const selectPickupPoint = (pickupPointId) => post('/api/pickup-point/select', { pickupPointId })
