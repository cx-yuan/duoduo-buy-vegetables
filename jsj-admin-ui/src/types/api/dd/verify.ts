import type { AdminOrderItemVo } from './order'
import type { LeaderOrderDetailVo } from './delivery'
import type { AdminOrderDetailVo } from './order'

/** 提货码查询/核销入参 */
export interface PickupCodeCommand {
  pickupCode?: string
  /** 确认核销时与预览绑定的订单ID */
  orderId?: string
}

/** 订单涉及商品的配送异常提醒（来自所属批次真实异常反馈记录，仅提醒，不代表本订单实际缺货） */
export interface PickupVerifyFeedbackRemindVo {
  skuId?: string
  spuName?: string
  skuName?: string
  specText?: string
  shortageQuantity?: number
  damageQuantity?: number
  otherQuantity?: number
}

/** 团长提货码查询结果（待核销订单信息，只读） */
export interface PickupVerifyOrderVo {
  orderId?: string
  orderNo?: string
  consumerNickname?: string
  consumerPhone?: string
  pickupPointId?: string
  pickupPointName?: string
  pickupPointAddress?: string
  pickupDate?: string
  totalQuantity?: number
  paidAmountCent?: string | number
  orderStatus?: number
  receiveTime?: string
  payTime?: string
  createTime?: string
  items?: AdminOrderItemVo[]
  feedbackReminders?: PickupVerifyFeedbackRemindVo[]
}

/** 团长确认核销结果（verifyStatus：1=本次核销成功，2=该订单已核销） */
export interface PickupVerifyResultVo {
  orderId?: string
  orderNo?: string
  verifyStatus?: number
  verifyTime?: string
  leaderId?: string
  leaderName?: string
  message?: string
}

/** 团长端核销记录查询参数 */
export interface LeaderVerifyLogQueryParams {
  pageNum?: number
  pageSize?: number
  orderNo?: string
  pickupPointId?: string
  verifyDate?: string
}

/** 团长端核销记录列表行 */
export interface LeaderVerifyLogListVo {
  logId?: string
  orderId?: string
  orderNo?: string
  consumerNickname?: string
  consumerPhone?: string
  pickupPointId?: string
  pickupPointName?: string
  totalQuantity?: number
  paidAmountCent?: string | number
  pickupCodeMasked?: string
  verifyTime?: string
  leaderId?: string
  leaderName?: string
}

/** 团长端核销记录详情 */
export interface LeaderVerifyLogDetailVo {
  logId?: string
  orderId?: string
  orderNo?: string
  pickupCodeMasked?: string
  verifyTime?: string
  leaderId?: string
  leaderName?: string
  orderDetail?: LeaderOrderDetailVo
}

/** 后台核销记录查询参数 */
export interface AdminVerifyLogQueryParams {
  pageNum?: number
  pageSize?: number
  orderNo?: string
  userId?: string
  pickupPointId?: string
  leaderId?: string
  beginTime?: string
  endTime?: string
}

/** 后台核销记录列表行 */
export interface AdminVerifyLogListVo {
  logId?: string
  orderId?: string
  orderNo?: string
  consumerNickname?: string
  pickupPointId?: string
  pickupPointName?: string
  leaderId?: string
  leaderName?: string
  totalQuantity?: number
  paidAmountCent?: string | number
  pickupCodeMasked?: string
  verifyTime?: string
}

/** 后台核销记录详情 */
export interface AdminVerifyLogDetailVo {
  logId?: string
  orderId?: string
  orderNo?: string
  pickupCodeMasked?: string
  verifyTime?: string
  leaderId?: string
  leaderName?: string
  leaderPhone?: string
  leaderUserName?: string
  orderDetail?: AdminOrderDetailVo
}
