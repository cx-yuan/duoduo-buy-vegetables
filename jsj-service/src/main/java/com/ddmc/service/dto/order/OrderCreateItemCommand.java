package com.ddmc.service.dto.order;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 创建订单商品项（客户端仅传递已确认的 SKU、数量及预期金额，用于服务端比对是否发生变化）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "OrderCreateItemCommand", description = "创建订单商品项")
public class OrderCreateItemCommand implements Serializable {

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
