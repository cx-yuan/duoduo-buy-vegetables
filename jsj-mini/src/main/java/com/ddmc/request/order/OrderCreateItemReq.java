package com.ddmc.request.order;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * 创建订单商品项请求
 */
@Getter
@Setter
@NoArgsConstructor
@ApiModel(value = "OrderCreateItemReq", description = "创建订单商品项请求")
public class OrderCreateItemReq implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "商品SKU ID")
    private Long skuId;

    @ApiModelProperty(value = "购买数量")
    private Integer quantity;

    @ApiModelProperty(value = "客户端确认的单价（分）")
    private Long expectedUnitPriceCent;

    @ApiModelProperty(value = "客户端确认的小计金额（分）")
    private Long expectedAmountCent;
}
