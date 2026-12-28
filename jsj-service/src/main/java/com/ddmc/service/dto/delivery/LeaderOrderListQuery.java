package com.ddmc.service.dto.delivery;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 团长端自提订单查询条件（L04，仅查询所属自提点待自提/已完成订单）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderOrderListQuery {

    /** 订单编号（模糊） */
    private String orderNo;

    /** 自提点ID（可选，必须属于当前团长） */
    private Long pickupPointId;

    /** 提货日期（yyyy-MM-dd，可选） */
    private String pickupDate;

    /** 订单状态：仅允许 3待自提 4已完成 */
    private Integer orderStatus;
}
