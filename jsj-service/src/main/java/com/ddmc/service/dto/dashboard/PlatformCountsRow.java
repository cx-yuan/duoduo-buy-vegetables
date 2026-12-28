package com.ddmc.service.dto.dashboard;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * 平台工作台汇总计数行（工作台内部查询结果）
 */
@Getter
@Setter
@NoArgsConstructor
public class PlatformCountsRow implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long spuCount;
    private Long pendingDeliveryOrderCount;
    private Long stockWarningSkuCount;
    private Long outOfStockSkuCount;
    private Long pendingRefundCount;
    private Long pendingLeaderApplicationCount;
}
