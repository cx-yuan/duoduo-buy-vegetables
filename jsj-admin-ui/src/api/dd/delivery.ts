import request from '@/utils/request'
import type {
  AjaxResult,
  TableDataInfo,
  DeliveryPendingQueryParams,
  DeliveryPendingGroupVo,
  DeliveryPendingGroupDetailVo,
  DeliveryBatchCreateCommand,
  DeliveryBatchQueryParams,
  DeliveryBatchListVo,
  DeliveryBatchDetailVo,
  LeaderDeliveryBatchQueryParams,
  LeaderOrderQueryParams,
  LeaderOrderListVo,
  LeaderOrderDetailVo
} from '@/types'

// ==================== 平台管理员：配送管理（A11） ====================

// 分页查询待配送订单汇总（按自提点+提货日期分组）
export function listPendingGroups(query: DeliveryPendingQueryParams): Promise<TableDataInfo<DeliveryPendingGroupVo[]>> {
  return request({
    url: '/dd/delivery/pendingGroups',
    method: 'get',
    params: query
  })
}

// 查询待配送分组详情（SKU汇总 + 订单清单）
export function getPendingGroupDetail(pickupPointId: string, pickupDate: string): Promise<AjaxResult<DeliveryPendingGroupDetailVo>> {
  return request({
    url: '/dd/delivery/pendingGroup/detail',
    method: 'get',
    params: { pickupPointId, pickupDate }
  })
}

// 创建配送批次
export function createDeliveryBatch(data: DeliveryBatchCreateCommand): Promise<AjaxResult<string>> {
  return request({
    url: '/dd/delivery/batch',
    method: 'post',
    data: data
  })
}

// 分页查询配送批次列表
export function listDeliveryBatch(query: DeliveryBatchQueryParams): Promise<TableDataInfo<DeliveryBatchListVo[]>> {
  return request({
    url: '/dd/delivery/batch/list',
    method: 'get',
    params: query
  })
}

// 查询配送批次详情
export function getDeliveryBatch(batchId: string): Promise<AjaxResult<DeliveryBatchDetailVo>> {
  return request({
    url: '/dd/delivery/batch/' + batchId,
    method: 'get'
  })
}

// 确认发货
export function dispatchDeliveryBatch(batchId: string): Promise<AjaxResult> {
  return request({
    url: '/dd/delivery/batch/' + batchId + '/dispatch',
    method: 'post'
  })
}

// ==================== 社区团长：配送收货（L03） ====================

// 分页查询本人所属自提点的配送批次列表
export function listLeaderDeliveryBatches(query: LeaderDeliveryBatchQueryParams): Promise<TableDataInfo<DeliveryBatchListVo[]>> {
  return request({
    url: '/dd/leaderDelivery/batch/list',
    method: 'get',
    params: query
  })
}

// 查询本人所属自提点的配送批次详情
export function getLeaderDeliveryBatch(batchId: string): Promise<AjaxResult<DeliveryBatchDetailVo>> {
  return request({
    url: '/dd/leaderDelivery/batch/' + batchId,
    method: 'get'
  })
}

// 团长确认收货
export function receiveLeaderDeliveryBatch(batchId: string): Promise<AjaxResult> {
  return request({
    url: '/dd/leaderDelivery/batch/' + batchId + '/receive',
    method: 'post'
  })
}

// ==================== 社区团长：自提订单（L04） ====================

// 分页查询本人所属自提点的自提订单列表
export function listLeaderOrders(query: LeaderOrderQueryParams): Promise<TableDataInfo<LeaderOrderListVo[]>> {
  return request({
    url: '/dd/leaderOrder/list',
    method: 'get',
    params: query
  })
}

// 查询本人所属自提点的订单详情
export function getLeaderOrder(orderId: string): Promise<AjaxResult<LeaderOrderDetailVo>> {
  return request({
    url: '/dd/leaderOrder/' + orderId,
    method: 'get'
  })
}
