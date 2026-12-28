package com.ddmc.service.dto.feedback;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 订单涉及SKU在所属批次的异常反馈汇总行（按 SKU + 异常类型聚合，内部映射用）
 */
@Getter
@Setter
@NoArgsConstructor
public class OrderSkuFeedbackRow {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    /** 异常类型：1短缺 2破损 3其他 */
    private Integer feedbackType;

    private Integer quantity;
}
