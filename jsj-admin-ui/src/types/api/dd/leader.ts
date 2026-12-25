import type { PickupPointListVo } from './pickup'

/** 团长列表查询参数 */
export interface LeaderQueryParams {
  pageNum?: number
  pageSize?: number
  /** 团长姓名 */
  leaderName?: string
  /** 登录账号 */
  userName?: string
  /** 手机号 */
  phone?: string
  /** 状态：0停用 1启用 */
  status?: string | number
}

/** 团长列表行 */
export interface LeaderListVo {
  id?: string
  userId?: string
  leaderName?: string
  phone?: string
  userName?: string
  status?: number
  pickupPointCount?: number
  createTime?: string
}

/** 团长详情 */
export interface LeaderDetailVo extends LeaderListVo {
  updateTime?: string
  pickupPoints?: PickupPointListVo[]
}

/** 团长下拉选项 */
export interface LeaderOptionVo {
  id?: string
  leaderName?: string
  userName?: string
  phone?: string
  status?: number
}

/** 新增团长入参 */
export interface LeaderCreateCommand {
  userName?: string
  password?: string
  leaderName?: string
  phone?: string
}

/** 修改团长入参 */
export interface LeaderUpdateCommand {
  id?: string
  leaderName?: string
  phone?: string
}

/** 团长启停入参 */
export interface LeaderStatusCommand {
  id?: string
  status?: number
}
