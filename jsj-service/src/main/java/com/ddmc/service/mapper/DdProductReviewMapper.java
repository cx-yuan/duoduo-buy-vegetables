package com.ddmc.service.mapper;


import com.ddmc.service.dto.mall.MallReviewSummaryVo;
import com.ddmc.service.dto.mall.MallReviewVo;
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
     * 消费者端商品评价汇总（数量与平均分，仅统计未删除且显示的评价）
     */
    MallReviewSummaryVo selectReviewSummary(@Param("spuId") Long spuId);

}
