/** 销售趋势自然日数据点（金额单位：分，字符串传输） */
export interface SalesTrendPointVo {
  date: string
  paidAmountCent: string
  refundAmountCent: string
  netSalesCent: string
}

/** 平台管理员工作台数据（A18） */
export interface PlatformDashboardVo {
  statDate: string
  statStartTime: string
  statEndTime: string
  timezone: string
  paidAmountCent: string
  refundAmountCent: string
  netSalesCent: string
  orderCount: number
  paidOrderCount: number
  spuCount: number
  pendingDeliveryOrderCount: number
  stockWarningSkuCount: number
  outOfStockSkuCount: number
  pendingRefundCount: number
  pendingLeaderApplicationCount: number
  trend7d: SalesTrendPointVo[]
  trend30d: SalesTrendPointVo[]
  updateTime?: string
}

/** 团长工作台所属自提点 */
export interface LeaderDashboardPointVo {
  id?: string
  pointCode?: string
  pointName?: string
  fullAddress?: string
  status?: number
}

/** 社区团长工作台数据（L01） */
export interface LeaderDashboardVo {
  statDate: string
  timezone: string
  leaderId?: string
  leaderName?: string
  phone?: string
  pickupPoints: LeaderDashboardPointVo[]
  pendingReceiveBatchCount: number
  pendingPickupOrderCount: number
  pendingPickupAvailableCount: number
  pendingPickupBlockedCount: number
  completedOrderCount: number
  todayVerifiedCount: number
  todayVerifyDate?: string
  updateTime?: string
}
