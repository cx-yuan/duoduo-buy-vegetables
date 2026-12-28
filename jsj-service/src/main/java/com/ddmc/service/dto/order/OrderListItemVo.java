package com.ddmc.service.dto.order;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 消费者端订单列表行
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "OrderListItemVo", description = "我的订单列表项")
public class OrderListItemVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "订单编号")
    private String orderNo;

    @ApiModelProperty(value = "订单状态：0待支付，1待配送，2配送中，3待自提，4已完成，5已取消，6已退款")
    private Integer orderStatus;

    @ApiModelProperty(value = "支付状态：0未支付，1已支付，2已退款")
    private Integer payStatus;

    @ApiModelProperty(value = "商品总数量")
    private Integer totalQuantity;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "订单总金额（分，字符串传输）")
    private Long totalAmountCent;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "实际支付金额（分，字符串传输）")
    private Long paidAmountCent;

    @ApiModelProperty(value = "自提点名称快照")
    private String pickupPointName;

    @ApiModelProperty(value = "预计提货日期（yyyy-MM-dd）")
    private String pickupDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "下单时间")
    private Date createTime;

    @ApiModelProperty(value = "订单是否具备评价资格（已完成、已支付且无进行中退款申请，后端返回）")
    private Boolean reviewEligible;

    @ApiModelProperty(value = "是否还有可评价商品")
    private Boolean canReview;

    @ApiModelProperty(value = "是否全部商品已评价")
    private Boolean allReviewed;

    @ApiModelProperty(value = "商品快照列表")
    private List<OrderItemVo> items = new ArrayList<>();

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "最新退款申请ID（无退款申请为空）")
    private Long refundId;

    @ApiModelProperty(value = "最新退款单号")
    private String refundNo;

    @ApiModelProperty(value = "最新退款状态：0待审核 1待退款 2审核拒绝 3已退款（无退款申请为空）")
    private Integer refundStatus;

    @ApiModelProperty(value = "是否可申请售后")
    private Boolean canApplyRefund;

    @ApiModelProperty(value = "不可申请售后的原因")
    private String refundApplyBlockReason;
}
