import request from '@/utils/request'
import type {
  AjaxResult,
  TableDataInfo,
  DdProductCategory,
  ProductQueryParams,
  ProductListVo,
  ProductDetailVo,
  ProductSaveCommand
} from '@/types'

// 分页查询商品列表
export function listProduct(query: ProductQueryParams): Promise<TableDataInfo<ProductListVo[]>> {
  return request({
    url: '/dd/product/spu/list',
    method: 'get',
    params: query
  })
}

// 查询商品分类下拉选项
export function listProductCategoryOptions(): Promise<AjaxResult<DdProductCategory[]>> {
  return request({
    url: '/dd/product/spu/categoryOptions',
    method: 'get'
  })
}

// 查询商品详情
export function getProduct(id: string): Promise<AjaxResult<ProductDetailVo>> {
  return request({
    url: '/dd/product/spu/' + id,
    method: 'get'
  })
}

// 新增商品
export function addProduct(data: ProductSaveCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/product/spu',
    method: 'post',
    data: data
  })
}

// 编辑商品
export function updateProduct(data: ProductSaveCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/product/spu',
    method: 'put',
    data: data
  })
}

// 上架/下架商品
export function changeProductPublishStatus(id: string, publishStatus: number): Promise<AjaxResult> {
  return request({
    url: '/dd/product/spu/changePublishStatus',
    method: 'put',
    data: { id, publishStatus }
  })
}

// 推荐/取消推荐商品
export function changeProductRecommend(id: string, isRecommend: number): Promise<AjaxResult> {
  return request({
    url: '/dd/product/spu/changeRecommend',
    method: 'put',
    data: { id, isRecommend }
  })
}
