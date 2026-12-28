package com.ddmc.service.dto.feedback;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 批次各SKU已反馈短缺+破损累计数量（内部映射用）
 */
@Getter
@Setter
@NoArgsConstructor
public class FeedbackAbnormalSkuRow {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    private Integer quantity;
}
