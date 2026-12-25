import request from '@/utils/request'
import type {
  AjaxResult,
  TableDataInfo,
  LeaderQueryParams,
  LeaderListVo,
  LeaderDetailVo,
  LeaderCreateCommand,
  LeaderUpdateCommand,
  LeaderStatusCommand
} from '@/types'

// 分页查询团长列表
export function listLeader(query: LeaderQueryParams): Promise<TableDataInfo<LeaderListVo[]>> {
  return request({
    url: '/dd/leader/list',
    method: 'get',
    params: query
  })
}

// 查询团长详情
export function getLeader(id: string): Promise<AjaxResult<LeaderDetailVo>> {
  return request({
    url: '/dd/leader/' + id,
    method: 'get'
  })
}

// 新增团长
export function addLeader(data: LeaderCreateCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/leader',
    method: 'post',
    data: data
  })
}

// 修改团长姓名/手机号
export function updateLeader(data: LeaderUpdateCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/leader',
    method: 'put',
    data: data
  })
}

// 启用/停用团长
export function changeLeaderStatus(data: LeaderStatusCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/leader/changeStatus',
    method: 'put',
    data: data
  })
}
