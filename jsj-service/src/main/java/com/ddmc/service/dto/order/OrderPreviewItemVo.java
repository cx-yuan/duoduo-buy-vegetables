package com.ddmc.service.dto.order;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 订单确认预览商品项（仅包含当前勾选且有效的购物车记录）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "OrderPreviewItemVo", description = "订单确认商品项")
public class OrderPreviewItemVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "购物车明细ID")
    private Long cartItemId;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "商品SPU ID")
    private Long spuId;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "商品SKU ID")
    private Long skuId;

    @ApiModelProperty(value = "商品名称")
    private String spuName;

    @ApiModelProperty(value = "SKU名称")
    private String skuName;

    @ApiModelProperty(value = "规格组合文本")
    private String specText;

    @ApiModelProperty(value = "销售单位")
    private String unitName;

    @ApiModelProperty(value = "商品图片")
    private String imageUrl;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "最新售价（分，字符串传输）")
    private Long unitPriceCent;

    @ApiModelProperty(value = "购买数量")
    private Integer quantity;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "小计金额（分，字符串传输）")
    private Long amountCent;
}
