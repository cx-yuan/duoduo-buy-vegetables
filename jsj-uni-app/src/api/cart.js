import { get, post, put, del } from '@/utils/request'

// 购物车列表与金额预估
export const getCartList = () => get('/api/cart/list')

// 购物车数量统计（角标）
export const getCartCount = () => get('/api/cart/count')

// 加入购物车（相同SKU合并数量）
export const addToCart = (data) => post('/api/cart/add', data)

// 修改购物车商品数量
export const updateCartQuantity = (data) => put('/api/cart/quantity', data)

// 单项勾选/取消勾选
export const updateCartChecked = (data) => put('/api/cart/check', data)

// 全选/取消全选
export const updateCartCheckedAll = (data) => put('/api/cart/check-all', data)

// 删除单项购物车商品
export const deleteCartItem = (cartItemId) => del('/api/cart/' + cartItemId)

// 批量删除购物车商品
export const deleteCartItems = (cartItemIds) => post('/api/cart/delete', { cartItemIds })
