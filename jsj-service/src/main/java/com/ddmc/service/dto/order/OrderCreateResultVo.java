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
 * 创建订单结果
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "OrderCreateResultVo", description = "创建订单结果")
public class OrderCreateResultVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "订单编号")
    private String orderNo;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "应付金额（分，字符串传输）")
    private Long totalAmountCent;

    @ApiModelProperty(value = "订单状态：0待支付")
    private Integer orderStatus;

    @ApiModelProperty(value = "支付状态：0未支付")
    private Integer payStatus;

    @ApiModelProperty(value = "预计提货日期（yyyy-MM-dd）")
    private String pickupDate;

    @ApiModelProperty(value = "自提点名称快照")
    private String pickupPointName;
}
