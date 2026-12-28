package com.ddmc.service.dto.delivery;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * 创建配送批次命令（同一自提点、同一提货日期）
 */
@Getter
@Setter
@NoArgsConstructor
public class DeliveryBatchCreateCommand {

    /** 自提点ID */
    private Long pickupPointId;

    /** 提货日期（yyyy-MM-dd） */
    private String pickupDate;

    /** 选择的待配送订单ID列表 */
    private List<Long> orderIds;

    /** 操作人（后台登录账号ID，由控制器注入，不接收前端传值） */
    private Long operatorId;
}
