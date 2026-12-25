/** 自提点列表查询参数 */
export interface PickupPointQueryParams {
  pageNum?: number
  pageSize?: number
  /** 自提点名称 */
  pointName?: string
  /** 自提点编码 */
  pointCode?: string
  /** 所属地区关键词 */
  regionKeyword?: string
  /** 负责人（团长ID） */
  leaderId?: string
  /** 状态：0停用 1启用 */
  status?: string | number
}

/** 自提点列表行 / 详情 */
export interface PickupPointListVo {
  id?: string
  leaderId?: string
  leaderName?: string
  leaderUserName?: string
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
  createTime?: string
  updateTime?: string
}

/** 自提点新增/编辑入参 */
export interface PickupPointSaveCommand {
  id?: string
  pointCode?: string
  pointName?: string
  province?: string
  city?: string
  district?: string
  address?: string
  leaderId?: string
  contactName?: string
  contactPhone?: string
  businessHours?: string
  status?: number
}

/** 自提点启停入参 */
export interface PickupPointStatusCommand {
  id?: string
  status?: number
}

/** 团长维护自提点联系方式入参（仅联系人、联系电话、营业时间） */
export interface LeaderPickupPointUpdateCommand {
  pickupPointId?: string
  contactName?: string
  contactPhone?: string
  businessHours?: string
}
