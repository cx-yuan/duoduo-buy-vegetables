import request from '@/utils/request'
import type {
  AjaxResult,
  TableDataInfo,
  LeaderApplicationQueryParams,
  LeaderApplicationListVo,
  LeaderApplicationDetailVo,
  LeaderApplicationApproveCommand,
  LeaderApplicationRejectCommand
} from '@/types'

// 分页查询团长入驻申请列表
export function listLeaderApplication(query: LeaderApplicationQueryParams): Promise<TableDataInfo<LeaderApplicationListVo[]>> {
  return request({
    url: '/dd/leaderApplication/list',
    method: 'get',
    params: query
  })
}

// 查询入驻申请详情
export function getLeaderApplication(id: string): Promise<AjaxResult<LeaderApplicationDetailVo>> {
  return request({
    url: '/dd/leaderApplication/' + id,
    method: 'get'
  })
}

// 审核通过（创建团长账号、团长档案与自提点）
export function approveLeaderApplication(data: LeaderApplicationApproveCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/leaderApplication/approve',
    method: 'post',
    data: data
  })
}

// 审核拒绝
export function rejectLeaderApplication(data: LeaderApplicationRejectCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/leaderApplication/reject',
    method: 'post',
    data: data
  })
}
