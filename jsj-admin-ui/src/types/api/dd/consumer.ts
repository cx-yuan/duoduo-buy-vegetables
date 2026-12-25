/** 消费者列表查询参数 */
export interface ConsumerQueryParams {
  pageNum?: number
  pageSize?: number
  /** 用户ID */
  userId?: string
  /** 用户昵称 */
  nickname?: string
  /** 手机号 */
  phone?: string
  /** 注册来源：1后台创建 2手机号注册 3微信小程序 4微信公众号 5邮箱注册 */
  sourceType?: string | number
  /** 账号状态：0禁用 1正常 */
  status?: string | number
  /** 注册时间起 */
  beginTime?: string
  /** 注册时间止 */
  endTime?: string
}

/** 消费者列表行 */
export interface ConsumerListVo {
  id?: string
  avatar?: string
  nickname?: string
  /** 手机号（脱敏） */
  phone?: string
  sourceType?: number
  registerTime?: string
  lastActiveTime?: string
  status?: number
}

/** 常用自提点 */
export interface ConsumerPickupPointVo {
  pickupPointId?: string
  pointCode?: string
  pointName?: string
  province?: string
  city?: string
  district?: string
  address?: string
  contactName?: string
  contactPhone?: string
  businessHours?: string
  status?: number
}

/** 消费者详情 */
export interface ConsumerDetailVo {
  id?: string
  avatar?: string
  nickname?: string
  bio?: string
  phone?: string
  sourceType?: number
  registerTime?: string
  lastActiveTime?: string
  status?: number
  pickupPoint?: ConsumerPickupPointVo | null
}

/** 消费者账号启停入参 */
export interface ConsumerStatusCommand {
  userId?: string
  status?: number
}
