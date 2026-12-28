package com.ddmc.request.order;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * 取消订单请求
 */
@Getter
@Setter
@NoArgsConstructor
@ApiModel(value = "OrderCancelReq", description = "取消订单请求")
public class OrderCancelReq implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "取消原因（选填）")
    private String reason;
}
