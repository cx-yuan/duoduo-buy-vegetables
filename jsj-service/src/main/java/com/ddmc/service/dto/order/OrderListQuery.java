package com.ddmc.service.dto.order;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 消费者端订单列表查询条件
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "OrderListQuery", description = "我的订单查询条件")
public class OrderListQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "订单状态筛选（为空表示全部，含已取消/已退款；0待支付 1待配送 2配送中 3待自提 4已完成）")
    private Integer status;

    @ApiModelProperty(value = "页码")
    private Integer pageNum;

    @ApiModelProperty(value = "每页数量")
    private Integer pageSize;
}
