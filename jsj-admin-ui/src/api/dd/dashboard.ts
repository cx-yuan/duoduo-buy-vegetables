import request from '@/utils/request'
import type { AjaxResult, PlatformDashboardVo, LeaderDashboardVo } from '@/types'

// 平台管理员首页工作台统计（A18，仅平台管理员）
export function getPlatformDashboard(): Promise<AjaxResult<PlatformDashboardVo>> {
  return request({
    url: '/dd/dashboard/platform',
    method: 'get'
  })
}

// 社区团长首页工作台统计（L01，仅社区团长，仅统计本人所属自提点）
export function getLeaderDashboard(): Promise<AjaxResult<LeaderDashboardVo>> {
  return request({
    url: '/dd/dashboard/leader',
    method: 'get'
  })
}
