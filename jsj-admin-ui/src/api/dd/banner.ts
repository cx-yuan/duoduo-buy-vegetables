import request from '@/utils/request'
import type {
  AjaxResult,
  TableDataInfo,
  BannerQueryParams,
  BannerListVo,
  BannerSaveCommand,
  BannerStatusCommand,
  BannerTargetOptionVo
} from '@/types'

// 分页查询轮播图列表
export function listBanner(query: BannerQueryParams): Promise<TableDataInfo<BannerListVo[]>> {
  return request({
    url: '/dd/banner/list',
    method: 'get',
    params: query
  })
}

// 查询轮播图详情
export function getBanner(id: string): Promise<AjaxResult<BannerListVo>> {
  return request({
    url: '/dd/banner/' + id,
    method: 'get'
  })
}

// 新增轮播图
export function addBanner(data: BannerSaveCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/banner',
    method: 'post',
    data: data
  })
}

// 编辑轮播图
export function updateBanner(data: BannerSaveCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/banner',
    method: 'put',
    data: data
  })
}

// 启用/停用轮播图
export function changeBannerStatus(data: BannerStatusCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/banner/changeStatus',
    method: 'put',
    data: data
  })
}

// 逻辑删除轮播图
export function delBanner(id: string): Promise<AjaxResult> {
  return request({
    url: '/dd/banner/' + id,
    method: 'delete'
  })
}

// 跳转商品选项（仅已上架商品，支持关键词搜索）
export function listBannerProductOptions(keyword?: string): Promise<AjaxResult<BannerTargetOptionVo[]>> {
  return request({
    url: '/dd/banner/productOptions',
    method: 'get',
    params: keyword ? { keyword } : {}
  })
}

// 跳转分类选项（仅启用分类）
export function listBannerCategoryOptions(): Promise<AjaxResult<BannerTargetOptionVo[]>> {
  return request({
    url: '/dd/banner/categoryOptions',
    method: 'get'
  })
}
