import request from '@/utils/request'
import type {
  AjaxResult,
  TableDataInfo,
  DdProductCategory,
  StockQueryParams,
  StockListVo,
  StockLogQueryParams,
  StockLogListVo,
  StockChangeResultVo,
  StockInitCommand,
  StockInboundCommand,
  StockAdjustCommand,
  StockWarningCommand
} from '@/types'

// 分页查询库存列表
export function listStock(query: StockQueryParams): Promise<TableDataInfo<StockListVo[]>> {
  return request({
    url: '/dd/product/stock/list',
    method: 'get',
    params: query
  })
}

// 查询商品分类下拉选项
export function listStockCategoryOptions(): Promise<AjaxResult<DdProductCategory[]>> {
  return request({
    url: '/dd/product/stock/categoryOptions',
    method: 'get'
  })
}

// 库存初始化
export function initStock(data: StockInitCommand): Promise<AjaxResult<StockChangeResultVo>> {
  return request({
    url: '/dd/product/stock/init',
    method: 'post',
    data: data
  })
}

// 商品入库
export function inboundStock(data: StockInboundCommand): Promise<AjaxResult<StockChangeResultVo>> {
  return request({
    url: '/dd/product/stock/inbound',
    method: 'post',
    data: data
  })
}

// 盘点调整
export function adjustStock(data: StockAdjustCommand): Promise<AjaxResult<StockChangeResultVo>> {
  return request({
    url: '/dd/product/stock/adjust',
    method: 'post',
    data: data
  })
}

// 设置库存预警数量
export function updateStockWarning(data: StockWarningCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/product/stock/warning',
    method: 'put',
    data: data
  })
}

// 分页查询库存流水（只读）
export function listStockLog(query: StockLogQueryParams): Promise<TableDataInfo<StockLogListVo[]>> {
  return request({
    url: '/dd/product/stockLog/list',
    method: 'get',
    params: query
  })
}
