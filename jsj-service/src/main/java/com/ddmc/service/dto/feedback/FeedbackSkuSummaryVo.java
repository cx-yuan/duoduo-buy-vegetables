package com.ddmc.service.dto.feedback;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 配送批次商品汇总（异常反馈用，基于订单明细历史快照）
 */
@Getter
@Setter
@NoArgsConstructor
public class FeedbackSkuSummaryVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long spuId;

    /** 商品名称快照 */
    private String spuName;

    /** SKU名称快照 */
    private String skuName;

    /** 规格快照 */
    private String specText;

    /** 销售单位快照 */
    private String unitName;

    /** 商品图片快照 */
    private String imageUrl;

    /** 应配送数量（该批次订单明细快照合计） */
    private Integer deliverQuantity;

    /** 已反馈短缺+破损累计数量 */
    private Integer abnormalQuantity;

    /** 剩余可反馈数量（应配送 - 已反馈短缺/破损） */
    private Integer availableQuantity;
}
