package com.ddmc.service.dto.dashboard;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * 团长工作台汇总计数行（工作台内部查询结果）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderCountsRow implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long pendingReceiveBatchCount;
    private Long pendingPickupAvailableCount;
    private Long pendingPickupBlockedCount;
    private Long completedOrderCount;
    private Long todayVerifiedCount;
}
