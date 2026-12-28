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
 * 消费者我的售后记录列表行
 */
@Getter
@Setter
@NoArgsConstructor
public class RefundListItemVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundId;

    private String refundNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    private Integer orderStatus;

    private Integer payStatus;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundAmountCent;

    /** 退款状态：0待审核 1待退款 2审核拒绝 3已退款 */
    private Integer status;

    private Integer totalQuantity;

    /** 退款原因 */
    private String reason;

    /** 退款说明 */
    private String description;

    /** 审核意见（审核拒绝时展示原因） */
    private String auditRemark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date auditTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date refundTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /** 等待原因（审核通过但所属配送批次尚未确认收货等） */
    private String waitReason;

    /** 关联订单商品快照摘要 */
    private List<OrderItemVo> items = new ArrayList<>();
}
