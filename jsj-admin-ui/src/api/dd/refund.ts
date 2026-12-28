import request from '@/utils/request'
import type {
  AjaxResult,
  TableDataInfo,
  AdminRefundQueryParams,
  AdminRefundListVo,
  AdminRefundDetailVo,
  AdminRefundAuditCommand,
  AdminRefundAuditResultVo,
  AdminRefundExecuteResultVo,
  LeaderRefundQueryParams,
  LeaderRefundListVo,
  LeaderRefundDetailVo
} from '@/types'

// ==================== 平台管理员：售后退款管理（A14） ====================

// 分页查询退款申请列表
export function listAdminRefunds(query: AdminRefundQueryParams): Promise<TableDataInfo<AdminRefundListVo[]>> {
  return request({
    url: '/dd/refund/list',
    method: 'get',
    params: query
  })
}

// 查询退款详情
export function getAdminRefund(refundId: string): Promise<AjaxResult<AdminRefundDetailVo>> {
  return request({
    url: '/dd/refund/' + refundId,
    method: 'get'
  })
}

// 审核退款申请（auditResult：1通过 2拒绝）
export function auditRefund(data: AdminRefundAuditCommand): Promise<AjaxResult<AdminRefundAuditResultVo>> {
  return request({
    url: '/dd/refund/audit',
    method: 'post',
    data: data
  })
}

// 模拟退款执行（仅审核通过可执行）
export function executeRefund(refundId: string): Promise<AjaxResult<AdminRefundExecuteResultVo>> {
  return request({
    url: '/dd/refund/' + refundId + '/execute',
    method: 'post'
  })
}

// 受控预览售后凭证图片（需登录且具备退款查询权限；必须同时传入退款记录ID与图片路径，后端校验归属）
export function getRefundProofBlob(refundId: string, path: string): Promise<Blob> {
  return request({
    url: '/dd/refund/proof',
    method: 'get',
    params: { refundId, path },
    responseType: 'blob'
  }) as Promise<Blob>
}

// ==================== 社区团长：售后记录（L07，只读） ====================

// 分页查询本人所属自提点的售后记录
export function listLeaderRefunds(query: LeaderRefundQueryParams): Promise<TableDataInfo<LeaderRefundListVo[]>> {
  return request({
    url: '/dd/leaderRefund/list',
    method: 'get',
    params: query
  })
}

// 查询本人所属自提点的售后记录详情
export function getLeaderRefund(refundId: string): Promise<AjaxResult<LeaderRefundDetailVo>> {
  return request({
    url: '/dd/leaderRefund/' + refundId,
    method: 'get'
  })
}
