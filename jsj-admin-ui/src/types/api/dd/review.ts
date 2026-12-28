/** 后台商品评价查询参数 */
export interface AdminReviewQueryParams {
  pageNum?: number
  pageSize?: number
  spuName?: string
  orderNo?: string
  userId?: string
  score?: string | number
  status?: string | number
  beginTime?: string
  endTime?: string
}

/** 后台商品评价列表行 */
export interface AdminReviewListVo {
  reviewId?: string
  orderItemId?: string
  orderId?: string
  orderNo?: string
  userId?: string
  consumerNickname?: string
  spuId?: string
  skuId?: string
  spuName?: string
  skuName?: string
  specText?: string
  unitName?: string
  imageUrl?: string
  score?: number
  content?: string
  status?: number
  createTime?: string
}

/** 后台商品评价详情 */
export interface AdminReviewDetailVo {
  reviewId?: string
  score?: number
  content?: string
  status?: number
  createTime?: string
  updateTime?: string
  userId?: string
  consumerNickname?: string
  consumerPhone?: string
  consumerAvatar?: string
  consumerStatus?: number
  orderId?: string
  orderNo?: string
  orderStatus?: number
  payStatus?: number
  orderCreateTime?: string
  orderItemId?: string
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

/** 修改评价展示状态入参 */
export interface ReviewStatusCommand {
  reviewId?: string
  status?: number
}
