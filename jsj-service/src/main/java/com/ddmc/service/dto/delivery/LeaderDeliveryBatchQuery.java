package com.ddmc.service.dto.delivery;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 团长端配送批次查询条件（L03，仅限本人所属自提点）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderDeliveryBatchQuery {

    /** 自提点ID（可选，必须属于当前团长） */
    private Long pickupPointId;

    /** 提货日期（yyyy-MM-dd，可选） */
    private String pickupDate;

    /** 批次状态：0待配送 1配送中 2已收货（可选） */
    private Integer status;
}
