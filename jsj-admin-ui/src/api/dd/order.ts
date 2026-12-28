import request from '@/utils/request'
import type { AjaxResult, TableDataInfo, AdminOrderQueryParams, AdminOrderListVo, AdminOrderDetailVo } from '@/types'

// 分页查询订单列表（只读）
export function listOrder(query: AdminOrderQueryParams): Promise<TableDataInfo<AdminOrderListVo[]>> {
  return request({
    url: '/dd/order/list',
    method: 'get',
    params: query
  })
}

// 查询订单详情（只读）
export function getOrder(orderId: string): Promise<AjaxResult<AdminOrderDetailVo>> {
  return request({
    url: '/dd/order/' + orderId,
    method: 'get'
  })
}
