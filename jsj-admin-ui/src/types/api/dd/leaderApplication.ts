/** 团长入驻申请列表查询参数 */
export interface LeaderApplicationQueryParams {
  pageNum?: number
  pageSize?: number
  /** 申请人姓名 */
  applicantName?: string
  /** 手机号 */
  phone?: string
  /** 拟经营自提点名称 */
  pointName?: string
  /** 审核状态：0待审核 1通过 2拒绝 */
  auditStatus?: string | number
  /** 申请时间起 */
  beginTime?: string
  /** 申请时间止 */
  endTime?: string
}

/** 团长入驻申请列表行 */
export interface LeaderApplicationListVo {
  id?: string
  userId?: string
  applicantName?: string
  phone?: string
  pointName?: string
  province?: string
  city?: string
  district?: string
  address?: string
  applyRemark?: string
  auditStatus?: number
  auditTime?: string
  auditRemark?: string
  createTime?: string
  updateTime?: string
}

/** 消费者基本信息（手机号脱敏） */
export interface LeaderApplicationConsumerInfo {
  userId?: string
  nickname?: string
  avatar?: string
  phone?: string
  status?: number
  registerTime?: string
  lastActiveTime?: string
}

/** 审核通过后关联的团长信息 */
export interface LeaderApplicationLeaderInfo {
  leaderId?: string
  leaderName?: string
  phone?: string
  userName?: string
  status?: number
}

/** 审核通过后关联的自提点信息 */
export interface LeaderApplicationPickupPointInfo {
  pickupPointId?: string
  pointCode?: string
  pointName?: string
  province?: string
  city?: string
  district?: string
  address?: string
  fullAddress?: string
  contactName?: string
  contactPhone?: string
  businessHours?: string
  status?: number
}

/** 团长入驻申请详情 */
export interface LeaderApplicationDetailVo extends LeaderApplicationListVo {
  auditBy?: string
  auditByName?: string
  leaderId?: string
  pickupPointId?: string
  consumer?: LeaderApplicationConsumerInfo
  approvedLeader?: LeaderApplicationLeaderInfo
  approvedPickupPoint?: LeaderApplicationPickupPointInfo
}

/** 审核通过入参（初始密码仅用于创建后台账号，不落库、不返回） */
export interface LeaderApplicationApproveCommand {
  id?: string
  userName?: string
  password?: string
  pointCode?: string
  businessHours?: string
  contactName?: string
  contactPhone?: string
  auditRemark?: string
}

/** 审核拒绝入参 */
export interface LeaderApplicationRejectCommand {
  id?: string
  auditRemark?: string
}
