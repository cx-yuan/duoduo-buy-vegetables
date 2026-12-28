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
 * 消费者端订单详情（全部为下单时快照 + 订单状态/时间，不读取商品与自提点当前资料）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "OrderDetailVo", description = "订单详情")
public class OrderDetailVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "订单编号")
    private String orderNo;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "下单用户ID")
    private Long userId;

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

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "已退款金额（分，字符串传输）")
    private Long refundAmountCent;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "自提点ID")
    private Long pickupPointId;

    @ApiModelProperty(value = "自提点名称快照")
    private String pickupPointName;

    @ApiModelProperty(value = "自提点完整地址快照")
    private String pickupPointAddress;

    @ApiModelProperty(value = "自提点联系人快照")
    private String pickupContactName;

    @ApiModelProperty(value = "自提点联系电话快照")
    private String pickupContactPhone;

    @ApiModelProperty(value = "预计提货日期（yyyy-MM-dd）")
    private String pickupDate;

    @ApiModelProperty(value = "提货码（仅待自提且已支付订单返回完整提货码，其余状态为空）")
    private String pickupCode;

    @ApiModelProperty(value = "是否已提货核销（已完成订单为true）")
    private Boolean verified;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "核销时间（来自真实核销记录 dd_pickup_verify_log）")
    private Date verifyTime;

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

    @ApiModelProperty(value = "退款进度等待原因（审核通过但配送批次尚未确认收货等）")
    private String refundWaitReason;

    @ApiModelProperty(value = "订单备注")
    private String remark;

    @ApiModelProperty(value = "取消原因")
    private String cancelReason;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "支付时间")
    private Date payTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "发货时间")
    private Date deliveryTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "自提点收货时间")
    private Date receiveTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "完成时间")
    private Date finishTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "取消时间")
    private Date cancelTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "下单时间")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "更新时间")
    private Date updateTime;

    @ApiModelProperty(value = "是否可支付")
    private Boolean canPay;

    @ApiModelProperty(value = "是否可取消")
    private Boolean canCancel;

    @ApiModelProperty(value = "不可支付原因（超过支付日期等）")
    private String payBlockReason;

    @ApiModelProperty(value = "订单是否具备评价资格（已完成、已支付且无进行中退款申请，后端返回）")
    private Boolean reviewEligible;

    @ApiModelProperty(value = "不可评价原因")
    private String reviewBlockReason;

    @ApiModelProperty(value = "是否还有可评价商品")
    private Boolean canReview;

    @ApiModelProperty(value = "是否全部商品已评价")
    private Boolean allReviewed;

    @ApiModelProperty(value = "未评价商品数量")
    private Integer unreviewedItemCount;

    @ApiModelProperty(value = "已评价商品数量")
    private Integer reviewedItemCount;

    @ApiModelProperty(value = "商品快照列表")
    private List<OrderItemVo> items = new ArrayList<>();
}
