package com.ddmc.service.mapper;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ddmc.service.dto.mall.MallReviewSummaryVo;
import com.ddmc.service.dto.mall.MallReviewVo;
import com.ddmc.service.dto.review.AdminReviewDetailVo;
import com.ddmc.service.dto.review.AdminReviewListVo;
import com.ddmc.service.dto.review.AdminReviewQuery;
import com.ddmc.service.dto.review.MyReviewItemVo;
import com.ddmc.service.model.DdProductReview;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 商品评价表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdProductReviewMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdProductReviewMapper extends BaseMapper<DdProductReview> {

    /**
     * 消费者端商品评价列表：仅未删除且展示状态为显示（status=1），最新在前
     */
    List<MallReviewVo> selectMallReviews(@Param("spuId") Long spuId, @Param("limit") int limit);

    /**
     * 消费者端商品公开评价分页（仅未删除且展示状态为显示）
     */
    IPage<MallReviewVo> selectMallReviewPage(Page<MallReviewVo> page, @Param("spuId") Long spuId);

    /**
     * 消费者端商品评价汇总（数量与平均分，仅统计未删除且显示的评价）
     */
    MallReviewSummaryVo selectReviewSummary(@Param("spuId") Long spuId);

    /**
     * 批量查询订单明细对应的评价记录（用于订单评价状态与重复评价判断，避免 N+1）
     */
    List<DdProductReview> selectByOrderItemIds(@Param("orderItemIds") List<Long> orderItemIds);

    /**
     * 统计订单明细已有评价数量（包含逻辑删除记录，与 uk_review_order_item 唯一索引语义一致）
     */
    int countByOrderItemId(@Param("orderItemId") Long orderItemId);

    /**
     * 消费者我的评价分页（含被隐藏评价及展示状态）
     */
    IPage<MyReviewItemVo> selectMyReviewPage(Page<MyReviewItemVo> page, @Param("userId") Long userId);

    /**
     * 消费者本人评价详情（校验归属）
     */
    MyReviewItemVo selectMyReviewDetail(@Param("reviewId") Long reviewId, @Param("userId") Long userId);

    /**
     * 后台商品评价列表（商品名称/订单编号/消费者/评分/展示状态/评价时间范围）
     */
    List<AdminReviewListVo> selectAdminReviewList(@Param("query") AdminReviewQuery query);

    /**
     * 后台商品评价详情（评价人信息、关联订单、商品及规格历史快照）
     */
    AdminReviewDetailVo selectAdminReviewDetail(@Param("reviewId") Long reviewId);

}
