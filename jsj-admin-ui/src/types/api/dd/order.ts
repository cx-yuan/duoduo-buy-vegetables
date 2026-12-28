/** 后台订单列表查询参数 */
export interface AdminOrderQueryParams {
  pageNum?: number
  pageSize?: number
  orderNo?: string
  userId?: string
  pickupPointId?: string
  orderStatus?: string | number
  payStatus?: string | number
  beginTime?: string
  endTime?: string
  pickupDate?: string
}

/** 后台订单列表行 */
export interface AdminOrderListVo {
  orderId?: string
  orderNo?: string
  userId?: string
  consumerNickname?: string
  consumerPhone?: string
  consumerAvatar?: string
  pickupPointId?: string
  pickupPointName?: string
  totalQuantity?: number
  totalAmountCent?: string | number
  paidAmountCent?: string | number
  orderStatus?: number
  payStatus?: number
  pickupDate?: string
  createTime?: string
}

/** 订单商品快照 */
export interface AdminOrderItemVo {
  id?: string
  spuId?: string
  skuId?: string
  spuName?: string
  skuName?: string
  specText?: string
  unitName?: string
  imageUrl?: string
  unitPriceCent?: string | number
  quantity?: number
  amountCent?: string | number
}

/** 订单详情（快照） */
export interface AdminOrderDetailInner {
  orderId?: string
  orderNo?: string
  userId?: string
  orderStatus?: number
  payStatus?: number
  totalQuantity?: number
  totalAmountCent?: string | number
  paidAmountCent?: string | number
  refundAmountCent?: string | number
  pickupPointId?: string
  pickupPointName?: string
  pickupPointAddress?: string
  pickupContactName?: string
  pickupContactPhone?: string
  pickupDate?: string
  pickupCode?: string
  verified?: boolean
  verifyTime?: string
  refundId?: string
  refundNo?: string
  refundStatus?: number
  canApplyRefund?: boolean
  refundApplyBlockReason?: string
  refundWaitReason?: string
  remark?: string
  cancelReason?: string
  payTime?: string
  deliveryTime?: string
  receiveTime?: string
  finishTime?: string
  cancelTime?: string
  createTime?: string
  updateTime?: string
  canPay?: boolean
  canCancel?: boolean
  payBlockReason?: string
  items?: AdminOrderItemVo[]
}

/** 后台订单详情（订单快照 + 消费者信息） */
export interface AdminOrderDetailVo {
  order?: AdminOrderDetailInner
  consumerId?: string
  consumerNickname?: string
  consumerPhone?: string
  consumerAvatar?: string
  consumerStatus?: number
}
