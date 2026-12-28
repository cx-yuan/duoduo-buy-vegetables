package com.ddmc.service.dto.refund;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 团长端售后记录查询条件（L07，仅本人所属自提点）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderRefundQuery {

    /** 退款单号（模糊） */
    private String refundNo;

    /** 订单编号（模糊） */
    private String orderNo;

    /** 自提点ID（可选，必须属于当前团长） */
    private Long pickupPointId;

    /** 退款状态 */
    private Integer status;

    /** 申请时间范围-开始 */
    private String beginTime;

    /** 申请时间范围-结束 */
    private String endTime;
}
