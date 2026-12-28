package com.ddmc.service.dto.feedback;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 团长端配送异常反馈记录查询条件（L06，仅本人所属自提点）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderFeedbackQuery {

    /** 配送批次ID（可选） */
    private Long batchId;

    /** 自提点ID（可选，必须属于当前团长） */
    private Long pickupPointId;

    /** 异常类型：1短缺 2破损 3其他（可选） */
    private Integer feedbackType;

    /** 反馈日期（yyyy-MM-dd，可选） */
    private String feedbackDate;
}
