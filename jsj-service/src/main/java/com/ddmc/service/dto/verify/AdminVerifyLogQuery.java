package com.ddmc.service.dto.verify;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 后台提货核销记录查询条件（A13）
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminVerifyLogQuery {

    /** 订单编号（模糊） */
    private String orderNo;

    /** 消费者ID */
    private Long userId;

    /** 自提点ID */
    private Long pickupPointId;

    /** 核销团长ID */
    private Long leaderId;

    /** 核销时间范围-开始（yyyy-MM-dd HH:mm:ss） */
    private String beginTime;

    /** 核销时间范围-结束（yyyy-MM-dd HH:mm:ss） */
    private String endTime;
}
