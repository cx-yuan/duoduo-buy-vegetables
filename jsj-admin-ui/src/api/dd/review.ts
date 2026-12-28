import request from '@/utils/request'
import type {
  AjaxResult,
  TableDataInfo,
  AdminReviewQueryParams,
  AdminReviewListVo,
  AdminReviewDetailVo,
  ReviewStatusCommand
} from '@/types'

// 分页查询商品评价列表（A15）
export function listAdminReviews(query: AdminReviewQueryParams): Promise<TableDataInfo<AdminReviewListVo[]>> {
  return request({
    url: '/dd/review/list',
    method: 'get',
    params: query
  })
}

// 查询商品评价详情
export function getAdminReview(reviewId: string): Promise<AjaxResult<AdminReviewDetailVo>> {
  return request({
    url: '/dd/review/' + reviewId,
    method: 'get'
  })
}

// 修改评价展示状态（0隐藏 1显示）
export function changeReviewStatus(data: ReviewStatusCommand): Promise<AjaxResult> {
  return request({
    url: '/dd/review/status',
    method: 'put',
    data: data
  })
}
