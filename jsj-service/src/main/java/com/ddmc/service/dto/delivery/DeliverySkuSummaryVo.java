package com.ddmc.service.dto.delivery;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 配送商品SKU汇总（基于订单明细快照聚合，不使用商品当前库存/当前售价）
 */
@Getter
@Setter
@NoArgsConstructor
public class DeliverySkuSummaryVo {

    /** 所属自提点ID（仅用于分组映射，不输出给前端） */
    @JsonIgnore
    private Long groupPickupPointId;

    /** 所属提货日期（yyyy-MM-dd，仅用于分组映射，不输出给前端） */
    @JsonIgnore
    private String groupPickupDate;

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

    /** 配送数量（订单明细数量合计） */
    private Integer quantity;
}
