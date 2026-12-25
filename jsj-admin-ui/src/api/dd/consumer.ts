import request from '@/utils/request'
import type {
  AjaxResult,
  TableDataInfo,
  ConsumerQueryParams,
  ConsumerListVo,
  ConsumerDetailVo,
  ConsumerStatusCommand
} from '@/types'

// 分页查询消费者列表
export function listConsumer(query: ConsumerQueryParams): Promise<TableDataInfo<ConsumerListVo[]>> {
  return request({
    url: '/dd/consumer/list',
    method: 'get',
    params: query
  })
}

// 查询消费者详情
export function getConsumer(userId: string): Promise<AjaxResult<ConsumerDetailVo>> {
  return request({
    url: '/dd/consumer/' + userId,
    method: 'get'
  })
}

// 启用/停用消费者账号
export function changeConsumerStatus(data: ConsumerStatusCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/consumer/changeStatus',
    method: 'put',
    data: data
  })
}
