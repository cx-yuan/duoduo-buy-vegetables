package com.ddmc.service.dto.dashboard;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * 平台销售趋势自然日数据点（A18；金额单位：分，字符串传输避免前端精度丢失）
 */
@Getter
@Setter
@NoArgsConstructor
public class SalesTrendPointVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 自然日 yyyy-MM-dd（Asia/Shanghai） */
    private String date;

    /** 当日实际支付金额（分）：按 dd_order.pay_time 统计，包含之后退款的已支付订单 */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long paidAmountCent;

    /** 当日实际退款金额（分）：按 dd_refund.refund_time 统计已退款记录 */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundAmountCent;

    /** 当日净销售金额（分）= 支付金额 - 退款金额，允许为负 */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long netSalesCent;
}
