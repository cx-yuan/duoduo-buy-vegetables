package com.ddmc.service.dto.feedback;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 批次商品快照汇总行（内部映射用：批次 + SKU + 应配送数量）
 */
@Getter
@Setter
@NoArgsConstructor
public class FeedbackSkuSnapshotRow {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long spuId;

    private String spuName;

    private String skuName;

    private String specText;

    private String unitName;

    private String imageUrl;

    /** 应配送数量 */
    private Integer deliverQuantity;
}
