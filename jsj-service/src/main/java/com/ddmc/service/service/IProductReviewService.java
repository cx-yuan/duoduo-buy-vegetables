package com.ddmc.service.service;

import com.ddmc.service.dto.review.MyReviewItemVo;
import com.ddmc.service.dto.review.MyReviewPageVo;
import com.ddmc.service.dto.review.MyReviewQuery;
import com.ddmc.service.dto.review.OrderReviewInfoVo;
import com.ddmc.service.dto.review.ReviewSubmitCommand;
import com.ddmc.service.dto.review.ReviewSubmitResultVo;

/**
 * 消费者商品评价服务（C13）
 *
 * <p>仅允许消费者评价属于本人且已完成、已支付的订单商品；进行中售后及已退款订单不可评价；
 * 每条订单明细仅允许评价一次（uk_review_order_item 唯一索引 + 订单行锁 + 事务防并发重复评价）；
 * user_id 取当前登录身份，spu_id/sku_id 取真实订单明细，不信任客户端传值；新增评价默认显示。</p>
 */
public interface IProductReviewService {

    /**
     * 查询订单待评价商品及评价资格（后端判定，前端不得仅根据订单状态推断）
     */
    OrderReviewInfoVo getOrderReviewInfo(Long userId, Long orderId);

    /**
     * 提交指定订单明细评价（仅评分/带内容；不提供追评、回复、图片、点赞等扩展）
     */
    ReviewSubmitResultVo submitReview(Long userId, ReviewSubmitCommand command);

    /**
     * 分页查询本人评价记录（含被隐藏评价及展示状态）
     */
    MyReviewPageVo selectMyReviews(Long userId, MyReviewQuery query);

    /**
     * 查询本人评价详情（仅本人评价）
     */
    MyReviewItemVo selectMyReviewDetail(Long userId, Long reviewId);
}
