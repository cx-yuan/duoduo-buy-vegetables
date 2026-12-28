import { get, post, del } from '@/utils/request'

// 查询当前用户是否已收藏指定商品
export const getFavoriteStatus = (spuId) => get('/api/favorite/check', { spuId })

// 我的收藏分页列表
export const listFavorites = (params) => get('/api/favorite/list', params || {})

// 收藏商品（幂等）
export const addFavorite = (spuId) => post('/api/favorite', { spuId })

// 取消收藏（幂等）
export const cancelFavorite = (spuId) => del('/api/favorite/' + spuId)
