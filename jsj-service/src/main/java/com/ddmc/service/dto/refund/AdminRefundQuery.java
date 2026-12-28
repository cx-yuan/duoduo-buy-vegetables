package com.ddmc.service.dto.refund;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 后台售后退款管理查询条件（A14）
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminRefundQuery {

    /** 退款单号（模糊） */
    private String refundNo;

    /** 订单编号（模糊） */
    private String orderNo;

    /** 消费者ID */
    private Long userId;

    /** 自提点ID */
    private Long pickupPointId;

    /** 退款状态：0待审核 1待退款 2审核拒绝 3已退款 */
    private Integer status;

    /** 申请时间范围-开始（yyyy-MM-dd HH:mm:ss） */
    private String beginTime;

    /** 申请时间范围-结束（yyyy-MM-dd HH:mm:ss） */
    private String endTime;
}
