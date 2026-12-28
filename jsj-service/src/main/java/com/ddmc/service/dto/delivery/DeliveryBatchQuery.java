package com.ddmc.service.dto.delivery;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 配送批次列表查询条件（管理员 A11）
 */
@Getter
@Setter
@NoArgsConstructor
public class DeliveryBatchQuery {

    /** 配送批次编号（模糊） */
    private String batchNo;

    private Long pickupPointId;

    /** 提货日期（yyyy-MM-dd） */
    private String pickupDate;

    /** 配送状态：0待配送 1配送中 2已收货 */
    private Integer status;
}
