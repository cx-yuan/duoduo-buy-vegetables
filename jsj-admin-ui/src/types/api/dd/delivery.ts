/** 待配送订单汇总查询参数 */
export interface DeliveryPendingQueryParams {
  pageNum?: number
  pageSize?: number
  pickupPointId?: string
  pickupDate?: string
}

/** 配送商品SKU汇总（订单明细快照聚合） */
export interface DeliverySkuSummaryVo {
  skuId?: string
  spuId?: string
  spuName?: string
  skuName?: string
  specText?: string
  unitName?: string
  imageUrl?: string
  quantity?: number
}

/** 待配送订单汇总分组行 */
export interface DeliveryPendingGroupVo {
  pickupPointId?: string
  pickupPointName?: string
  pickupPointAddress?: string
  pickupDate?: string
  orderCount?: number
  totalQuantity?: number
  skuList?: DeliverySkuSummaryVo[]
}

/** 待配送分组下的具体订单 */
export interface DeliveryPendingOrderVo {
  orderId?: string
  orderNo?: string
  consumerNickname?: string
  totalQuantity?: number
  paidAmountCent?: string | number
  orderStatus?: number
  payStatus?: number
  payTime?: string
  pickupDate?: string
  createTime?: string
  /** 是否存在待审核/审核通过的退款申请（存在时不得加入配送批次） */
  hasActiveRefund?: boolean
}

/** 待配送分组详情 */
export interface DeliveryPendingGroupDetailVo {
  pickupPointId?: string
  pickupPointName?: string
  pickupPointAddress?: string
  pickupDate?: string
  orderCount?: number
  totalQuantity?: number
  skuList?: DeliverySkuSummaryVo[]
  orders?: DeliveryPendingOrderVo[]
}

/** 创建配送批次入参 */
export interface DeliveryBatchCreateCommand {
  pickupPointId?: string
  pickupDate?: string
  orderIds?: string[]
}

/** 配送批次列表查询参数 */
export interface DeliveryBatchQueryParams {
  pageNum?: number
  pageSize?: number
  batchNo?: string
  pickupPointId?: string
  pickupDate?: string
  status?: string | number
}

/** 配送批次列表行 */
export interface DeliveryBatchListVo {
  batchId?: string
  batchNo?: string
  pickupPointId?: string
  pickupPointName?: string
  pickupDate?: string
  orderCount?: number
  totalQuantity?: number
  status?: number
  createTime?: string
  dispatchTime?: string
  receiveTime?: string
}

/** 配送批次关联订单行 */
export interface DeliveryBatchOrderVo {
  orderId?: string
  orderNo?: string
  consumerNickname?: string
  totalQuantity?: number
  paidAmountCent?: string | number
  orderStatus?: number
  payStatus?: number
  pickupDate?: string
  createTime?: string
  payTime?: string
  deliveryTime?: string
  receiveTime?: string
}

/** 配送批次详情 */
export interface DeliveryBatchDetailVo {
  batchId?: string
  batchNo?: string
  pickupPointId?: string
  pickupDate?: string
  status?: number
  remark?: string
  orderCount?: number
  totalQuantity?: number
  createTime?: string
  dispatchTime?: string
  receiveTime?: string
  receiveLeaderId?: string
  receiveLeaderName?: string
  pickupPointName?: string
  pickupPointAddress?: string
  pickupPointContactName?: string
  pickupPointContactPhone?: string
  pickupPointBusinessHours?: string
  pickupPointStatus?: number
  leaderId?: string
  leaderName?: string
  leaderPhone?: string
  leaderUserName?: string
  skuList?: DeliverySkuSummaryVo[]
  orders?: DeliveryBatchOrderVo[]
}

/** 团长端配送批次查询参数 */
export interface LeaderDeliveryBatchQueryParams {
  pageNum?: number
  pageSize?: number
  pickupPointId?: string
  pickupDate?: string
  status?: string | number
}

/** 团长端自提订单查询参数 */
export interface LeaderOrderQueryParams {
  pageNum?: number
  pageSize?: number
  orderNo?: string
  pickupPointId?: string
  pickupDate?: string
  orderStatus?: string | number
}

/** 团长端自提订单列表行 */
export interface LeaderOrderListVo {
  orderId?: string
  orderNo?: string
  consumerNickname?: string
  pickupPointId?: string
  pickupPointName?: string
  totalQuantity?: number
  paidAmountCent?: string | number
  pickupDate?: string
  orderStatus?: number
  /** 关联最新退款申请状态：0待审核 1待退款 2审核拒绝 3已退款（无退款申请为空） */
  refundStatus?: number
  refundNo?: string
  deliveryTime?: string
  receiveTime?: string
  createTime?: string
}

/** 团长端订单商品快照 */
export interface LeaderOrderItemVo {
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

/** 团长端订单详情（快照） */
export interface LeaderOrderDetailInner {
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
  items?: LeaderOrderItemVo[]
}

/** 团长端订单详情（订单快照 + 消费者脱敏信息） */
export interface LeaderOrderDetailVo {
  order?: LeaderOrderDetailInner
  consumerNickname?: string
  consumerPhone?: string
  consumerAvatar?: string
}
