package com.ddmc.service.dto.refund;

import com.ddmc.service.dto.order.OrderItemVo;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 消费者退款申请页信息（订单摘要 + 可退金额 + 资格）
 */
@Getter
@Setter
@NoArgsConstructor
public class RefundApplyInfoVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    /** 订单实际支付金额（分） */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long paidAmountCent;

    /** 本次可申请退款金额（分）：实付 - 已退款，仅展示不可修改 */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundableAmountCent;

    private String pickupPointName;

    private String pickupDate;

    private Integer totalQuantity;

    /** 是否可申请退款 */
    private Boolean canApply;

    /** 不可申请原因 */
    private String blockReason;

    private List<OrderItemVo> items = new ArrayList<>();
}
