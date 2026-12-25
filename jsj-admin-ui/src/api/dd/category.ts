import request from '@/utils/request'
import type { AjaxResult, CategoryQueryParams, DdProductCategory } from '@/types'

// 查询分类列表（树形数据由前端组装）
export function listCategory(query?: CategoryQueryParams): Promise<AjaxResult<DdProductCategory[]>> {
  return request({
    url: '/dd/product/category/list',
    method: 'get',
    params: query
  })
}

// 查询可作为父分类的列表（排除自身及下级分类）
export function listCategoryExcludeChild(id: string): Promise<AjaxResult<DdProductCategory[]>> {
  return request({
    url: '/dd/product/category/list/exclude/' + id,
    method: 'get'
  })
}

// 查询分类详情
export function getCategory(id: string): Promise<AjaxResult<DdProductCategory>> {
  return request({
    url: '/dd/product/category/' + id,
    method: 'get'
  })
}

// 新增分类
export function addCategory(data: DdProductCategory): Promise<AjaxResult> {
  return request({
    url: '/dd/product/category',
    method: 'post',
    data: data
  })
}

// 修改分类
export function updateCategory(data: DdProductCategory): Promise<AjaxResult> {
  return request({
    url: '/dd/product/category',
    method: 'put',
    data: data
  })
}

// 启用/停用分类
export function changeCategoryStatus(id: string, status: number): Promise<AjaxResult> {
  return request({
    url: '/dd/product/category/changeStatus',
    method: 'put',
    data: { id, status }
  })
}

// 删除分类（逻辑删除）
export function delCategory(id: string): Promise<AjaxResult> {
  return request({
    url: '/dd/product/category/' + id,
    method: 'delete'
  })
}
