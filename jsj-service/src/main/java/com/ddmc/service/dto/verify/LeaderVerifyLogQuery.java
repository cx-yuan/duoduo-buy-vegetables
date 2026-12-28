package com.ddmc.service.dto.verify;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 团长端核销记录查询条件（L05，仅本人所属自提点）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderVerifyLogQuery {

    /** 订单编号（模糊） */
    private String orderNo;

    /** 自提点ID（可选，必须属于当前团长） */
    private Long pickupPointId;

    /** 核销日期（yyyy-MM-dd，可选） */
    private String verifyDate;
}
