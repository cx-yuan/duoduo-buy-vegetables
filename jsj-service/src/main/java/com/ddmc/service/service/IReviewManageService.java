package com.ddmc.service.service;

import com.ddmc.service.dto.review.AdminReviewDetailVo;
import com.ddmc.service.dto.review.AdminReviewListVo;
import com.ddmc.service.dto.review.AdminReviewQuery;
import com.ddmc.service.dto.review.ReviewStatusCommand;

import java.util.List;

/**
 * 后台商品评价管理服务（A15）
 *
 * <p>仅提供分页列表、详情、显示/隐藏（展示状态修改）能力；
 * 管理员不可修改消费者评分、评价内容、评价人或关联订单，不提供删除评价接口。</p>
 */
public interface IReviewManageService {

    /**
     * 商品评价列表（商品名称/订单编号/消费者/评分/展示状态/评价时间范围）
     */
    List<AdminReviewListVo> selectReviewList(AdminReviewQuery query);

    /**
     * 商品评价详情（评价人基本信息、评分内容、展示状态、关联订单、商品及规格历史快照）
     */
    AdminReviewDetailVo selectReviewDetail(Long reviewId);

    /**
     * 修改评价展示状态（0隐藏 1显示），记录后台操作人
     */
    boolean changeStatus(ReviewStatusCommand command);
}
