package com.ddmc.service.dto.review;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 后台商品评价管理查询条件（A15）
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminReviewQuery {

    /** 商品名称（模糊，基于订单明细历史快照） */
    private String spuName;

    /** 订单编号（模糊） */
    private String orderNo;

    /** 评价消费者ID */
    private Long userId;

    /** 评分：1-5 */
    private Integer score;

    /** 展示状态：0隐藏 1显示 */
    private Integer status;

    /** 评价时间范围-开始（yyyy-MM-dd HH:mm:ss） */
    private String beginTime;

    /** 评价时间范围-结束（yyyy-MM-dd HH:mm:ss） */
    private String endTime;
}
