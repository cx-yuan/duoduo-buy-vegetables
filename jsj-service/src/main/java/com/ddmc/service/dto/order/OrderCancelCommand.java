package com.ddmc.service.dto.order;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 取消订单命令
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "OrderCancelCommand", description = "取消订单命令")
public class OrderCancelCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "取消原因（选填，默认用户主动取消）")
    private String reason;
}
