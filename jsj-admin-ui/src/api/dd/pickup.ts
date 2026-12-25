import request from '@/utils/request'
import type {
  AjaxResult,
  TableDataInfo,
  LeaderOptionVo,
  PickupPointQueryParams,
  PickupPointListVo,
  PickupPointSaveCommand,
  PickupPointStatusCommand,
  LeaderPickupPointUpdateCommand
} from '@/types'

// 分页查询自提点列表（平台管理员）
export function listPickupPoint(query: PickupPointQueryParams): Promise<TableDataInfo<PickupPointListVo[]>> {
  return request({
    url: '/dd/pickupPoint/list',
    method: 'get',
    params: query
  })
}

// 查询团长下拉选项（负责人选择）
export function listPickupPointLeaderOptions(): Promise<AjaxResult<LeaderOptionVo[]>> {
  return request({
    url: '/dd/pickupPoint/leaderOptions',
    method: 'get'
  })
}

// 查询自提点详情
export function getPickupPoint(id: string): Promise<AjaxResult<PickupPointListVo>> {
  return request({
    url: '/dd/pickupPoint/' + id,
    method: 'get'
  })
}

// 新增自提点
export function addPickupPoint(data: PickupPointSaveCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/pickupPoint',
    method: 'post',
    data: data
  })
}

// 编辑自提点
export function updatePickupPoint(data: PickupPointSaveCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/pickupPoint',
    method: 'put',
    data: data
  })
}

// 启用/停用自提点
export function changePickupPointStatus(data: PickupPointStatusCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/pickupPoint/changeStatus',
    method: 'put',
    data: data
  })
}

// 团长端：查询本人负责的自提点列表
export function listLeaderPickupPoints(): Promise<AjaxResult<PickupPointListVo[]>> {
  return request({
    url: '/dd/leaderPickupPoint/list',
    method: 'get'
  })
}

// 团长端：维护本人自提点联系方式
export function updateLeaderPickupPoint(data: LeaderPickupPointUpdateCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/leaderPickupPoint',
    method: 'put',
    data: data
  })
}
