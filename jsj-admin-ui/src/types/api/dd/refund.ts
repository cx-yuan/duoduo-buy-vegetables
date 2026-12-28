import type { AdminOrderItemVo } from './order'

/** 后台售后退款查询参数 */
export interface AdminRefundQueryParams {
  pageNum?: number
  pageSize?: number
  refundNo?: string
  orderNo?: string
  userId?: string
  pickupPointId?: string
  status?: string | number
  beginTime?: string
  endTime?: string
}

/** 后台售后退款列表行 */
export interface AdminRefundListVo {
  refundId?: string
  refundNo?: string
  orderId?: string
  orderNo?: string
  consumerNickname?: string
  pickupPointId?: string
  pickupPointName?: string
  paidAmountCent?: string | number
  refundAmountCent?: string | number
  reason?: string
  status?: number
  orderStatus?: number
  payStatus?: number
  createTime?: string
  batchId?: string
  batchStatus?: number
  canExecuteRefund?: boolean
  executeBlockReason?: string
}

/** 后台售后退款详情 */
export interface AdminRefundDetailVo {
  refundId?: string
  refundNo?: string
  orderId?: string
  orderNo?: string
  status?: number
  refundAmountCent?: string | number
  reason?: string
  description?: string
  imageUrls?: string[]
  createTime?: string
  updateTime?: string
  auditBy?: string
  auditByName?: string
  auditTime?: string
  auditRemark?: string
  refundTime?: string
  orderStatus?: number
  payStatus?: number
  orderTotalAmountCent?: string | number
  orderPaidAmountCent?: string | number
  orderRefundAmountCent?: string | number
  orderTotalQuantity?: number
  pickupDate?: string
  orderCreateTime?: string
  payTime?: string
  deliveryTime?: string
  receiveTime?: string
  finishTime?: string
  cancelTime?: string
  orderRemark?: string
  consumerId?: string
  consumerNickname?: string
  consumerPhone?: string
  consumerAvatar?: string
  consumerStatus?: number
  pickupPointId?: string
  pickupPointName?: string
  pickupPointAddress?: string
  pickupContactName?: string
  pickupContactPhone?: string
  batchId?: string
  batchNo?: string
  batchStatus?: number
  batchDispatchTime?: string
  batchReceiveTime?: string
  canExecuteRefund?: boolean
  executeBlockReason?: string
  items?: AdminOrderItemVo[]
}

/** 后台退款审核入参 */
export interface AdminRefundAuditCommand {
  refundId?: string
  auditResult?: number
  auditRemark?: string
}

/** 后台退款审核结果 */
export interface AdminRefundAuditResultVo {
  refundId?: string
  refundNo?: string
  status?: number
  auditTime?: string
  auditRemark?: string
}

/** 后台模拟退款执行结果 */
export interface AdminRefundExecuteResultVo {
  refundId?: string
  refundNo?: string
  orderId?: string
  orderNo?: string
  status?: number
  refundTime?: string
  orderStatus?: number
  payStatus?: number
  refundAmountCent?: string | number
  stockReturned?: boolean
  alreadyRefunded?: boolean
  message?: string
}

/** 团长端售后记录查询参数 */
export interface LeaderRefundQueryParams {
  pageNum?: number
  pageSize?: number
  refundNo?: string
  orderNo?: string
  pickupPointId?: string
  status?: string | number
  beginTime?: string
  endTime?: string
}

/** 团长端售后记录列表行 */
export interface LeaderRefundListVo {
  refundId?: string
  refundNo?: string
  orderId?: string
  orderNo?: string
  consumerNickname?: string
  consumerPhone?: string
  pickupPointId?: string
  pickupPointName?: string
  refundAmountCent?: string | number
  reason?: string
  auditRemark?: string
  status?: number
  orderStatus?: number
  payStatus?: number
  totalQuantity?: number
  auditTime?: string
  refundTime?: string
  createTime?: string
  waitReason?: string
  items?: AdminOrderItemVo[]
}

/** 团长端售后记录详情 */
export interface LeaderRefundDetailVo {
  refundId?: string
  refundNo?: string
  orderId?: string
  orderNo?: string
  orderStatus?: number
  payStatus?: number
  orderPaidAmountCent?: string | number
  refundAmountCent?: string | number
  reason?: string
  description?: string
  imageUrls?: string[]
  status?: number
  auditTime?: string
  auditRemark?: string
  refundTime?: string
  createTime?: string
  consumerNickname?: string
  consumerPhone?: string
  pickupPointId?: string
  pickupPointName?: string
  pickupPointAddress?: string
  pickupContactName?: string
  pickupContactPhone?: string
  pickupDate?: string
  totalQuantity?: number
  waitReason?: string
  items?: AdminOrderItemVo[]
}
