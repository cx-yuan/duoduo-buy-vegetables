package com.ddmc.service.dto.refund;

import com.ddmc.service.dto.order.OrderItemVo;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 消费者售后详情
 */
@Getter
@Setter
@NoArgsConstructor
public class RefundDetailVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundId;

    private String refundNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    private Integer orderStatus;

    private Integer payStatus;

    /** 订单实付金额（分） */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderPaidAmountCent;

    /** 订单已退款金额（分） */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderRefundAmountCent;

    /** 本次申请退款金额（分） */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundAmountCent;

    private String pickupPointName;

    private String pickupDate;

    private Integer totalQuantity;

    private String reason;

    private String description;

    private List<String> imageUrls = new ArrayList<>();

    /** 退款状态：0待审核 1待退款 2审核拒绝 3已退款 */
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date auditTime;

    private String auditRemark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date refundTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /** 等待原因（审核通过但所属配送批次尚未确认收货等） */
    private String waitReason;

    /** 审核拒绝后是否可重新申请 */
    private Boolean canReapply;

    private List<OrderItemVo> items = new ArrayList<>();
}
