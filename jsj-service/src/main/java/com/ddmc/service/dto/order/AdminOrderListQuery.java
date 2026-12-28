package com.ddmc.service.dto.order;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 后台订单列表查询条件
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "AdminOrderListQuery", description = "后台订单列表查询条件")
public class AdminOrderListQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "订单编号（模糊匹配）")
    private String orderNo;

    @ApiModelProperty(value = "消费者用户ID")
    private Long userId;

    @ApiModelProperty(value = "自提点ID")
    private Long pickupPointId;

    @ApiModelProperty(value = "订单状态：0待支付 1待配送 2配送中 3待自提 4已完成 5已取消 6已退款")
    private Integer orderStatus;

    @ApiModelProperty(value = "支付状态：0未支付 1已支付 2已退款")
    private Integer payStatus;

    @ApiModelProperty(value = "下单时间起（yyyy-MM-dd HH:mm:ss）")
    private String beginTime;

    @ApiModelProperty(value = "下单时间止（yyyy-MM-dd HH:mm:ss）")
    private String endTime;

    @ApiModelProperty(value = "提货日期（yyyy-MM-dd）")
    private String pickupDate;
}
