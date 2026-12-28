/** 团长可反馈异常的配送批次选项 */
export interface FeedbackBatchOptionVo {
  batchId?: string
  batchNo?: string
  pickupPointId?: string
  pickupPointName?: string
  pickupDate?: string
  status?: number
}

/** 批次商品汇总（异常反馈用） */
export interface FeedbackSkuSummaryVo {
  skuId?: string
  spuId?: string
  spuName?: string
  skuName?: string
  specText?: string
  unitName?: string
  imageUrl?: string
  deliverQuantity?: number
  abnormalQuantity?: number
  availableQuantity?: number
}

/** 配送批次异常反馈汇总 */
export interface FeedbackBatchSummaryVo {
  batchId?: string
  batchNo?: string
  pickupPointId?: string
  pickupPointName?: string
  pickupPointAddress?: string
  pickupDate?: string
  status?: number
  dispatchTime?: string
  receiveTime?: string
  skuList?: FeedbackSkuSummaryVo[]
}

/** 提交配送异常反馈入参 */
export interface DeliveryFeedbackCreateCommand {
  batchId?: string
  feedbackType?: number
  skuId?: string
  quantity?: number
  content?: string
}

/** 团长端反馈记录查询参数 */
export interface LeaderFeedbackQueryParams {
  pageNum?: number
  pageSize?: number
  batchId?: string
  pickupPointId?: string
  feedbackType?: string | number
  feedbackDate?: string
}

/** 团长端反馈记录列表行 */
export interface LeaderFeedbackListVo {
  feedbackId?: string
  batchId?: string
  batchNo?: string
  pickupPointId?: string
  pickupPointName?: string
  skuId?: string
  spuName?: string
  skuName?: string
  specText?: string
  unitName?: string
  imageUrl?: string
  deliverQuantity?: number
  feedbackType?: number
  quantity?: number
  content?: string
  leaderId?: string
  leaderName?: string
  createTime?: string
}

/** 团长端反馈记录详情 */
export interface LeaderFeedbackDetailVo {
  feedbackId?: string
  batchId?: string
  batchNo?: string
  pickupDate?: string
  batchStatus?: number
  pickupPointId?: string
  pickupPointName?: string
  pickupPointAddress?: string
  pickupPointContactName?: string
  pickupPointContactPhone?: string
  leaderId?: string
  leaderName?: string
  leaderPhone?: string
  leaderUserName?: string
  skuId?: string
  spuName?: string
  skuName?: string
  specText?: string
  unitName?: string
  imageUrl?: string
  deliverQuantity?: number
  abnormalQuantity?: number
  feedbackType?: number
  quantity?: number
  content?: string
  createTime?: string
}

/** 后台配送异常反馈查询参数 */
export interface AdminFeedbackQueryParams {
  pageNum?: number
  pageSize?: number
  batchNo?: string
  pickupPointId?: string
  leaderId?: string
  feedbackType?: string | number
  beginTime?: string
  endTime?: string
}

/** 后台配送异常反馈列表行 */
export interface AdminFeedbackListVo {
  feedbackId?: string
  batchId?: string
  batchNo?: string
  pickupPointId?: string
  pickupPointName?: string
  leaderId?: string
  leaderName?: string
  skuId?: string
  spuName?: string
  skuName?: string
  specText?: string
  unitName?: string
  imageUrl?: string
  deliverQuantity?: number
  feedbackType?: number
  quantity?: number
  content?: string
  createTime?: string
}

/** 后台配送异常反馈详情 */
export interface AdminFeedbackDetailVo {
  feedbackId?: string
  batchId?: string
  batchNo?: string
  pickupDate?: string
  batchStatus?: number
  dispatchTime?: string
  receiveTime?: string
  pickupPointId?: string
  pickupPointName?: string
  pickupPointAddress?: string
  pickupPointContactName?: string
  pickupPointContactPhone?: string
  leaderId?: string
  leaderName?: string
  leaderPhone?: string
  leaderUserName?: string
  skuId?: string
  spuName?: string
  skuName?: string
  specText?: string
  unitName?: string
  imageUrl?: string
  deliverQuantity?: number
  abnormalQuantity?: number
  feedbackType?: number
  quantity?: number
  content?: string
  createTime?: string
}
