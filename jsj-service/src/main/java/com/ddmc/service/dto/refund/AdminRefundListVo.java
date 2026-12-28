package com.ddmc.service.dto.refund;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 后台售后退款列表行
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminRefundListVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundId;

    private String refundNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    private String consumerNickname;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    /** 订单实付金额（分） */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long paidAmountCent;

    /** 申请退款金额（分） */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundAmountCent;

    private String reason;

    /** 退款状态：0待审核 1待退款 2审核拒绝 3已退款 */
    private Integer status;

    private Integer orderStatus;

    private Integer payStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /** 订单所属配送批次ID（未分配为空） */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;

    /** 配送批次状态：0待配送 1配送中 2已收货 */
    private Integer batchStatus;

    /** 是否可执行模拟退款 */
    private Boolean canExecuteRefund;

    /** 暂不可执行退款的原因（如配送批次尚未确认收货） */
    private String executeBlockReason;
}
