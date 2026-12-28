package com.ddmc.request.order;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 创建订单请求
 */
@Getter
@Setter
@NoArgsConstructor
@ApiModel(value = "OrderCreateReq", description = "创建订单请求")
public class OrderCreateReq implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "客户端幂等请求标识")
    private String clientRequestId;

    @ApiModelProperty(value = "自提点ID")
    private Long pickupPointId;

    @ApiModelProperty(value = "客户端确认的自提点名称快照")
    private String expectedPickupPointName;

    @ApiModelProperty(value = "客户端确认的自提点完整地址快照")
    private String expectedPickupPointAddress;

    @ApiModelProperty(value = "客户端确认的自提点联系人快照")
    private String expectedPickupContactName;

    @ApiModelProperty(value = "客户端确认的自提点联系电话快照")
    private String expectedPickupContactPhone;

    @ApiModelProperty(value = "客户端确认的预计提货日期（yyyy-MM-dd）")
    private String expectedPickupDate;

    @ApiModelProperty(value = "客户端确认的商品总数量")
    private Integer expectedTotalQuantity;

    @ApiModelProperty(value = "客户端确认的应付金额（分）")
    private Long expectedTotalAmountCent;

    @ApiModelProperty(value = "订单备注")
    private String remark;

    @ApiModelProperty(value = "商品项列表")
    private List<OrderCreateItemReq> items = new ArrayList<>();
}
