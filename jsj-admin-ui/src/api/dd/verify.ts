import request from '@/utils/request'
import type {
  AjaxResult,
  TableDataInfo,
  PickupCodeCommand,
  PickupVerifyOrderVo,
  PickupVerifyResultVo,
  LeaderVerifyLogQueryParams,
  LeaderVerifyLogListVo,
  LeaderVerifyLogDetailVo,
  AdminVerifyLogQueryParams,
  AdminVerifyLogListVo,
  AdminVerifyLogDetailVo
} from '@/types'

// ==================== 社区团长：提货核销（L05） ====================

// 按提货码查询待核销订单（POST，避免提货码出现在URL与访问日志；错误由页面内反馈区展示）
// repeatSubmit: false — 提货码查询请求禁止写入 sessionStorage 防重复提交缓存，避免完整提货码落入持久缓存；
// 重复操作由页面提交锁及后端幂等机制控制
export function queryPickupOrder(data: PickupCodeCommand): Promise<AjaxResult<PickupVerifyOrderVo>> {
  return request({
    url: '/dd/leaderVerify/query',
    method: 'post',
    data: data,
    headers: {
      repeatSubmit: false
    },
    skipErrorToast: true
  })
}

// 确认核销（提货码 + 订单ID 绑定提交；错误由页面内反馈区展示；不写入防重复提交缓存）
export function verifyPickupOrder(data: PickupCodeCommand): Promise<AjaxResult<PickupVerifyResultVo>> {
  return request({
    url: '/dd/leaderVerify/verify',
    method: 'post',
    data: data,
    headers: {
      repeatSubmit: false
    },
    skipErrorToast: true
  })
}

// 分页查询本人所属自提点的核销记录
export function listLeaderVerifyLogs(query: LeaderVerifyLogQueryParams): Promise<TableDataInfo<LeaderVerifyLogListVo[]>> {
  return request({
    url: '/dd/leaderVerify/log/list',
    method: 'get',
    params: query
  })
}

// 查询本人所属自提点的核销记录详情
export function getLeaderVerifyLog(logId: string): Promise<AjaxResult<LeaderVerifyLogDetailVo>> {
  return request({
    url: '/dd/leaderVerify/log/' + logId,
    method: 'get'
  })
}

// ==================== 平台管理员：提货核销记录（A13） ====================

// 分页查询核销记录列表
export function listAdminVerifyLogs(query: AdminVerifyLogQueryParams): Promise<TableDataInfo<AdminVerifyLogListVo[]>> {
  return request({
    url: '/dd/pickupVerifyLog/list',
    method: 'get',
    params: query
  })
}

// 查询核销记录详情
export function getAdminVerifyLog(logId: string): Promise<AjaxResult<AdminVerifyLogDetailVo>> {
  return request({
    url: '/dd/pickupVerifyLog/' + logId,
    method: 'get'
  })
}
