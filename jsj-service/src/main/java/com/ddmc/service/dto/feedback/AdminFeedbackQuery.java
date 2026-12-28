package com.ddmc.service.dto.feedback;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 后台配送异常反馈查询条件（A12）
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminFeedbackQuery {

    /** 配送批次编号（模糊） */
    private String batchNo;

    /** 自提点ID */
    private Long pickupPointId;

    /** 反馈团长ID */
    private Long leaderId;

    /** 异常类型：1短缺 2破损 3其他 */
    private Integer feedbackType;

    /** 反馈时间范围-开始（yyyy-MM-dd HH:mm:ss） */
    private String beginTime;

    /** 反馈时间范围-结束（yyyy-MM-dd HH:mm:ss） */
    private String endTime;
}
