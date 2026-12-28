import request from '@/utils/request'
import type {
  AjaxResult,
  TableDataInfo,
  FeedbackBatchOptionVo,
  FeedbackBatchSummaryVo,
  DeliveryFeedbackCreateCommand,
  LeaderFeedbackQueryParams,
  LeaderFeedbackListVo,
  LeaderFeedbackDetailVo,
  AdminFeedbackQueryParams,
  AdminFeedbackListVo,
  AdminFeedbackDetailVo
} from '@/types'

// ==================== 社区团长：配送异常反馈（L06） ====================

// 可反馈异常的配送批次选项（本人所属自提点，配送中/已收货）
export function listFeedbackBatchOptions(): Promise<AjaxResult<FeedbackBatchOptionVo[]>> {
  return request({
    url: '/dd/leaderFeedback/batchOptions',
    method: 'get'
  })
}

// 查询配送批次异常反馈汇总（批次信息 + 实际商品汇总）
export function getFeedbackBatchSummary(batchId: string): Promise<AjaxResult<FeedbackBatchSummaryVo>> {
  return request({
    url: '/dd/leaderFeedback/batch/' + batchId + '/summary',
    method: 'get'
  })
}

// 提交配送异常反馈
export function addDeliveryFeedback(data: DeliveryFeedbackCreateCommand): Promise<AjaxResult<string>> {
  return request({
    url: '/dd/leaderFeedback',
    method: 'post',
    data: data
  })
}

// 分页查询本人所属自提点的异常反馈记录
export function listLeaderFeedback(query: LeaderFeedbackQueryParams): Promise<TableDataInfo<LeaderFeedbackListVo[]>> {
  return request({
    url: '/dd/leaderFeedback/list',
    method: 'get',
    params: query
  })
}

// 查询本人所属自提点的异常反馈详情
export function getLeaderFeedback(feedbackId: string): Promise<AjaxResult<LeaderFeedbackDetailVo>> {
  return request({
    url: '/dd/leaderFeedback/' + feedbackId,
    method: 'get'
  })
}

// ==================== 平台管理员：配送异常管理（A12） ====================

// 分页查询配送异常反馈列表
export function listAdminFeedback(query: AdminFeedbackQueryParams): Promise<TableDataInfo<AdminFeedbackListVo[]>> {
  return request({
    url: '/dd/deliveryFeedback/list',
    method: 'get',
    params: query
  })
}

// 查询配送异常反馈详情
export function getAdminFeedback(feedbackId: string): Promise<AjaxResult<AdminFeedbackDetailVo>> {
  return request({
    url: '/dd/deliveryFeedback/' + feedbackId,
    method: 'get'
  })
}
