import { get } from '@/utils/request'

// 商城首页数据（轮播图、公告、分类树、推荐商品）
export const getMallHome = () => get('/api/mall/home')

// 商品分类树（启用且上级分类均有效）
export const getMallCategoryTree = () => get('/api/mall/category/tree')

// 商品分页列表（分类浏览 / 关键词搜索 / 价格排序）
export const listMallProducts = (params) => get('/api/mall/product/list', params || {})

// 商品详情（含规格、SKU、真实库存、图片、评价）
export const getMallProductDetail = (id, options) => get('/api/mall/product/' + id, undefined, options)

// 已启用的商城公告列表
export const listMallNotices = () => get('/api/mall/notice/list')

// 商城公告详情
export const getMallNoticeDetail = (id) => get('/api/mall/notice/' + id)
