package com.ddmc.service.dto.delivery;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 待配送订单汇总查询条件（A11）
 */
@Getter
@Setter
@NoArgsConstructor
public class DeliveryPendingQuery {

    /** 自提点ID（可选） */
    private Long pickupPointId;

    /** 预计提货日期（yyyy-MM-dd，可选） */
    private String pickupDate;
}
