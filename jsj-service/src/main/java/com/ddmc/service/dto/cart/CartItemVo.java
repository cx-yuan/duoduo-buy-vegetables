package com.ddmc.service.dto.cart;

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
 * 购物车明细项（按最新商品/SKU/库存数据实时计算）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "CartItemVo", description = "购物车明细项")
public class CartItemVo implements Serializable {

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

    @ApiModelProperty(value = "购买数量")
    private Integer quantity;

    @ApiModelProperty(value = "是否勾选")
    private Boolean checked;

    @ApiModelProperty(value = "商品名称")
    private String spuName;

    @ApiModelProperty(value = "封面图")
    private String coverImage;

    @ApiModelProperty(value = "SKU名称")
    private String skuName;

    @ApiModelProperty(value = "规格组合文本")
    private String specText;

    @ApiModelProperty(value = "销售单位")
    private String unitName;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "当前最新售价（分，字符串传输避免精度丢失）")
    private Long salePriceCent;

    @ApiModelProperty(value = "当前可售库存（库存未初始化或规格失效时为空）")
    private Integer stockQuantity;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "小计金额（分）= 最新售价 × 数量；规格失效无售价时为空")
    private Long subtotalCent;

    @ApiModelProperty(value = "是否有效可结算（商品可见、规格启用、库存已初始化且充足）")
    private Boolean valid;

    @ApiModelProperty(value = "是否仅因库存不足不可结算（商品仍上架、规格启用且存在可售库存，可调低数量恢复）")
    private Boolean stockInsufficient;

    @ApiModelProperty(value = "失效原因（有效时为空）")
    private String invalidReason;
}
